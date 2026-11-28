package cn.blockforge.generated.aplaylabaplaymp3confi;

import cn.blockforge.generated.aplaylabaplaymp3confi.internal.javazoom.jl.decoder.Bitstream;
import cn.blockforge.generated.aplaylabaplaymp3confi.internal.javazoom.jl.decoder.Decoder;
import cn.blockforge.generated.aplaylabaplaymp3confi.internal.javazoom.jl.decoder.Header;
import cn.blockforge.generated.aplaylabaplaymp3confi.internal.javazoom.jl.decoder.Obuffer;
import cn.blockforge.generated.aplaylabaplaymp3confi.internal.javazoom.jl.decoder.SampleBuffer;
import cn.blockforge.generated.aplaylabaplaymp3confi.internal.jvorbis.spi.convert.OggVorbisFormatConversionProvider;
import cn.blockforge.generated.aplaylabaplaymp3confi.internal.jvorbis.spi.file.OggVorbisAudioFileReader;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Locale;

/**
 * 把 config/aplay/music 里的 .mp3/.ogg 解码成整段 16-bit PCM。
 * 这是工程内唯一引用 internal.javazoom.jl.* 的类，其余播放逻辑只依赖 JDK 的 javax.sound。
 *
 * 解码库（classic JLayer 1.0.1 + OGG Vorbis JavaSound SPI）来自 libs/aplay-decoders.jar，
 * 与 1.20.1 版产物完全一致（同包名重定位，避免与其他模组携带的同类库冲突）。
 *
 * 使用 classic JLayer 1.0.1 的真实 API：
 *   Bitstream(InputStream) / readFrame():Header / Decoder().decodeFrame(Header, Bitstream):Obuffer
 *   SampleBuffer.getBuffer():short[] / getBufferLength() / getChannelCount() / getSampleFrequency()
 * 每一帧解码后必须 closeFrame()，否则下一帧错位。
 */
final class Mp3PcmDecoder {

    /** 解码结果：交织的小端 16-bit PCM 字节 + 对应音频格式。 */
    static final class Decoded {
        final byte[] pcm;        // little-endian 16-bit interleaved
        final AudioFormat format;

        Decoded(byte[] pcm, AudioFormat format) {
            this.pcm = pcm;
            this.format = format;
        }

        int frameSize() {
            return format.getFrameSize();
        }

        long frameCount() {
            return frameSize() <= 0 ? 0 : pcm.length / (long) frameSize();
        }
    }

    private Mp3PcmDecoder() {
    }

    static Decoded decodeFile(File file) throws Exception {
        if (isOgg(file)) {
            return decodeOgg(file);
        }
        InputStream in = Files.newInputStream(file.toPath());
        try {
            return decode(in);
        } finally {
            try {
                in.close();
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 解码 OGG Vorbis，统一转换为本类使用的 little-endian 16-bit PCM。
     *
     * 注意：这里不使用 AudioSystem 的 SPI 查询，而是直接实例化 jar 内的
     * OggVorbis 读取/转换类——1.12.2 的模组 jar 挂在 LaunchClassLoader 上，
     * AudioSystem 的 ServiceLoader 扫描不到 jar 里的 META-INF/services，
     * 且 Java 8 的 AudioSystem 也没有公开的运行时注册 API。直接调用同一套
     * 类，行为与 SPI 生效时完全一致。
     */
    private static Decoded decodeOgg(File file) throws Exception {
        OggVorbisAudioFileReader reader = new OggVorbisAudioFileReader();
        AudioInputStream compressed;
        try {
            compressed = reader.getAudioInputStream(file);
        } catch (UnsupportedAudioFileException e) {
            throw new IllegalArgumentException("不是受支持的 OGG Vorbis 文件", e);
        }
        try {
            AudioFormat source = compressed.getFormat();
            AudioFormat target = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    source.getSampleRate(),
                    16,
                    source.getChannels(),
                    source.getChannels() * 2,
                    source.getSampleRate(),
                    false);
            OggVorbisFormatConversionProvider converter = new OggVorbisFormatConversionProvider();
            AudioInputStream pcm = converter.getAudioInputStream(target, compressed);
            try {
                byte[] data = readAll(pcm);
                return new Decoded(data, target);
            } finally {
                try {
                    pcm.close();
                } catch (Exception ignored) {
                }
            }
        } finally {
            try {
                compressed.close();
            } catch (Exception ignored) {
            }
        }
    }

    private static boolean isOgg(File file) {
        String name = file.getName().toLowerCase(Locale.ROOT);
        return name.endsWith(".ogg") || name.endsWith(".oga");
    }

    private static byte[] readAll(InputStream input) throws Exception {
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = input.read(buffer)) >= 0) {
            if (read > 0) {
                sink.write(buffer, 0, read);
            }
        }
        return sink.toByteArray();
    }

    static Decoded decode(InputStream raw) throws Exception {
        Bitstream bitstream = new Bitstream(new BufferedInputStream(raw));
        Decoder decoder = new Decoder();
        ByteArrayOutputStream sink = new ByteArrayOutputStream(Math.max(1 << 20, raw.available()));

        int channels = 2;
        int rate = 44100;

        try {
            Header header;
            while ((header = bitstream.readFrame()) != null) {
                Obuffer out = decoder.decodeFrame(header, bitstream);
                if (out instanceof SampleBuffer) {
                    SampleBuffer sb = (SampleBuffer) out;
                    channels = sb.getChannelCount();
                    rate = sb.getSampleFrequency();
                    short[] buf = sb.getBuffer();
                    int n = sb.getBufferLength(); // 本帧有效交织 short 数
                    for (int i = 0; i < n; i++) {
                        short s = buf[i];
                        sink.write(s & 0xFF);        // 小端：低字节在前
                        sink.write((s >> 8) & 0xFF);
                    }
                }
                bitstream.closeFrame();
            }
        } finally {
            try {
                bitstream.close();
            } catch (Exception ignored) {
            }
        }

        AudioFormat format = new AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                rate,
                16,
                channels,
                channels * 2,
                rate,
                false /* bigEndian=false -> little endian，与我们写入的字节顺序一致 */
        );
        return new Decoded(sink.toByteArray(), format);
    }
}

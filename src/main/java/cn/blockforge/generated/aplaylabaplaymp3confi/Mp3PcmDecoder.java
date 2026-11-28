package cn.blockforge.generated.aplaylabaplaymp3confi;

import cn.blockforge.generated.aplaylabaplaymp3confi.internal.javazoom.jl.decoder.Bitstream;
import cn.blockforge.generated.aplaylabaplaymp3confi.internal.javazoom.jl.decoder.Decoder;
import cn.blockforge.generated.aplaylabaplaymp3confi.internal.javazoom.jl.decoder.Header;
import cn.blockforge.generated.aplaylabaplaymp3confi.internal.javazoom.jl.decoder.Obuffer;
import cn.blockforge.generated.aplaylabaplaymp3confi.internal.javazoom.jl.decoder.SampleBuffer;
import net.minecraft.client.sounds.JOrbisAudioStream;

import javax.sound.sampled.AudioFormat;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;

/**
 * 把 config/aplay/music 里的 .mp3/.ogg 解码成整段 16-bit 小端 PCM。
 *
 * - .mp3：JLayer 1.0.1（已重定位到本模组内部包名）。
 *   真实 API：Bitstream(InputStream) / readFrame():Header / Decoder().decodeFrame(Header, Bitstream):Obuffer
 *   SampleBuffer.getBuffer():short[] / getBufferLength() / getChannelCount() / getSampleFrequency()
 *   每一帧解码后必须 closeFrame()，否则下一帧错位。
 * - .ogg：直接使用 Minecraft 自带的 JOrbis 解码器（net.minecraft.client.sounds.JOrbisAudioStream），
 *   不再额外打包 JavaSound 的 OGG SPI。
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
        try (InputStream in = Files.newInputStream(file.toPath())) {
            return decode(in);
        }
    }

    /**
     * 用 Minecraft 自带的 JOrbis 解码 OGG Vorbis。
     * readAll() 返回的就是可直接交给 SoundBuffer 的 16-bit PCM，格式以音频流自身声明为准。
     */
    private static Decoded decodeOgg(File file) throws Exception {
        try (InputStream in = new BufferedInputStream(Files.newInputStream(file.toPath()));
             JOrbisAudioStream stream = new JOrbisAudioStream(in)) {
            ByteBuffer buffer = stream.readAll();
            byte[] data = new byte[buffer.remaining()];
            buffer.get(data);
            return new Decoded(data, stream.getFormat());
        }
    }

    private static boolean isOgg(File file) {
        String name = file.getName().toLowerCase(java.util.Locale.ROOT);
        return name.endsWith(".ogg") || name.endsWith(".oga");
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
                if (out instanceof SampleBuffer sb) {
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

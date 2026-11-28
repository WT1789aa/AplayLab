package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.Line;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 客户端播放状态机（1.12.2 版）。
 *
 * 1.20.1 版走的是 Minecraft 自己的 OpenAL 引擎（ChannelAccess），那套内部类在
 * 1.12.2 完全不存在；而 1.12.2 的 Java 8 + LWJGL2 环境下，JavaSound 与游戏声音引擎
 * 互不抢占设备，是当年音乐类模组的通行做法。因此这里改用 JDK 自带的
 * javax.sound.sampled.Clip 输出同一段解码后的 PCM，玩法表现保持一致：
 *
 * START 从头播放或续播同名曲目，SHUT 暂停并保存帧位置，STOP 停止并清空状态。
 * 普通播放只播放一次，音频结束后不会自动循环。
 * Clip 原生支持精确的帧位置，暂停/续播比旧版的时间估算更准。
 */
final class ClientPlayback {

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(new java.util.concurrent.ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "APlay-Music");
            t.setDaemon(true);
            return t;
        }
    });

    // 以下字段仅由 WORKER 线程访问。
    private static Clip clip;
    private static byte[] pcm;
    private static Mp3PcmDecoder.Decoded decoded;
    private static String currentName;
    private static boolean paused;
    private static int savedFrame;

    /** 退出/停止时递增，用于让还在解码中的后台任务放弃开播。 */
    private static volatile long generation;

    private static volatile boolean spiInstalled;

    private ClientPlayback() {
    }

    static void handle(PacketControl msg) {
        switch (msg.action) {
            case PacketControl.START: {
                final String name = msg.fileName;
                final int volume = msg.volume;
                WORKER.submit(new Runnable() {
                    @Override
                    public void run() {
                        onStart(name, volume);
                    }
                });
                break;
            }
            case PacketControl.SHUT:
                WORKER.submit(new Runnable() {
                    @Override
                    public void run() {
                        pause();
                    }
                });
                break;
            case PacketControl.STOP:
                WORKER.submit(new Runnable() {
                    @Override
                    public void run() {
                        stopAndClear();
                    }
                });
                break;
            default:
                break;
        }
    }

    // 必须在 WORKER 线程上调用。
    private static void onStart(String baseName, int volume) {
        int vol = Math.max(1, Math.min(100, volume));
        long myGen = generation;

        if (baseName.equals(currentName) && paused && clip != null) {
            try {
                ensureOggDecoder();
                int frame = Math.max(0, Math.min(savedFrame, clip.getFrameLength() - 1));
                clip.setFramePosition(frame);
                applyVolume(clip, vol);
                clip.start();
                paused = false;
                APlayMod.LOGGER.debug("APlay 续播 {} 从帧 {}", baseName, frame);
            } catch (Exception e) {
                APlayMod.LOGGER.warn("APlay 续播 {} 失败: {}", baseName, e.toString());
                stopAndClear();
                notifyPlaybackFailure(baseName);
            }
            return;
        }

        closeQuietly();
        currentName = baseName;
        decoded = null;
        pcm = null;
        savedFrame = 0;
        paused = false;

        File file = MusicLibrary.resolve(baseName);
        if (file == null) {
            notifyMissingLocal(baseName);
            currentName = null;
            return;
        }

        try {
            ensureOggDecoder();
            Mp3PcmDecoder.Decoded result = Mp3PcmDecoder.decodeFile(file);
            byte[] data = applyGain(result.pcm, vol / 100.0f);
            if (myGen != generation) {
                // 解码期间玩家已退出世界或被 STOP，放弃开播
                currentName = null;
                return;
            }
            Clip c = (Clip) AudioSystem.getLine(new Line.Info(Clip.class));
            c.open(result.format, data, 0, data.length);
            applyVolume(c, vol);
            c.setFramePosition(0);
            c.start();
            clip = c;
            decoded = result;
            pcm = data;
        } catch (Exception e) {
            APlayMod.LOGGER.warn("APlay 解码或打开音频 {} 失败: {}", baseName, e.toString());
            closeQuietly();
            clip = null;
            currentName = null;
            decoded = null;
            pcm = null;
            notifyPlaybackFailure(baseName);
        }
    }

    /** 暂停：记录当前帧位置并停止输出，续播时从该位置继续。 */
    private static void pause() {
        if (clip != null && !paused) {
            try {
                savedFrame = clip.getFramePosition();
                clip.stop();
                paused = true;
                APlayMod.LOGGER.debug("APlay 暂停 {} 于帧 {}", currentName, savedFrame);
            } catch (Exception e) {
                APlayMod.LOGGER.debug("APlay 暂停失败: {}", e.toString());
            }
        }
    }

    private static void stopAndClear() {
        closeQuietly();
        clip = null;
        savedFrame = 0;
        paused = false;
        currentName = null;
        decoded = null;
        pcm = null;
        generation++;
    }

    private static void closeQuietly() {
        Clip c = clip;
        if (c != null) {
            try {
                c.stop();
            } catch (Exception ignored) {
            }
            try {
                c.close();
            } catch (Exception ignored) {
            }
        }
    }

    /** 与 1.20.1 版一致：样本预增益 + 输出通道音量双重衰减。 */
    private static void applyVolume(Clip c, int volume) {
        try {
            if (c.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl control = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
                double gain = volume / 100.0D;
                double db = 20.0D * Math.log10(Math.max(1.0E-4D, gain));
                float value = (float) Math.max(control.getMinimum(), Math.min(control.getMaximum(), db));
                control.setValue(value);
            }
        } catch (Exception e) {
            APlayMod.LOGGER.debug("APlay 设置输出音量失败（沿用样本增益）: {}", e.toString());
        }
    }

    /** 逐 16-bit 小端样本线性增益，带饱和截断。 */
    private static byte[] applyGain(byte[] source, float gain) {
        if (gain >= 0.999f) {
            return source;
        }
        byte[] out = source.clone();
        for (int i = 0; i + 1 < out.length; i += 2) {
            short sample = (short) ((out[i] & 0xFF) | (out[i + 1] << 8));
            int value = Math.round(sample * gain);
            if (value > Short.MAX_VALUE) value = Short.MAX_VALUE;
            if (value < Short.MIN_VALUE) value = Short.MIN_VALUE;
            out[i] = (byte) value;
            out[i + 1] = (byte) (value >> 8);
        }
        return out;
    }

    /**
     * OGG 解码不走 AudioSystem 的 SPI 查询：1.12.2 的模组 jar 挂在 LaunchClassLoader
     * 上，AudioSystem 扫描不到 jar 内的 META-INF/services，Java 8 也没有公开的运行时
     * 注册 API。Mp3PcmDecoder.decodeOgg 直接实例化 jar 内的 OggVorbis 解码类，
     * 这里只需在首次播放前触发一次类加载，提前暴露可能的缺失问题。
     */
    private static void ensureOggDecoder() {
        if (spiInstalled) {
            return;
        }
        spiInstalled = true;
        try {
            Class.forName("cn.blockforge.generated.aplaylabaplaymp3confi.internal"
                    + ".jvorbis.spi.file.OggVorbisAudioFileReader");
            APlayMod.LOGGER.debug("APlay OGG Vorbis 解码器就绪");
        } catch (Throwable t) {
            APlayMod.LOGGER.warn("APlay OGG Vorbis 解码器不可用: {}", t.toString());
        }
    }

    private static void notifyMissingLocal(final String baseName) {
        // 上报服务器（网络层线程安全）
        try {
            APlayNetwork.CHANNEL.sendToServer(new PacketMissingFile(baseName));
        } catch (Exception e) {
            APlayMod.LOGGER.warn("APlay 缺失上报发送失败: {}", e.toString());
        }
        scheduleChat(new TextComponentString("[APlay] 本地缺少该音频: " + baseName)
                .setStyle(new Style().setColor(TextFormatting.RED)));
    }

    private static void notifyPlaybackFailure(final String baseName) {
        scheduleChat(new TextComponentString("[APlay] 音频已找到，但客户端声音设备打开失败: " + baseName)
                .setStyle(new Style().setColor(TextFormatting.RED)));
    }

    /** 聊天提示切回客户端主线程发送。 */
    private static void scheduleChat(final net.minecraft.util.text.ITextComponent component) {
        try {
            Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    EntityPlayerSP player = Minecraft.getMinecraft().player;
                    if (player != null) {
                        player.sendMessage(component);
                    }
                }
            });
        } catch (Exception ignored) {
        }
    }

    static void resetOnWorldExit() {
        WORKER.submit(new Runnable() {
            @Override
            public void run() {
                stopAndClear();
            }
        });
    }
}

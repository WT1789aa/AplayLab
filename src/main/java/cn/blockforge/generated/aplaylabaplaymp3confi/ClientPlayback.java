package cn.blockforge.generated.aplaylabaplaymp3confi;

import com.mojang.blaze3d.audio.Library;
import com.mojang.blaze3d.audio.SoundBuffer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 客户端播放状态机。音频通过 Minecraft 自己的 OpenAL 声音引擎输出，
 * 不使用可能与 Minecraft 音频设备冲突的 JavaSound Clip。
 *
 * START 从头播放或续播同名曲目，SHUT 暂停并保存帧位置，STOP 停止并清空状态。
 * 普通播放只播放一次，音频结束后不会自动循环。
 */
final class ClientPlayback {

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "APlay-Music");
        t.setDaemon(true);
        return t;
    });

    // 以下字段仅由 WORKER 线程访问。
    private static ChannelAccess channelAccess;
    private static ChannelAccess.ChannelHandle channelHandle;
    private static SoundBuffer soundBuffer;
    private static byte[] pcm;
    private static Mp3PcmDecoder.Decoded decoded;
    private static String currentName;
    private static boolean paused;
    private static long savedFrame;
    private static long startedAtNanos;

    private ClientPlayback() {
    }

    static void handle(PacketControl msg) {
        switch (msg.action()) {
            case PacketControl.START:
                WORKER.submit(() -> onStart(msg.fileName(), msg.volume()));
                break;
            case PacketControl.SHUT:
                WORKER.submit(ClientPlayback::pause);
                break;
            case PacketControl.STOP:
                WORKER.submit(ClientPlayback::stopAndClear);
                break;
            default:
                break;
        }
    }

    // 必须在 WORKER 线程上调用。
    private static void onStart(String baseName, int volume) {
        int vol = Math.max(1, Math.min(100, volume));

        if (baseName.equals(currentName) && paused && decoded != null) {
            long frame = Math.min(Math.max(savedFrame, 0L), decoded.frameCount());
            closeSoundQuietly();
            try {
                paused = false;
                startOpenAl(frame, vol);
                APlayMod.LOGGER.debug("APlay 续播 {} 从帧 {}", baseName, frame);
            } catch (Exception e) {
                APlayMod.LOGGER.warn("APlay 续播 {} 失败: {}", baseName, e.toString());
                currentName = null;
                decoded = null;
                pcm = null;
                notifyPlaybackFailure(baseName);
            }
            return;
        }

        closeSoundQuietly();
        currentName = baseName;
        decoded = null;
        pcm = null;
        savedFrame = 0L;
        paused = false;

        File file = MusicLibrary.resolve(baseName);
        if (file == null) {
            notifyMissingLocal(baseName);
            currentName = null;
            return;
        }

        try {
            decoded = Mp3PcmDecoder.decodeFile(file);
            pcm = applyGain(decoded.pcm, decoded.format, vol / 100.0f);
            startOpenAl(0L, vol);
        } catch (Exception e) {
            APlayMod.LOGGER.warn("APlay 解码或打开音频 {} 失败: {}", baseName, e.toString());
            closeSoundQuietly();
            currentName = null;
            decoded = null;
            pcm = null;
            notifyPlaybackFailure(baseName);
        }
    }

    /** 在 Minecraft 的 OpenAL 声音线程中建立静态 PCM 缓冲并播放。 */
    private static void startOpenAl(long frame, int volume) throws Exception {
        if (decoded == null || pcm == null || decoded.format.getFrameSize() <= 0) {
            throw new IllegalArgumentException("音频没有可播放的 PCM 数据");
        }

        int frameSize = decoded.format.getFrameSize();
        long offsetLong = Math.min(Math.max(frame, 0L), decoded.frameCount()) * frameSize;
        int offset = (int) Math.min(offsetLong, pcm.length);
        int length = pcm.length - offset;
        if (length <= 0) {
            offset = 0;
            length = pcm.length;
        }

        byte[] segment = new byte[length];
        System.arraycopy(pcm, offset, segment, 0, length);
        ByteBuffer nativePcm = ByteBuffer.allocateDirect(segment.length).order(ByteOrder.nativeOrder());
        nativePcm.put(segment).flip();
        soundBuffer = new SoundBuffer(nativePcm, decoded.format);

        ChannelAccess access = soundChannelAccess();
        channelAccess = access;
        CompletableFuture<ChannelAccess.ChannelHandle> future = access.createHandle(Library.Pool.STATIC);
        channelHandle = future.join();
        if (channelHandle == null) {
            throw new IllegalStateException("Minecraft 没有可用的静态音频声道");
        }
        channelHandle.execute(channel -> {
            channel.attachStaticBuffer(soundBuffer);
            channel.setVolume(volume / 100.0f);
            // 每次 start 都是一次性播放，播放到末尾后由 OpenAL 自动停止。
            channel.setLooping(false);
            channel.disableAttenuation();
            channel.play();
        });
        startedAtNanos = System.nanoTime();
        paused = false;
    }

    /** 暂停时用经过的时间换算帧位置，恢复时从该位置重新建立 OpenAL 缓冲。 */
    private static void pause() {
        if (channelHandle != null && decoded != null && !paused) {
            long elapsed = Math.max(0L, System.nanoTime() - startedAtNanos);
            long advanced = Math.round(elapsed * decoded.format.getFrameRate() / 1_000_000_000.0D);
            long total = Math.max(1L, decoded.frameCount());
            savedFrame = (savedFrame + advanced) % total;
            channelHandle.execute(channel -> channel.pause());
            paused = true;
            APlayMod.LOGGER.debug("APlay 暂停 {} 于帧 {}", currentName, savedFrame);
        }
    }

    private static void stopAndClear() {
        closeSoundQuietly();
        savedFrame = 0L;
        paused = false;
        currentName = null;
        decoded = null;
        pcm = null;
    }

    private static void closeSoundQuietly() {
        ChannelAccess access = channelAccess;
        ChannelAccess.ChannelHandle handle = channelHandle;
        SoundBuffer buffer = soundBuffer;

        // 先清空模组侧引用，保证重复 STOP、退出世界和新 START 都不会再次清理同一批对象。
        channelHandle = null;
        soundBuffer = null;
        channelAccess = null;

        if (access == null) {
            return;
        }

        /*
         * ChannelAccess 会在声音线程的 scheduleTick 中自动回收已经停止或自然播放完毕的声道。
         * 这里绝不能直接调用 handle.release()：一次性音频可能已经被 scheduleTick 回收，二次
         * release 会触发 Library 的 "Tried to release unknown channel" 并导致退出世界时闪退。
         * 所有 OpenAL 操作也按顺序提交给同一个声音线程：停止 -> 自动回收 -> 删除 PCM 缓冲。
         */
        if (handle != null) {
            handle.execute(channel -> channel.stop());
            access.scheduleTick();
        }
        if (buffer != null) {
            access.executeOnChannels(channels -> {
                try {
                    buffer.discardAlBuffer();
                } catch (Exception e) {
                    APlayMod.LOGGER.debug("APlay 清理音频缓冲失败: {}", e.toString());
                }
            });
        }
    }

    private static ChannelAccess soundChannelAccess() throws ReflectiveOperationException {
        SoundEngine engine = soundEngine();
        for (Field field : SoundEngine.class.getDeclaredFields()) {
            if (ChannelAccess.class.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                ChannelAccess access = (ChannelAccess) field.get(engine);
                if (access != null) {
                    return access;
                }
            }
        }
        throw new IllegalStateException("Minecraft 音频通道尚未初始化");
    }

    private static SoundEngine soundEngine() throws ReflectiveOperationException {
        Object soundManager = Minecraft.getInstance().getSoundManager();
        for (Field field : soundManager.getClass().getDeclaredFields()) {
            if (SoundEngine.class.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                SoundEngine engine = (SoundEngine) field.get(soundManager);
                if (engine != null) {
                    return engine;
                }
            }
        }
        throw new IllegalStateException("Minecraft 声音引擎尚未初始化");
    }

    /**
     * 逐 16-bit 小端样本线性增益，带饱和截断。
     * 仅对 16-bit 小端 PCM 生效；其它格式原样返回，音量交给 OpenAL 声道控制。
     */
    private static byte[] applyGain(byte[] source, javax.sound.sampled.AudioFormat format, float gain) {
        if (gain >= 0.999f
                || format.getSampleSizeInBits() != 16
                || format.isBigEndian()
                || format.getFrameSize() <= 0) {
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

    private static void notifyMissingLocal(String baseName) {
        try {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                player.displayClientMessage(
                        Component.literal("[APlay] 本地缺少该音频: " + baseName).withStyle(ChatFormatting.RED),
                        false);
            }
            ClientPacketDistributor.sendToServer(new PacketMissingFile(baseName));
        } catch (Exception e) {
            APlayMod.LOGGER.warn("APlay 缺失提示发送失败: {}", e.toString());
        }
    }

    private static void notifyPlaybackFailure(String baseName) {
        try {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                player.displayClientMessage(
                        Component.literal("[APlay] 音频已找到，但客户端声音设备打开失败: " + baseName)
                                .withStyle(ChatFormatting.RED),
                        false);
            }
        } catch (Exception ignored) {
        }
    }

    static void resetOnWorldExit() {
        WORKER.submit(ClientPlayback::stopAndClear);
    }
}

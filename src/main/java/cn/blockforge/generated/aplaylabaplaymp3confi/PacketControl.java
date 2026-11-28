package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 服务器 -> 客户端：播放控制包。
 * action: 0=START(带文件与音量) 1=STOP(清空) 2=SHUT(暂停保留进度)。
 */
final class PacketControl {

    static final int START = 0;
    static final int STOP = 1;
    static final int SHUT = 2;

    final int action;
    final String fileName;
    final int volume; // 1..100，仅 START 有意义

    PacketControl(int action, String fileName, int volume) {
        this.action = action;
        this.fileName = fileName;
        this.volume = volume;
    }

    static void encode(PacketControl msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.action);
        buf.writeUtf(msg.fileName, 32767);
        buf.writeInt(msg.volume);
    }

    static PacketControl decode(FriendlyByteBuf buf) {
        int action = buf.readInt();
        String name = buf.readUtf(32767);
        int vol = buf.readInt();
        return new PacketControl(action, name, vol);
    }

    static void handle(PacketControl msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            // 只在物理客户端处理，避免专用服务器上加载客户端类
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientPlayback.handle(msg);
            }
        });
        ctx.setPacketHandled(true);
    }
}

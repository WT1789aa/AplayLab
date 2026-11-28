package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 服务器 -> 客户端：播放控制包。
 * action: 0=START(带文件与音量) 1=STOP(清空) 2=SHUT(暂停保留进度)。
 */
record PacketControl(int action, String fileName, int volume) implements CustomPacketPayload {

    static final int START = 0;
    static final int STOP = 1;
    static final int SHUT = 2;

    static final CustomPacketPayload.Type<PacketControl> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(APlayMod.MOD_ID, "control"));

    static final StreamCodec<FriendlyByteBuf, PacketControl> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PacketControl::action,
            ByteBufCodecs.stringUtf8(32767), PacketControl::fileName,
            ByteBufCodecs.VAR_INT, PacketControl::volume,
            PacketControl::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(PacketControl msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            // 只在物理客户端处理，避免专用服务器上加载客户端类
            if (FMLEnvironment.getDist() == Dist.CLIENT) {
                ClientPlayback.handle(msg);
            }
        });
    }
}

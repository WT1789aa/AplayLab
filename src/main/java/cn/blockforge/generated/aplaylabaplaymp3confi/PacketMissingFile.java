package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 客户端 -> 服务器：目标玩家本地缺少请求的音频。
 * 服务器收到后，仅向拥有管理员权限（原 OP 等级 2）的玩家在聊天框发送提示，
 * 并在该玩家周围播放一个"缺少音频"粒子特效。
 */
record PacketMissingFile(String fileName) implements CustomPacketPayload {

    static final CustomPacketPayload.Type<PacketMissingFile> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(APlayMod.MOD_ID, "missing_file"));

    static final StreamCodec<FriendlyByteBuf, PacketMissingFile> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(32767), PacketMissingFile::fileName,
            PacketMissingFile::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(PacketMissingFile msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sender)) {
                return;
            }
            Component hint = Component.literal("[APlay] ")
                    .withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal(sender.getName().getString())
                            .withStyle(ChatFormatting.AQUA))
                    .append(Component.literal(" 本地缺少音频: ")
                            .withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(msg.fileName())
                            .withStyle(ChatFormatting.RED));

            MinecraftServer server = sender.level().getServer();
            if (server == null) {
                return;
            }
            // 仅提示有管理员权限（原 OP 等级 >= 2）的在线玩家
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (Commands.LEVEL_GAMEMASTERS.check(p.permissions())) {
                    p.sendSystemMessage(hint);
                }
            }

            // 玩家头顶冒出的烟雾粒子，表示这次播放没成功
            ServerLevel level = sender.level();
            level.sendParticles(ParticleTypes.SMOKE,
                    sender.getX(), sender.getY() + 1.6D, sender.getZ(),
                    12, 0.3D, 0.3D, 0.3D, 0.01D);
        });
    }
}

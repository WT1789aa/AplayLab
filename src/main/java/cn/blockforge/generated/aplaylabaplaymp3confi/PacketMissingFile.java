package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 客户端 -> 服务器：目标玩家本地缺少请求的音频。
 * 服务器收到后，仅向拥有 OP 权限等级 2 的管理员玩家在聊天框发送提示，
 * 并在该玩家周围播放一个"缺少音频"粒子特效。
 */
final class PacketMissingFile {

    final String fileName;

    PacketMissingFile(String fileName) {
        this.fileName = fileName;
    }

    static void encode(PacketMissingFile msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.fileName, 32767);
    }

    static PacketMissingFile decode(FriendlyByteBuf buf) {
        return new PacketMissingFile(buf.readUtf(32767));
    }

    static void handle(PacketMissingFile msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender == null) {
                return;
            }
            Component hint = Component.literal("[APlay] ")
                    .withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal(sender.getName().getString())
                            .withStyle(ChatFormatting.AQUA))
                    .append(Component.literal(" 本地缺少音频: ")
                            .withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(msg.fileName)
                            .withStyle(ChatFormatting.RED));

            // 仅提示有管理员权限（OP 等级 >= 2）的在线玩家
            for (ServerPlayer p : sender.server.getPlayerList().getPlayers()) {
                if (p.hasPermissions(2)) {
                    p.sendSystemMessage(hint);
                }
            }

            // 玩家头顶冒出的暗色音符粒子，表示这次播放没成功
            ServerLevel level = sender.serverLevel();
            level.sendParticles(ParticleTypes.SMOKE,
                    sender.getX(), sender.getY() + 1.6D, sender.getZ(),
                    12, 0.3D, 0.3D, 0.3D, 0.01D);
        });
        ctx.setPacketHandled(true);
    }
}

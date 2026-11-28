package cn.blockforge.generated.aplaylabaplaymp3confi;

import io.netty.buffer.ByteBuf;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.List;

/**
 * 客户端 -> 服务器：目标玩家本地缺少请求的音频。
 * 服务器收到后，仅向拥有 OP 权限等级 2 的管理员玩家在聊天框发送提示，
 * 并在该玩家周围播放一个"缺少音频"粒子特效。
 */
public final class PacketMissingFile implements IMessage {

    String fileName;

    public PacketMissingFile() {
    }

    PacketMissingFile(String fileName) {
        this.fileName = fileName;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        fileName = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, fileName == null ? "" : fileName);
    }

    public static class Handler implements IMessageHandler<PacketMissingFile, IMessage> {

        @Override
        public IMessage onMessage(PacketMissingFile message, MessageContext ctx) {
            final EntityPlayerMP sender = ctx.getServerHandler().player;
            if (sender == null) {
                return null;
            }
            final MinecraftServer server = sender.getServer();
            if (server == null) {
                return null;
            }
            // 保险起见排队到服务端主线程处理
            server.addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    handleServerSide(sender, message);
                }
            });
            return null;
        }

        private static void handleServerSide(EntityPlayerMP sender, PacketMissingFile message) {
            TextComponentString hint = new TextComponentString("[APlay] ");
            hint.setStyle(new Style().setColor(TextFormatting.YELLOW));
            TextComponentString who = new TextComponentString(sender.getName());
            who.setStyle(new Style().setColor(TextFormatting.AQUA));
            hint.appendSibling(who);
            TextComponentString mid = new TextComponentString(" 本地缺少音频: ");
            mid.setStyle(new Style().setColor(TextFormatting.GRAY));
            hint.appendSibling(mid);
            TextComponentString file = new TextComponentString(message.fileName);
            file.setStyle(new Style().setColor(TextFormatting.RED));
            hint.appendSibling(file);

            // 仅提示有管理员权限（OP 等级 >= 2）的在线玩家
            @SuppressWarnings("unchecked")
            List<EntityPlayerMP> players = sender.getServer().getPlayerList().getPlayers();
            for (EntityPlayerMP p : players) {
                if (p.canUseCommand(2, "aplay")) {
                    p.sendMessage(hint);
                }
            }

            // 玩家头顶冒出的烟粒子，表示这次播放没成功
            if (sender.world instanceof WorldServer) {
                ((WorldServer) sender.world).spawnParticle(EnumParticleTypes.SMOKE_NORMAL,
                        sender.posX, sender.posY + 1.6D, sender.posZ,
                        12, 0.3D, 0.3D, 0.3D, 0.01D);
            }
        }
    }
}

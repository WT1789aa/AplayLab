package cn.blockforge.generated.aplaylabaplaymp3confi;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * 服务器 -> 客户端：播放控制包。
 * action: 0=START(带文件与音量) 1=STOP(清空) 2=SHUT(暂停保留进度)。
 */
public final class PacketControl implements IMessage {

    static final int START = 0;
    static final int STOP = 1;
    static final int SHUT = 2;

    int action;
    String fileName;
    int volume; // 1..100，仅 START 有意义

    public PacketControl() {
    }

    PacketControl(int action, String fileName, int volume) {
        this.action = action;
        this.fileName = fileName;
        this.volume = volume;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        action = buf.readInt();
        fileName = ByteBufUtils.readUTF8String(buf);
        volume = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(action);
        ByteBufUtils.writeUTF8String(buf, fileName == null ? "" : fileName);
        buf.writeInt(volume);
    }

    /** 1.12.2 的包处理在主线程进行，直接转交播放状态机即可。 */
    public static class Handler implements IMessageHandler<PacketControl, IMessage> {

        @Override
        public IMessage onMessage(PacketControl message, MessageContext ctx) {
            // 该 handler 只在 Side.CLIENT 通道里实例化，不会在专用服务端加载客户端逻辑
            ClientPlayback.handle(message);
            return null;
        }
    }
}

package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/**
 * 简单网络通道：负责注册两个方向的自定义包（1.12.2 的 SimpleNetworkWrapper）。
 */
final class APlayNetwork {

    static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(APlayMod.MOD_ID);

    private APlayNetwork() {
    }

    /** 在预初始化阶段调用一次。 */
    static void register() {
        int idx = 0;
        // 服务器 -> 客户端：播放控制
        CHANNEL.registerMessage(PacketControl.Handler.class, PacketControl.class, idx++, Side.CLIENT);
        // 客户端 -> 服务器：缺失文件上报
        CHANNEL.registerMessage(PacketMissingFile.Handler.class, PacketMissingFile.class, idx++, Side.SERVER);
    }
}

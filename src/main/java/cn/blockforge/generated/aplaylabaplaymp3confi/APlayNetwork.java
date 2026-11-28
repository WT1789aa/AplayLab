package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 网络包注册：负责登记两个方向的自定义包。
 */
final class APlayNetwork {

    private static final String PROTOCOL = "1";

    private APlayNetwork() {
    }

    /** 在模组总线的 RegisterPayloadHandlersEvent 中调用一次。 */
    static void register(final RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL);
        // 服务器 -> 客户端：播放控制
        registrar.playToClient(PacketControl.TYPE, PacketControl.STREAM_CODEC, PacketControl::handle);
        // 客户端 -> 服务器：缺失文件上报
        registrar.playToServer(PacketMissingFile.TYPE, PacketMissingFile.STREAM_CODEC, PacketMissingFile::handle);
    }
}

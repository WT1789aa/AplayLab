package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * 简单网络通道：负责注册两个方向的自定义包。
 */
final class APlayNetwork {

    private static final String PROTOCOL = "1";

    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(APlayMod.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private APlayNetwork() {
    }

    /** 在通用初始化阶段调用一次。 */
    static void register() {
        int idx = 0;
        // 服务器 -> 客户端：播放控制
        CHANNEL.registerMessage(idx++,
                PacketControl.class,
                PacketControl::encode,
                PacketControl::decode,
                PacketControl::handle);
        // 客户端 -> 服务器：缺失文件上报
        CHANNEL.registerMessage(idx++,
                PacketMissingFile.class,
                PacketMissingFile::encode,
                PacketMissingFile::decode,
                PacketMissingFile::handle);
    }
}

package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * 客户端事件。仅在物理客户端注册（APlayMod.preInit 中按 Side 判断），
 * 因此可安全引用 {@link ClientPlayback} 等含客户端逻辑的类。
 */
public final class ClientEvents {

    private ClientEvents() {
    }

    /** 断开/切换世界时停止本地播放并复位状态，避免残留声音。 */
    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        ClientPlayback.resetOnWorldExit();
    }
}

package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端事件。整个类用 {@code Dist.CLIENT} 限定，只在物理客户端加载，
 * 因此可安全引用 {@link ClientPlayback} 等含客户端类的逻辑。
 */
@Mod.EventBusSubscriber(modid = APlayMod.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {

    private ClientEvents() {
    }

    /** 断开/切换世界时停止本地播放并复位状态，避免残留声音。 */
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientPlayback.resetOnWorldExit();
    }
}

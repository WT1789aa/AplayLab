package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * APlay —— MP3/OGG 多人指令播放模组（Forge 1.20.1）。
 *
 * 玩法概览：
 *  - 启动时在 config/aplay/music 建立 MP3/OGG 音频库。
 *  - /aplay start <文件> <音量1-100> <目标选择器>：向选中玩家下发播放包，玩家各自读取本地同名 MP3 播放。
 *  - /aplay stop  [目标选择器]：立即停止并清空该玩家播放进度。
 *  - /aplay shut  [目标选择器]：暂停并保留进度，再次 start 同名文件可续播。
 *  - /aplay reload：热重载音频库。
 *  - 仅 OP 等级 2 可用；单次选择器最多影响 20 名玩家；文件名禁止路径穿越；音频缺失只在目标端提示并上报管理员。
 */
@Mod(APlayMod.MOD_ID)
public final class APlayMod {

    public static final String MOD_ID = "aplaylab_aplay_mp3_confi";
    public static final Logger LOGGER = LogManager.getLogger("APlay");

    public APlayMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::commonSetup);

        // 原版（游戏）事件总线：命令注册
        MinecraftForge.EVENT_BUS.addListener(APlayCommands::onRegisterCommands);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            APlayNetwork.register();
            // 首次启动自动创建 config/aplay/music
            MusicLibrary.ensureLibrary();
            LOGGER.info("APlay 音频库目录: {}", MusicLibrary.musicDir().getAbsolutePath());
        });
    }
}

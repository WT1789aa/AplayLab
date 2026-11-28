package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * APlay —— MP3/OGG 多人指令播放模组（NeoForge 1.21.11）。
 *
 * 玩法概览：
 *  - 启动时在 config/aplay/music 建立 MP3/OGG 音频库。
 *  - /aplay start &lt;文件&gt; &lt;音量1-100&gt; &lt;目标选择器&gt;：向选中玩家下发播放包，玩家各自读取本地同名 MP3 播放。
 *  - /aplay stop  [目标选择器]：立即停止并清空该玩家播放进度。
 *  - /aplay shut  [目标选择器]：暂停并保留进度，再次 start 同名文件可续播。
 *  - /aplay reload：热重载音频库。
 *  - 仅游戏管理员（原 OP 等级 2，GAMEMASTERS）可用；单次选择器最多影响 20 名玩家；
 *    文件名禁止路径穿越；音频缺失只在目标端提示并上报管理员。
 */
@Mod(APlayMod.MOD_ID)
public final class APlayMod {

    public static final String MOD_ID = "aplaylab_aplay_mp3_confi";
    public static final Logger LOGGER = LoggerFactory.getLogger("APlay");

    public APlayMod(IEventBus modBus) {
        // 模组总线：网络包注册 + 通用初始化
        modBus.addListener(APlayNetwork::register);
        modBus.addListener(this::commonSetup);

        // 原版（游戏）事件总线：命令注册
        NeoForge.EVENT_BUS.addListener(APlayCommands::onRegisterCommands);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // 首次启动自动创建 config/aplay/music
            MusicLibrary.ensureLibrary();
            LOGGER.info("APlay 音频库目录: {}", MusicLibrary.musicDir().getAbsolutePath());
        });
    }
}

package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * APlay —— MP3/OGG 多人指令播放模组（Forge 1.12.2，由 1.20.1 版移植）。
 *
 * 玩法概览：
 *  - 启动时在 config/aplay/music 建立 MP3/OGG 音频库。
 *  - /aplay start <文件> <音量1-100> <目标玩家或选择器...>：向选中玩家下发播放包，
 *    玩家各自读取本地同名 MP3/OGG 播放。
 *  - /aplay stop  [目标...]：立即停止并清空该玩家播放进度。
 *  - /aplay shut  [目标...]：暂停并保留进度，再次 start 同名文件可续播。
 *  - /aplay reload：热重载音频库。
 *  - 仅 OP 等级 2 可用；单次最多影响 20 名玩家；文件名禁止路径穿越；
 *    音频缺失只在目标端提示并上报管理员。
 */
@Mod(modid = APlayMod.MOD_ID, name = "APlay", version = APlayMod.VERSION, acceptedMinecraftVersions = "[1.12.2]")
public final class APlayMod {

    public static final String MOD_ID = "aplaylab_aplay_mp3_confi";
    public static final String VERSION = "1.0.0";
    public static final Logger LOGGER = LogManager.getLogger("APlay");

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // 1.12.2 没有 FMLPaths，用预初始化事件给出的实例 config 目录，路径语义一致（config/aplay/music）
        MusicLibrary.initConfigDir(event.getModConfigurationDirectory());
        APlayNetwork.register();
        // 首次启动自动创建 config/aplay/music
        MusicLibrary.ensureLibrary();
        // 客户端：退出世界时清理本地播放
        if (event.getSide() == Side.CLIENT) {
            MinecraftForge.EVENT_BUS.register(ClientEvents.class);
        }
        LOGGER.info("APlay 音频库目录: {}", MusicLibrary.musicDir().getAbsolutePath());
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new APlayCommands());
    }
}

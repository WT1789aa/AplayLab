# Aplay —— Minecraft 1.12.2 移植版

> 🌐 **中文（本页）** · [English](README.en.md)

> ⚠️ **未经实机测试的移植版，可能含恶性 BUG**
>
> 本版本由 1.20.1 版移植而来，目前只通过**离线类型检查和构建**，**尚未在 1.12.2 客户端里跑过完整播放流程**，也没有做过多人联机验证。可能出现的症状包括：进游戏崩溃、播放无声或爆音、暂停后无法续播、多人不同步、退出世界时卡死。
>
> 请**先备份存档**，服务器先在测试档试跑；出问题请带上 `logs/latest.log` 和复现步骤开 Issue。

- **加载器**：Forge（1.12.2 传统 `mcmod.info` 格式）
- **游戏版本**：Minecraft **1.12.2**
- **Forge**：**14.23.5.2847**（同系列 14.23.5.x 一般也可用）
- **Java**：**8**
- **前置**：无。MP3 / OGG 解码库已合并进同一个 jar

## 下载

到 [Releases](../../releases) 找 **`v1.2.0-forge-1.12.2`**（会标注 Pre-release）。**1.20.1 版在 [`main` 分支](../../tree/main)**。

## 安装

1. 安装 Minecraft 1.12.2 + Forge 14.23.5.2847，使用 Java 8 启动。
2. 把 `aplay-forge-1.12.2-1.2.0.jar` 放进 `.minecraft/mods`。
3. 单人只需装客户端；**多人游戏的服务器与每个客户端都要装同一版本**。

## 准备音乐

首次启动后生成 `config/aplay/music/`，把 `.mp3` 或 `.ogg` 放进去，**文件名就是曲名**。

> 每个要听到声音的玩家**本机**都要有同名文件：服务器只下发"播放某某"的指令，音频由各自客户端读取。放好后用 `/aplay reload` 刷新曲库。

## 指令

需要 **OP 权限等级 2**（`getRequiredPermissionLevel() = 2`，单人需开作弊）。

| 指令 | 说明 |
| --- | --- |
| `/aplay start <音乐名> <音量1-100> <目标选择器>` | 向选中玩家播放 |
| `/aplay stop` | 停止本机播放并清空进度 |
| `/aplay stop <目标选择器>` | 停止选中玩家的播放 |
| `/aplay shut` | 暂停本机播放，保留进度 |
| `/aplay shut <目标选择器>` | 暂停选中玩家的播放 |
| `/aplay reload` | 重新扫描曲库 |

```mcfunction
/aplay start battle_theme 80 @a
/aplay shut @s
/aplay stop @a
```

- 单个选择器最多 **20 名玩家**。
- `shut` 是暂停，再对同一首 `start` 会从暂停处**续播**；`stop` 才是结束并清空。
- 曲目**不循环**；暂停进度只存在客户端内存，退出游戏即丢。

## 与 1.20.1 版的差异

| 项目 | 1.20.1 版 | 本移植版 |
| --- | --- | --- |
| 指令注册 | `RegisterCommandsEvent` + Brigadier | `FMLServerStartingEvent` + `ICommand`（子指令手动解析） |
| 网络 | Forge `SimpleChannel` | `SimpleNetworkWrapper` |
| 元数据 | `mods.toml` | `mcmod.info`（`pack_format` 3） |
| Java | 17 | 8 |
| 音频输出 | Minecraft OpenAL 静态缓冲 | 同思路，但走 1.12.2 的旧版声音 API |

解码库仍是 JLayer（MP3）与 javasound-vorbis（OGG），已重定位到 `cn.blockforge.generated.aplaylabaplaymp3confi.internal.*`，直接合并进 jar。

## 从源码构建

需要 **JDK 8** 与支持 **ForgeGradle 2.3** 的 Gradle（建议 4.x）。

> ⚠️ **源码包不含 `libs/`**：`build.gradle` 通过 `libs/*.jar` 把解码库合并进模组，因此构建前需自行放入 JLayer 1.0.1 与 javasound-vorbis 2.1.0（须已重定位到本模组的 `internal` 包）。发布用的 jar 已包含这两个库，玩家不需要处理。

```bash
gradle build
```

## 已知未验证 / 高风险点

- 完整播放链路：MP3 解码 → 增益 → OpenAL 输出。
- OGG 播放（1.20.1 版也尚未充分测试）。
- 多人：目标玩家端解码、缺文件上报、权限与选择器边界。
- `shut` 暂停后 `start` 续播的帧位置是否准确。
- 中文/特殊字符文件名。
- 与其它内置 JLayer / Vorbis 的模组共存。

## 许可与合规

- **代码与素材**：**All Rights Reserved**，完整条款见 [LICENSE](https://github.com/WT1789aa/AplayLab/blob/main/LICENSE)（[English 版](https://github.com/WT1789aa/AplayLab/blob/main/LICENSE.en.md) 为 **AI 翻译、未经审查**，以中文版为准）。允许游玩、分享官方发布页；**禁止**转载 jar、二次打包、商业使用。
- **第三方组件**：内嵌 JLayer 1.0.1（LGPL-2.1）与 javasound-vorbis 2.1.0（LGPL-2.0 / Xiph BSD）。归属与合规说明见 [THIRD-PARTY-NOTICES.md](https://github.com/WT1789aa/AplayLab/blob/main/THIRD-PARTY-NOTICES.md)，**许可证全文**见 [licenses/](https://github.com/WT1789aa/AplayLab/tree/main/licenses)，重建与重新链接方法见 [docs/重新构建内嵌解码库.md](https://github.com/WT1789aa/AplayLab/blob/main/docs/重新构建内嵌解码库.md)。上述许可优先于本仓库条款。
- **非官方声明**：个人同人作品，与 Mojang Studios / Microsoft 无隶属或授权关系；**不含 Minecraft 原版音频、贴图或模型**，音频由各客户端从自己的游戏本体读取。
- **使用者责任**：本项目不含任何音乐内容；所播音乐需自行取得授权，公开服务器播放可能涉及公开表演权，风险由使用者承担。
- **无担保**：按"现状"提供，请自行备份存档。
- **下架**：权利人如有异议，开 Issue 联系，确认后立即移除。
- **联系与授权**：GitHub Issue 仅作记录（作者**可能长期看不到**）；长时间无回应请发邮箱 <a17881789aa@163.com> 或加 QQ 2966994693。转载、整合包、商用等授权见 [AUTHORIZATION.md](https://github.com/WT1789aa/AplayLab/blob/main/AUTHORIZATION.md)。

## 致谢

本模组由作者借助 AI 制作并移植；MP3 解码使用 [JLayer](https://github.com/umjammer/jlayer)，OGG 解码使用 [javasound-vorbis](https://github.com/tianscar/javasound-vorbis)。

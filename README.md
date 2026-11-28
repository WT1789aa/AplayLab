# Aplay —— Minecraft 1.21.11 NeoForge 移植版

> 🌐 **中文（本页）** · [English](README.en.md)

> ⚠️ **未经实机测试的移植版，可能含恶性 BUG**
>
> 本版本由 1.20.1 版移植到 1.21.11 NeoForge，**尚未在客户端跑过完整播放流程**，也没有多人联机验证。可能出现进游戏崩溃、播放无声或爆音、暂停后无法续播、多人不同步。
>
> 请**先备份存档**，服务器先在测试档试跑；出问题请带上 `logs/latest.log` 和复现步骤开 Issue。

- **加载器**：NeoForge（`neoforge.mods.toml`）
- **游戏版本**：Minecraft **1.21.11**
- **NeoForge**：**21.11.45**（同系列 21.11.x 一般也可用）
- **Java**：**21**
- **前置**：无

## 下载

到 [Releases](../../releases) 找 **`v1.2.0-neoforge-1.21.11`**（会标注 Pre-release）。

| 版本 | 位置 |
| --- | --- |
| 1.21.11 NeoForge | 本分支 + `v1.2.0-neoforge-1.21.11` Release |
| 1.20.1 Forge | [`main` 分支](../../tree/main) · [v1.1.8-hotfix-forge-1.20.1](../../releases/tag/v1.1.8-hotfix-forge-1.20.1) |
| 1.12.2 Forge | [`1.12.2` 分支](../../tree/1.12.2) · [v1.2.0-forge-1.12.2](../../releases/tag/v1.2.0-forge-1.12.2) |

## 安装

1. Minecraft 1.21.11 + NeoForge 21.11.45，用 **Java 21** 启动。
2. 把 `aplay-neoforge-1.21.11-1.2.0.jar` 放进 `mods`。
3. 单人只需客户端；**多人游戏的服务器与每个客户端都要装同版本**。

## 准备音乐

首次启动后生成 `config/aplay/music/`，把 `.mp3` 或 `.ogg` 放进去，**文件名就是曲名**。

> 每个要听到声音的玩家**本机**都要有同名文件：服务器只下发"播放某某"的指令，音频由各自客户端读取。放好后用 `/aplay reload` 刷新曲库。

## 指令

需要 **OP 权限等级 2**。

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

## MP3 与 OGG 分别怎么解码

| 格式 | 解码方式 |
| --- | --- |
| `.mp3` | 内嵌 **JLayer 1.0.1**，已重定位到 `cn.blockforge.generated.aplaylabaplaymp3confi.internal.javazoom.jl.decoder`，随 jar 打包 |
| `.ogg` | **Minecraft 自带的 JOrbis**（`net.minecraft.client.sounds.JOrbisAudioStream`），不再额外打包 JavaSound 的 OGG SPI |

所以这个 jar 里看不到 vorbis 库是**正常的**：1.20.1 版自带 `javasound-vorbis`，而 1.21.11 版改用游戏内置解码器，体积从 1.3 MB 降到 0.13 MB。

## 与 1.20.1 版的差异

| 项目 | 1.20.1 版 | 本移植版 |
| --- | --- | --- |
| 加载器 | Forge `mods.toml` | NeoForge `neoforge.mods.toml`（`pack_format` 69） |
| Java | 17 | 21 |
| 网络 | Forge `SimpleChannel` | NeoForge `CustomPacketPayload` / `StreamCodec` |
| OGG 解码 | 自带 javasound-vorbis（JavaSound SPI） | Minecraft 内置 JOrbis |
| 构建 | ForgeGradle 6 + Shadow | ModDevGradle 2.0.143 |

## 从源码构建

需要 **JDK 21** 与 Gradle：

```bash
gradle build
```

> ⚠️ 两点注意：
> 1. `libs/` 里只有说明文件，**实际构建需要放入 `libs/aplay-jlayer-1.0.1-relocated.jar`**（可从 1.20.1 分支的 Shadow 产物中提取），否则 jar 会缺 MP3 解码器。OGG 不依赖它。
> 2. `gradle.properties` 里的 `org.gradle.java.installations.paths` 仍是 Linux 路径（`/opt/jdks/...`），Windows 上需改成自己的 JDK 路径或删除该行。

## 已知未验证 / 高风险点

- 完整播放链路：MP3 解码 → 增益 → OpenAL 输出。
- OGG 走 Minecraft 内置 JOrbis 这条新路径（1.20.1 版没走过）。
- 多人：目标玩家端解码、缺文件上报、权限与选择器边界。
- `shut` 暂停后 `start` 续播的帧位置。
- 中文/特殊字符文件名。
- 与其它自带 JLayer 的模组共存（重定位应当能避免模块层冲突，但未实测）。

## 许可与合规

- **代码与素材**：**All Rights Reserved**，完整条款见 [LICENSE](https://github.com/WT1789aa/AplayLab/blob/main/LICENSE)（[English 版](https://github.com/WT1789aa/AplayLab/blob/main/LICENSE.en.md) 为 **AI 翻译、未经审查**，以中文版为准）。允许游玩、分享官方发布页；**禁止**转载 jar、二次打包、商业使用。
- **第三方组件**：内嵌 JLayer 1.0.1（LGPL-2.1）与 javasound-vorbis 2.1.0（LGPL-2.0 / Xiph BSD）。归属与合规说明见 [THIRD-PARTY-NOTICES.md](https://github.com/WT1789aa/AplayLab/blob/main/THIRD-PARTY-NOTICES.md)，**许可证全文**见 [licenses/](https://github.com/WT1789aa/AplayLab/tree/main/licenses)，重建与重新链接方法见 [docs/重新构建内嵌解码库.md](https://github.com/WT1789aa/AplayLab/blob/main/docs/重新构建内嵌解码库.md)。上述许可优先于本仓库条款。
- **非官方声明**：个人同人作品，与 Mojang Studios / Microsoft 无隶属或授权关系；**不含 Minecraft 原版音频、贴图或模型**，音频由各客户端从自己的游戏本体读取。
- **使用者责任**：本项目不含任何音乐内容；所播音乐需自行取得授权，公开服务器播放可能涉及公开表演权，风险由使用者承担。
- **无担保**：按"现状"提供，请自行备份存档。
- **下架**：权利人如有异议，开 Issue 联系，确认后立即移除。
- **联系与授权**：GitHub Issue 仅作记录（作者**可能长期看不到**）；长时间无回应请发邮箱 <a17881789aa@163.com> 或加 QQ 2966994693。转载、整合包、商用等授权见 [AUTHORIZATION.md](https://github.com/WT1789aa/AplayLab/blob/main/AUTHORIZATION.md)。

## 致谢

本模组由作者借助 AI 制作并移植；MP3 解码使用 [JLayer](https://github.com/umjammer/jlayer)，OGG 解码使用 Minecraft 内置的 JOrbis。

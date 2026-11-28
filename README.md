# Aplay —— 让服务器放给你听的自定义音乐

> 🌐 **中文（本页）** · [English](README.en.md)

> **移植版（均缺乏测试，可能存在恶性 BUG）**
>
> - 1.12.2 Forge：[源码](https://github.com/WT1789aa/AplayLab/tree/1.12.2) · [下载 v1.2.0-forge-1.12.2](https://github.com/WT1789aa/AplayLab/releases/tag/v1.2.0-forge-1.12.2)
> - 1.21.11 NeoForge：[源码](https://github.com/WT1789aa/AplayLab/tree/1.21.11) · [下载 v1.2.0-neoforge-1.21.11](https://github.com/WT1789aa/AplayLab/releases/tag/v1.2.0-neoforge-1.21.11)

用一条指令，把本地 MP3/OGG 播给指定的玩家听。音频在**接收方客户端**本地读取，通过 Minecraft 自己的 OpenAL 声音引擎输出，不抢音频设备、不与 JavaSound 冲突。

- **加载器**：Forge（`javafml`）
- **游戏版本**：Minecraft **1.20.1**
- **Forge**：**47.4.0** 或同系列兼容更新版
- **Java**：**17**
- **前置**：无。MP3 / OGG 解码库（JLayer、javasound-vorbis）已 Shadow 重定位并打包进同一个 jar

## 下载

到 [Releases](../../releases/latest) 下载最新 jar，丢进 `mods` 文件夹即可。

当前发布版本：**1.1.8-hotfix**（文件 `aplay-forge-1.20.1-1.1.8-hotfix.jar`）

## 安装

1. 安装 Minecraft 1.20.1 + Forge 47.4.0（或更高兼容版），Java 17。
2. 把 jar 放进 `.minecraft/mods`。
3. 单人游戏只需装客户端；**多人游戏的服务器和每个客户端都要装同版本**，否则无法下发/接收播放指令。

## 准备音乐

首次启动后，游戏目录下会生成：

```
config/aplay/music/
```

把 `.mp3` 或 `.ogg` 放进去，**文件名就是曲名**（指令里写名字，不用带后缀）。

> OGG 支持缺少充分测试，建议优先使用 MP3。
>
> 每个要听到声音的玩家，**自己本机**都要有同名文件——服务器只发送"播放某某"的指令，真正的音频由各自客户端读取。音频缺失时会在目标端提示，并上报给管理员。

放好文件后执行 `/aplay reload` 刷新曲库，指令补全会列出可用曲目。

## 指令

全部需要 **OP 权限等级 2**（单人需开启作弊，多人由管理员执行）。

| 指令 | 说明 |
| --- | --- |
| `/aplay start <音乐名> <音量1-100> <目标选择器>` | 向选中玩家播放。音量为整数 1–100 |
| `/aplay stop` | 停止**本机**播放并清空进度 |
| `/aplay stop <目标选择器>` | 停止选中玩家的播放 |
| `/aplay shut` | 暂停**本机**播放，保留进度 |
| `/aplay shut <目标选择器>` | 暂停选中玩家的播放 |
| `/aplay reload` | 重新扫描 `config/aplay/music`，刷新曲库 |

示例：

```mcfunction
/aplay start battle_theme 80 @a
/aplay start 片尾曲 45 @a[distance=..30]
/aplay shut @s
/aplay stop @a
```

- 单个选择器最多影响 **20 名玩家**，超出会报错。
- `shut` 是暂停：再对同一首曲目执行 `start` 会**从暂停位置续播**；`stop` 才是彻底结束并清空进度。
- 曲目**不循环**，播放一遍后结束。
- 暂停/续播状态只保存在客户端内存里，退出游戏即丢失。
- 文件名禁止路径穿越（`/`、`\`、`:`、`..` 会被拒绝）。

## 工作原理

服务端收到指令后只校验文件名与权限，然后向每个目标玩家发送一个控制包（START / STOP / SHUT）。客户端收到后：

1. 在自己的 `config/aplay/music` 里解析同名文件；
2. 用内置解码器解成 PCM（MP3 走 JLayer，OGG 走 javasound-vorbis）；
3. 按音量做增益后，用 Minecraft 自身的 OpenAL 静态缓冲播放，可随时暂停、续播、停止。

因为解码库被重定位到模组私有包名（`cn.blockforge.generated.aplaylabaplaymp3confi.internal.*`），与其它同样内置 JLayer / Vorbis 的模组共存时不会触发模块层冲突导致的启动崩溃。

## 从源码构建

需要 **JDK 17** 与 **Gradle 8.x**：

```bash
gradle shadowJar
```

产物在 `build/libs/`。普通 `jar` 任务产出的是**不含解码库**的 `-slim` 调试包，玩家请使用 Shadow jar。

## 已知限制

- `mods.toml` 里的内部版本号仍是 `1.0.0-r8`，与发布文件名 `1.1.8-hotfix` 不一致；游戏内模组列表显示的版本以内部号为准。
- 仅支持 MP3/OGG，不支持 FLAC/WAV。
- 没有循环、淡入淡出、进度条界面。
- 不做串流：整首歌会先解码进内存，超长音频（几十分钟）会明显占用客户端内存。

## 许可与合规

- **代码与素材**：**All Rights Reserved**，完整条款见 [LICENSE](https://github.com/WT1789aa/AplayLab/blob/main/LICENSE)（[English 版](https://github.com/WT1789aa/AplayLab/blob/main/LICENSE.en.md) 为 **AI 翻译、未经审查**，以中文版为准）。允许游玩、分享官方发布页；**禁止**转载 jar、二次打包、商业使用。
- **第三方组件**：内嵌 JLayer 1.0.1（LGPL-2.1）与 javasound-vorbis 2.1.0（LGPL-2.0 / Xiph BSD）。归属与合规说明见 [THIRD-PARTY-NOTICES.md](https://github.com/WT1789aa/AplayLab/blob/main/THIRD-PARTY-NOTICES.md)，**许可证全文**见 [licenses/](https://github.com/WT1789aa/AplayLab/tree/main/licenses)，重建与重新链接方法见 [docs/重新构建内嵌解码库.md](https://github.com/WT1789aa/AplayLab/blob/main/docs/重新构建内嵌解码库.md)。上述许可优先于本仓库条款。
- **非官方声明**：个人同人作品，与 Mojang Studios / Microsoft 无隶属或授权关系；**不含 Minecraft 原版音频、贴图或模型**，音频由各客户端从自己的游戏本体读取。
- **使用者责任**：本项目不含任何音乐内容；所播音乐需自行取得授权，公开服务器播放可能涉及公开表演权，风险由使用者承担。
- **无担保**：按"现状"提供，请自行备份存档。
- **下架**：权利人如有异议，开 Issue 联系，确认后立即移除。
- **联系与授权**：GitHub Issue 仅作记录（作者**可能长期看不到**）；长时间无回应请发邮箱 <a17881789aa@163.com> 或加 QQ 2966994693。转载、整合包、商用等授权见 [AUTHORIZATION.md](https://github.com/WT1789aa/AplayLab/blob/main/AUTHORIZATION.md)。

## 致谢

本项目由作者借助 AI 生成并持续维护；MP3 解码使用 [JLayer](https://github.com/umjammer/jlayer)，OGG 解码使用 [javasound-vorbis](https://github.com/tianscar/javasound-vorbis)。

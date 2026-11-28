# 第三方组件许可声明（Aplay）

本项目（Aplay / AplayLab）在构建产物中内嵌以下第三方库。**它们不是本项目的代码**，遵循各自的许可，其条款优先于本仓库的 All Rights Reserved。

许可证全文随仓库提供，位于 [`licenses/`](licenses/) 目录。

## 1. JLayer 1.0.1 —— MP3 解码

| 项目 | 内容 |
| --- | --- |
| 版权 | © JavaZOOM（原始项目），现由社区维护 |
| 上游 | <https://github.com/umjammer/jlayer> |
| 许可 | **GNU Lesser General Public License v2.1**（LGPL-2.1） |
| 全文 | [licenses/LGPL-2.1.txt](licenses/LGPL-2.1.txt) |
| 内嵌位置 | `cn/blockforge/generated/aplaylabaplaymp3confi/internal/javazoom/jl/decoder/**`（全部版本） |
| 本项目所做的修改 | **仅重定位包名**，未修改任何解码逻辑、未删除任何类 |
| 重建方法 | 见 [docs/重新构建内嵌解码库.md](docs/重新构建内嵌解码库.md) |

**LGPL 合规说明**

1. 许可证全文与版权声明随本仓库分发（`licenses/LGPL-2.1.txt`）。
2. 本项目对库的修改仅为机械的包名重定位，不改变其行为；重建步骤公开、可复现（上表“重建方法”）。
3. 发布的 jar **未签名**，任何人都可以把 `internal/javazoom` 下的类替换为上游原始 JLayer 并重新打包，因此“可重新链接”的要求已满足。
4. 若你希望完全绕开 LGPL，可自行用上游 JLayer 重新构建，或从本仓库删除对应类——Aplay 的 MP3 播放只依赖该库的公开 API。

## 2. javasound-vorbis 2.1.0 —— OGG 解码（仅 1.20.1 / 1.12.2 内嵌）

| 项目 | 内容 |
| --- | --- |
| 版权 | © Tianscar 及 javasound-vorbis 贡献者 |
| 上游 | <https://github.com/Tianscar/javasound-vorbis> |
| Maven | `com.tianscar.javasound:javasound-vorbis:2.1.0` |
| 许可 | **GNU LGPL 2.0** 与 **Xiph.Org Variant of the BSD License** 双许可 |
| 全文 | [licenses/LGPL-2.0.txt](licenses/LGPL-2.0.txt) · [licenses/Xiph-BSD.txt](licenses/Xiph-BSD.txt) |
| 内嵌位置 | `.../internal/jvorbis/**`（1.20.1、1.12.2） |
| 本项目所做的修改 | Shadow 合并时重定位包名，未修改解码逻辑 |
| 重建方法 | 见 [docs/重新构建内嵌解码库.md](docs/重新构建内嵌解码库.md) |

Xiph BSD 许可要求“二进制再分发时在文档中保留版权声明与许可全文”，本仓库的 `licenses/Xiph-BSD.txt` 与本节即满足该要求。

> 1.21.11 版改用 Minecraft 内置的 JOrbis 解码 OGG，**不再内嵌** javasound-vorbis，只保留 JLayer。

## 3. 不含 Minecraft 原版资源

本项目**不包含** Minecraft 的任何音效、贴图或模型文件。所有游戏内音频均由各客户端从自己的游戏本体读取。

## 4. 移除方法（合规自查）

若你fork 本项目并希望完全剥离第三方组件：

1. 删除 `libs/` 下的重定位 jar（或源码中的 `internal/` 包）。
2. 1.20.1 / 1.12.2：把 `javasound-vorbis` 换成 Maven 依赖或删除 OGG 支持；1.21.11 本就无需 vorbis。
3. 修改 `Mp3PcmDecoder`，改为从 Maven 引入上游 JLayer（注意包名不再是 `internal.*`）。

## 5. 联系

许可或归属问题请开 GitHub Issue，我会尽快处理。

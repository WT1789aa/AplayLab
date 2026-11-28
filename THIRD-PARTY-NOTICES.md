# 第三方组件许可声明（Aplay）

本项目（Aplay / AplayLab）在构建产物中内嵌以下第三方库。**它们不是本项目的代码**，遵循各自的许可，其条款优先于本仓库的 All Rights Reserved。

## JLayer 1.0.1 —— MP3 解码

- 上游项目：<https://github.com/umjammer/jlayer>（原始作者 JavaZOOM）
- 许可：**GNU Lesser General Public License v2.1**（LGPL-2.1）
- 许可全文：<https://www.gnu.org/licenses/old-licenses/lgpl-2.1.html>
- 本项目所做的修改：**仅重定位包名**到 `cn.blockforge.generated.aplaylabaplaymp3confi.internal.javazoom.jl.decoder`，未修改解码逻辑。
- 合规说明：按 LGPL 要求保留其版权与许可声明，并在 Release 页面标注。jar **未签名**，使用者可自行将 `internal/javazoom` 下的类替换为上游原始 JLayer 后重新打包。

## javasound-vorbis 2.1.0 —— OGG 解码（仅 1.20.1 / 1.12.2 版内嵌）

- 上游项目：<https://github.com/Tianscar/javasound-vorbis>
- Maven 坐标：`com.tianscar.javasound:javasound-vorbis:2.1.0`
- 许可：**GNU LGPL 2.0** 与 **Xiph.Org Variant of the BSD License** 双许可
- 许可全文：<https://www.gnu.org/licenses/old-licenses/lgpl-2.0.html> · <https://www.xiph.org/licenses/bsd/>
- 本项目所做的修改：Shadow 合并时重定位到 `...internal.jvorbis` 包，未修改解码逻辑。

> 说明：1.21.11 版改用 Minecraft 内置的 JOrbis 解码 OGG，**不再内嵌** javasound-vorbis，只保留 JLayer。

## 不含 Minecraft 原版资源

本项目**不包含** Minecraft 的任何音效、贴图或模型文件。所有游戏内音频均由各客户端从自己的游戏本体读取。

## 联系

许可或归属问题请开 GitHub Issue，我会尽快处理。

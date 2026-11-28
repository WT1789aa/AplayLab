# libs

`aplay-jlayer-1.0.1-relocated.jar`

- 内容：JLayer 1.0.1（javazoom.jl）的 MP3 解码器，只保留 `decoder` 包。
- 包名已重定位为 `cn.blockforge.generated.aplaylabaplaymp3confi.internal.javazoom.jl.decoder`，
  与其他模组自带的 JLayer 不会在同一模块层里重复导出同名包。
- 来源：本工程 Forge 1.20.1 分支（r8）用 Shadow 合并后的产物中提取，构建时随模组 jar 一起打包。
- 用途：`Mp3PcmDecoder` 解码 `config/aplay/music` 里的 `.mp3`；`.ogg` 使用 Minecraft 自带的 JOrbis 解码。

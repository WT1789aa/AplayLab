# Aplay — Play your own music, to the players you choose

> 🌐 [中文](README.md) · **English (this page)**
>
> **Unofficial fan project.** Not affiliated with, sponsored by, or endorsed by Mojang Studios or Microsoft.
>
> ⚠️ The **1.12.2** and **1.21.11** ports are pre-release builds, not yet verified in a graphical client. Expect possible crashes, silence, distorted audio or desync.

One command plays a local audio file to selected players. The audio is read **on each receiving client** from its own `config/aplay/music` folder, decoded there, and played through **Minecraft's own OpenAL sound engine** — so it never fights over the audio device with JavaSound.

## Version matrix

| Minecraft | Loader | Java | File | Release tag |
| --- | --- | --- | --- | --- |
| **1.20.1** | Forge 47.4.0+ | 17 | `aplay-forge-1.20.1-1.1.8-hotfix.jar` | `v1.1.8-hotfix-forge-1.20.1` |
| 1.12.2 | Forge 14.23.5.2847 | 8 | `aplay-forge-1.12.2-1.2.0.jar` | `v1.2.0-forge-1.12.2` (pre-release) |
| 1.21.11 | NeoForge 21.11.45 | 21 | `aplay-neoforge-1.21.11-1.2.0.jar` | `v1.2.0-neoforge-1.21.11` (pre-release) |

No additional dependencies — the decoders are bundled inside the jar. Multiplayer requires the **same version on both client and server**.

## Install

1. Install the matching Minecraft + loader version, launch with the required Java version.
2. Drop the jar into `mods` (do not extract it).
3. Single player only needs the client; for servers install the same jar on both sides.
4. Start the game once — `config/aplay/music/` is created automatically.

## Adding music

Put `.mp3` or `.ogg` files into `config/aplay/music/`. **The file name is the song name** used in commands (extension optional).

> Every player who should hear the music needs the **same file locally**. The server only sends "play song X"; each client reads its own copy. Missing files are reported to the client and back to the operator. Run `/aplay reload` after adding files.

## Commands

Requires **permission level 2** (cheats in single player, or operator on a server).

| Command | Effect |
| --- | --- |
| `/aplay start <song> <volume 1-100> <targets>` | Play to the selected players |
| `/aplay stop` | Stop local playback and clear progress |
| `/aplay stop <targets>` | Stop playback for the selected players |
| `/aplay shut` | Pause local playback, keeping the position |
| `/aplay shut <targets>` | Pause playback for the selected players |
| `/aplay reload` | Rescan the music folder |

```mcfunction
/aplay start battle_theme 80 @a
/aplay start 片尾曲 45 @a[distance=..30]
/aplay shut @s
/aplay stop @a
```

- A single selector may affect at most **20 players**.
- `shut` pauses; running `start` on the same song again **resumes** from the paused frame. `stop` ends playback and resets position.
- Tracks **do not loop**. Pause state lives in client memory only and is lost when the game exits.
- File names are sanitised: path separators, `:`, `..` and control characters are rejected.

## Decoding per version

| Version | MP3 | OGG |
| --- | --- | --- |
| 1.20.1 | embedded **JLayer 1.0.1** (relocated to `internal.javazoom.jl.decoder`) | embedded **javasound-vorbis 2.1.0** (JavaSound SPI) |
| 1.12.2 | same JLayer approach | same javasound-vorbis approach |
| 1.21.11 | same JLayer approach | **Minecraft's built-in JOrbis** (`JOrbisAudioStream`) — no extra library needed |

That is why the 1.21.11 jar is only ~0.13 MB while the 1.20.1 / 1.12.2 jars are ~1.3 MB.

## Building from source

| Version | Toolchain | Extra requirement |
| --- | --- | --- |
| 1.20.1 | JDK 17, ForgeGradle 6 + Shadow | none (Maven resolves JLayer / javasound-vorbis) |
| 1.12.2 | JDK 8, ForgeGradle 2.3 | place the relocated decoder jars in `libs/` |
| 1.21.11 | JDK 21, ModDevGradle 2.0.143 | place `libs/aplay-jlayer-1.0.1-relocated.jar` (not shipped in the zip) |

```bash
gradle build
```

Port branches' `gradle.properties` still point at Linux JDK paths (`/opt/jdks/...`); adjust them on Windows.

## License & compliance

- **Code and assets: All Rights Reserved.** See [LICENSE](https://github.com/WT1789aa/AplayLab/blob/main/LICENSE) (an [English version](https://github.com/WT1789aa/AplayLab/blob/main/LICENSE.en.md) is provided as an **AI translation, unreviewed**; the Chinese text prevails). Playing and sharing official release links is allowed; **redistributing jars, repacking or commercial use is not**.
- **Third-party components bundled**: JLayer 1.0.1 (**LGPL-2.1**) and, on 1.20.1 / 1.12.2, javasound-vorbis 2.1.0 (**LGPL-2.0** + **Xiph BSD**). Attribution: [THIRD-PARTY-NOTICES.md](https://github.com/WT1789aa/AplayLab/blob/main/THIRD-PARTY-NOTICES.md) · full license texts: [licenses/](https://github.com/WT1789aa/AplayLab/tree/main/licenses) · rebuild / relink steps: [docs/重新构建内嵌解码库.md](https://github.com/WT1789aa/AplayLab/blob/main/docs/重新构建内嵌解码库.md). Those licenses take precedence over this repository's terms.
- **User responsibility:** this mod ships **no music**. You must hold the rights to whatever you play. Playing music on a **public server** may count as public performance and require additional licensing — that responsibility is yours, not the author's.
- **No Minecraft assets** are redistributed; audio is read from each client's own game files.
- **No warranty.** Provided "as is"; back up your world.
- **Takedown:** rights holders can open an Issue and the content will be removed.
- **Contact & authorization**: GitHub Issues are kept for the record only (the author **may not see them for a long time**); if there is no reply, email <a17881789aa@163.com> or add QQ 2966994693. For redistribution / modpack / commercial licenses see [AUTHORIZATION.md](https://github.com/WT1789aa/AplayLab/blob/main/AUTHORIZATION.md).

## Credits

Made with AI assistance by the author. MP3 decoding via [JLayer](https://github.com/umjammer/jlayer); OGG decoding via [javasound-vorbis](https://github.com/tianscar/javasound-vorbis) or Minecraft's built-in JOrbis.

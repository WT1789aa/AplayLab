package cn.blockforge.generated.aplaylabaplaymp3confi;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 音频库：管理 config/aplay/music 目录中的 MP3/OGG 文件。
 * 客户端与服务器都用同一路径、读同名文件。
 */
final class MusicLibrary {

    /** 实例的 config 目录，preInit 时注入（1.12.2 没有 FMLPaths）。 */
    private static volatile File configDir;

    private MusicLibrary() {
    }

    static void initConfigDir(File dir) {
        if (dir != null) {
            configDir = dir;
        }
    }

    /** config/aplay/music，首次访问自动创建。 */
    static File musicDir() {
        File base = configDir != null ? configDir : new File("config");
        File dir = new File(new File(base, "aplay"), "music");
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    /** 确保库目录存在（供启动与 reload 调用）。 */
    static File ensureLibrary() {
        return musicDir();
    }

    /** 扫描目录中的 .mp3/.ogg，返回去扩展名的名称列表（供补全与校验）。 */
    static List<String> scanNames() {
        List<String> names = new ArrayList<String>();
        File[] files = musicDir().listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isFile()) {
                    String n = f.getName();
                    String low = n.toLowerCase(Locale.ROOT);
                    if (low.endsWith(".mp3") || low.endsWith(".ogg")) {
                        names.add(n.substring(0, n.length() - 4));
                    }
                }
            }
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    /**
     * 仅做名称合法性校验（不含"文件必须存在于本机"检查）：服务器与专用服务器
     * 不一定持有该音频，播放内容以目标玩家本地为准。禁止路径穿越、控制字符、盘符。
     * 返回去掉 .mp3/.ogg 后缀的基础名；非法返回 null。
     */
    static String sanitizeBaseName(String rawName) {
        if (rawName == null) {
            return null;
        }
        String name = rawName.trim();
        if (name.isEmpty()
                || name.indexOf('/') >= 0
                || name.indexOf('\\') >= 0
                || name.indexOf('\0') >= 0
                || name.indexOf(':') >= 0
                || name.contains("..")) {
            return null;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".mp3") || lower.endsWith(".ogg")) {
            name = name.substring(0, name.length() - 4);
        }
        name = name.trim();
        return name.isEmpty() ? null : name;
    }

    /**
     * 保留用户明确输入的音频扩展名，避免同名 MP3/OGG 时丢失格式信息。
     * 未指定扩展名时返回去扩展名的基础名。
     */
    static String canonicalRequestName(String rawName) {
        String base = sanitizeBaseName(rawName);
        if (base == null) {
            return null;
        }
        String requested = rawName.trim();
        String lower = requested.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".mp3") || lower.endsWith(".ogg")) {
            return base + requested.substring(requested.length() - 4);
        }
        return base;
    }

    /**
     * 把用户输入的名称安全地解析为库里的真实文件；禁止路径穿越。
     * 名称可以是带或不带 .mp3/.ogg 后缀。找不到或非法返回 null。
     */
    static File resolve(String rawName) {
        if (rawName == null) {
            return null;
        }
        String requested = rawName.trim();
        String base = sanitizeBaseName(requested);
        if (base == null) {
            return null;
        }
        File dir = musicDir().getAbsoluteFile();
        String lower = requested.toLowerCase(Locale.ROOT);
        String[] extensions;
        if (lower.endsWith(".ogg")) {
            extensions = new String[]{".ogg"};
        } else if (lower.endsWith(".mp3")) {
            extensions = new String[]{".mp3"};
        } else {
            extensions = new String[]{".mp3", ".ogg"};
        }
        for (String extension : extensions) {
            File target = new File(dir, base + extension).getAbsoluteFile();
            // 二次确认目标仍在库目录内（防符号链接式穿越）
            if (!target.toPath().startsWith(dir.toPath())) {
                return null;
            }
            if (target.isFile()) {
                return target;
            }
        }
        return null;
    }
}

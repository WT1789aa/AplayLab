package cn.blockforge.generated.aplaylabaplaymp3confi;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * /aplay 指令系统（1.12.2 老式命令）。
 *
 * 权限：仅 OP 等级 >= 2 可用（getRequiredPermissionLevel = 2）。
 * 子指令：
 *   /aplay start &lt;文件&gt; &lt;音量1-100&gt; &lt;目标玩家或选择器...&gt;
 *   /aplay stop  [目标...]   不带目标时作用到自己
 *   /aplay shut  [目标...]   不带目标时作用到自己
 *   /aplay reload
 */
final class APlayCommands extends CommandBase {

    /** 单次指令最多影响的玩家数量。 */
    private static final int MAX_TARGETS = 20;

    @Override
    public String getName() {
        return "aplay";
    }

    @Override
    public List<String> getAliases() {
        return Collections.emptyList();
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/aplay <start|stop|shut|reload>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length < 2) {
            sender.sendMessage(msg("用法: /aplay <start|stop|shut|reload>", TextFormatting.RED));
            return;
        }
        String sub = args[1].toLowerCase(Locale.ROOT);
        if (sub.equals("start")) {
            runStart(server, sender, args);
        } else if (sub.equals("stop")) {
            runStopOrShut(server, sender, args, PacketControl.STOP);
        } else if (sub.equals("shut")) {
            runStopOrShut(server, sender, args, PacketControl.SHUT);
        } else if (sub.equals("reload")) {
            runReload(sender);
        } else {
            sender.sendMessage(msg("未知子指令: " + args[1] + "（可用: start / stop / shut / reload）", TextFormatting.RED));
        }
    }

    // ---- start ----
    private static void runStart(MinecraftServer server, ICommandSender sender, String[] args) {
        if (args.length < 5) {
            sender.sendMessage(msg("用法: /aplay start <文件> <音量1-100> <目标...>", TextFormatting.RED));
            return;
        }
        String rawName = args[2];
        String base = MusicLibrary.canonicalRequestName(rawName);
        if (base == null) {
            sender.sendMessage(msg("文件名非法（禁止路径穿越）: " + rawName, TextFormatting.RED));
            return;
        }
        int volume;
        try {
            volume = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            volume = -1;
        }
        if (volume < 1 || volume > 100) {
            sender.sendMessage(msg("音量必须在 1-100 之间: " + args[3], TextFormatting.RED));
            return;
        }
        List<EntityPlayerMP> targets;
        try {
            targets = resolveTargets(server, sender, args, 4);
        } catch (CommandException e) {
            sender.sendMessage(msg("无法解析目标: " + e.getMessage(), TextFormatting.RED));
            return;
        }
        if (targets.isEmpty()) {
            sender.sendMessage(msg("没有找到匹配的在线玩家", TextFormatting.RED));
            return;
        }
        if (targets.size() > MAX_TARGETS) {
            sender.sendMessage(msg("单次最多影响 " + MAX_TARGETS + " 名玩家（当前 " + targets.size() + "）", TextFormatting.RED));
            return;
        }
        PacketControl packet = new PacketControl(PacketControl.START, base, volume);
        for (EntityPlayerMP p : targets) {
            APlayNetwork.CHANNEL.sendTo(packet, p);
        }
        sender.sendMessage(msg("已向 " + targets.size() + " 名玩家播放 " + base + "（音量 " + volume + "）", TextFormatting.GREEN));
    }

    // ---- stop / shut ----
    private static void runStopOrShut(MinecraftServer server, ICommandSender sender, String[] args, int action) {
        boolean shut = action == PacketControl.SHUT;
        String verb = shut ? "已暂停" : "已停止";
        List<EntityPlayerMP> targets;
        if (args.length >= 4) {
            try {
                targets = resolveTargets(server, sender, args, 3);
            } catch (CommandException e) {
                sender.sendMessage(msg("无法解析目标: " + e.getMessage(), TextFormatting.RED));
                return;
            }
            if (targets.isEmpty()) {
                sender.sendMessage(msg("没有找到匹配的在线玩家", TextFormatting.RED));
                return;
            }
            if (targets.size() > MAX_TARGETS) {
                sender.sendMessage(msg("单次最多影响 " + MAX_TARGETS + " 名玩家（当前 " + targets.size() + "）", TextFormatting.RED));
                return;
            }
        } else {
            // 无目标参数时：作用到执行者本人（必须是玩家）
            Object entity = sender.getCommandSenderEntity();
            if (!(entity instanceof EntityPlayerMP)) {
                sender.sendMessage(msg("非玩家来源必须提供目标", TextFormatting.RED));
                return;
            }
            targets = new ArrayList<EntityPlayerMP>();
            targets.add((EntityPlayerMP) entity);
        }
        dispatch(targets, action);
        if (args.length >= 4) {
            sender.sendMessage(msg(verb + " " + targets.size() + " 名玩家的播放", TextFormatting.YELLOW));
        } else {
            sender.sendMessage(msg(verb + "本机的播放", TextFormatting.YELLOW));
        }
    }

    /** 向每个目标下发控制包。 */
    private static void dispatch(List<EntityPlayerMP> targets, int action) {
        PacketControl packet = new PacketControl(action, "", 0);
        for (EntityPlayerMP p : targets) {
            APlayNetwork.CHANNEL.sendTo(packet, p);
        }
    }

    /**
     * 解析目标参数：每个参数可以是玩家名或选择器（@a/@p/@r 等），
     * 结果去重合并，等价于 1.20.1 版的一个 players 选择器参数。
     */
    @SuppressWarnings("unchecked")
    private static List<EntityPlayerMP> resolveTargets(MinecraftServer server, ICommandSender sender,
                                                      String[] args, int fromIndex) throws CommandException {
        Set<EntityPlayerMP> set = new LinkedHashSet<EntityPlayerMP>();
        for (int i = fromIndex; i < args.length; i++) {
            List<EntityPlayerMP> found = CommandBase.getPlayers(server, sender, args[i]);
            set.addAll(found);
        }
        return new ArrayList<EntityPlayerMP>(set);
    }

    // ---- reload ----
    private static void runReload(ICommandSender sender) {
        MusicLibrary.ensureLibrary();
        int count = MusicLibrary.scanNames().size();
        sender.sendMessage(msg("音频库已重载，共 " + count + " 首 MP3/OGG（" + MusicLibrary.musicDir().getAbsolutePath() + "）",
                TextFormatting.AQUA));
    }

    // ---- tab 补全 ----
    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos targetPos) {
        if (args.length == 2) {
            return getListOfStringsMatchingLastWord(args, "start", "stop", "shut", "reload");
        }
        if (args.length == 3) {
            String sub = args[1].toLowerCase(Locale.ROOT);
            if (sub.equals("start")) {
                return getListOfStringsMatchingLastWord(args, MusicLibrary.scanNames());
            }
            if (sub.equals("stop") || sub.equals("shut")) {
                return getListOfStringsMatchingLastWord(args, targetSuggestions(server));
            }
        }
        if (args.length >= 5 && args[1].equalsIgnoreCase("start")) {
            return getListOfStringsMatchingLastWord(args, targetSuggestions(server));
        }
        return Collections.emptyList();
    }

    private static List<String> targetSuggestions(MinecraftServer server) {
        List<String> names = new ArrayList<String>();
        if (server != null && server.getPlayerList() != null) {
            Collections.addAll(names, server.getPlayerList().getOnlinePlayerNames());
        }
        names.add("@a");
        names.add("@p");
        names.add("@r");
        return names;
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        if (args == null || args.length < 2) {
            return false;
        }
        if (args[1].equalsIgnoreCase("start")) {
            return index == 4;
        }
        return (args[1].equalsIgnoreCase("stop") || args[1].equalsIgnoreCase("shut")) && index == 3;
    }

    // ---- helpers ----
    private static ITextComponent msg(String text, TextFormatting color) {
        TextComponentString component = new TextComponentString(text);
        component.setStyle(new Style().setColor(color));
        return component;
    }
}

package cn.blockforge.generated.aplaylabaplaymp3confi;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * /aplay 指令系统。
 *
 * 权限：仅 OP 等级 >= 2 可用。
 * 子指令：
 *   /aplay start &lt;文件&gt; &lt;音量1-100&gt; &lt;目标选择器&gt;
 *   /aplay stop  [目标选择器]
 *   /aplay shut  [目标选择器]
 *   /aplay reload
 */
final class APlayCommands {

    /** 单次选择器最多影响的玩家数量。 */
    private static final int MAX_TARGETS = 20;

    private APlayCommands() {
    }

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(build());
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("aplay")
                .requires(src -> src.hasPermission(2));

        // start <file> <volume> <targets>
        root.then(Commands.literal("start")
                .then(Commands.argument("file", StringArgumentType.string())
                        .suggests((ctx, builder) ->
                                SharedSuggestionProvider.suggest(currentLibrary(), builder))
                        .then(Commands.argument("volume", IntegerArgumentType.integer(1, 100))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(APlayCommands::runStart)))));

        // stop [targets]
        root.then(Commands.literal("stop")
                .executes(APlayCommands::runStopSelf)
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> runStopOrShut(ctx, PacketControl.STOP, true))));

        // shut [targets]
        root.then(Commands.literal("shut")
                .executes(APlayCommands::runShutSelf)
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> runStopOrShut(ctx, PacketControl.SHUT, true))));

        // reload
        root.then(Commands.literal("reload")
                .executes(APlayCommands::runReload));

        return root;
    }

    // ---- start ----
    private static int runStart(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        try {
            String rawName = StringArgumentType.getString(ctx, "file");
            int volume = IntegerArgumentType.getInteger(ctx, "volume");
            Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");

            String base = MusicLibrary.canonicalRequestName(rawName);
            if (base == null) {
                source.sendFailure(msg("文件名非法（禁止路径穿越）: " + rawName, ChatFormatting.RED));
                return 0;
            }

            if (volume < 1 || volume > 100) {
                source.sendFailure(msg("音量必须在 1-100 之间: " + volume, ChatFormatting.RED));
                return 0;
            }
            if (targets.size() > MAX_TARGETS) {
                source.sendFailure(msg("目标选择器最多影响 " + MAX_TARGETS + " 名玩家（当前 " + targets.size() + "）", ChatFormatting.RED));
                return 0;
            }

            PacketControl packet = new PacketControl(PacketControl.START, base, volume);
            for (ServerPlayer p : targets) {
                APlayNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), packet);
            }

            source.sendSuccess(() -> msg("已向 " + targets.size() + " 名玩家播放 " + base + "（音量 " + volume + "）", ChatFormatting.GREEN), true);
            return targets.size();
        } catch (Exception e) {
            source.sendFailure(msg("播放失败: " + e.getMessage(), ChatFormatting.RED));
            return 0;
        }
    }

    // ---- stop / shut ----
    private static int runStopSelf(CommandContext<CommandSourceStack> ctx) {
        return runOnSelf(ctx, PacketControl.STOP);
    }

    private static int runShutSelf(CommandContext<CommandSourceStack> ctx) {
        return runOnSelf(ctx, PacketControl.SHUT);
    }

    /** 无目标选择器时：作用到执行者本人（必须是玩家）。 */
    private static int runOnSelf(CommandContext<CommandSourceStack> ctx, int action) {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer self = source.getPlayer();
        if (self == null) {
            source.sendFailure(msg("非玩家来源必须提供目标选择器", ChatFormatting.RED));
            return 0;
        }
        List<ServerPlayer> single = new ArrayList<>();
        single.add(self);
        dispatch(single, action);
        boolean shut = action == PacketControl.SHUT;
        String verb = shut ? "已暂停" : "已停止";
        source.sendSuccess(() -> msg(verb + "本机的播放", ChatFormatting.YELLOW), true);
        return 1;
    }

    /** 带目标选择器时。 */
    private static int runStopOrShut(CommandContext<CommandSourceStack> ctx, int action, boolean ignored) {
        CommandSourceStack source = ctx.getSource();
        try {
            Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
            if (targets.size() > MAX_TARGETS) {
                source.sendFailure(msg("目标选择器最多影响 " + MAX_TARGETS + " 名玩家（当前 " + targets.size() + "）", ChatFormatting.RED));
                return 0;
            }
            dispatch(targets, action);
            boolean shut = action == PacketControl.SHUT;
            String verb = shut ? "已暂停" : "已停止";
            source.sendSuccess(() -> msg(verb + " " + targets.size() + " 名玩家的播放", ChatFormatting.YELLOW), true);
            return targets.size();
        } catch (Exception e) {
            source.sendFailure(msg("操作失败: " + e.getMessage(), ChatFormatting.RED));
            return 0;
        }
    }

    /** 向每个目标下发控制包。 */
    private static void dispatch(Collection<ServerPlayer> targets, int action) {
        PacketControl packet = new PacketControl(action, "", 0);
        for (ServerPlayer p : targets) {
            APlayNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), packet);
        }
    }

    // ---- reload ----
    private static int runReload(CommandContext<CommandSourceStack> ctx) {
        MusicLibrary.ensureLibrary();
        int count = MusicLibrary.scanNames().size();
        ctx.getSource().sendSuccess(() ->
                msg("音频库已重载，共 " + count + " 首 MP3/OGG（" + MusicLibrary.musicDir().getAbsolutePath() + "）",
                        ChatFormatting.AQUA), true);
        return count;
    }

    // ---- helpers ----
    private static List<String> currentLibrary() {
        return MusicLibrary.scanNames();
    }

    private static Component msg(String text, ChatFormatting color) {
        return Component.literal(text).withStyle(color);
    }
}

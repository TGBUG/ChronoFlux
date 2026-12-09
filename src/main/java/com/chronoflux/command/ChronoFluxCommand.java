package com.chronoflux.command;

import com.chronoflux.ChronoFlux;
import com.chronoflux.ChronoFluxRuntime;
import com.chronoflux.config.ChronoConfig;
import com.chronoflux.core.ActionType;
import com.chronoflux.core.Domain;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

/** Operator commands: inspect, tune and debug the temporal model at runtime. */
public final class ChronoFluxCommand {
    private static final List<String> ACTION_IDS = Arrays.stream(ActionType.ALL).map(ActionType::id).toList();
    private static final List<String> DOMAIN_IDS = Arrays.stream(Domain.ALL).map(Domain::id).toList();

    private ChronoFluxCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher,
                                CommandBuildContext registryAccess,
                                Commands.CommandSelection environment) {
        dispatcher.register(Commands.literal("chronoflux")
            .requires(source -> source.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(permissionLevel()))))
            .executes(context -> status(context.getSource()))
            .then(Commands.literal("status").executes(context -> status(context.getSource())))
            .then(Commands.literal("reload").executes(context -> {
                runtime().reloadConfig();
                context.getSource().sendSuccess(() -> Component.literal(
                    "ChronoFlux 时序流 config reloaded.").withStyle(ChatFormatting.GREEN), true);
                return 1;
            }))
            .then(Commands.literal("on").executes(context -> {
                runtime().setEnabled(true);
                context.getSource().sendSuccess(() -> Component.literal(
                    "ChronoFlux 时序流 enabled.").withStyle(ChatFormatting.GREEN), true);
                return 1;
            }))
            .then(Commands.literal("off").executes(context -> {
                runtime().setEnabled(false);
                context.getSource().sendSuccess(() -> Component.literal(
                    "ChronoFlux 时序流 disabled (all domains return to 1.0x).").withStyle(ChatFormatting.YELLOW), true);
                return 1;
            }))
            .then(Commands.literal("set")
                .then(Commands.argument("action", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(ACTION_IDS, builder))
                    .then(Commands.argument("domain", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(DOMAIN_IDS, builder))
                        .then(Commands.argument("coefficient", DoubleArgumentType.doubleArg(-50.0, 50.0))
                            .executes(ChronoFluxCommand::setCoefficient)))))
            .then(Commands.literal("simulate")
                .then(Commands.argument("action", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(ACTION_IDS, builder))
                    .then(Commands.argument("rate", DoubleArgumentType.doubleArg(0.0, 1000.0))
                        .executes(context -> simulate(context, 10))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                            .executes(context -> simulate(context,
                                IntegerArgumentType.getInteger(context, "seconds")))))))
            .then(Commands.literal("force")
                .then(Commands.argument("domain", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(DOMAIN_IDS, builder))
                    .then(Commands.argument("multiplier", DoubleArgumentType.doubleArg(0.0, 32.0))
                        .executes(context -> force(context, 10))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                            .executes(context -> force(context,
                                IntegerArgumentType.getInteger(context, "seconds")))))))
            .then(Commands.literal("reset").executes(context -> {
                runtime().clearForced();
                runtime().clearSimulation();
                context.getSource().sendSuccess(() -> Component.literal(
                    "Debug overrides cleared.").withStyle(ChatFormatting.GREEN), true);
                return 1;
            }))
            .then(Commands.literal("actions").executes(context -> listActions(context.getSource())))
            .then(Commands.literal("redstone")
                .executes(context -> redstoneStatus(context.getSource()))
                .then(Commands.literal("status").executes(context -> redstoneStatus(context.getSource())))
                .then(Commands.literal("off").executes(context -> {
                    runtime().setRedstoneFixMode(ChronoConfig.RedstoneFix.Mode.OFF);
                    context.getSource().sendSuccess(() -> Component.literal(
                        "高级：红石修复已关闭。").withStyle(ChatFormatting.GREEN), true);
                    return 1;
                }))
                .then(Commands.literal("normal").executes(context -> {
                    runtime().setRedstoneFixMode(ChronoConfig.RedstoneFix.Mode.NORMAL);
                    context.getSource().sendSuccess(() -> Component.literal(
                        "高级：红石修复 = 一般修复（列表内实体跟随方块速度）。").withStyle(ChatFormatting.GREEN), true);
                    return 1;
                }))
                .then(Commands.literal("force").executes(context -> {
                    runtime().setRedstoneFixMode(ChronoConfig.RedstoneFix.Mode.FORCE_UNIFY);
                    context.getSource().sendSuccess(() -> Component.literal(
                        "高级：红石修复 = 强制统一（所有非玩家实体跟随方块速度）。").withStyle(ChatFormatting.GREEN), true);
                    return 1;
                }))
                .then(Commands.literal("list")
                    .then(Commands.argument("ids", StringArgumentType.greedyString())
                        .executes(context -> {
                            String raw = StringArgumentType.getString(context, "ids");
                            java.util.List<String> ids = new java.util.ArrayList<>();
                            for (String part : raw.split("[,\\s]+")) {
                                if (!part.isBlank()) ids.add(part.trim());
                            }
                            runtime().setRedstoneFixEntityTypes(ids);
                            context.getSource().sendSuccess(() -> Component.literal(
                                "高级：红石同步实体列表 = " + String.join(", ", runtime().config().redstoneFix.entityTypes))
                                .withStyle(ChatFormatting.GREEN), true);
                            return 1;
                        }))))
            .then(Commands.literal("forceload")
                .executes(context -> forceLoadStatus(context.getSource()))
                .then(Commands.literal("status").executes(context -> forceLoadStatus(context.getSource())))
                .then(Commands.literal("on").executes(context -> {
                    runtime().setForceLoadEnabled(true);
                    context.getSource().sendSuccess(() -> Component.literal(
                        "高级：已开启重生点圆形强加载。").withStyle(ChatFormatting.GREEN), true);
                    return 1;
                }))
                .then(Commands.literal("off").executes(context -> {
                    runtime().setForceLoadEnabled(false);
                    context.getSource().sendSuccess(() -> Component.literal(
                        "高级：已关闭重生点圆形强加载，并释放本模组加载的区块。").withStyle(ChatFormatting.YELLOW), true);
                    return 1;
                }))
                .then(Commands.literal("radius")
                    .then(Commands.argument("chunks", IntegerArgumentType.integer(0, 16))
                        .executes(context -> {
                            int radius = IntegerArgumentType.getInteger(context, "chunks");
                            runtime().setForceLoadRadius(radius);
                            context.getSource().sendSuccess(() -> Component.literal(
                                "高级：重生点圆形强加载半径已设为 " + radius + " 区块。").withStyle(ChatFormatting.GREEN), true);
                            return 1;
                        }))))
            .then(Commands.literal("slot")
                .then(Commands.literal("list").executes(context -> listSlots(context.getSource())))
                .then(Commands.literal("next").executes(context -> nextSlot(context.getSource())))
                .then(Commands.literal("save")
                    .then(Commands.argument("slot", IntegerArgumentType.integer(1, 4))
                        .executes(context -> saveSlot(context.getSource(),
                            IntegerArgumentType.getInteger(context, "slot")))))
                .then(Commands.literal("load")
                    .then(Commands.argument("slot", IntegerArgumentType.integer(1, 4))
                        .executes(context -> loadSlot(context.getSource(),
                            IntegerArgumentType.getInteger(context, "slot"))))))
            .then(Commands.literal("code")
                .then(Commands.literal("export").executes(context -> exportCode(context.getSource())))
                .then(Commands.literal("import")
                    .then(Commands.argument("code", StringArgumentType.greedyString())
                        .executes(context -> importCode(context.getSource(),
                            StringArgumentType.getString(context, "code")))))));
    }

    private static int redstoneStatus(CommandSourceStack source) {
        ChronoFluxRuntime runtime = runtime();
        ChronoConfig config = runtime.config();
        source.sendSuccess(() -> Component.literal(
                "高级 · 红石修复: " + config.redstoneFix.mode
                    + " | 列表 " + String.join(", ", config.redstoneFix.entityTypes))
            .withStyle(ChatFormatting.GOLD), false);
        return 1;
    }

    private static int forceLoadStatus(CommandSourceStack source) {
        ChronoFluxRuntime runtime = runtime();
        ChronoConfig config = runtime.config();
        boolean enabled = config.forceLoad.enabled;
        source.sendSuccess(() -> Component.literal(
                "高级 · 重生点圆形强加载: " + (enabled ? "ON" : "OFF")
                    + " | 半径 " + config.forceLoad.radiusChunks + " 区块"
                    + " | " + runtime.forcedChunks().summary())
            .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.literal(
                "以每个在线玩家的重生点为中心；未设置重生点时使用世界出生点。仅管理员可修改。")
            .withStyle(ChatFormatting.DARK_GRAY), false);
        return 1;
    }

    private static int listSlots(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("ChronoFlux 时序流 action slots: " + runtime().actionSlotSummary())
            .withStyle(ChatFormatting.GOLD), false);
        source.sendSuccess(() -> Component.literal(
                "Use /chronoflux slot save <1-4>, /chronoflux slot load <1-4>, or the cycle-slot keybind (F6).")
            .withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int saveSlot(CommandSourceStack source, int slot) {
        try {
            if (!runtime().saveActionSlot(slot - 1)) {
                source.sendFailure(Component.literal("槽位必须在 1-4 之间。"));
                return 0;
            }
        } catch (RuntimeException e) {
            source.sendFailure(Component.literal("无法生成时序码：" + e.getMessage()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("已将当前 actions 保存到 " + runtime().actionSlotLabel(slot - 1) + "。")
            .withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int loadSlot(CommandSourceStack source, int slot) {
        if (!runtime().loadActionSlot(slot - 1)) {
            source.sendFailure(Component.literal("槽位 " + slot + " 为空或时序码无效。"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("已应用 " + runtime().actionSlotLabel(slot - 1) + " 的 actions 配置。")
            .withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int nextSlot(CommandSourceStack source) {
        int next = runtime().cycleActionSlot();
        if (next < 0) {
            source.sendFailure(Component.literal("没有已保存的配置槽位。先用 /chronoflux slot save 1 保存一个。"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("已切换到 " + runtime().actionSlotLabel(next - 1) + " 的 actions 配置。")
            .withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int exportCode(CommandSourceStack source) {
        try {
            String code = runtime().exportActionCode();
            source.sendSuccess(() -> Component.literal("ChronoFlux 时序流 时序码（" + code.length() + " 字符，仅包含 actions）：")
                .withStyle(ChatFormatting.GOLD), false);
            source.sendSuccess(() -> Component.literal(code).withStyle(ChatFormatting.YELLOW), false);
            source.sendSuccess(() -> Component.literal("用 /chronoflux code import <时序码> 导入。")
                .withStyle(ChatFormatting.GRAY), false);
            return 1;
        } catch (RuntimeException e) {
            source.sendFailure(Component.literal("已放弃导出：时序码过长或无效（" + e.getMessage() + "）。"));
            return 0;
        }
    }

    private static int importCode(CommandSourceStack source, String code) {
        try {
            int length = runtime().importActionCode(code);
            source.sendSuccess(() -> Component.literal(
                    "已从时序码导入 actions（" + length + " 字符）；采样、上下限和其它设置保持不变。")
                .withStyle(ChatFormatting.GREEN), true);
            return 1;
        } catch (RuntimeException e) {
            source.sendFailure(Component.literal("时序码导入失败：" + e.getMessage()));
            return 0;
        }
    }

    private static int permissionLevel() {
        ChronoFluxRuntime runtime = ChronoFlux.runtime();
        return runtime == null ? 2 : runtime.config().commands.permissionLevel;
    }

    private static ChronoFluxRuntime runtime() {
        return ChronoFlux.runtime();
    }

    private static String modVersion() {
        return net.fabricmc.loader.api.FabricLoader.getInstance()
            .getModContainer(ChronoFlux.MOD_ID)
            .map(container -> container.getMetadata().getVersion().getFriendlyString())
            .orElse("dev");
    }

    private static int status(CommandSourceStack source) {
        ChronoFluxRuntime runtime = runtime();
        if (runtime == null) {
            source.sendFailure(Component.literal("ChronoFlux 时序流 is not initialized."));
            return 0;
        }
        ChronoConfig config = runtime.config();
        int players = source.getServer().getPlayerList().getPlayers().size();
        double windowSeconds = config.sampling.windowTicks / 20.0;

        source.sendSuccess(() -> Component.literal(String.format(
                "ChronoFlux 时序流 %s | %s | window %.1fs (%d ticks) | eval %d ticks | %s | players %d",
                modVersion(),
                config.enabled ? "ENABLED" : "DISABLED",
                windowSeconds,
                config.sampling.windowTicks,
                config.sampling.evaluateEveryTicks,
                config.aggregationMode(),
                players))
            .withStyle(ChatFormatting.GOLD), false);

        for (Domain domain : Domain.ALL) {
            double current = runtime.effectiveMultiplier(domain);
            double target = runtime.engine().target(domain);
            ChatFormatting color = current > 1.0001 ? ChatFormatting.GREEN : current < 0.9999 ? ChatFormatting.AQUA : ChatFormatting.GRAY;
            source.sendSuccess(() -> Component.literal(String.format(
                    "  %-5s %6.3fx  (target %.3fx, log %+.3f)",
                    domain.name(), current, target, runtime.engine().lastLogContribution(domain)))
                .withStyle(color), false);
        }

        source.sendSuccess(() -> Component.literal("  Top contributions (rate/s -> log):").withStyle(ChatFormatting.DARK_GRAY), false);
        double[] rates = runtime.lastRates();
        List<Contribution> top = new java.util.ArrayList<>();
        for (ActionType action : ActionType.ALL) {
            double sum = 0.0;
            double dominant = 0.0;
            Domain dominantDomain = Domain.MOB;
            for (Domain domain : Domain.ALL) {
                double contribution = runtime.engine().lastActionContribution(action, domain);
                sum += Math.abs(contribution);
                if (Math.abs(contribution) > Math.abs(dominant)) {
                    dominant = contribution;
                    dominantDomain = domain;
                }
            }
            if (sum > 1.0e-4) {
                top.add(new Contribution(action, rates[action.ordinal()], dominantDomain, dominant, sum));
            }
        }
        top.sort((a, b) -> Double.compare(b.weight, a.weight));
        int shown = 0;
        for (Contribution contribution : top) {
            if (shown++ >= 6) {
                break;
            }
            source.sendSuccess(() -> Component.literal(String.format(
                    "    %-9s %8.2f/s  %s %+.3f",
                    contribution.action.id(), contribution.rate,
                    contribution.domain.name(), contribution.log))
                .withStyle(ChatFormatting.DARK_GRAY), false);
        }
        if (top.isEmpty()) {
            source.sendSuccess(() -> Component.literal("    (no measured activity)").withStyle(ChatFormatting.DARK_GRAY), false);
        }
        return 1;
    }

    private static int setCoefficient(CommandContext<CommandSourceStack> context) {
        String actionId = StringArgumentType.getString(context, "action");
        String domainId = StringArgumentType.getString(context, "domain");
        double value = DoubleArgumentType.getDouble(context, "coefficient");
        ActionType action = ActionType.byId(actionId);
        Domain domain = Domain.byId(domainId);
        if (action == null) {
            context.getSource().sendFailure(Component.literal("Unknown action '" + actionId + "'. Use /chronoflux actions."));
            return 0;
        }
        if (domain == null) {
            context.getSource().sendFailure(Component.literal("Unknown domain '" + domainId + "'. Use mob, block or world."));
            return 0;
        }
        ChronoConfig config = runtime().config();
        ChronoConfig.ActionConfig actionConfig = config.actions.get(action.id());
        actionConfig.coefficients.set(domain, value);
        config.normalize();
        runtime().saveConfig();
        context.getSource().sendSuccess(() -> Component.literal(String.format(
                "Set %s.%s coefficient to %.4f.", action.id(), domain.id(), value))
            .withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int simulate(CommandContext<CommandSourceStack> context, int seconds) {
        String actionId = StringArgumentType.getString(context, "action");
        double rate = DoubleArgumentType.getDouble(context, "rate");
        ActionType action = ActionType.byId(actionId);
        if (action == null) {
            context.getSource().sendFailure(Component.literal("Unknown action '" + actionId + "'."));
            return 0;
        }
        runtime().simulate(action, rate, seconds);
        context.getSource().sendSuccess(() -> Component.literal(String.format(
                "Simulating %s at %.2f/s for %ds (debug override).", action.id(), rate, seconds))
            .withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int force(CommandContext<CommandSourceStack> context, int seconds) {
        String domainId = StringArgumentType.getString(context, "domain");
        double multiplier = DoubleArgumentType.getDouble(context, "multiplier");
        Domain domain = Domain.byId(domainId);
        if (domain == null) {
            context.getSource().sendFailure(Component.literal("Unknown domain '" + domainId + "'."));
            return 0;
        }
        runtime().force(domain, multiplier, seconds);
        context.getSource().sendSuccess(() -> Component.literal(String.format(
                "Forcing %s to %.3fx for %ds (debug override).", domain.id(), multiplier, seconds))
            .withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int listActions(CommandSourceStack source) {
        ChronoConfig config = runtime().config();
        source.sendSuccess(() -> Component.literal("ChronoFlux 时序流 actions (coefficients are log units per unit/s):")
            .withStyle(ChatFormatting.GOLD), false);
        for (ActionType action : ActionType.ALL) {
            ChronoConfig.ActionConfig entry = config.actions.get(action.id());
            source.sendSuccess(() -> Component.literal(String.format(
                    "  %-9s %s  mob %.3f  block %.3f  world %.3f  (%s)",
                    action.id(), entry.enabled ? "on " : "off",
                    entry.coefficients.mob, entry.coefficients.block, entry.coefficients.world,
                    action.unit()))
                .withStyle(ChatFormatting.GRAY), false);
        }
        return 1;
    }

    private record Contribution(ActionType action, double rate, Domain domain, double log, double weight) {
    }
}

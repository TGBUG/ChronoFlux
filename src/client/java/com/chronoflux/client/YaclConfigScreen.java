package com.chronoflux.client;

import com.chronoflux.config.ChronoConfig;
import com.chronoflux.core.ActionCodec;
import com.chronoflux.core.ActionType;
import com.chronoflux.core.AggregationMode;
import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.LabelOption;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.DoubleFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.EnumDropdownControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.network.chat.Component;

/**
 * YACL screen. Client HUD settings are always editable; server categories appear only
 * for single-player hosts or remote operators.
 */
public final class YaclConfigScreen {
    private static final ChronoConfig SERVER_DEFAULTS = defaultServerConfig();
    private static final ClientConfig CLIENT_DEFAULTS = defaultClientConfig();

    private YaclConfigScreen() {
    }

    public static Screen create(Screen parent, ClientConfig client, ChronoConfig server,
                                boolean canEditServer, Consumer<ChronoConfig> serverSaver) {
        YetAnotherConfigLib.Builder builder = YetAnotherConfigLib.createBuilder()
            .title(Component.translatable("chronoflux.config.title"))
            .save(() -> {
                ClientSettings.replace(client);
                if (server != null && canEditServer && serverSaver != null) {
                    server.normalize();
                    serverSaver.accept(server);
                }
            });

        builder.category(hudCategory(client));

        if (server != null && canEditServer) {
            builder.category(actionCodeCategory(server, parent, serverSaver));
            builder.category(generalCategory(server));
            builder.category(limitsCategory(server));
            builder.category(domainsCategory(server));
            builder.category(actionsCategory(server));
            builder.category(advancedCategory(server));
        } else if (server != null) {
            builder.category(ConfigCategory.createBuilder()
                .name(Component.translatable("chronoflux.config.category.server_readonly"))
                .option(LabelOption.create(Component.translatable("chronoflux.config.server_readonly")))
                .build());
        } else {
            builder.category(ConfigCategory.createBuilder()
                .name(Component.translatable("chronoflux.config.category.server"))
                .option(LabelOption.create(Component.translatable("chronoflux.config.no_server_mod")))
                .build());
        }

        return builder.build().generateScreen(parent);
    }

    private static ConfigCategory actionCodeCategory(ChronoConfig server, Screen parent, Consumer<ChronoConfig> serverSaver) {
        OptionGroup.Builder slots = OptionGroup.createBuilder()
            .name(Component.translatable("chronoflux.config.group.presets"))
            .description(OptionDescription.of(Component.literal(
                "四个配置槽位：可命名；保存把当前 18 个动作写入槽位，应用把槽位写回动作。F6 循环切换。")))
            .option(ButtonOption.createBuilder()
                .name(Component.translatable("chronoflux.config.slots.open"))
                .text(Component.translatable("chronoflux.config.slots.open.button"))
                .description(OptionDescription.of(Component.literal(
                    "打开四行槽位管理：配置名 [保存] [应用]。")))
                .action(screen -> Minecraft.getInstance().setScreenAndShow(
                    new SlotManagerScreen(screen, server, serverSaver)))
                .build());

        return ConfigCategory.createBuilder()
            .name(Component.translatable("chronoflux.config.category.code"))
            .option(LabelOption.create(Component.translatable("chronoflux.config.code_hint")))
            .option(ButtonOption.createBuilder()
                .name(Component.translatable("chronoflux.config.code_copy"))
                .text(Component.translatable("chronoflux.config.code_copy"))
                .description(OptionDescription.of(Component.literal(
                    "Copy the current actions as a compact, checksummed 时序码 to the clipboard.")))
                .action(screen -> {
                    try {
                        String code = encodeActions(server);
                        Minecraft.getInstance().keyboardHandler.setClipboard(code);
                        notifyHud(Component.literal("时序码已复制（" + code.length() + " 字符）"));
                    } catch (RuntimeException e) {
                        notifyHud(Component.literal("已放弃导出：" + e.getMessage()));
                    }
                })
                .build())
            .option(ButtonOption.createBuilder()
                .name(Component.translatable("chronoflux.config.code_import"))
                .text(Component.translatable("chronoflux.config.code_import"))
                .description(OptionDescription.of(Component.literal(
                    "Read a 时序码 from the clipboard and replace only the action settings.")))
                .action(screen -> {
                    try {
                        String code = Minecraft.getInstance().keyboardHandler.getClipboard();
                        applyDecodedActions(server, ActionCodec.decode(code));
                        server.activeActionSlot = -1;
                        notifyHud(Component.literal("已从剪贴板导入 actions，点击 Done 保存"));
                    } catch (RuntimeException e) {
                        notifyHud(Component.literal("导入失败：" + e.getMessage()));
                    }
                })
                .build())
            .group(slots.build())
            .build();
    }

    static String slotLabel(ChronoConfig server, int slot) {
        if (slot < 0 || slot >= 4) {
            return "配置?";
        }
        String name = server.actionSlotNames.get(slot);
        return name == null || name.isBlank() ? "配置" + (slot + 1) : name.trim();
    }

    static String encodeActions(ChronoConfig server) {
        int count = ActionType.ALL.length;
        boolean[] enabled = new boolean[count];
        double[][] coefficients = new double[count][3];
        for (int i = 0; i < count; i++) {
            ChronoConfig.ActionConfig entry = server.actions.get(ActionType.ALL[i].id());
            enabled[i] = entry != null && entry.enabled;
            if (entry != null) {
                coefficients[i][0] = entry.coefficients.mob;
                coefficients[i][1] = entry.coefficients.block;
                coefficients[i][2] = entry.coefficients.world;
            }
        }
        return ActionCodec.encode(enabled, coefficients);
    }

    static void applyDecodedActions(ChronoConfig server, ActionCodec.Decoded decoded) {
        for (int i = 0; i < ActionType.ALL.length; i++) {
            ChronoConfig.ActionConfig entry = server.actions.get(ActionType.ALL[i].id());
            if (entry == null) {
                continue;
            }
            entry.enabled = decoded.enabled()[i];
            entry.coefficients.mob = decoded.coefficients()[i][0];
            entry.coefficients.block = decoded.coefficients()[i][1];
            entry.coefficients.world = decoded.coefficients()[i][2];
        }
        server.normalize();
    }

    private static void notifyHud(Component message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.gui != null) {
            minecraft.gui.hud.setOverlayMessage(message, false);
        }
    }

    // ------------------------------------------------------------------ categories

    private static ConfigCategory hudCategory(ClientConfig client) {
        OptionGroup.Builder layout = OptionGroup.createBuilder()
            .name(Component.translatable("chronoflux.config.group.hud_layout"))
            .option(bool("hud_enabled", "Show the on-screen speed panel.", CLIENT_DEFAULTS.hudEnabled,
                () -> client.hudEnabled, value -> client.hudEnabled = value))
            .option(intField("hud_x", "Horizontal GUI position.", CLIENT_DEFAULTS.x, -4096, 4096,
                () -> client.x, value -> client.x = value))
            .option(intField("hud_y", "Vertical GUI position.", CLIENT_DEFAULTS.y, -4096, 4096,
                () -> client.y, value -> client.y = value))
            .option(doubleField("hud_scale", "HUD scale (0.5 - 3.0).", CLIENT_DEFAULTS.scale, 0.5, 3.0,
                () -> client.scale, value -> client.scale = value))
            .option(doubleField("hud_background", "Panel background opacity (0 - 1).", CLIENT_DEFAULTS.backgroundOpacity, 0.0, 1.0,
                () -> client.backgroundOpacity, value -> client.backgroundOpacity = value));

        OptionGroup.Builder style = OptionGroup.createBuilder()
            .name(Component.translatable("chronoflux.config.group.hud_style"))
            .option(bool("hud_border", "Draw a thin panel border.", CLIENT_DEFAULTS.showBorder,
                () -> client.showBorder, value -> client.showBorder = value))
            .option(bool("hud_title", "Show the ChronoFlux title row.", CLIENT_DEFAULTS.showTitle,
                () -> client.showTitle, value -> client.showTitle = value))
            .option(bool("hud_targets", "Show the target multiplier arrows.", CLIENT_DEFAULTS.showTargets,
                () -> client.showTargets, value -> client.showTargets = value))
            .option(bool("hud_shadow", "Render text with a drop shadow.", CLIENT_DEFAULTS.textShadow,
                () -> client.textShadow, value -> client.textShadow = value))
            .option(intField("hud_decimals", "Decimal places for multipliers (0 - 4).", CLIENT_DEFAULTS.decimals, 0, 4,
                () -> client.decimals, value -> client.decimals = value))
            .option(bool("hud_unavailable", "Show a hint when the server does not run ChronoFlux.", CLIENT_DEFAULTS.showUnavailableHint,
                () -> client.showUnavailableHint, value -> client.showUnavailableHint = value))
            .option(ButtonOption.createBuilder()
                .name(Component.translatable("chronoflux.config.edit_key"))
                .text(Component.translatable("chronoflux.config.edit_key.button"))
                .description(OptionDescription.of(Component.literal(
                    "The HUD toggle key is a normal Minecraft keybind (category ChronoFlux). "
                        + "This shortcut opens the vanilla controls screen; changes take effect immediately.")))
                .action(screen -> {
                    Minecraft minecraft = Minecraft.getInstance();
                    minecraft.setScreenAndShow(new ControlsScreen(screen, minecraft.options));
                })
                .build());

        return ConfigCategory.createBuilder()
            .name(Component.translatable("chronoflux.config.category.hud"))
            .group(layout.build())
            .group(style.build())
            .build();
    }

    private static ConfigCategory generalCategory(ChronoConfig server) {
        OptionGroup.Builder main = OptionGroup.createBuilder()
            .name(Component.translatable("chronoflux.config.group.main"))
            .option(bool("enabled", "Master switch. Disabling returns every domain to 1.0x immediately.",
                SERVER_DEFAULTS.enabled, () -> server.enabled, value -> server.enabled = value))
            .option(bool("debug", "Log measured rates once per evaluation.", SERVER_DEFAULTS.debug,
                () -> server.debug, value -> server.debug = value))
            .option(doubleField("sensitivity", "Global multiplier applied to every action coefficient.",
                SERVER_DEFAULTS.sensitivity, 0.0, 100.0, () -> server.sensitivity, value -> server.sensitivity = value));

        OptionGroup.Builder sampling = OptionGroup.createBuilder()
            .name(Component.translatable("chronoflux.config.group.sampling"))
            .option(intField("window", "Sliding sampling window in ticks (20 ticks = 1 second).",
                SERVER_DEFAULTS.sampling.windowTicks, 20, 12000,
                () -> server.sampling.windowTicks, value -> server.sampling.windowTicks = value))
            .option(intField("evaluate", "How often target multipliers are recomputed, in ticks.",
                SERVER_DEFAULTS.sampling.evaluateEveryTicks, 1, 12000,
                () -> server.sampling.evaluateEveryTicks, value -> server.sampling.evaluateEveryTicks = value))
            .option(Option.<AggregationMode>createBuilder()
                .name(Component.translatable("chronoflux.config.aggregation"))
                .description(OptionDescription.of(Component.literal(
                    "AVERAGE: mean per online player. SUM: all players add up. MAX: busiest player drives.")))
                .binding(AggregationMode.byId(SERVER_DEFAULTS.sampling.aggregation),
                    () -> AggregationMode.byId(server.sampling.aggregation),
                    value -> server.sampling.aggregation = value.name())
                .controller(opt -> EnumDropdownControllerBuilder.create(opt))
                .build());

        OptionGroup.Builder smoothing = OptionGroup.createBuilder()
            .name(Component.translatable("chronoflux.config.group.smoothing"))
            .option(doubleField("half_life", "Exponential smoothing half-life in ticks. 0 = instant.",
                SERVER_DEFAULTS.smoothing.halfLifeTicks, 0.0, 12000.0,
                () -> server.smoothing.halfLifeTicks, value -> server.smoothing.halfLifeTicks = value));

        return ConfigCategory.createBuilder()
            .name(Component.translatable("chronoflux.config.category.general"))
            .group(main.build())
            .group(sampling.build())
            .group(smoothing.build())
            .build();
    }

    private static ConfigCategory limitsCategory(ChronoConfig server) {
        return ConfigCategory.createBuilder()
            .name(Component.translatable("chronoflux.config.category.limits"))
            .group(limitGroup(server, "mob"))
            .group(limitGroup(server, "block"))
            .group(limitGroup(server, "world"))
            .build();
    }

    private static OptionGroup limitGroup(ChronoConfig server, String domain) {
        ChronoConfig.DomainLimit defaults = switch (domain) {
            case "mob" -> SERVER_DEFAULTS.limits.mob;
            case "block" -> SERVER_DEFAULTS.limits.block;
            default -> SERVER_DEFAULTS.limits.world;
        };
        ChronoConfig.DomainLimit limit = switch (domain) {
            case "mob" -> server.limits.mob;
            case "block" -> server.limits.block;
            default -> server.limits.world;
        };
        double hardMax = domain.equals("world") ? 32.0 : 16.0;
        return OptionGroup.createBuilder()
            .name(Component.translatable("chronoflux.config.group.limit." + domain))
            .option(doubleField("limit_min", "Lower clamp for this domain.", defaults.min, 0.0, hardMax,
                () -> limit.min, value -> limit.min = value))
            .option(doubleField("limit_max", "Upper clamp for this domain.", defaults.max, 0.0, hardMax,
                () -> limit.max, value -> limit.max = value))
            .build();
    }

    private static ConfigCategory domainsCategory(ChronoConfig server) {
        OptionGroup.Builder entity = OptionGroup.createBuilder()
            .name(Component.translatable("chronoflux.config.group.entity"))
            .option(bool("affect_players", "Let the MOB domain skip/repeat player ticks too. Experimental.",
                SERVER_DEFAULTS.domainOptions.entity.affectPlayers,
                () -> server.domainOptions.entity.affectPlayers,
                value -> server.domainOptions.entity.affectPlayers = value))
            .option(intField("max_ticks", "Hard cap on extra entity tick passes per tick.",
                SERVER_DEFAULTS.domainOptions.entity.maxTicksPerTick, 1, 8,
                () -> server.domainOptions.entity.maxTicksPerTick,
                value -> server.domainOptions.entity.maxTicksPerTick = value));

        OptionGroup.Builder block = OptionGroup.createBuilder()
            .name(Component.translatable("chronoflux.config.group.block"))
            .option(bool("random_ticks", "Scale random ticks (crops, fire, leaf decay).",
                SERVER_DEFAULTS.domainOptions.block.randomTicks,
                () -> server.domainOptions.block.randomTicks,
                value -> server.domainOptions.block.randomTicks = value))
            .option(bool("scheduled_ticks", "Scale scheduled ticks (redstone, fluids).",
                SERVER_DEFAULTS.domainOptions.block.scheduledTicks,
                () -> server.domainOptions.block.scheduledTicks,
                value -> server.domainOptions.block.scheduledTicks = value))
            .option(bool("block_entities", "Scale block entity ticks (furnaces, hoppers, spawners).",
                SERVER_DEFAULTS.domainOptions.block.blockEntities,
                () -> server.domainOptions.block.blockEntities,
                value -> server.domainOptions.block.blockEntities = value))
            .option(intField("max_passes", "Hard cap on extra block passes per tick.",
                SERVER_DEFAULTS.domainOptions.block.maxPassesPerTick, 1, 8,
                () -> server.domainOptions.block.maxPassesPerTick,
                value -> server.domainOptions.block.maxPassesPerTick = value));

        OptionGroup.Builder world = OptionGroup.createBuilder()
            .name(Component.translatable("chronoflux.config.group.world"))
            .option(bool("day_night", "Scale the day/night clock.", SERVER_DEFAULTS.domainOptions.world.dayNight,
                () -> server.domainOptions.world.dayNight,
                value -> server.domainOptions.world.dayNight = value))
            .option(bool("only_players", "Force all domains to 1.0x while nobody is online.",
                SERVER_DEFAULTS.domainOptions.onlyWhenPlayersOnline,
                () -> server.domainOptions.onlyWhenPlayersOnline,
                value -> server.domainOptions.onlyWhenPlayersOnline = value));

        return ConfigCategory.createBuilder()
            .name(Component.translatable("chronoflux.config.category.domains"))
            .group(entity.build())
            .group(block.build())
            .group(world.build())
            .build();
    }

    private static ConfigCategory actionsCategory(ChronoConfig server) {
        List<OptionGroup> groups = new ArrayList<>();
        for (ActionType action : ActionType.ALL) {
            ChronoConfig.ActionConfig entry = server.actions.get(action.id());
            if (entry == null) {
                continue;
            }
            double defaultMob = action.defaultCoefficient(com.chronoflux.core.Domain.MOB);
            double defaultBlock = action.defaultCoefficient(com.chronoflux.core.Domain.BLOCK);
            double defaultWorld = action.defaultCoefficient(com.chronoflux.core.Domain.WORLD);
            groups.add(OptionGroup.createBuilder()
                .name(Component.translatable("chronoflux.action." + action.id()))
                .description(OptionDescription.of(Component.literal(action.unit())))
                .collapsed(true)
                .option(bool("action_enabled", "Feed this action into the speed calculation.",
                    true, () -> entry.enabled, value -> entry.enabled = value))
                .option(doubleField("coefficient_mob", "MOB log-space coefficient per unit/second.",
                    defaultMob, -50.0, 50.0, () -> entry.coefficients.mob, value -> entry.coefficients.mob = value))
                .option(doubleField("coefficient_block", "BLOCK log-space coefficient per unit/second.",
                    defaultBlock, -50.0, 50.0, () -> entry.coefficients.block, value -> entry.coefficients.block = value))
                .option(doubleField("coefficient_world", "WORLD log-space coefficient per unit/second.",
                    defaultWorld, -50.0, 50.0, () -> entry.coefficients.world, value -> entry.coefficients.world = value))
                .build());
        }
        return ConfigCategory.createBuilder()
            .name(Component.translatable("chronoflux.config.category.actions"))
            .groups(groups)
            .build();
    }

    private static ConfigCategory advancedCategory(ChronoConfig server) {
        OptionGroup.Builder forceLoad = OptionGroup.createBuilder()
            .name(Component.translatable("chronoflux.config.group.forceload"))
            .description(OptionDescription.of(Component.literal(
                "高级功能，仅管理员/OP 可修改。以每个在线玩家的重生点为中心，圆形强加载指定半径内的区块；未设置重生点时用世界出生点。半径 0 只加载中心区块，上限 16。")))
            .option(bool("force_load_enabled",
                "开启后，服务端每 5 秒检查在线玩家重生点，并强加载对应圆形区块；关闭会释放本模组加载的区块。",
                false,
                () -> server.forceLoad.enabled,
                value -> server.forceLoad.enabled = value))
            .option(intField("force_load_radius",
                "以区块为单位的圆形半径；0 = 1 个区块，1 = 5 个区块，2 = 13 个区块。",
                2, 0, 16,
                () -> server.forceLoad.radiusChunks,
                value -> server.forceLoad.radiusChunks = value));

        OptionGroup.Builder redstone = OptionGroup.createBuilder()
            .name(Component.translatable("chronoflux.config.group.redstone"))
            .description(OptionDescription.of(Component.literal(
                "高级功能，仅管理员/OP 可修改。实体驱动的红石组件（矿车、掉落物、村民等）默认跟随 MOB 速度；与 BLOCK 速度不一致时可能让依赖实体运动的红石机器失步。")))
            .option(Option.<ChronoConfig.RedstoneFix.Mode>createBuilder()
                .name(Component.translatable("chronoflux.config.redstone_mode"))
                .description(OptionDescription.of(Component.literal(
                    "不启用：保持 MOB/BLOCK 独立。一般修复：列表内实体改用 BLOCK 速度。强制统一：所有非玩家实体改用 BLOCK 速度。")))
                .binding(ChronoConfig.RedstoneFix.Mode.OFF,
                    () -> server.redstoneFix.mode,
                    value -> server.redstoneFix.mode = value)
                .controller(opt -> EnumControllerBuilder.create(opt).enumClass(ChronoConfig.RedstoneFix.Mode.class))
                .build())
            .option(Option.<String>createBuilder()
                .name(Component.translatable("chronoflux.config.redstone_list"))
                .description(OptionDescription.of(Component.literal(
                    "一般修复模式下的实体 ID，逗号分隔。例：minecraft:hopper_minecart, minecraft:item, minecraft:villager。")))
                .binding(String.join(", ", SERVER_DEFAULTS.redstoneFix.entityTypes),
                    () -> String.join(", ", server.redstoneFix.entityTypes),
                    value -> {
                        server.redstoneFix.entityTypes = new ArrayList<>();
                        for (String part : value.split("[,\\s]+")) {
                            if (!part.isBlank()) {
                                server.redstoneFix.entityTypes.add(part.trim());
                            }
                        }
                        server.redstoneFix.normalize();
                    })
                .controller(StringControllerBuilder::create)
                .build());

        return ConfigCategory.createBuilder()
            .name(Component.translatable("chronoflux.config.category.advanced"))
            .option(Option.<Integer>createBuilder()
                .name(Component.translatable("chronoflux.config.permission"))
                .description(OptionDescription.of(Component.literal(
                    "Permission level required for /chronoflux commands and GUI edits.")))
                .binding(SERVER_DEFAULTS.commands.permissionLevel,
                    () -> server.commands.permissionLevel,
                    value -> server.commands.permissionLevel = value)
                .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 4).step(1))
                .build())
            .group(forceLoad.build())
            .group(redstone.build())
            .build();
    }

    // ------------------------------------------------------------------ helpers

    private static Option<Boolean> bool(String key, String tooltip, boolean defaultValue,
                                       Supplier<Boolean> getter, Consumer<Boolean> setter) {
        return Option.<Boolean>createBuilder()
            .name(Component.translatable("chronoflux.config." + key))
            .description(OptionDescription.of(Component.literal(tooltip)))
            .binding(defaultValue, getter, setter)
            .controller(TickBoxControllerBuilder::create)
            .build();
    }

    private static Option<Integer> intField(String key, String tooltip, int defaultValue,
                                            int min, int max, Supplier<Integer> getter, Consumer<Integer> setter) {
        return Option.<Integer>createBuilder()
            .name(Component.translatable("chronoflux.config." + key))
            .description(OptionDescription.of(Component.literal(tooltip)))
            .binding(defaultValue, getter, setter)
            .controller(opt -> IntegerFieldControllerBuilder.create(opt).range(min, max))
            .build();
    }

    private static Option<Double> doubleField(String key, String tooltip, double defaultValue,
                                              double min, double max, Supplier<Double> getter, Consumer<Double> setter) {
        return Option.<Double>createBuilder()
            .name(Component.translatable("chronoflux.config." + key))
            .description(OptionDescription.of(Component.literal(tooltip)))
            .binding(defaultValue, getter, setter)
            .controller(opt -> DoubleFieldControllerBuilder.create(opt).range(min, max))
            .build();
    }

    private static ChronoConfig defaultServerConfig() {
        ChronoConfig config = new ChronoConfig();
        config.normalize();
        return config;
    }

    private static ClientConfig defaultClientConfig() {
        ClientConfig config = new ClientConfig();
        config.normalize();
        return config;
    }
}

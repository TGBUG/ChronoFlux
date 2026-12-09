package com.chronoflux.config;

import com.chronoflux.core.ActionCodec;
import com.chronoflux.core.ActionCoefficients;
import com.chronoflux.core.ActionType;
import com.chronoflux.core.AggregationMode;
import com.chronoflux.core.Domain;
import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The complete, serializable ChronoFlux configuration.
 *
 * <p>Every default value lives here (not only in code) and is written to the config file on
 * first launch, so all behaviour is editable without recompiling.
 */
public final class ChronoConfig {
    @SerializedName("_readme")
    public List<String> readme = defaultReadme();

    public boolean enabled = true;
    public boolean debug = false;
    public Sampling sampling = new Sampling();
    public Smoothing smoothing = new Smoothing();
    /** Global scalar multiplied into every coefficient. */
    public double sensitivity = 1.0;
    public Limits limits = new Limits();
    public DomainOptions domainOptions = new DomainOptions();
    public Map<String, ActionConfig> actions = createDefaultActions();
    /** Four local action presets, each stored as a compact 时序码 (empty string = unused). */
    public List<String> actionSlots = new ArrayList<>(Collections.nCopies(4, ""));
    /** Optional display names for the four action slots. */
    public List<String> actionSlotNames = new ArrayList<>(Collections.nCopies(4, ""));
    /** 0-based slot selected by the latest save/load, -1 when no slot is active. */
    public int activeActionSlot = -1;
    public Commands commands = new Commands();
    /** Advanced: circular force-load area around each online player's respawn point. */
    public ForceLoad forceLoad = new ForceLoad();
    /** Advanced: keep entity-driven redstone components in the block time domain. */
    public RedstoneFix redstoneFix = new RedstoneFix();

    // Transient resolution used by the runtime; rebuilt by normalize().
    private transient Map<ActionType, ActionCoefficients> resolvedCoefficients;
    private transient Set<ActionType> resolvedDisabled;
    private transient double[] resolvedMin;
    private transient double[] resolvedMax;

    public static List<String> defaultReadme() {
        List<String> lines = new ArrayList<>();
        lines.add("ChronoFlux 时序流 - behaviour-driven world speed.");
        lines.add("Coefficients are natural-log units: contribution = rate(per second) * coefficient * sensitivity, multiplier = exp(sum).");
        lines.add("Positive coefficient accelerates a domain, negative slows it down.");
        lines.add("Domains: mob = entity ticking (movement/AI/projectiles); block = random ticks (crops/fire/leaf decay), scheduled ticks (redstone/fluids), block entities (furnaces); world = day/night clock. Server TPS stays at 20.");
        lines.add("sampling.windowTicks: sliding sampling window length (20 ticks = 1 second, max 12000 = 10 minutes). sampling.evaluateEveryTicks: how often targets are recomputed.");
        lines.add("sampling.aggregation: AVERAGE (mean per online player) | SUM (all players add up) | MAX (busiest player drives).");
        lines.add("unit 'seconds/s' (sneak, idle) is a fraction of time in [0,1]; 'blocks/s' is horizontal distance per second.");
        lines.add("limits.*: clamp each domain's multiplier. domainOptions.entity.maxTicksPerTick / block.maxPassesPerTick are hard per-tick ceilings.");
        lines.add("The HUD layout and toggle key are client-side (config/chronoflux-client.json, YACL screen); debug logs measured rates once per evaluation.");
        lines.add("actionSlots holds up to 4 local action presets (时序码); use /chronoflux slot next or the cycle keybind to switch.");
        lines.add("Edit this file and run /chronoflux reload (permission level from commands.permissionLevel).");
        return lines;
    }

    public static Map<String, ActionConfig> createDefaultActions() {
        Map<String, ActionConfig> map = new LinkedHashMap<>();
        for (ActionType type : ActionType.ALL) {
            ActionConfig action = new ActionConfig();
            action.enabled = true;
            action.unit = type.unit();
            action._comment = defaultComment(type);
            action.coefficients = new ActionCoefficients(
                type.defaultCoefficient(Domain.MOB),
                type.defaultCoefficient(Domain.BLOCK),
                type.defaultCoefficient(Domain.WORLD));
            map.put(type.id(), action);
        }
        return map;
    }

    private static String defaultComment(ActionType type) {
        return switch (type) {
            case MOVE -> "Horizontal blocks walked (sprinting counted separately too).";
            case SPRINT -> "Horizontal blocks walked while sprinting.";
            case JUMP -> "Jumps started from the ground.";
            case MINE -> "Blocks broken, including crops and snow layers.";
            case PLACE -> "Blocks placed.";
            case ATTACK -> "Successful attacks on entities.";
            case KILL -> "Living entities killed.";
            case HURT -> "Hits taken by the player.";
            case USE_ITEM -> "Successful item uses (eating, throwing, bucket, ...).";
            case INTERACT -> "Right-clicks on blocks or entities that are not placements.";
            case CONTAINER -> "Container/inventory slot clicks.";
            case HOTBAR -> "Hotbar slot switches.";
            case CHAT -> "Chat messages sent. Defaults slow the world clock down.";
            case SNEAK -> "Seconds per second spent sneaking (0..1). Defaults slow the world slightly.";
            case SLEEP -> "Times the player enters a bed.";
            case DEATH -> "Player deaths.";
            case XP -> "Experience points gained.";
            case IDLE -> "Seconds per second with no tracked action at all (0..1). Defaults speed the world up.";
            case EAT -> "Food or drink consumed.";
            case CRAFT -> "Items taken from a crafting result slot.";
        };
    }

    /** Fills missing action entries, drops unknown ones and clamps everything into range. */
    public void normalize() {
        if (readme == null || readme.isEmpty()) {
            readme = defaultReadme();
        }
        if (sampling == null) {
            sampling = new Sampling();
        }
        if (smoothing == null) {
            smoothing = new Smoothing();
        }
        if (limits == null) {
            limits = new Limits();
        }
        if (domainOptions == null) {
            domainOptions = new DomainOptions();
        }
        if (commands == null) {
            commands = new Commands();
        }
        if (forceLoad == null) {
            forceLoad = new ForceLoad();
        }
        forceLoad.normalize();
        if (redstoneFix == null) {
            redstoneFix = new RedstoneFix();
        }
        redstoneFix.normalize();
        if (actions == null || actions.isEmpty()) {
            actions = createDefaultActions();
        }
        if (actionSlots == null) {
            actionSlots = new ArrayList<>(Collections.nCopies(4, ""));
        }
        while (actionSlots.size() < 4) {
            actionSlots.add("");
        }
        if (actionSlots.size() > 4) {
            actionSlots = new ArrayList<>(actionSlots.subList(0, 4));
        }
        for (int i = 0; i < actionSlots.size(); i++) {
            String slot = actionSlots.get(i);
            if (slot == null) {
                slot = "";
            }
            slot = slot.trim();
            if (slot.length() > ActionCodec.MAX_CODE_LENGTH) {
                slot = "";
            }
            actionSlots.set(i, slot);
        }
        if (actionSlotNames == null) {
            actionSlotNames = new ArrayList<>(Collections.nCopies(4, ""));
        }
        while (actionSlotNames.size() < 4) {
            actionSlotNames.add("");
        }
        if (actionSlotNames.size() > 4) {
            actionSlotNames = new ArrayList<>(actionSlotNames.subList(0, 4));
        }
        for (int i = 0; i < actionSlotNames.size(); i++) {
            String name = actionSlotNames.get(i);
            if (name == null) {
                name = "";
            }
            name = name.trim();
            if (name.length() > 32) {
                name = name.substring(0, 32);
            }
            actionSlotNames.set(i, name);
        }
        activeActionSlot = clampInt(activeActionSlot, -1, 3);

        sampling.windowTicks = clampInt(sampling.windowTicks, 20, 20 * 60 * 10);
        sampling.evaluateEveryTicks = clampInt(sampling.evaluateEveryTicks, 1, sampling.windowTicks);
        if (AggregationMode.byId(sampling.aggregation) == AggregationMode.AVERAGE
            && !"AVERAGE".equalsIgnoreCase(String.valueOf(sampling.aggregation))) {
            sampling.aggregation = "AVERAGE";
        }
        smoothing.halfLifeTicks = clamp(smoothing.halfLifeTicks, 0.0, 12000.0);
        sensitivity = clamp(sensitivity, 0.0, 100.0);

        if (limits.mob == null) {
            limits.mob = new DomainLimit(0.25, 4.0);
        }
        if (limits.block == null) {
            limits.block = new DomainLimit(0.25, 4.0);
        }
        if (limits.world == null) {
            limits.world = new DomainLimit(0.10, 8.0);
        }
        limits.mob.normalize(0.05, 16.0);
        limits.block.normalize(0.05, 16.0);
        limits.world.normalize(0.0, 32.0);

        if (domainOptions.entity == null) {
            domainOptions.entity = new EntityOptions();
        }
        if (domainOptions.block == null) {
            domainOptions.block = new BlockOptions();
        }
        if (domainOptions.world == null) {
            domainOptions.world = new WorldOptions();
        }

        domainOptions.entity.maxTicksPerTick = clampInt(domainOptions.entity.maxTicksPerTick, 1, 8);
        domainOptions.block.maxPassesPerTick = clampInt(domainOptions.block.maxPassesPerTick, 1, 8);
        commands.permissionLevel = clampInt(commands.permissionLevel, 0, 4);

        Map<String, ActionConfig> merged = new LinkedHashMap<>();
        Map<String, ActionConfig> source = actions == null ? Map.of() : actions;
        for (ActionType type : ActionType.ALL) {
            ActionConfig config = source.get(type.id());
            if (config == null) {
                config = createDefaultActions().get(type.id());
            }
            if (config.coefficients == null) {
                config.coefficients = new ActionCoefficients(
                    type.defaultCoefficient(Domain.MOB),
                    type.defaultCoefficient(Domain.BLOCK),
                    type.defaultCoefficient(Domain.WORLD));
            }
            if (config.unit == null || config.unit.isBlank()) {
                config.unit = type.unit();
            }
            if (config._comment == null || config._comment.isBlank()) {
                config._comment = defaultComment(type);
            }
            config.coefficients.mob = clamp(config.coefficients.mob, -50.0, 50.0);
            config.coefficients.block = clamp(config.coefficients.block, -50.0, 50.0);
            config.coefficients.world = clamp(config.coefficients.world, -50.0, 50.0);
            merged.put(type.id(), config);
        }
        actions = merged;

        resolvedCoefficients = new EnumMap<>(ActionType.class);
        resolvedDisabled = EnumSet.noneOf(ActionType.class);
        for (ActionType type : ActionType.ALL) {
            ActionConfig config = actions.get(type.id());
            resolvedCoefficients.put(type, config.coefficients);
            if (!config.enabled) {
                resolvedDisabled.add(type);
            }
        }
        resolvedMin = new double[]{limits.mob.min, limits.block.min, limits.world.min};
        resolvedMax = new double[]{limits.mob.max, limits.block.max, limits.world.max};
    }

    public Map<ActionType, ActionCoefficients> resolvedCoefficients() {
        if (resolvedCoefficients == null) {
            normalize();
        }
        return resolvedCoefficients;
    }

    public Set<ActionType> resolvedDisabledActions() {
        if (resolvedDisabled == null) {
            normalize();
        }
        return resolvedDisabled;
    }

    public double[] minMultipliers() {
        if (resolvedMin == null) {
            normalize();
        }
        return resolvedMin;
    }

    public double[] maxMultipliers() {
        if (resolvedMax == null) {
            normalize();
        }
        return resolvedMax;
    }

    public AggregationMode aggregationMode() {
        return AggregationMode.byId(sampling.aggregation);
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static final class Sampling {
        /** Sliding sampling window, in ticks (20 ticks = 1 s). */
        public int windowTicks = 100;
        /** How often the target multipliers are recomputed, in ticks. */
        public int evaluateEveryTicks = 20;
        /** AVERAGE | SUM | MAX */
        public String aggregation = "AVERAGE";
    }

    public static final class Smoothing {
        /** Half-life of the exponential approach towards the target, in ticks. 0 = instant. */
        public double halfLifeTicks = 40.0;
    }

    public static final class DomainLimit {
        public double min = 0.25;
        public double max = 4.0;

        public DomainLimit() {
        }

        public DomainLimit(double min, double max) {
            this.min = min;
            this.max = max;
        }

        void normalize(double hardMin, double hardMax) {
            min = clamp(min, hardMin, hardMax);
            max = clamp(max, hardMin, hardMax);
            if (max < min) {
                double swap = min;
                min = max;
                max = swap;
            }
        }
    }

    public static final class Limits {
        public DomainLimit mob = new DomainLimit(0.25, 4.0);
        public DomainLimit block = new DomainLimit(0.25, 4.0);
        public DomainLimit world = new DomainLimit(0.10, 8.0);
    }

    public static final class EntityOptions {
        /** Whether players themselves are affected by the mob domain. Off prevents client desync. */
        public boolean affectPlayers = false;
        /** Hard cap on extra entity tick passes per tick. */
        public int maxTicksPerTick = 4;
    }

    public static final class BlockOptions {
        public boolean randomTicks = true;
        public boolean scheduledTicks = true;
        public boolean blockEntities = true;
        /** Hard cap on block tick passes per tick. */
        public int maxPassesPerTick = 4;
    }

    public static final class WorldOptions {
        public boolean dayNight = true;
    }

    public static final class DomainOptions {
        /** Reset to 1.0 when nobody is online. */
        public boolean onlyWhenPlayersOnline = true;
        public EntityOptions entity = new EntityOptions();
        public BlockOptions block = new BlockOptions();
        public WorldOptions world = new WorldOptions();
    }

    public static final class ActionConfig {
        public boolean enabled = true;
        @SerializedName("_comment")
        public String _comment;
        /** Informational unit of the measured rate. */
        public String unit;
        public ActionCoefficients coefficients = new ActionCoefficients();
    }

    public static final class Commands {
        public int permissionLevel = 2;
    }

    /** Advanced force-load settings. Managed chunks are internal bookkeeping, not a UI field. */
    public static final class ForceLoad {
        public static final int MAX_RADIUS = 16;

        public boolean enabled = false;
        public int radiusChunks = 2;
        /** dim|x|z entries we have forced and may release; persisted to survive restarts. */
        public List<String> managed = new ArrayList<>();

        public void normalize() {
            radiusChunks = Math.max(0, Math.min(MAX_RADIUS, radiusChunks));
            if (managed == null) {
                managed = new ArrayList<>();
            }
            managed.removeIf(entry -> entry == null || entry.isBlank());
        }
    }

    /** Advanced redstone repair. NORMAL uses the configured entity list; FORCE_UNIFY uses all entities. */
    public static final class RedstoneFix {
        public enum Mode {
            OFF("不启用"),
            NORMAL("一般修复"),
            FORCE_UNIFY("强制统一");

            private final String label;

            Mode(String label) {
                this.label = label;
            }

            @Override
            public String toString() {
                return label;
            }
        }

        public Mode mode = Mode.OFF;
        /** Entity IDs that use BLOCK steps instead of MOB steps in NORMAL mode. */
        public List<String> entityTypes = new ArrayList<>(List.of(
            "minecraft:hopper_minecart",
            "minecraft:chest_minecart",
            "minecraft:furnace_minecart",
            "minecraft:minecart",
            "minecraft:tnt_minecart",
            "minecraft:item",
            "minecraft:experience_orb",
            "minecraft:villager",
            "minecraft:wandering_trader"));

        public void normalize() {
            if (mode == null) {
                mode = Mode.OFF;
            }
            if (entityTypes == null) {
                entityTypes = new ArrayList<>();
            }
            entityTypes.removeIf(value -> value == null || value.isBlank());
            for (int i = 0; i < entityTypes.size(); i++) {
                String value = entityTypes.get(i).trim();
                if (!value.contains(":")) {
                    value = "minecraft:" + value;
                }
                entityTypes.set(i, value);
            }
        }
    }
}

package com.chronoflux;

import com.chronoflux.config.ChronoConfig;
import com.chronoflux.config.ConfigManager;
import com.chronoflux.core.ActionCodec;
import com.chronoflux.core.ActionType;
import com.chronoflux.core.AggregationMode;
import com.chronoflux.core.Domain;
import com.chronoflux.core.RateAggregator;
import com.chronoflux.core.SlidingWindow;
import com.chronoflux.core.SpeedEngine;
import com.chronoflux.net.SpeedStatePayload;
import com.chronoflux.world.ForcedChunkManager;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.ticks.ScheduledTick;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server-side brain of ChronoFlux.
 *
 * <p>Every server tick it samples each player's behaviour, every configured evaluation
 * interval it turns the measured action rates into target multipliers, and it then feeds
 * integer "steps" to the mixins that scale entity ticks, block ticks and the world clock.
 */
public final class ChronoFluxRuntime {
    private static final double TPS = SpeedEngine.TICKS_PER_SECOND;
    private static final int ACTION_COUNT = ActionType.ALL.length;

    private final ConfigManager configManager;
    private final ForcedChunkManager forcedChunks;
    private final SpeedEngine engine = new SpeedEngine();
    private final Map<UUID, PlayerState> playerStates = new java.util.HashMap<>();
    private final double[] lastRates = new double[ACTION_COUNT];
    private final double[] syntheticRates = new double[ACTION_COUNT];
    private final double[] forced = {Double.NaN, Double.NaN, Double.NaN};
    private final java.util.Set<String> redstoneEntityIds = new java.util.HashSet<>();

    private MinecraftServer server;
    private Thread serverThread;
    private long tick;
    private long lastSyncTick;
    private long syntheticUntilTick = Long.MIN_VALUE;
    private long forcedUntilTick = Long.MIN_VALUE;
    private long currentGameTime;
    private ServerClockManager clockManager;
    private Holder<WorldClock> overworldClock;
    private float appliedClockRate = 1.0F;

    private int entitySteps = 1;
    private int blockSteps = 1;
    private double entityAccumulator;
    private double blockAccumulator;

    public ChronoFluxRuntime(ConfigManager configManager) {
        this.configManager = configManager;
        this.forcedChunks = new ForcedChunkManager(configManager);
    }

    // ------------------------------------------------------------------ lifecycle

    public void onServerStarted(MinecraftServer server) {
        this.server = server;
        this.serverThread = Thread.currentThread();
        this.tick = 0;
        this.lastSyncTick = -10;
        this.entitySteps = 1;
        this.blockSteps = 1;
        this.entityAccumulator = 0.0;
        this.blockAccumulator = 0.0;
        this.currentGameTime = server.overworld().getGameTime();
        this.clockManager = (ServerClockManager) server.overworld().clockManager();
        this.overworldClock = server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK)
            .getOrThrow(WorldClocks.OVERWORLD);
        this.setClockRate(1.0);
        this.engine.reset();
        this.playerStates.clear();
        ChronoFlux.LOGGER.info("[ChronoFlux 时序流] Attached to server (window {} ticks, eval every {} ticks, aggregation {})",
            config().sampling.windowTicks, config().sampling.evaluateEveryTicks, config().aggregationMode());
    }

    public void onServerStopping(MinecraftServer server) {
        this.setClockRate(1.0);
        this.server = null;
        this.serverThread = null;
        this.clockManager = null;
        this.overworldClock = null;
        this.playerStates.clear();
        this.engine.reset();
        this.entitySteps = 1;
        this.blockSteps = 1;
        this.entityAccumulator = 0.0;
        this.blockAccumulator = 0.0;
    }

    public boolean isServerThread() {
        return server != null && Thread.currentThread() == serverThread;
    }

    public ChronoConfig config() {
        return configManager.config();
    }

    public MinecraftServer server() {
        return server;
    }

    public long tick() {
        return tick;
    }

    // ------------------------------------------------------------------ config

    public void reloadConfig() {
        configManager.reload();
        resetAfterConfigChange();
        forcedChunks.refresh(server, config());
        ChronoFlux.LOGGER.info("[ChronoFlux 时序流] Config reloaded (window {}, eval {}, aggregation {})",
            config().sampling.windowTicks, config().sampling.evaluateEveryTicks, config().aggregationMode());
        syncAll();
    }

    /**
     * Applies a config received from an operator's GUI. Saves it to disk, resets the
     * temporal state and refreshes all HUDs. Must be called on the server thread.
     */
    public void applyExternalConfig(ChronoConfig replacement) {
        if (!isServerThread()) {
            ChronoFlux.LOGGER.warn("[ChronoFlux 时序流] Ignored config apply from a non-server thread");
            return;
        }
        configManager.replace(replacement);
        resetAfterConfigChange();
        forcedChunks.refresh(server, config());
        ChronoFlux.LOGGER.info("[ChronoFlux 时序流] Config replaced via GUI (window {}, eval {}, aggregation {})",
            config().sampling.windowTicks, config().sampling.evaluateEveryTicks, config().aggregationMode());
        syncAll();
    }

    private void resetAfterConfigChange() {
        engine.reset();
        entitySteps = 1;
        blockSteps = 1;
        entityAccumulator = 0.0;
        blockAccumulator = 0.0;
        if (server != null) {
            playerStates.clear();
        }
    }

    public void saveConfig() {
        configManager.save();
    }

    // ------------------------------------------------------------------ action presets / 时序码

    /** Exports only the 18 action settings as a compact, checksummed 时序码. */
    public String exportActionCode() {
        ChronoConfig config = config();
        int count = ActionType.ALL.length;
        boolean[] enabled = new boolean[count];
        double[][] coefficients = new double[count][3];
        for (int i = 0; i < count; i++) {
            ActionType type = ActionType.ALL[i];
            ChronoConfig.ActionConfig entry = config.actions.get(type.id());
            enabled[i] = entry != null && entry.enabled;
            if (entry != null) {
                coefficients[i][0] = entry.coefficients.mob;
                coefficients[i][1] = entry.coefficients.block;
                coefficients[i][2] = entry.coefficients.world;
            }
        }
        return ActionCodec.encode(enabled, coefficients);
    }

    /** Replaces the action block from a 时序码, leaving sampling/limits/domains intact. */
    public int importActionCode(String code) {
        ActionCodec.Decoded decoded = ActionCodec.decode(code);
        applyDecodedActions(decoded);
        config().activeActionSlot = -1;
        resetAfterConfigChange();
        configManager.save();
        syncAll();
        broadcastConfig();
        return code.trim().length();
    }

    /** Saves the current action block into one of the four local slots (0-based). */
    public boolean saveActionSlot(int index) {
        if (index < 0 || index >= 4) {
            return false;
        }
        ChronoConfig config = config();
        config.actionSlots.set(index, exportActionCode());
        config.activeActionSlot = index;
        configManager.save();
        broadcastConfig();
        return true;
    }

    /** Loads a saved slot (0-based). Empty slots return false. */
    public boolean saveActionSlot(int index, String name) {
        if (index < 0 || index >= 4) {
            return false;
        }
        if (name != null) {
            String trimmed = name.trim();
            if (trimmed.length() > 32) {
                trimmed = trimmed.substring(0, 32);
            }
            config().actionSlotNames.set(index, trimmed);
        }
        return saveActionSlot(index);
    }

    /** Human-readable slot label, falling back to 配置N for unnamed slots. */
    public String actionSlotLabel(int index) {
        if (index < 0 || index >= 4) {
            return "配置?";
        }
        String name = config().actionSlotNames.get(index);
        if (name == null || name.isBlank()) {
            return "配置" + (index + 1);
        }
        return name.trim();
    }

    public boolean loadActionSlot(int index) {
        if (index < 0 || index >= 4) {
            return false;
        }
        ChronoConfig config = config();
        String code = config.actionSlots.get(index);
        if (code == null || code.isBlank()) {
            return false;
        }
        ActionCodec.Decoded decoded;
        try {
            decoded = ActionCodec.decode(code);
        } catch (RuntimeException e) {
            ChronoFlux.LOGGER.warn("[ChronoFlux 时序流] Slot {} is invalid: {}", index + 1, e.toString());
            return false;
        }
        applyDecodedActions(decoded);
        config.activeActionSlot = index;
        resetAfterConfigChange();
        configManager.save();
        syncAll();
        broadcastConfig();
        return true;
    }

    /** Cycles to the next non-empty slot, starting at slot 1. Returns 1-based slot or -1. */
    public int cycleActionSlot() {
        ChronoConfig config = config();
        int start = config.activeActionSlot;
        for (int offset = 1; offset <= 4; offset++) {
            int index = start < 0 ? offset - 1 : (start + offset) % 4;
            String code = config.actionSlots.get(index);
            if (code != null && !code.isBlank() && loadActionSlot(index)) {
                return index + 1;
            }
        }
        return -1;
    }

    public String actionSlotSummary() {
        ChronoConfig config = config();
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            String code = config.actionSlots.get(i);
            boolean used = code != null && !code.isBlank();
            if (i > 0) {
                builder.append("  ");
            }
            builder.append(i + 1).append(used ? "[已保存]" : "[空]");
            String label = actionSlotLabel(i);
            if (!label.equals("配置" + (i + 1))) {
                builder.append("(").append(label).append(")");
            }
            if (i == config.activeActionSlot) {
                builder.append("<");
            }
        }
        return builder.toString();
    }

    private void applyDecodedActions(ActionCodec.Decoded decoded) {
        ChronoConfig config = config();
        for (int i = 0; i < ActionType.ALL.length; i++) {
            ActionType type = ActionType.ALL[i];
            ChronoConfig.ActionConfig entry = config.actions.get(type.id());
            if (entry == null) {
                continue;
            }
            entry.enabled = decoded.enabled()[i];
            entry.coefficients.mob = decoded.coefficients()[i][0];
            entry.coefficients.block = decoded.coefficients()[i][1];
            entry.coefficients.world = decoded.coefficients()[i][2];
        }
        config.normalize();
    }

    private void broadcastConfig() {
        if (server != null) {
            com.chronoflux.net.ConfigServerNetworking.broadcast(server, "", false);
        }
    }

    public void setEnabled(boolean enabled) {
        config().enabled = enabled;
        saveConfig();
        if (!enabled) {
            engine.reset();
        }
    }

    // ------------------------------------------------------------------ per-tick sampling

    public void onEndServerTick(MinecraftServer tickingServer) {
        if (tickingServer != server) {
            return;
        }
        tick++;

        samplePlayers();

        ChronoConfig config = config();
        int interval = Math.max(1, config.sampling.evaluateEveryTicks);
        if (tick % interval == 0) {
            evaluate(config);
        }

        engine.smooth(config.smoothing.halfLifeTicks);
        updateSteps(config);
        updateClock(config);
        expireOverrides();

        if (tick - lastSyncTick >= 10) {
            lastSyncTick = tick;
            syncAll();
        }
        if (tick % 100 == 0) {
            forcedChunks.refresh(tickingServer, config);
        }
    }

    private void samplePlayers() {
        ChronoConfig config = config();
        List<ServerPlayer> online = server.getPlayerList().getPlayers();
        Set<UUID> seen = new HashSet<>(online.size() * 2);
        for (ServerPlayer player : online) {
            UUID uuid = player.getUUID();
            seen.add(uuid);
            PlayerState state = playerStates.get(uuid);
            if (state == null) {
                state = new PlayerState(config.sampling.windowTicks);
                playerStates.put(uuid, state);
            }
            state.sample(player, tick);
        }
        playerStates.keySet().removeIf(uuid -> !seen.contains(uuid));
    }

    private void evaluate(ChronoConfig config) {
        List<SlidingWindow> windows = new ArrayList<>(playerStates.size());
        for (PlayerState state : playerStates.values()) {
            windows.add(state.window);
        }
        AggregationMode mode = config.aggregationMode();
        double[] rates = RateAggregator.aggregate(windows, ACTION_COUNT, mode, TPS);
        if (tick <= syntheticUntilTick) {
            for (int a = 0; a < ACTION_COUNT; a++) {
                rates[a] += syntheticRates[a];
            }
        }
        System.arraycopy(rates, 0, lastRates, 0, ACTION_COUNT);

        boolean active = config.enabled
            && (!config.domainOptions.onlyWhenPlayersOnline || hasPlayers());
        engine.evaluate(rates,
            config.resolvedCoefficients(),
            config.resolvedDisabledActions(),
            config.minMultipliers(),
            config.maxMultipliers(),
            config.sensitivity,
            active);

        if (config.debug) {
            StringBuilder line = new StringBuilder();
            line.append(String.format("[ChronoFlux 时序流] tick %d | mob %.3f block %.3f world %.3f |", tick,
                engine.target(Domain.MOB), engine.target(Domain.BLOCK), engine.target(Domain.WORLD)));
            for (ActionType action : ActionType.ALL) {
                if (rates[action.ordinal()] > 1.0e-3) {
                    line.append(String.format(" %s=%.2f/s", action.id(), rates[action.ordinal()]));
                }
            }
            ChronoFlux.LOGGER.info(line.toString());
        }
    }

    private boolean hasPlayers() {
        return server != null && !server.getPlayerList().getPlayers().isEmpty();
    }

    private void updateSteps(ChronoConfig config) {
        double mobMultiplier = effectiveMultiplier(Domain.MOB);
        entityAccumulator += mobMultiplier;
        double mobFloor = Math.floor(entityAccumulator);
        int mobCap = config.domainOptions.entity.maxTicksPerTick;
        entitySteps = (int) Math.max(0L, Math.min((long) mobFloor, mobCap));
        entityAccumulator -= mobFloor;

        double blockMultiplier = effectiveMultiplier(Domain.BLOCK);
        blockAccumulator += blockMultiplier;
        double blockFloor = Math.floor(blockAccumulator);
        int blockCap = config.domainOptions.block.maxPassesPerTick;
        blockSteps = (int) Math.max(0L, Math.min((long) blockFloor, blockCap));
        blockAccumulator -= blockFloor;
    }

    private void expireOverrides() {
        if (forcedUntilTick != Long.MIN_VALUE && tick > forcedUntilTick) {
            forced[0] = Double.NaN;
            forced[1] = Double.NaN;
            forced[2] = Double.NaN;
            forcedUntilTick = Long.MIN_VALUE;
        }
        if (syntheticUntilTick != Long.MIN_VALUE && tick > syntheticUntilTick) {
            java.util.Arrays.fill(syntheticRates, 0.0);
            syntheticUntilTick = Long.MIN_VALUE;
        }
    }

    // ------------------------------------------------------------------ effective values

    public double effectiveMultiplier(Domain domain) {
        ChronoConfig config = config();
        if (!config.enabled) {
            return 1.0;
        }
        int index = domain.ordinal();
        if (!Double.isNaN(forced[index]) && tick <= forcedUntilTick) {
            return forced[index];
        }
        if (config.domainOptions.onlyWhenPlayersOnline && !hasPlayers()) {
            return 1.0;
        }
        return engine.current(domain);
    }

    public int entitySteps() {
        return entitySteps;
    }

    /** Steps for this entity; redstone repair moves selected entity types to the BLOCK domain. */
    public int entitySteps(Entity entity) {
        return redstoneFixApplies(entity) ? blockSteps : entitySteps;
    }

    public boolean redstoneFixApplies(Entity entity) {
        if (!config().enabled || config().redstoneFix.mode == ChronoConfig.RedstoneFix.Mode.OFF) {
            return false;
        }
        if (entity instanceof Player) {
            return false;
        }
        if (config().redstoneFix.mode == ChronoConfig.RedstoneFix.Mode.FORCE_UNIFY) {
            return true;
        }
        return redstoneEntityIds.contains(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
    }

    private void rebuildRedstoneEntityIds() {
        redstoneEntityIds.clear();
        for (String value : config().redstoneFix.entityTypes) {
            String normalized = value.trim();
            if (!normalized.contains(":")) {
                normalized = "minecraft:" + normalized;
            }
            redstoneEntityIds.add(normalized);
        }
    }

    public void setRedstoneFixMode(ChronoConfig.RedstoneFix.Mode mode) {
        config().redstoneFix.mode = mode;
        configManager.save();
        rebuildRedstoneEntityIds();
    }

    public void setRedstoneFixEntityTypes(java.util.List<String> entityTypes) {
        config().redstoneFix.entityTypes = new java.util.ArrayList<>(entityTypes);
        config().redstoneFix.normalize();
        configManager.save();
        rebuildRedstoneEntityIds();
    }

    /** Whether the MOB domain may skip or repeat this entity's tick. */
    public boolean shouldScaleEntity(Entity entity) {
        if (!isServerThread() || !config().enabled) {
            return false;
        }
        if (!config().domainOptions.entity.affectPlayers) {
            if (entity instanceof Player) {
                return false;
            }
            // Do not freeze or double-tick a vehicle carrying a player: the passenger's
            // tickRiding is part of the vehicle tick, and skipping it would break riding.
            for (Entity passenger : entity.getPassengers()) {
                if (passenger instanceof Player) {
                    return false;
                }
            }
        }
        return true;
    }

    public int randomTickSteps() {
        return config().domainOptions.block.randomTicks ? blockSteps : 1;
    }

    public int blockEntitySteps() {
        return config().domainOptions.block.blockEntities ? blockSteps : 1;
    }

    public double scheduledTickMultiplier() {
        return config().domainOptions.block.scheduledTicks ? effectiveMultiplier(Domain.BLOCK) : 1.0;
    }

    public long currentGameTime() {
        return currentGameTime;
    }

    public void setCurrentGameTime(long time) {
        if (time > 0) {
            this.currentGameTime = time;
        }
    }

    private void updateClock(ChronoConfig config) {
        boolean active = config.enabled
            && config.domainOptions.world.dayNight
            && (!config.domainOptions.onlyWhenPlayersOnline || hasPlayers());
        double desired = active ? effectiveMultiplier(Domain.WORLD) : 1.0;
        if (Math.abs(desired - appliedClockRate) > 0.001) {
            setClockRate(desired);
        }
    }

    private void setClockRate(double rate) {
        if (clockManager == null || overworldClock == null) {
            return;
        }
        clockManager.setRate(overworldClock, (float) rate);
        appliedClockRate = (float) rate;
        if (server != null) {
            server.getPlayerList().broadcastAll(clockManager.createFullSyncPacket());
        }
    }

    /** Scales the delay of a freshly scheduled block/fluid tick so redstone and fluids follow the block domain. */
    public <T> ScheduledTick<T> scaleScheduledTick(ScheduledTick<T> orderedTick) {
        if (!isServerThread()) {
            return orderedTick;
        }
        ChronoConfig config = config();
        if (!config.domainOptions.block.scheduledTicks) {
            return orderedTick;
        }
        double multiplier = effectiveMultiplier(Domain.BLOCK);
        if (multiplier == 1.0) {
            return orderedTick;
        }
        long now = currentGameTime;
        if (now <= 0L) {
            return orderedTick;
        }
        long delay = orderedTick.triggerTick() - now;
        if (delay <= 0L) {
            return orderedTick;
        }
        long scaled = Math.max(1L, Math.round(delay / multiplier));
        scaled = Math.min(scaled, delay * 64L);
        if (scaled == delay) {
            return orderedTick;
        }
        return new ScheduledTick<>(orderedTick.type(), orderedTick.pos(), now + scaled,
            orderedTick.priority(), orderedTick.subTickOrder());
    }

    // ------------------------------------------------------------------ recording

    /** Records one observed player action for the current sampling tick. */
    public void record(ServerPlayer player, ActionType action, double amount) {
        if (server == null || !isServerThread() || amount <= 0.0) {
            return;
        }
        PlayerState state = playerStates.get(player.getUUID());
        if (state == null) {
            state = new PlayerState(config().sampling.windowTicks);
            playerStates.put(player.getUUID(), state);
        }
        state.pending[action.ordinal()] += amount;
    }

    public void onPlayerJoin(ServerPlayer player) {
        if (server == null) {
            return;
        }
        playerStates.putIfAbsent(player.getUUID(), new PlayerState(config().sampling.windowTicks));
        forcedChunks.refresh(server, config());
        syncTo(player);
    }

    public ForcedChunkManager forcedChunks() {
        return forcedChunks;
    }

    public void setForceLoadEnabled(boolean enabled) {
        config().forceLoad.enabled = enabled;
        configManager.save();
        forcedChunks.refresh(server, config());
    }

    public void setForceLoadRadius(int radius) {
        config().forceLoad.radiusChunks = Math.max(0, Math.min(ChronoConfig.ForceLoad.MAX_RADIUS, radius));
        configManager.save();
        forcedChunks.refresh(server, config());
    }

    // ------------------------------------------------------------------ debug controls

    public void simulate(ActionType action, double ratePerSecond, int seconds) {
        syntheticRates[action.ordinal()] = ratePerSecond;
        syntheticUntilTick = tick + Math.max(1, seconds) * 20L;
    }

    public void clearSimulation() {
        java.util.Arrays.fill(syntheticRates, 0.0);
        syntheticUntilTick = Long.MIN_VALUE;
    }

    public void force(Domain domain, double multiplier, int seconds) {
        forced[domain.ordinal()] = multiplier;
        forcedUntilTick = tick + Math.max(1, seconds) * 20L;
    }

    public void clearForced() {
        forced[0] = Double.NaN;
        forced[1] = Double.NaN;
        forced[2] = Double.NaN;
        forcedUntilTick = Long.MIN_VALUE;
    }

    public boolean isForced(Domain domain) {
        return !Double.isNaN(forced[domain.ordinal()]) && tick <= forcedUntilTick;
    }

    public double[] lastRates() {
        return lastRates;
    }

    public SpeedEngine engine() {
        return engine;
    }

    // ------------------------------------------------------------------ client sync

    private void syncAll() {
        if (server == null) {
            return;
        }
        SpeedStatePayload payload = buildPayload();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (ServerPlayNetworking.canSend(player, SpeedStatePayload.ID)) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }

    public void syncTo(ServerPlayer player) {
        if (player != null && ServerPlayNetworking.canSend(player, SpeedStatePayload.ID)) {
            ServerPlayNetworking.send(player, buildPayload());
        }
    }

    private SpeedStatePayload buildPayload() {
        ChronoConfig config = config();
        double mob = effectiveMultiplier(Domain.MOB);
        double block = effectiveMultiplier(Domain.BLOCK);
        double world = effectiveMultiplier(Domain.WORLD);
        return new SpeedStatePayload(
            (float) mob,
            (float) block,
            (float) world,
            (float) engine.target(Domain.MOB),
            (float) engine.target(Domain.BLOCK),
            (float) engine.target(Domain.WORLD),
            config.enabled,
            hasPlayers() && config.enabled);
    }

    // ------------------------------------------------------------------ player state

    private final class PlayerState {
        private final SlidingWindow window;
        private final double[] pending = new double[ACTION_COUNT];
        private final double[] scratch = new double[ACTION_COUNT];
        private Vec3 lastPos;
        private boolean lastOnGround;
        private boolean lastSleeping;
        private ServerLevel lastWorld;

        private PlayerState(int windowTicks) {
            this.window = new SlidingWindow(windowTicks, ACTION_COUNT);
        }

        private void sample(ServerPlayer player, long currentTick) {
            java.util.Arrays.fill(scratch, 0.0);

            boolean canAct = !player.isSpectator() && player.isAlive();
            if (canAct) {
                Vec3 pos = player.position();
                if (lastWorld == player.level() && lastPos != null) {
                    double dx = pos.x - lastPos.x;
                    double dz = pos.z - lastPos.z;
                    double distance = Math.sqrt(dx * dx + dz * dz);
                    if (distance > 1.0e-4 && distance < 8.0) {
                        scratch[ActionType.MOVE.ordinal()] += distance;
                        if (player.isSprinting()) {
                            scratch[ActionType.SPRINT.ordinal()] += distance;
                        }
                    }
                    if (lastOnGround && !player.onGround() && pos.y > lastPos.y + 0.05) {
                        scratch[ActionType.JUMP.ordinal()] += 1.0;
                    }
                }
                if (player.isShiftKeyDown()) {
                    scratch[ActionType.SNEAK.ordinal()] += 1.0 / TPS;
                }
                if (player.isSleeping() && !lastSleeping) {
                    scratch[ActionType.SLEEP.ordinal()] += 1.0;
                }
                lastPos = pos;
                lastOnGround = player.onGround();
                lastSleeping = player.isSleeping();
                lastWorld = player.level();
            }

            boolean hadActivity = false;
            for (int a = 0; a < ACTION_COUNT; a++) {
                double value = scratch[a] + pending[a];
                scratch[a] = value;
                pending[a] = 0.0;
                if (a != ActionType.IDLE.ordinal() && value > 0.0) {
                    hadActivity = true;
                }
            }
            if (!hadActivity) {
                scratch[ActionType.IDLE.ordinal()] += 1.0 / TPS;
            }
            window.record(currentTick, scratch);
        }
    }
}

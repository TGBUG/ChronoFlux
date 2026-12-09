package com.chronoflux.world;

import com.chronoflux.ChronoFlux;
import com.chronoflux.config.ChronoConfig;
import com.chronoflux.config.ConfigManager;
import com.chronoflux.core.ChunkArea;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Advanced force-load manager. It owns only the chunks it actually forced; chunks already
 * forced by /forceload or another mod are left alone.
 */
public final class ForcedChunkManager {
    private final ConfigManager configManager;
    private final Map<ResourceKey<Level>, Set<Long>> managed = new HashMap<>();
    private boolean loadedFromConfig;

    public ForcedChunkManager(ConfigManager configManager) {
        this.configManager = configManager;
    }

    public synchronized void refresh(MinecraftServer server, ChronoConfig config) {
        if (server == null || config == null) {
            return;
        }
        if (!loadedFromConfig) {
            loadManaged(config);
            loadedFromConfig = true;
        }
        if (!config.forceLoad.enabled) {
            releaseAll(server, config);
            return;
        }

        Map<ResourceKey<Level>, Set<Long>> desired = desiredChunks(server, config.forceLoad.radiusChunks);
        boolean changed = false;

        // Release no-longer-desired chunks we own.
        for (Map.Entry<ResourceKey<Level>, Set<Long>> entry : new ArrayList<>(managed.entrySet())) {
            ResourceKey<Level> dimension = entry.getKey();
            ServerLevel level = server.getLevel(dimension);
            Set<Long> wanted = desired.getOrDefault(dimension, Set.of());
            for (Long packed : new ArrayList<>(entry.getValue())) {
                if (wanted.contains(packed)) {
                    continue;
                }
                if (level != null) {
                    level.setChunkForced(ChunkArea.unpackX(packed), ChunkArea.unpackZ(packed), false);
                }
                entry.getValue().remove(packed);
                changed = true;
            }
            if (entry.getValue().isEmpty()) {
                managed.remove(dimension);
            }
        }

        // Add new desired chunks, but never claim a chunk that was already forced elsewhere.
        for (Map.Entry<ResourceKey<Level>, Set<Long>> entry : desired.entrySet()) {
            ServerLevel level = server.getLevel(entry.getKey());
            if (level == null) {
                continue;
            }
            Set<Long> owned = managed.computeIfAbsent(entry.getKey(), key -> new HashSet<>());
            for (Long packed : entry.getValue()) {
                if (owned.contains(packed)) {
                    continue;
                }
                int x = ChunkArea.unpackX(packed);
                int z = ChunkArea.unpackZ(packed);
                if (level.getForceLoadedChunks().contains(ChunkPos.pack(x, z))) {
                    continue;
                }
                if (level.setChunkForced(x, z, true)) {
                    owned.add(packed);
                    changed = true;
                }
            }
        }

        if (changed || !flatten().equals(config.forceLoad.managed)) {
            persist(config);
        }
        if (changed) {
            int desiredCount = desired.values().stream().mapToInt(Set::size).sum();
            ChronoFlux.LOGGER.info("[ChronoFlux 时序流] Force-load: managed {} chunk(s), desired {} chunk(s), {} dimension(s), radius {}",
                totalManaged(), desiredCount, managed.size(), config.forceLoad.radiusChunks);
        }
    }

    public synchronized void shutdown(MinecraftServer server, ChronoConfig config) {
        if (server == null) {
            return;
        }
        releaseAll(server, config);
    }

    public synchronized int totalManaged() {
        int total = 0;
        for (Set<Long> chunks : managed.values()) {
            total += chunks.size();
        }
        return total;
    }

    public synchronized String summary() {
        return totalManaged() + " chunk(s) / " + managed.size() + " dimension(s)";
    }

    private Map<ResourceKey<Level>, Set<Long>> desiredChunks(MinecraftServer server, int radius) {
        Map<ResourceKey<Level>, Set<Long>> desired = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            BlockPos respawn = null;
            ResourceKey<Level> dimension = null;
            ServerPlayer.RespawnConfig respawnConfig = player.getRespawnConfig();
            if (respawnConfig != null && respawnConfig.respawnData() != null) {
                respawn = respawnConfig.respawnData().pos();
                dimension = respawnConfig.respawnData().dimension();
            }
            if (respawn == null || dimension == null) {
                ServerLevel overworld = server.overworld();
                var spawnData = overworld.getRespawnData();
                respawn = spawnData.pos();
                dimension = spawnData.dimension();
            }
            ServerLevel level = server.getLevel(dimension);
            if (level == null) {
                continue;
            }
            int centerX = respawn.getX() >> 4;
            int centerZ = respawn.getZ() >> 4;
            Set<Long> chunks = desired.computeIfAbsent(dimension, key -> new HashSet<>());
            for (Long packed : ChunkArea.circle(centerX, centerZ, radius)) {
                chunks.add(packed);
            }
        }
        return desired;
    }

    private void releaseAll(MinecraftServer server, ChronoConfig config) {
        boolean changed = false;
        for (Map.Entry<ResourceKey<Level>, Set<Long>> entry : new ArrayList<>(managed.entrySet())) {
            ServerLevel level = server.getLevel(entry.getKey());
            for (Long packed : entry.getValue()) {
                if (level != null) {
                    level.setChunkForced(ChunkArea.unpackX(packed), ChunkArea.unpackZ(packed), false);
                }
                changed = true;
            }
        }
        managed.clear();
        if (changed) {
            persist(config);
            ChronoFlux.LOGGER.info("[ChronoFlux 时序流] Force-load released");
        }
    }

    private void loadManaged(ChronoConfig config) {
        managed.clear();
        for (String raw : config.forceLoad.managed) {
            Parsed parsed = parse(raw);
            if (parsed == null) {
                continue;
            }
            managed.computeIfAbsent(parsed.dimension, key -> new HashSet<>())
                .add(ChunkArea.pack(parsed.x, parsed.z));
        }
    }

    private List<String> flatten() {
        List<String> flat = new ArrayList<>();
        managed.forEach((dimension, chunks) -> {
            String dim = dimension.identifier().toString();
            for (Long packed : chunks) {
                flat.add(dim + "|" + ChunkArea.unpackX(packed) + "|" + ChunkArea.unpackZ(packed));
            }
        });
        flat.sort(String::compareTo);
        return flat;
    }

    private void persist(ChronoConfig config) {
        config.forceLoad.managed = flatten();
        configManager.save();
    }

    private Parsed parse(String raw) {
        if (raw == null) {
            return null;
        }
        String[] parts = raw.split("\\|");
        if (parts.length != 3) {
            return null;
        }
        try {
            ResourceKey<Level> dimension = ResourceKey.create(
                net.minecraft.core.registries.Registries.DIMENSION,
                net.minecraft.resources.Identifier.tryParse(parts[0]));
            return new Parsed(dimension, Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        } catch (RuntimeException e) {
            ChronoFlux.LOGGER.warn("[ChronoFlux 时序流] Ignoring invalid managed chunk entry {}", raw);
            return null;
        }
    }

    private record Parsed(ResourceKey<Level> dimension, int x, int z) {
    }
}

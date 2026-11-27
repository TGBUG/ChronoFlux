package com.chronoflux.config;

import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loads, saves and hot-reloads the ChronoFlux configuration. */
public final class ConfigManager {
    private final Path path;
    private final Logger logger;
    private ChronoConfig config;

    public ConfigManager(Path path, Logger logger) {
        this.path = path;
        this.logger = logger;
        this.config = new ChronoConfig();
        this.config.normalize();
    }

    public Path path() {
        return path;
    }

    public ChronoConfig config() {
        return config;
    }

    /** Loads the file, or writes a complete default file when it does not exist. */
    public void loadOrCreate() {
        if (Files.isRegularFile(path)) {
            load();
            return;
        }
        config = new ChronoConfig();
        config.normalize();
        save();
        logger.info("[ChronoFlux 时序流] Created default config at {}", path.toAbsolutePath());
    }

    /** Reloads from disk, keeping the current in-memory config on error. */
    public void load() {
        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            config = ConfigJson.fromJson(json);
            logger.info("[ChronoFlux 时序流] Loaded config from {}", path.toAbsolutePath());
        } catch (IOException e) {
            logger.error("[ChronoFlux 时序流] Could not read config file {}: {}", path.toAbsolutePath(), e.toString());
        } catch (RuntimeException e) {
            logger.error("[ChronoFlux 时序流] Invalid config file {}: {}", path.toAbsolutePath(), e.toString());
        }
    }

    public void reload() {
        load();
    }

    /** Replaces the in-memory config (normalized) and persists it. */
    public void replace(ChronoConfig replacement) {
        if (replacement == null) {
            throw new IllegalArgumentException("replacement config is null");
        }
        replacement.normalize();
        this.config = replacement;
        save();
    }

    public String serialize() {
        return ConfigJson.toJson(config);
    }

    public ChronoConfig parse(String json) {
        return ConfigJson.fromJson(json);
    }

    public void save() {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, ConfigJson.toJson(config), StandardCharsets.UTF_8);
        } catch (IOException e) {
            logger.error("[ChronoFlux 时序流] Could not write config file {}: {}", path.toAbsolutePath(), e.toString());
        }
    }
}

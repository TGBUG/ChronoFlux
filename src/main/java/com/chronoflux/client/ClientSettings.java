package com.chronoflux.client;

import com.chronoflux.ChronoFlux;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loads and persists the client-only HUD settings. */
public final class ClientSettings {
    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .setLenient()
        .create();

    private static ClientConfig config = new ClientConfig();
    private static Path path;

    private ClientSettings() {
    }

    public static void load() {
        path = FabricLoader.getInstance().getConfigDir().resolve("chronoflux-client.json");
        if (!Files.isRegularFile(path)) {
            config = new ClientConfig();
            config.normalize();
            save();
            ChronoFlux.LOGGER.info("[ChronoFlux 时序流] Created default client config at {}", path.toAbsolutePath());
            return;
        }
        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            ClientConfig parsed = GSON.fromJson(json, ClientConfig.class);
            config = parsed != null ? parsed : new ClientConfig();
            config.normalize();
        } catch (IOException | RuntimeException e) {
            ChronoFlux.LOGGER.error("[ChronoFlux 时序流] Could not load client config {}: {}", path.toAbsolutePath(), e.toString());
            config = new ClientConfig();
            config.normalize();
        }
    }

    public static ClientConfig config() {
        return config;
    }

    public static ClientConfig copy() {
        String json = GSON.toJson(config);
        ClientConfig copy = GSON.fromJson(json, ClientConfig.class);
        if (copy == null) {
            copy = new ClientConfig();
        }
        copy.normalize();
        return copy;
    }

    public static void replace(ClientConfig replacement) {
        if (replacement == null) {
            return;
        }
        replacement.normalize();
        config = replacement;
        save();
    }

    public static void toggleHud() {
        config.hudEnabled = !config.hudEnabled;
        save();
    }

    public static void save() {
        if (path == null) {
            path = FabricLoader.getInstance().getConfigDir().resolve("chronoflux-client.json");
        }
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(config), StandardCharsets.UTF_8);
        } catch (IOException e) {
            ChronoFlux.LOGGER.error("[ChronoFlux 时序流] Could not write client config {}: {}", path.toAbsolutePath(), e.toString());
        }
    }
}

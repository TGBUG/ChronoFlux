package com.chronoflux.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** Shared JSON (de)serialization for the on-disk and network config formats. */
public final class ConfigJson {
    private static final int MAX_CHARS = 262144;

    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .setLenient()
        .create();

    private ConfigJson() {
    }

    public static String toJson(ChronoConfig config) {
        return GSON.toJson(config);
    }

    public static ChronoConfig fromJson(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Config JSON is empty");
        }
        if (json.length() > MAX_CHARS) {
            throw new IllegalArgumentException("Config JSON is too large (" + json.length() + " chars)");
        }
        ChronoConfig config = GSON.fromJson(json, ChronoConfig.class);
        if (config == null) {
            throw new IllegalArgumentException("Config JSON did not contain an object");
        }
        config.normalize();
        return config;
    }

    public static ChronoConfig copy(ChronoConfig config) {
        return fromJson(toJson(config));
    }
}

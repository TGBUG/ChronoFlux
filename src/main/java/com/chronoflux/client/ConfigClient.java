package com.chronoflux.client;

import com.chronoflux.config.ChronoConfig;
import com.chronoflux.config.ConfigJson;
import com.chronoflux.net.ConfigRequestPayload;
import com.chronoflux.net.ConfigSavePayload;
import com.chronoflux.net.ConfigSyncPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Client half of the OP config sync. */
public final class ConfigClient {
    private static Screen pendingParent;

    private ConfigClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ConfigSyncPayload.ID, (payload, context) ->
            context.client().execute(() -> handle(payload)));
    }

    public static void request(Screen parent) {
        pendingParent = parent;
        ClientPlayNetworking.send(new ConfigRequestPayload());
    }

    public static void cancelPending() {
        pendingParent = null;
    }

    public static void sendSave(ChronoConfig config) {
        ClientPlayNetworking.send(new ConfigSavePayload(ConfigJson.toJson(config)));
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.inGameHud != null) {
            client.inGameHud.setOverlayMessage(Text.translatable("chronoflux.config.saving"), false);
        }
    }

    private static void handle(ConfigSyncPayload payload) {
        MinecraftClient client = MinecraftClient.getInstance();
        Screen parent = pendingParent;
        pendingParent = null;

        ChronoConfig serverConfig;
        try {
            serverConfig = ConfigJson.fromJson(payload.json());
        } catch (RuntimeException e) {
            if (parent != null) {
                client.setScreen(new MessageScreen(parent,
                    Text.translatable("chronoflux.config.invalid", e.getMessage()), 0xFF7777));
            }
            return;
        }

        if (parent != null) {
            if (payload.error()) {
                client.setScreen(new MessageScreen(parent, Text.literal(payload.message()), 0xFF7777));
            } else {
                client.setScreen(ChronoFluxConfigScreens.fromServer(parent, serverConfig, payload.canEdit()));
            }
            return;
        }

        if (!payload.message().isEmpty() && client.player != null) {
            if ("saved".equals(payload.message())) {
                client.inGameHud.setOverlayMessage(Text.translatable("chronoflux.config.saved"), false);
            } else {
                client.player.sendMessage(Text.literal("[ChronoFlux 时序流] " + payload.message()).formatted(Formatting.RED), false);
            }
        }
    }
}

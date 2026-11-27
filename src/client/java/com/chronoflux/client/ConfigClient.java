package com.chronoflux.client;

import com.chronoflux.config.ChronoConfig;
import com.chronoflux.config.ConfigJson;
import com.chronoflux.net.ConfigRequestPayload;
import com.chronoflux.net.ConfigSavePayload;
import com.chronoflux.net.ConfigSyncPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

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
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.gui != null) {
            client.gui.hud.setOverlayMessage(Component.translatable("chronoflux.config.saving"), false);
        }
    }

    private static void handle(ConfigSyncPayload payload) {
        Minecraft client = Minecraft.getInstance();
        Screen parent = pendingParent;
        pendingParent = null;

        ChronoConfig serverConfig;
        try {
            serverConfig = ConfigJson.fromJson(payload.json());
        } catch (RuntimeException e) {
            if (parent != null) {
                client.setScreenAndShow(new MessageScreen(parent,
                    Component.translatable("chronoflux.config.invalid", e.getMessage()), 0xFF7777));
            }
            return;
        }

        if (parent != null) {
            if (payload.error()) {
                client.setScreenAndShow(new MessageScreen(parent, Component.literal(payload.message()), 0xFF7777));
            } else {
                client.setScreenAndShow(ChronoFluxConfigScreens.fromServer(parent, serverConfig, payload.canEdit()));
            }
            return;
        }

        if (!payload.message().isEmpty() && client.player != null) {
            if ("saved".equals(payload.message())) {
                client.gui.hud.setOverlayMessage(Component.translatable("chronoflux.config.saved"), false);
            } else {
                client.player.sendSystemMessage(Component.literal("[ChronoFlux 时序流] " + payload.message()).withStyle(ChatFormatting.RED));
            }
        }
    }
}

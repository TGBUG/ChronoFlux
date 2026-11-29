package com.chronoflux.client;

import com.chronoflux.config.ChronoConfig;
import com.chronoflux.config.ConfigJson;
import com.chronoflux.net.ConfigRequestPayload;
import com.chronoflux.net.ConfigSavePayload;
import com.chronoflux.net.ConfigSyncPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

/** Client half of the OP config sync. */
public final class ConfigClient {
    private static Screen pendingParent;

    private ConfigClient() {
    }

    public static void handlePayload(ConfigSyncPayload payload) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> handle(payload));
    }

    public static void request(Screen parent) {
        pendingParent = parent;
        PacketDistributor.sendToServer(new ConfigRequestPayload());
    }

    public static void cancelPending() {
        pendingParent = null;
    }

    public static boolean isPending() {
        return pendingParent != null;
    }

    public static void sendSave(ChronoConfig config) {
        PacketDistributor.sendToServer(new ConfigSavePayload(ConfigJson.toJson(config)));
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.gui != null) {
            client.gui.setOverlayMessage(Component.translatable("chronoflux.config.saving"), false);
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
                client.setScreen(new MessageScreen(parent,
                    Component.translatable("chronoflux.config.invalid", e.getMessage()), 0xFF7777));
            }
            return;
        }

        if (parent != null) {
            if (payload.error()) {
                client.setScreen(new MessageScreen(parent, Component.literal(payload.message()), 0xFF7777));
            } else {
                client.setScreen(ChronoFluxConfigScreens.fromServer(parent, serverConfig, payload.canEdit()));
            }
            return;
        }

        if (!payload.message().isEmpty() && client.player != null) {
            if ("saved".equals(payload.message())) {
                client.gui.setOverlayMessage(Component.translatable("chronoflux.config.saved"), false);
            } else {
                client.player.sendSystemMessage(Component.literal("[ChronoFlux 时序流] " + payload.message()).withStyle(ChatFormatting.RED));
            }
        }
    }
}

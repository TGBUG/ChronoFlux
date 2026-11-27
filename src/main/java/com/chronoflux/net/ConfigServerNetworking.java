package com.chronoflux.net;

import com.chronoflux.ChronoFlux;
import com.chronoflux.ChronoFluxRuntime;
import com.chronoflux.config.ChronoConfig;
import com.chronoflux.config.ConfigJson;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/** Server side of the optional YACL config sync (also usable without YACL). */
public final class ConfigServerNetworking {
    private ConfigServerNetworking() {
    }

    public static void registerTypes() {
        ConfigRequestPayload.registerType();
        ConfigSavePayload.registerType();
        ConfigSyncPayload.registerType();
    }

    public static void registerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(ConfigRequestPayload.ID, (payload, context) ->
            sendCurrent(context.player(), "", false));

        ServerPlayNetworking.registerGlobalReceiver(ConfigSavePayload.ID, (payload, context) ->
            handleSave(context.player(), payload.json()));
    }

    private static void handleSave(ServerPlayerEntity player, String json) {
        ChronoFluxRuntime runtime = ChronoFlux.runtime();
        if (runtime == null) {
            sendCurrent(player, "ChronoFlux 时序流 is not available on this server.", true);
            return;
        }
        ChronoConfig current = runtime.config();
        if (!player.hasPermissionLevel(current.commands.permissionLevel)) {
            sendCurrent(player, "You do not have permission to change the ChronoFlux 时序流 config.", true);
            return;
        }
        try {
            ChronoConfig incoming = ConfigJson.fromJson(json);
            runtime.applyExternalConfig(incoming);
            // Everyone gets the fresh config (and HUD state); only the sender gets a toast.
            broadcast(player.getServer(), "", false);
            sendCurrent(player, "saved", false);
            ChronoFlux.LOGGER.info("[ChronoFlux 时序流] {} updated the config via the GUI", player.getName().getString());
        } catch (RuntimeException e) {
            ChronoFlux.LOGGER.warn("[ChronoFlux 时序流] Rejected config from {}: {}", player.getName().getString(), e.toString());
            sendCurrent(player, "Invalid config: " + e.getMessage(), true);
        }
    }

    public static void sendCurrent(ServerPlayerEntity player, String message, boolean error) {
        if (player == null || !ServerPlayNetworking.canSend(player, ConfigSyncPayload.ID)) {
            return;
        }
        ChronoConfig config = ChronoFlux.runtime() != null
            ? ChronoFlux.runtime().config()
            : ChronoFlux.configManager().config();
        boolean canEdit = player.hasPermissionLevel(config.commands.permissionLevel);
        String safeMessage = message == null ? "" : message;
        if (safeMessage.length() > ConfigSyncPayload.MAX_MESSAGE_LENGTH) {
            safeMessage = safeMessage.substring(0, ConfigSyncPayload.MAX_MESSAGE_LENGTH);
        }
        ServerPlayNetworking.send(player, new ConfigSyncPayload(
            ConfigJson.toJson(config), canEdit, error, safeMessage));
    }

    public static void broadcast(MinecraftServer server, String message, boolean error) {
        if (server == null) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            sendCurrent(player, message, error);
        }
    }
}

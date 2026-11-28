package com.chronoflux.net;

import com.chronoflux.ChronoFlux;
import com.chronoflux.ChronoFluxRuntime;
import com.chronoflux.config.ChronoConfig;
import com.chronoflux.config.ConfigJson;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Server side of the optional YACL config sync (also usable without YACL). */
public final class ConfigServerNetworking {
    private ConfigServerNetworking() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ConfigRequestPayload.TYPE, ConfigRequestPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> sendCurrent((ServerPlayer) context.player(), "", false)));
        registrar.playToServer(ConfigSavePayload.TYPE, ConfigSavePayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> handleSave((ServerPlayer) context.player(), payload.json())));
        registrar.playToClient(ConfigSyncPayload.TYPE, ConfigSyncPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> ClientPayloadRouter.config.accept(payload)));
        registrar.playToClient(SpeedStatePayload.TYPE, SpeedStatePayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> ClientPayloadRouter.speed.accept(payload)));
    }

    private static boolean canEdit(ServerPlayer player, ChronoConfig config) {
        return player.hasPermissions(config.commands.permissionLevel);
    }

    private static void handleSave(ServerPlayer player, String json) {
        ChronoFluxRuntime runtime = ChronoFlux.runtime();
        if (runtime == null) {
            sendCurrent(player, "ChronoFlux 时序流 is not available on this server.", true);
            return;
        }
        ChronoConfig current = runtime.config();
        if (!canEdit(player, current)) {
            sendCurrent(player, "You do not have permission to change the ChronoFlux 时序流 config.", true);
            return;
        }
        try {
            ChronoConfig incoming = ConfigJson.fromJson(json);
            runtime.applyExternalConfig(incoming);
            broadcast(runtime.server(), "", false);
            sendCurrent(player, "saved", false);
            ChronoFlux.LOGGER.info("[ChronoFlux 时序流] {} updated the config via the GUI", player.getName().getString());
        } catch (RuntimeException e) {
            ChronoFlux.LOGGER.warn("[ChronoFlux 时序流] Rejected config from {}: {}", player.getName().getString(), e.toString());
            sendCurrent(player, "Invalid config: " + e.getMessage(), true);
        }
    }

    public static void sendCurrent(ServerPlayer player, String message, boolean error) {
        if (player == null) {
            return;
        }
        ChronoConfig config = ChronoFlux.runtime() != null
            ? ChronoFlux.runtime().config()
            : ChronoFlux.configManager().config();
        boolean canEdit = canEdit(player, config);
        String safeMessage = message == null ? "" : message;
        if (safeMessage.length() > ConfigSyncPayload.MAX_MESSAGE_LENGTH) {
            safeMessage = safeMessage.substring(0, ConfigSyncPayload.MAX_MESSAGE_LENGTH);
        }
        PacketDistributor.sendToPlayer(player, new ConfigSyncPayload(
            ConfigJson.toJson(config), canEdit, error, safeMessage));
    }

    public static void broadcast(MinecraftServer server, String message, boolean error) {
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendCurrent(player, message, error);
        }
    }
}

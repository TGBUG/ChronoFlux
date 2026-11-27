package com.chronoflux.client;

import com.chronoflux.ChronoFlux;
import com.chronoflux.config.ChronoConfig;
import com.chronoflux.config.ConfigJson;
import com.chronoflux.net.ConfigRequestPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Entry points for the config screen: local, remote-OP, and HUD-only fallback. */
public final class ChronoFluxConfigScreens {
    public static final String YACL_ID = "yet_another_config_lib_v3";

    private ChronoFluxConfigScreens() {
    }

    public static boolean yaclAvailable() {
        return FabricLoader.getInstance().isModLoaded(YACL_ID);
    }

    /** Opens the config screen from Mod Menu or the F7 keybind. */
    public static Screen open(Screen parent) {
        Minecraft client = Minecraft.getInstance();
        if (client == null) {
            return parent;
        }
        if (!yaclAvailable()) {
            return new MessageScreen(parent, Component.translatable("chronoflux.config.yacl_missing"), 0xFFAA00);
        }

        // Title screen and single-player: the integrated server's config is local.
        if (client.getCurrentServer() == null) {
            ChronoConfig serverConfig = ChronoFlux.configManager() == null
                ? new ChronoConfig()
                : ConfigJson.copy(ChronoFlux.configManager().config());
            return YaclConfigScreen.create(parent, ClientSettings.copy(), serverConfig, true,
                ChronoFluxConfigScreens::saveLocal);
        }

        // Remote server: only show the server categories if it actually runs ChronoFlux.
        if (!ClientPlayNetworking.canSend(ConfigRequestPayload.ID)) {
            return YaclConfigScreen.create(parent, ClientSettings.copy(), null, false, null);
        }
        ConfigClient.request(parent);
        return new LoadingScreen(parent);
    }

    /** Called when the server answers a config request. */
    public static Screen fromServer(Screen parent, ChronoConfig serverConfig, boolean canEdit) {
        if (!yaclAvailable()) {
            return new MessageScreen(parent, Component.translatable("chronoflux.config.yacl_missing"), 0xFFAA00);
        }
        ClientConfig clientConfig = ClientSettings.copy();
        if (!canEdit) {
            return YaclConfigScreen.create(parent, clientConfig, serverConfig, false, null);
        }
        return YaclConfigScreen.create(parent, clientConfig, serverConfig, true,
            ChronoFluxConfigScreens::saveRemote);
    }

    static void saveLocal(ChronoConfig serverConfig) {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.getSingleplayerServer() != null && ChronoFlux.runtime() != null) {
            // Integrated server state must be touched on the server thread.
            client.getSingleplayerServer().execute(() -> ChronoFlux.runtime().applyExternalConfig(serverConfig));
        } else if (ChronoFlux.configManager() != null) {
            ChronoFlux.configManager().replace(serverConfig);
        }
    }

    static void saveRemote(ChronoConfig serverConfig) {
        ConfigClient.sendSave(serverConfig);
    }
}

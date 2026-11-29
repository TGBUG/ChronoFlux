package com.chronoflux.client;

import com.chronoflux.ChronoFlux;
import com.chronoflux.ChronoFluxRuntime;
import com.chronoflux.net.ClientPayloadRouter;
import com.chronoflux.net.ConfigSyncPayload;
import com.chronoflux.net.SpeedStatePayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Client entrypoint: HUD, keybinds and the optional YACL config screen. */
public final class ChronoFluxClient {
    public static KeyMapping toggleHud;
    public static KeyMapping openConfig;
    public static KeyMapping cycleSlot;

    private ChronoFluxClient() {
    }

    public static void init(IEventBus modBus, ModContainer container) {
        ClientSettings.load();

        ClientPayloadRouter.speed = ClientSpeedState::update;
        ClientPayloadRouter.config = ConfigClient::handlePayload;

        modBus.addListener(ChronoFluxClient::registerKeys);
        NeoForge.EVENT_BUS.addListener(ChronoFluxClient::onRenderGui);
        NeoForge.EVENT_BUS.addListener(ChronoFluxClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(ChronoFluxClient::onLoggingIn);
        NeoForge.EVENT_BUS.addListener(ChronoFluxClient::onLoggingOut);

        container.registerExtensionPoint(IConfigScreenFactory.class,
            (mod, parent) -> ChronoFluxConfigScreens.open(parent));
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        toggleHud = new KeyMapping(
            "key.chronoflux.toggle_hud",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_F8,
            "category.chronoflux");
        openConfig = new KeyMapping(
            "key.chronoflux.open_config",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_F7,
            "category.chronoflux");
        cycleSlot = new KeyMapping(
            "key.chronoflux.cycle_slot",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_F6,
            "category.chronoflux");
        event.register(toggleHud);
        event.register(openConfig);
        event.register(cycleSlot);
    }

    private static void onRenderGui(RenderGuiEvent.Post event) {
        HudOverlay.render(event.getGuiGraphics(), event.getPartialTick());
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        while (toggleHud.consumeClick()) {
            ClientSettings.toggleHud();
        }
        while (openConfig.consumeClick()) {
            client.setScreen(ChronoFluxConfigScreens.open(client.screen));
        }
        while (cycleSlot.consumeClick()) {
            if (client.getSingleplayerServer() != null) {
                client.getSingleplayerServer().execute(() -> {
                    ChronoFluxRuntime runtime = ChronoFlux.runtime();
                    if (runtime == null) {
                        return;
                    }
                    int slot = runtime.cycleActionSlot();
                    client.execute(() -> {
                        if (slot > 0) {
                            client.gui.setOverlayMessage(
                                net.minecraft.network.chat.Component.literal(
                                    "已切换到 " + runtime.actionSlotLabel(slot - 1)), false);
                        }
                    });
                });
            } else if (client.player != null && client.player.connection != null) {
                client.player.connection.sendCommand("chronoflux slot next");
            }
        }
    }

    private static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        ClientSpeedState.reset();
        ClientSpeedState.serverHasMod = false;
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientSpeedState.reset();
    }
}

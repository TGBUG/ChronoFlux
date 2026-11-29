package com.chronoflux.client;

import com.chronoflux.ChronoFlux;
import com.chronoflux.ChronoFluxRuntime;
import com.chronoflux.net.ConfigRequestPayload;
import com.chronoflux.net.SpeedStatePayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/** Client entrypoint: HUD, keybinds and the optional config screen. */
public final class ChronoFluxClient implements ClientModInitializer {
    public static KeyMapping toggleHud;
    public static KeyMapping openConfig;
    public static KeyMapping cycleSlot;
    private static KeyMapping.Category category;

    @Override
    public void onInitializeClient() {
        ClientSettings.load();

        ClientPlayNetworking.registerGlobalReceiver(SpeedStatePayload.ID, (payload, context) ->
            ClientSpeedState.update(payload));
        ConfigClient.register();

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("chronoflux", "hud"), HudOverlay::render);

        category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("chronoflux", "main"));
        toggleHud = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.chronoflux.toggle_hud",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_F8,
            category));

        openConfig = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.chronoflux.open_config",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_F7,
            category));

        cycleSlot = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.chronoflux.cycle_slot",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_F6,
            category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleHud.consumeClick()) {
                ClientSettings.toggleHud();
            }
            while (openConfig.consumeClick()) {
                client.setScreenAndShow(ChronoFluxConfigScreens.open(client.gui.screen()));
            }
            while (cycleSlot.consumeClick()) {
                // Single-player/LAN host: apply directly on the integrated server, without
                // requiring cheats (the command permission path would reject a non-OP host).
                if (client.getSingleplayerServer() != null) {
                    client.getSingleplayerServer().execute(() -> {
                        ChronoFluxRuntime runtime = ChronoFlux.runtime();
                        if (runtime == null) {
                            return;
                        }
                        int slot = runtime.cycleActionSlot();
                        client.execute(() -> {
                            if (slot > 0 && client.gui != null) {
                                client.gui.hud.setOverlayMessage(
                                    net.minecraft.network.chat.Component.literal(
                                        "已切换到 " + runtime.actionSlotLabel(slot - 1)), false);
                            }
                        });
                    });
                } else if (client.player != null && client.player.connection != null) {
                    client.player.connection.sendCommand("chronoflux slot next");
                }
            }
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            ClientSpeedState.reset();
            ClientSpeedState.serverHasMod = ClientPlayNetworking.canSend(ConfigRequestPayload.ID);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientSpeedState.reset());
    }
}

package com.chronoflux.client;

import com.chronoflux.ChronoFlux;
import com.chronoflux.ChronoFluxRuntime;
import com.chronoflux.net.ConfigRequestPayload;
import com.chronoflux.net.SpeedStatePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Client entrypoint: HUD, keybinds and the optional config screen. */
public final class ChronoFluxClient implements ClientModInitializer {
    public static KeyBinding toggleHud;
    public static KeyBinding openConfig;
    public static KeyBinding cycleSlot;

    @Override
    public void onInitializeClient() {
        ClientSettings.load();

        ClientPlayNetworking.registerGlobalReceiver(SpeedStatePayload.ID, (payload, context) ->
            ClientSpeedState.update(payload));
        ConfigClient.register();

        HudRenderCallback.EVENT.register(HudOverlay::render);

        toggleHud = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.chronoflux.toggle_hud",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_F8,
            "category.chronoflux"));

        openConfig = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.chronoflux.open_config",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_F7,
            "category.chronoflux"));

        cycleSlot = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.chronoflux.cycle_slot",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_F6,
            "category.chronoflux"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleHud.wasPressed()) {
                ClientSettings.toggleHud();
            }
            while (openConfig.wasPressed()) {
                client.setScreen(ChronoFluxConfigScreens.open(client.currentScreen));
            }
            while (cycleSlot.wasPressed()) {
                if (client.getServer() != null) {
                    client.getServer().execute(() -> {
                        ChronoFluxRuntime runtime = ChronoFlux.runtime();
                        if (runtime == null) {
                            return;
                        }
                        int slot = runtime.cycleActionSlot();
                        client.execute(() -> {
                            if (slot > 0 && client.inGameHud != null) {
                                client.inGameHud.setOverlayMessage(
                                    net.minecraft.text.Text.literal(
                                        "已切换到 " + runtime.actionSlotLabel(slot - 1)), false);
                            }
                        });
                    });
                } else if (client.player != null && client.player.networkHandler != null) {
                    client.player.networkHandler.sendCommand("chronoflux slot next");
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
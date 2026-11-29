package com.chronoflux.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Brief wait for the server config; falls back to HUD-only if the server has no ChronoFlux. */
public final class LoadingScreen extends Screen {
    private final Screen parent;
    private int ticks;

    public LoadingScreen(Screen parent) {
        super(Component.translatable("chronoflux.config.loading"));
        this.parent = parent;
    }

    @Override
    public void tick() {
        ticks++;
        if (ticks > 60 && ConfigClient.isPending()) {
            ConfigClient.cancelPending();
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.setScreen(YaclConfigScreen.create(parent, ClientSettings.copy(), null, false, null));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 12, 0xFFFFD700);
        graphics.drawCenteredString(font, Component.literal("正在读取服务器配置… 3 秒无响应将只显示 HUD 设置"),
            width / 2, height / 2 + 8, 0xFFAAAAAA);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        ConfigClient.cancelPending();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }
}

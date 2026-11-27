package com.chronoflux.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Shown while the client waits for the server's config payload. */
public class LoadingScreen extends Screen {
    private final Screen parent;

    public LoadingScreen(Screen parent) {
        super(Text.translatable("chronoflux.config.loading"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.cancel"), button -> close())
            .dimensions(width / 2 - 60, height / 2 + 40, 120, 20)
            .build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x99000000);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 12, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        ConfigClient.cancelPending();
        if (client != null) {
            client.setScreen(parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

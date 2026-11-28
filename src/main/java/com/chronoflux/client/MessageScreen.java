package com.chronoflux.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Small fallback screen used when YACL is missing or a config message must be shown. */
public final class MessageScreen extends Screen {
    private final Screen parent;
    private final Component message;
    private final int color;

    public MessageScreen(Screen parent, Component message) {
        this(parent, message, 0xFFAA00);
    }

    public MessageScreen(Screen parent, Component message, int color) {
        super(Component.literal("ChronoFlux 时序流"));
        this.parent = parent;
        this.message = message;
        this.color = color;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
            .bounds(width / 2 - 60, height / 2 + 48, 120, 20)
            .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 62, 0xFFFFD700);
        java.util.List<net.minecraft.util.FormattedCharSequence> lines = font.split(message, width - 80);
        int y = height / 2 - 40;
        for (net.minecraft.util.FormattedCharSequence line : lines) {
            graphics.drawCenteredString(font, line, width / 2, y, color);
            y += 12;
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }
}

package com.chronoflux.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Small utility screen for notices that do not need YACL. */
public class MessageScreen extends Screen {
    private final Screen parent;
    private final Component message;
    private final int color;

    public MessageScreen(Screen parent, Component message) {
        this(parent, message, 0xFFFFFF);
    }

    public MessageScreen(Screen parent, Component message, int color) {
        super(Component.translatable("chronoflux.config.title"));
        this.parent = parent;
        this.message = message;
        this.color = color;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
            .bounds(width / 2 - 60, height / 2 + 48, 120, 20)
            .build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x99000000);
        context.centeredText(font, title, width / 2, height / 2 - 52, 0xFFFFD700);
        List<FormattedCharSequence> lines = font.split(message, width - 80);
        int y = height / 2 - 18 - lines.size() * 9 / 2;
        for (FormattedCharSequence line : lines) {
            context.text(font, line, width / 2 - font.width(line) / 2, y, color, true);
            y += 12;
        }
        super.extractRenderState(context, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreenAndShow(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

package com.chronoflux.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.List;

/** Small utility screen for notices that do not need YACL. */
public class MessageScreen extends Screen {
    private final Screen parent;
    private final Text message;
    private final int color;

    public MessageScreen(Screen parent, Text message) {
        this(parent, message, 0xFFFFFF);
    }

    public MessageScreen(Screen parent, Text message, int color) {
        super(Text.translatable("chronoflux.config.title"));
        this.parent = parent;
        this.message = message;
        this.color = color;
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), button -> close())
            .dimensions(width / 2 - 60, height / 2 + 48, 120, 20)
            .build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x99000000);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 52, 0xFFFFD700);
        List<OrderedText> lines = textRenderer.wrapLines(message, width - 80);
        int y = height / 2 - 18 - lines.size() * 9 / 2;
        for (OrderedText line : lines) {
            context.drawText(textRenderer, line, width / 2 - textRenderer.getWidth(line) / 2, y, color, true);
            y += 12;
        }
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (client != null) {
            client.setScreen(parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

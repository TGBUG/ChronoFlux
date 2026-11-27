package com.chronoflux.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;

import java.util.Locale;

/** Client-side HUD. All layout/styling comes from {@link ClientConfig}. */
public final class HudOverlay {
    private static final int TITLE = 0xFFFFD700;
    private static final int LABEL = 0xFFB0B0B0;
    private static final int FAST = 0xFF55FF55;
    private static final int SLOW = 0xFFFF7777;
    private static final int NEUTRAL = 0xFFAAAAAA;
    private static final int MUTED = 0xFF777777;

    private static final int LINE_HEIGHT = 10;
    private static final int PANEL_WIDTH = 132;

    private HudOverlay() {
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        ClientConfig config = ClientSettings.config();
        if (!config.hudEnabled) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.options.hudHidden || client.textRenderer == null) {
            return;
        }
        boolean hasData = ClientSpeedState.hasData;
        boolean showHint = !hasData && config.showUnavailableHint
            && client.getCurrentServerEntry() != null && !ClientSpeedState.serverHasMod;
        if (!hasData && !showHint) {
            return;
        }

        TextRenderer font = client.textRenderer;
        float scale = (float) (config.scale <= 0.01 ? 1.0 : config.scale);
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(config.x, config.y, 0.0F);
        matrices.scale(scale, scale, 1.0F);
        try {
            if (showHint) {
                drawHint(context, font, config);
            } else {
                drawSpeeds(context, font, config);
            }
        } finally {
            matrices.pop();
        }
    }

    private static void drawSpeeds(DrawContext context, TextRenderer font, ClientConfig config) {
        int lineCount = (config.showTitle ? 1 : 0) + 3;
        int width = PANEL_WIDTH;
        int height = lineCount * LINE_HEIGHT + 4;
        drawBackground(context, config, width, height);

        int y = 0;
        if (config.showTitle) {
            context.drawText(font, Text.translatable("chronoflux.hud.title"), 0, y, TITLE, config.textShadow);
            if (!ClientSpeedState.enabled) {
                context.drawText(font, Text.translatable("chronoflux.hud.disabled"), 62, y, MUTED, config.textShadow);
            } else if (!ClientSpeedState.active) {
                context.drawText(font, Text.translatable("chronoflux.hud.idle"), 62, y, MUTED, config.textShadow);
            }
            y += LINE_HEIGHT;
        }

        drawDomain(context, font, config, y, "chronoflux.hud.mob",
            ClientSpeedState.mob, ClientSpeedState.targetMob);
        y += LINE_HEIGHT;
        drawDomain(context, font, config, y, "chronoflux.hud.block",
            ClientSpeedState.block, ClientSpeedState.targetBlock);
        y += LINE_HEIGHT;
        drawDomain(context, font, config, y, "chronoflux.hud.world",
            ClientSpeedState.world, ClientSpeedState.targetWorld);
    }

    private static void drawHint(DrawContext context, TextRenderer font, ClientConfig config) {
        int width = PANEL_WIDTH;
        int height = LINE_HEIGHT * 2 + 4;
        drawBackground(context, config, width, height);
        int y = 0;
        if (config.showTitle) {
            context.drawText(font, Text.translatable("chronoflux.hud.title"), 0, y, TITLE, config.textShadow);
            y += LINE_HEIGHT;
        }
        String line = Text.translatable("chronoflux.hud.no_server").getString();
        context.drawText(font, Text.literal(line), 0, y, SLOW, config.textShadow);
    }

    private static void drawBackground(DrawContext context, ClientConfig config, int width, int height) {
        int alpha = ((int) Math.round(config.backgroundOpacity * 255.0)) << 24;
        context.fill(-4, -4, width, height, alpha);
        if (config.showBorder) {
            context.drawBorder(-4, -4, width + 4, height + 4, 0x50FFFFFF);
        }
    }

    private static void drawDomain(DrawContext context, TextRenderer font, ClientConfig config, int y,
                                   String labelKey, float value, float target) {
        int color = value > 1.0005F ? FAST : value < 0.9995F ? SLOW : NEUTRAL;
        String format = "%." + config.decimals + "f";
        context.drawText(font, Text.translatable(labelKey), 0, y, LABEL, config.textShadow);
        context.drawText(font, Text.literal(String.format(Locale.ROOT, format + "x", value)),
            48, y, color, config.textShadow);
        if (config.showTargets && Math.abs(target - value) > 0.015F) {
            context.drawText(font, Text.literal(String.format(Locale.ROOT, "> " + format + "x", target)),
                88, y, MUTED, config.textShadow);
        }
    }
}

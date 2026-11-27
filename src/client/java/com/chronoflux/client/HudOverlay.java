package com.chronoflux.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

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

    public static void render(GuiGraphicsExtractor context, DeltaTracker deltaTracker) {
        ClientConfig config = ClientSettings.config();
        if (!config.hudEnabled) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.gui == null || client.gui.hud.isHidden() || client.font == null) {
            return;
        }
        boolean hasData = ClientSpeedState.hasData;
        boolean showHint = !hasData && config.showUnavailableHint
            && client.getCurrentServer() != null && !ClientSpeedState.serverHasMod;
        if (!hasData && !showHint) {
            return;
        }

        Font font = client.font;
        float scale = (float) (config.scale <= 0.01 ? 1.0 : config.scale);
        Matrix3x2fStack pose = context.pose();
        pose.pushMatrix();
        pose.translate(config.x, config.y);
        pose.scale(scale, scale);
        try {
            if (showHint) {
                drawHint(context, font, config);
            } else {
                drawSpeeds(context, font, config);
            }
        } finally {
            pose.popMatrix();
        }
    }

    private static void drawSpeeds(GuiGraphicsExtractor context, Font font, ClientConfig config) {
        int lineCount = (config.showTitle ? 1 : 0) + 3;
        int width = PANEL_WIDTH;
        int height = lineCount * LINE_HEIGHT + 4;
        drawBackground(context, config, width, height);

        int y = 0;
        if (config.showTitle) {
            context.text(font, Component.translatable("chronoflux.hud.title"), 0, y, TITLE, config.textShadow);
            if (!ClientSpeedState.enabled) {
                context.text(font, Component.translatable("chronoflux.hud.disabled"), 62, y, MUTED, config.textShadow);
            } else if (!ClientSpeedState.active) {
                context.text(font, Component.translatable("chronoflux.hud.idle"), 62, y, MUTED, config.textShadow);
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

    private static void drawHint(GuiGraphicsExtractor context, Font font, ClientConfig config) {
        int width = PANEL_WIDTH;
        int height = LINE_HEIGHT * 2 + 4;
        drawBackground(context, config, width, height);
        int y = 0;
        if (config.showTitle) {
            context.text(font, Component.translatable("chronoflux.hud.title"), 0, y, TITLE, config.textShadow);
            y += LINE_HEIGHT;
        }
        Component line = Component.translatable("chronoflux.hud.no_server");
        context.text(font, line, 0, y, SLOW, config.textShadow);
    }

    private static void drawBackground(GuiGraphicsExtractor context, ClientConfig config, int width, int height) {
        int alpha = ((int) Math.round(config.backgroundOpacity * 255.0)) << 24;
        context.fill(-4, -4, width, height, alpha);
        if (config.showBorder) {
            context.outline(-4, -4, width + 4, height + 4, 0x50FFFFFF);
        }
    }

    private static void drawDomain(GuiGraphicsExtractor context, Font font, ClientConfig config, int y,
                                   String labelKey, float value, float target) {
        int color = value > 1.0005F ? FAST : value < 0.9995F ? SLOW : NEUTRAL;
        String format = "%." + config.decimals + "f";
        context.text(font, Component.translatable(labelKey), 0, y, LABEL, config.textShadow);
        context.text(font, Component.literal(String.format(Locale.ROOT, format + "x", value)),
            48, y, color, config.textShadow);
        if (config.showTargets && Math.abs(target - value) > 0.015F) {
            context.text(font, Component.literal(String.format(Locale.ROOT, "> " + format + "x", target)),
                88, y, MUTED, config.textShadow);
        }
    }
}

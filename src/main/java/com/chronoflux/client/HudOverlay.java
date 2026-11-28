package com.chronoflux.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.network.chat.Component;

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

    public static void render(GuiGraphics context, DeltaTracker tickCounter) {
        ClientConfig config = ClientSettings.config();
        if (!config.hudEnabled) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.options.hideGui || client.font == null) {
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
        PoseStack matrices = context.pose();
        matrices.pushPose();
        matrices.translate(config.x, config.y, 0.0F);
        matrices.scale(scale, scale, 1.0F);
        try {
            if (showHint) {
                drawHint(context, font, config);
            } else {
                drawSpeeds(context, font, config);
            }
        } finally {
            matrices.popPose();
        }
    }

    private static void drawSpeeds(GuiGraphics context, Font font, ClientConfig config) {
        int lineCount = (config.showTitle ? 1 : 0) + 3;
        int width = PANEL_WIDTH;
        int height = lineCount * LINE_HEIGHT + 4;
        drawBackground(context, config, width, height);

        int y = 0;
        if (config.showTitle) {
            context.drawString(font, Component.translatable("chronoflux.hud.title"), 0, y, TITLE, config.textShadow);
            if (!ClientSpeedState.enabled) {
                context.drawString(font, Component.translatable("chronoflux.hud.disabled"), 62, y, MUTED, config.textShadow);
            } else if (!ClientSpeedState.active) {
                context.drawString(font, Component.translatable("chronoflux.hud.idle"), 62, y, MUTED, config.textShadow);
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

    private static void drawHint(GuiGraphics context, Font font, ClientConfig config) {
        int width = PANEL_WIDTH;
        int height = LINE_HEIGHT * 2 + 4;
        drawBackground(context, config, width, height);
        int y = 0;
        if (config.showTitle) {
            context.drawString(font, Component.translatable("chronoflux.hud.title"), 0, y, TITLE, config.textShadow);
            y += LINE_HEIGHT;
        }
        String line = Component.translatable("chronoflux.hud.no_server").getString();
        context.drawString(font, Component.literal(line), 0, y, SLOW, config.textShadow);
    }

    private static void drawBackground(GuiGraphics context, ClientConfig config, int width, int height) {
        int alpha = ((int) Math.round(config.backgroundOpacity * 255.0)) << 24;
        context.fill(-4, -4, width, height, alpha);
        if (config.showBorder) {
            int x1 = -4;
            int y1 = -4;
            int x2 = width;
            int y2 = height;
            int border = 0x50FFFFFF;
            context.fill(x1, y1, x2, y1 + 1, border);
            context.fill(x1, y2 - 1, x2, y2, border);
            context.fill(x1, y1, x1 + 1, y2, border);
            context.fill(x2 - 1, y1, x2, y2, border);
        }
    }

    private static void drawDomain(GuiGraphics context, Font font, ClientConfig config, int y,
                                   String labelKey, float value, float target) {
        int color = value > 1.0005F ? FAST : value < 0.9995F ? SLOW : NEUTRAL;
        String format = "%." + config.decimals + "f";
        context.drawString(font, Component.translatable(labelKey), 0, y, LABEL, config.textShadow);
        context.drawString(font, Component.literal(String.format(Locale.ROOT, format + "x", value)),
            48, y, color, config.textShadow);
        if (config.showTargets && Math.abs(target - value) > 0.015F) {
            context.drawString(font, Component.literal(String.format(Locale.ROOT, "> " + format + "x", target)),
                88, y, MUTED, config.textShadow);
        }
    }
}

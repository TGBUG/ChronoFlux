package com.chronoflux.client;

/**
 * Client-only presentation settings. Kept separate from the server-authoritative
 * world-speed config: every player can arrange their own HUD in multiplayer.
 */
public final class ClientConfig {
    public boolean hudEnabled = true;
    public int x = 6;
    public int y = 6;
    public double scale = 1.0;
    /** 0.0 = transparent panel, 1.0 = opaque black. */
    public double backgroundOpacity = 0.63;
    public boolean showBorder = true;
    public boolean showTitle = true;
    public boolean showTargets = true;
    public boolean textShadow = true;
    /** Decimal places for the multiplier values (0-4). */
    public int decimals = 2;
    /** Show a small "server mod missing" hint when connected to a vanilla server. */
    public boolean showUnavailableHint = true;

    public void normalize() {
        x = clampInt(x, -4096, 4096);
        y = clampInt(y, -4096, 4096);
        scale = clamp(scale, 0.5, 3.0);
        backgroundOpacity = clamp(backgroundOpacity, 0.0, 1.0);
        decimals = clampInt(decimals, 0, 4);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}

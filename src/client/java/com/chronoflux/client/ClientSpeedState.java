package com.chronoflux.client;

import com.chronoflux.net.SpeedStatePayload;

/** Client mirror of the server's speed snapshot. */
public final class ClientSpeedState {
    public static volatile boolean hasData;
    /** Whether the connected server registered ChronoFlux; updated on join. */
    public static volatile boolean serverHasMod;
    public static volatile float mob = 1.0F;
    public static volatile float block = 1.0F;
    public static volatile float world = 1.0F;
    public static volatile float targetMob = 1.0F;
    public static volatile float targetBlock = 1.0F;
    public static volatile float targetWorld = 1.0F;
    public static volatile boolean enabled = true;
    public static volatile boolean active;

    private ClientSpeedState() {
    }

    public static void update(SpeedStatePayload payload) {
        mob = payload.mob();
        block = payload.block();
        world = payload.world();
        targetMob = payload.targetMob();
        targetBlock = payload.targetBlock();
        targetWorld = payload.targetWorld();
        enabled = payload.enabled();
        active = payload.active();
        hasData = true;
    }

    public static void reset() {
        hasData = false;
        serverHasMod = false;
    }
}

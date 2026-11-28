package com.chronoflux.net;

import com.chronoflux.net.ConfigSyncPayload;
import com.chronoflux.net.SpeedStatePayload;

import java.util.function.Consumer;

/** Indirection so the dedicated server never class-loads client HUD/screen code. */
public final class ClientPayloadRouter {
    public static Consumer<SpeedStatePayload> speed = payload -> { };
    public static Consumer<ConfigSyncPayload> config = payload -> { };

    private ClientPayloadRouter() {
    }
}

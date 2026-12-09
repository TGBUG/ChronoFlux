package com.chronoflux;

import com.chronoflux.core.Domain;
import net.minecraft.world.ticks.ScheduledTick;

/**
 * Static bridge used by mixins. Mixins must never touch runtime fields directly: they can be
 * invoked before the server exists or on a client thread.
 */
public final class ChronoFluxHooks {
    private static ChronoFluxRuntime runtime;

    private ChronoFluxHooks() {
    }

    public static void install(ChronoFluxRuntime instance) {
        runtime = instance;
    }

    public static ChronoFluxRuntime runtime() {
        return runtime;
    }

    public static boolean isServerThread() {
        return runtime != null && runtime.isServerThread();
    }

    public static double effective(Domain domain) {
        return runtime != null ? runtime.effectiveMultiplier(domain) : 1.0;
    }

    public static int entitySteps() {
        return runtime != null ? runtime.entitySteps() : 1;
    }

    public static int entitySteps(net.minecraft.world.entity.Entity entity) {
        return runtime != null ? runtime.entitySteps(entity) : 1;
    }

    public static int randomTickSteps() {
        return runtime != null ? runtime.randomTickSteps() : 1;
    }

    public static int blockEntitySteps() {
        return runtime != null ? runtime.blockEntitySteps() : 1;
    }

    public static double scheduledTickMultiplier() {
        return runtime != null ? runtime.scheduledTickMultiplier() : 1.0;
    }

    public static long currentGameTime() {
        return runtime != null ? runtime.currentGameTime() : 0L;
    }

    public static void setCurrentGameTime(long time) {
        if (runtime != null) {
            runtime.setCurrentGameTime(time);
        }
    }

    public static long scaleDayDelta(net.minecraft.server.level.ServerLevel world, long vanillaDelta) {
        return runtime != null ? runtime.scaleDayDelta(world, vanillaDelta) : vanillaDelta;
    }

    public static <T> ScheduledTick<T> scaleScheduledTick(ScheduledTick<T> tick) {
        return runtime != null ? runtime.scaleScheduledTick(tick) : tick;
    }

    public static boolean shouldScaleEntity(net.minecraft.world.entity.Entity entity) {
        return runtime != null && runtime.shouldScaleEntity(entity);
    }
}

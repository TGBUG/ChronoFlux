package com.chronoflux.mixin;

import com.chronoflux.ChronoFluxHooks;
import net.minecraft.world.ticks.LevelTicks;
import net.minecraft.world.ticks.ScheduledTick;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Scales the delay of newly scheduled block/fluid ticks. Redstone, fluid flow and every
 * other scheduled tick therefore follow the BLOCK domain without touching the world clock.
 */
@Mixin(LevelTicks.class)
public abstract class WorldTickSchedulerMixin<T> {
    @ModifyVariable(method = "schedule", at = @At("HEAD"), argsOnly = true, index = 1)
    private ScheduledTick<T> chronoflux$scaleScheduledTick(ScheduledTick<T> orderedTick) {
        return ChronoFluxHooks.scaleScheduledTick(orderedTick);
    }
}

package com.chronoflux.mixin;

import com.chronoflux.ChronoFluxHooks;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/**
 * Applies the three temporal domains inside a server world:
 * <ul>
 *   <li>day/night clock (WORLD),</li>
 *   <li>per-chunk random ticks (BLOCK),</li>
 *   <li>per-entity ticks (MOB).</li>
 * </ul>
 * Scheduled block/fluid ticks are handled by {@link WorldTickSchedulerMixin},
 * block entities by {@link WorldMixin}.
 */
@Mixin(ServerWorld.class)
public abstract class ServerWorldMixin {
    @Unique private long chronoflux$dayTimeBefore;
    @Unique private int chronoflux$extraBlockPasses;
    @Unique private int chronoflux$extraEntityPasses;
    @Unique private boolean chronoflux$inBlockPass;
    @Unique private boolean chronoflux$inEntityPass;

    @Shadow
    public abstract void tickChunk(WorldChunk chunk, int randomTickSpeed);

    @Inject(method = "tick", at = @At("HEAD"))
    private void chronoflux$captureGameTime(BooleanSupplier shouldKeepTicking, CallbackInfo ci) {
        ServerWorld world = (ServerWorld) (Object) this;
        ChronoFluxHooks.setCurrentGameTime(world.getTime());
    }

    @Inject(method = "tickTime", at = @At("HEAD"))
    private void chronoflux$beforeTickTime(CallbackInfo ci) {
        chronoflux$dayTimeBefore = ((ServerWorld) (Object) this).getTimeOfDay();
    }

    @Inject(method = "tickTime", at = @At("TAIL"))
    private void chronoflux$afterTickTime(CallbackInfo ci) {
        ServerWorld world = (ServerWorld) (Object) this;
        long vanillaDelta = world.getTimeOfDay() - chronoflux$dayTimeBefore;
        long scaled = ChronoFluxHooks.scaleDayDelta(world, vanillaDelta);
        if (scaled != vanillaDelta) {
            world.setTimeOfDay(chronoflux$dayTimeBefore + scaled);
        }
    }

    @Inject(method = "tickChunk", at = @At("HEAD"), cancellable = true)
    private void chronoflux$beforeTickChunk(WorldChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        if (chronoflux$inBlockPass) {
            return;
        }
        int steps = ChronoFluxHooks.randomTickSteps();
        if (steps <= 0) {
            ci.cancel();
            return;
        }
        chronoflux$extraBlockPasses = steps - 1;
    }

    @Inject(method = "tickChunk", at = @At("TAIL"))
    private void chronoflux$afterTickChunk(WorldChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        if (chronoflux$inBlockPass) {
            return;
        }
        int extra = chronoflux$extraBlockPasses;
        chronoflux$extraBlockPasses = 0;
        if (extra <= 0) {
            return;
        }
        chronoflux$inBlockPass = true;
        try {
            for (int i = 0; i < extra; i++) {
                this.tickChunk(chunk, randomTickSpeed);
            }
        } finally {
            chronoflux$inBlockPass = false;
        }
    }

    @Inject(method = "tickEntity(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void chronoflux$beforeTickEntity(Entity entity, CallbackInfo ci) {
        if (chronoflux$inEntityPass) {
            return;
        }
        chronoflux$extraEntityPasses = 0;
        if (!ChronoFluxHooks.shouldScaleEntity(entity)) {
            return;
        }
        ServerWorld world = (ServerWorld) (Object) this;
        if (!world.getTickManager().shouldTick()) {
            return;
        }
        int steps = ChronoFluxHooks.entitySteps(entity);
        if (steps <= 0) {
            ci.cancel();
            return;
        }
        chronoflux$extraEntityPasses = steps - 1;
    }

    @Inject(method = "tickEntity(Lnet/minecraft/entity/Entity;)V", at = @At("TAIL"))
    private void chronoflux$afterTickEntity(Entity entity, CallbackInfo ci) {
        if (chronoflux$inEntityPass) {
            return;
        }
        int extra = chronoflux$extraEntityPasses;
        chronoflux$extraEntityPasses = 0;
        if (extra <= 0) {
            return;
        }
        chronoflux$inEntityPass = true;
        try {
            for (int i = 0; i < extra; i++) {
                entity.age++;
                entity.resetPosition();
                entity.tick();
            }
        } finally {
            chronoflux$inEntityPass = false;
        }
    }
}

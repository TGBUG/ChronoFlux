package com.chronoflux.mixin;

import com.chronoflux.ChronoFluxHooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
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
 * Scheduled block/fluid ticks are handled by {@link LevelTicksMixin},
 * block entities by {@link LevelMixin}.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Unique private long chronoflux$dayTimeBefore;
    @Unique private int chronoflux$extraBlockPasses;
    @Unique private int chronoflux$extraEntityPasses;
    @Unique private boolean chronoflux$inBlockPass;
    @Unique private boolean chronoflux$inEntityPass;

    @Shadow
    public abstract void tickChunk(LevelChunk chunk, int randomTickSpeed);

    @Inject(method = "tick", at = @At("HEAD"))
    private void chronoflux$captureGameTime(BooleanSupplier shouldKeepTicking, CallbackInfo ci) {
        ServerLevel world = (ServerLevel) (Object) this;
        ChronoFluxHooks.setCurrentGameTime(world.getGameTime());
    }

    @Inject(method = "tickTime", at = @At("HEAD"))
    private void chronoflux$beforeTickTime(CallbackInfo ci) {
        chronoflux$dayTimeBefore = ((ServerLevel) (Object) this).getDayTime();
    }

    @Inject(method = "tickTime", at = @At("TAIL"))
    private void chronoflux$afterTickTime(CallbackInfo ci) {
        ServerLevel world = (ServerLevel) (Object) this;
        long vanillaDelta = world.getDayTime() - chronoflux$dayTimeBefore;
        long scaled = ChronoFluxHooks.scaleDayDelta(world, vanillaDelta);
        if (scaled != vanillaDelta) {
            world.setDayTime(chronoflux$dayTimeBefore + scaled);
        }
    }

    @Inject(method = "tickChunk", at = @At("HEAD"), cancellable = true)
    private void chronoflux$beforeTickChunk(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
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
    private void chronoflux$afterTickChunk(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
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

    @Inject(method = "tickNonPassenger(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void chronoflux$beforeTickEntity(Entity entity, CallbackInfo ci) {
        if (chronoflux$inEntityPass) {
            return;
        }
        chronoflux$extraEntityPasses = 0;
        if (!ChronoFluxHooks.shouldScaleEntity(entity)) {
            return;
        }
        ServerLevel world = (ServerLevel) (Object) this;
        if (!world.tickRateManager().runsNormally()) {
            return;
        }
        int steps = ChronoFluxHooks.entitySteps(entity);
        if (steps <= 0) {
            ci.cancel();
            return;
        }
        chronoflux$extraEntityPasses = steps - 1;
    }

    @Inject(method = "tickNonPassenger(Lnet/minecraft/world/entity/Entity;)V", at = @At("TAIL"))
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
                entity.tickCount++;
                entity.setOldPosAndRot();
                entity.tick();
            }
        } finally {
            chronoflux$inEntityPass = false;
        }
    }
}

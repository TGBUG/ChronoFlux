package com.chronoflux.mixin;

import com.chronoflux.ChronoFluxHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scales block entity ticking (furnaces, hoppers, spawners, ...) for the BLOCK domain. */
@Mixin(Level.class)
public abstract class LevelMixin {
    @Unique private int chronoflux$extraBlockEntityPasses;
    @Unique private boolean chronoflux$inBlockEntityPass;

    @Shadow
    protected abstract void tickBlockEntities();

    @Inject(method = "tickBlockEntities", at = @At("HEAD"), cancellable = true)
    private void chronoflux$beforeBlockEntities(CallbackInfo ci) {
        if (chronoflux$inBlockEntityPass || !((Object) this instanceof ServerLevel)) {
            return;
        }
        int steps = ChronoFluxHooks.blockEntitySteps();
        if (steps <= 0) {
            ci.cancel();
            return;
        }
        chronoflux$extraBlockEntityPasses = steps - 1;
    }

    @Inject(method = "tickBlockEntities", at = @At("TAIL"))
    private void chronoflux$afterBlockEntities(CallbackInfo ci) {
        if (chronoflux$inBlockEntityPass) {
            return;
        }
        int extra = chronoflux$extraBlockEntityPasses;
        chronoflux$extraBlockEntityPasses = 0;
        if (extra <= 0) {
            return;
        }
        chronoflux$inBlockEntityPass = true;
        try {
            for (int i = 0; i < extra; i++) {
                this.tickBlockEntities();
            }
        } finally {
            chronoflux$inBlockEntityPass = false;
        }
    }
}

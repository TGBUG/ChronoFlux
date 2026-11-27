package com.chronoflux.mixin;

import com.chronoflux.ChronoFlux;
import com.chronoflux.core.ActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tracks experience gain as an activity signal. */
@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin {
    @Inject(method = "addExperience", at = @At("TAIL"))
    private void chronoflux$countExperience(int experience, CallbackInfo ci) {
        if (experience > 0 && ChronoFlux.runtime() != null) {
            ChronoFlux.runtime().record((ServerPlayerEntity) (Object) this, ActionType.XP, experience);
        }
    }
}

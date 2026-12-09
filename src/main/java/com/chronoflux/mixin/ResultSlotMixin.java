package com.chronoflux.mixin;

import com.chronoflux.ChronoFlux;
import com.chronoflux.core.ActionType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Counts items taken from a crafting result slot. */
@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin {
    @Inject(method = "onTake", at = @At("HEAD"))
    private void chronoflux$countCraft(Player player, ItemStack stack, CallbackInfo ci) {
        if (player instanceof ServerPlayer serverPlayer
            && stack != null && !stack.isEmpty()
            && ChronoFlux.runtime() != null) {
            ChronoFlux.runtime().record(serverPlayer, ActionType.CRAFT, 1.0);
        }
    }
}

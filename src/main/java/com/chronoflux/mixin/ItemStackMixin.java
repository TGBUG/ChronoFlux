package com.chronoflux.mixin;

import com.chronoflux.ChronoFlux;
import com.chronoflux.core.ActionType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Counts successful item uses (eating, throwing, buckets, potions, ...). */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Inject(method = "finishUsing", at = @At("RETURN"))
    private void chronoflux$countEat(World world, LivingEntity user, CallbackInfoReturnable<ItemStack> cir) {
        if (user instanceof ServerPlayerEntity player && ChronoFlux.runtime() != null) {
            ChronoFlux.runtime().record(player, ActionType.EAT, 1.0);
        }
    }

    @Inject(method = "use", at = @At("RETURN"))
    private void chronoflux$countItemUse(World world, PlayerEntity user, Hand hand,
                                         CallbackInfoReturnable<TypedActionResult<ItemStack>> cir) {
        TypedActionResult<ItemStack> result = cir.getReturnValue();
        if (result != null && result.getResult().isAccepted()
            && user instanceof ServerPlayerEntity player
            && ChronoFlux.runtime() != null) {
            ChronoFlux.runtime().record(player, ActionType.USE_ITEM, 1.0);
        }
    }
}

package com.chronoflux.mixin;

import com.chronoflux.ChronoFlux;
import com.chronoflux.core.ActionType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Counts successful item uses (eating, throwing, buckets, potions, ...). */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Inject(method = "use", at = @At("RETURN"))
    private void chronoflux$countItemUse(Level world, Player user, InteractionHand hand,
                                         CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        InteractionResultHolder<ItemStack> result = cir.getReturnValue();
        if (result != null && result.getResult().consumesAction()
            && user instanceof ServerPlayer player
            && ChronoFlux.runtime() != null) {
            ChronoFlux.runtime().record(player, ActionType.USE_ITEM, 1.0);
        }
    }
}

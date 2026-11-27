package com.chronoflux.mixin;

import com.chronoflux.ChronoFlux;
import com.chronoflux.core.ActionType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Counts successful block placements (not merely right-clicks). */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
    @Inject(method = "place", at = @At("RETURN"))
    private void chronoflux$countPlacement(ItemPlacementContext context, CallbackInfoReturnable<ActionResult> cir) {
        ActionResult result = cir.getReturnValue();
        if (result != null && result.isAccepted()
            && context.getPlayer() instanceof ServerPlayerEntity player
            && ChronoFlux.runtime() != null) {
            ChronoFlux.runtime().record(player, ActionType.PLACE, 1.0);
        }
    }
}

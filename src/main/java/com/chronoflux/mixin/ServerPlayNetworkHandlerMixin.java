package com.chronoflux.mixin;

import com.chronoflux.ChronoFlux;
import com.chronoflux.core.ActionType;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Container clicks and hotbar switches are only observable on the packet layer. */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerPlayNetworkHandlerMixin {
    @Inject(method = "onClickSlot", at = @At("HEAD"))
    private void chronoflux$countContainerClick(ClickSlotC2SPacket packet, CallbackInfo ci) {
        ServerPlayNetworkHandler self = (ServerPlayNetworkHandler) (Object) this;
        if (ChronoFlux.runtime() != null) {
            ChronoFlux.runtime().record(self.player, ActionType.CONTAINER, 1.0);
        }
    }

    @Inject(method = "onUpdateSelectedSlot", at = @At("HEAD"))
    private void chronoflux$countHotbarSwitch(UpdateSelectedSlotC2SPacket packet, CallbackInfo ci) {
        ServerPlayNetworkHandler self = (ServerPlayNetworkHandler) (Object) this;
        if (ChronoFlux.runtime() != null) {
            ChronoFlux.runtime().record(self.player, ActionType.HOTBAR, 1.0);
        }
    }
}

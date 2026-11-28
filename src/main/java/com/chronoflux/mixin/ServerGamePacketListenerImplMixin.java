package com.chronoflux.mixin;

import com.chronoflux.ChronoFlux;
import com.chronoflux.core.ActionType;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Container clicks and hotbar switches are only observable on the packet layer. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Inject(method = "handleContainerClick", at = @At("HEAD"))
    private void chronoflux$countContainerClick(ServerboundContainerClickPacket packet, CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (ChronoFlux.runtime() != null) {
            ChronoFlux.runtime().record(self.player, ActionType.CONTAINER, 1.0);
        }
    }

    @Inject(method = "handleSetCarriedItem", at = @At("HEAD"))
    private void chronoflux$countHotbarSwitch(ServerboundSetCarriedItemPacket packet, CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (ChronoFlux.runtime() != null) {
            ChronoFlux.runtime().record(self.player, ActionType.HOTBAR, 1.0);
        }
    }
}

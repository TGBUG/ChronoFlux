package com.chronoflux.behavior;

import com.chronoflux.ChronoFluxRuntime;
import com.chronoflux.core.ActionType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Registers all server-side behaviour taps that feed the sampling windows. */
public final class BehaviorEvents {
    private BehaviorEvents() {
    }

    public static void register(IEventBus bus, ChronoFluxRuntime runtime) {
        bus.addListener((BlockEvent.BreakEvent event) -> {
            if (event.getPlayer() instanceof ServerPlayer player) {
                runtime.record(player, ActionType.MINE, 1.0);
            }
        });

        bus.addListener((AttackEntityEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof LivingEntity) {
                runtime.record(player, ActionType.ATTACK, 1.0);
            }
        });

        bus.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (event.getEntity() instanceof ServerPlayer player && event.getHand() == InteractionHand.MAIN_HAND) {
                runtime.record(player, ActionType.INTERACT, 1.0);
            }
        });

        bus.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (event.getEntity() instanceof ServerPlayer player && event.getHand() == InteractionHand.MAIN_HAND) {
                runtime.record(player, ActionType.INTERACT, 1.0);
            }
        });

        bus.addListener((LivingIncomingDamageEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && event.getAmount() > 0.0F) {
                runtime.record(player, ActionType.HURT, 1.0);
            }
        });

        bus.addListener((LivingDeathEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                runtime.record(player, ActionType.DEATH, 1.0);
                return;
            }
            if (event.getSource().getEntity() instanceof ServerPlayer killer) {
                runtime.record(killer, ActionType.KILL, 1.0);
            }
        });

        bus.addListener((ServerChatEvent event) -> {
            if (event.getPlayer() instanceof ServerPlayer player) {
                runtime.record(player, ActionType.CHAT, 1.0);
            }
        });

        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                runtime.onPlayerJoin(player);
            }
        });
    }
}

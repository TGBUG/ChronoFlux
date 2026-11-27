package com.chronoflux.behavior;

import com.chronoflux.ChronoFluxRuntime;
import com.chronoflux.core.ActionType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

/** Registers all server-side behaviour taps that feed the sampling windows. */
public final class BehaviorEvents {
    private BehaviorEvents() {
    }

    public static void register(ChronoFluxRuntime runtime) {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                runtime.record(serverPlayer, ActionType.MINE, 1.0);
            }
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player instanceof ServerPlayer serverPlayer && entity instanceof LivingEntity) {
                runtime.record(serverPlayer, ActionType.ATTACK, 1.0);
            }
            return InteractionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (player instanceof ServerPlayer serverPlayer && hand == InteractionHand.MAIN_HAND) {
                runtime.record(serverPlayer, ActionType.INTERACT, 1.0);
            }
            return InteractionResult.PASS;
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player instanceof ServerPlayer serverPlayer && hand == InteractionHand.MAIN_HAND) {
                runtime.record(serverPlayer, ActionType.INTERACT, 1.0);
            }
            return InteractionResult.PASS;
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
            if (entity instanceof ServerPlayer serverPlayer && damageTaken > 0.0F) {
                runtime.record(serverPlayer, ActionType.HURT, 1.0);
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer serverPlayer) {
                runtime.record(serverPlayer, ActionType.DEATH, 1.0);
                return;
            }
            if (source.getEntity() instanceof ServerPlayer killer) {
                runtime.record(killer, ActionType.KILL, 1.0);
            }
        });

        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            if (sender != null) {
                runtime.record(sender, ActionType.CHAT, 1.0);
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> runtime.onPlayerJoin(handler.player));
    }
}

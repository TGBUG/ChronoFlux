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
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

/** Registers all server-side behaviour taps that feed the sampling windows. */
public final class BehaviorEvents {
    private BehaviorEvents() {
    }

    public static void register(ChronoFluxRuntime runtime) {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayerEntity serverPlayer) {
                runtime.record(serverPlayer, ActionType.MINE, 1.0);
            }
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player instanceof ServerPlayerEntity serverPlayer && entity instanceof LivingEntity) {
                runtime.record(serverPlayer, ActionType.ATTACK, 1.0);
            }
            return ActionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (player instanceof ServerPlayerEntity serverPlayer && hand == Hand.MAIN_HAND) {
                runtime.record(serverPlayer, ActionType.INTERACT, 1.0);
            }
            return ActionResult.PASS;
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player instanceof ServerPlayerEntity serverPlayer && hand == Hand.MAIN_HAND) {
                runtime.record(serverPlayer, ActionType.INTERACT, 1.0);
            }
            return ActionResult.PASS;
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
            if (entity instanceof ServerPlayerEntity serverPlayer && damageTaken > 0.0F) {
                runtime.record(serverPlayer, ActionType.HURT, 1.0);
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity serverPlayer) {
                runtime.record(serverPlayer, ActionType.DEATH, 1.0);
                return;
            }
            if (source.getAttacker() instanceof ServerPlayerEntity killer) {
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

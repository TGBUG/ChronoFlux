package com.chronoflux.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Snapshot of the three domain multipliers, pushed to clients every half second.
 * HUD layout and styling are client-side (config/chronoflux-client.json).
 */
public record SpeedStatePayload(
    float mob,
    float block,
    float world,
    float targetMob,
    float targetBlock,
    float targetWorld,
    boolean enabled,
    boolean active
) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SpeedStatePayload> ID =
        new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("chronoflux", "speed_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpeedStatePayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> {
            buffer.writeFloat(payload.mob);
            buffer.writeFloat(payload.block);
            buffer.writeFloat(payload.world);
            buffer.writeFloat(payload.targetMob);
            buffer.writeFloat(payload.targetBlock);
            buffer.writeFloat(payload.targetWorld);
            buffer.writeBoolean(payload.enabled);
            buffer.writeBoolean(payload.active);
        },
        buffer -> new SpeedStatePayload(
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readBoolean(),
            buffer.readBoolean())
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public static void registerType() {
        PayloadTypeRegistry.clientboundPlay().register(ID, CODEC);
    }
}

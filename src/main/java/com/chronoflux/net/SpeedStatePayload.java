package com.chronoflux.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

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
) implements CustomPayload {
    public static final CustomPayload.Id<SpeedStatePayload> ID =
        new CustomPayload.Id<>(Identifier.of("chronoflux", "speed_state"));

    public static final PacketCodec<RegistryByteBuf, SpeedStatePayload> CODEC = CustomPayload.codecOf(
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
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void registerType() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
    }
}

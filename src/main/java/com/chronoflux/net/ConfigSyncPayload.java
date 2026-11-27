package com.chronoflux.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Server -> client: current config JSON, whether this player may edit it, and a status message. */
public record ConfigSyncPayload(String json, boolean canEdit, boolean error, String message) implements CustomPayload {
    public static final int MAX_JSON_LENGTH = 262144;
    public static final int MAX_MESSAGE_LENGTH = 512;

    public static final CustomPayload.Id<ConfigSyncPayload> ID =
        new CustomPayload.Id<>(Identifier.of("chronoflux", "config_sync"));

    public static final PacketCodec<RegistryByteBuf, ConfigSyncPayload> CODEC = CustomPayload.codecOf(
        (payload, buffer) -> {
            buffer.writeString(payload.json, MAX_JSON_LENGTH);
            buffer.writeBoolean(payload.canEdit);
            buffer.writeBoolean(payload.error);
            buffer.writeString(payload.message, MAX_MESSAGE_LENGTH);
        },
        buffer -> new ConfigSyncPayload(
            buffer.readString(MAX_JSON_LENGTH),
            buffer.readBoolean(),
            buffer.readBoolean(),
            buffer.readString(MAX_MESSAGE_LENGTH))
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void registerType() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
    }
}

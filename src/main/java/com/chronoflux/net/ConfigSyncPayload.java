package com.chronoflux.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> client: current config JSON, whether this player may edit it, and a status message. */
public record ConfigSyncPayload(String json, boolean canEdit, boolean error, String message) implements CustomPacketPayload {
    public static final int MAX_JSON_LENGTH = 262144;
    public static final int MAX_MESSAGE_LENGTH = 512;

    public static final CustomPacketPayload.Type<ConfigSyncPayload> ID =
        new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("chronoflux", "config_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigSyncPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> {
            buffer.writeUtf(payload.json, MAX_JSON_LENGTH);
            buffer.writeBoolean(payload.canEdit);
            buffer.writeBoolean(payload.error);
            buffer.writeUtf(payload.message, MAX_MESSAGE_LENGTH);
        },
        buffer -> new ConfigSyncPayload(
            buffer.readUtf(MAX_JSON_LENGTH),
            buffer.readBoolean(),
            buffer.readBoolean(),
            buffer.readUtf(MAX_MESSAGE_LENGTH))
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public static void registerType() {
        PayloadTypeRegistry.clientboundPlay().register(ID, CODEC);
    }
}

package com.chronoflux.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client -> server: replace the server config with this JSON (OP only). */
public record ConfigSavePayload(String json) implements CustomPacketPayload {
    public static final int MAX_JSON_LENGTH = 262144;

    public static final CustomPacketPayload.Type<ConfigSavePayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("chronoflux", "config_save"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigSavePayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> buffer.writeUtf(payload.json, MAX_JSON_LENGTH),
        buffer -> new ConfigSavePayload(buffer.readUtf(MAX_JSON_LENGTH))
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package com.chronoflux.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client -> server: replace the server config with this JSON (OP only). */
public record ConfigSavePayload(String json) implements CustomPayload {
    public static final int MAX_JSON_LENGTH = 262144;

    public static final CustomPayload.Id<ConfigSavePayload> ID =
        new CustomPayload.Id<>(Identifier.of("chronoflux", "config_save"));

    public static final PacketCodec<RegistryByteBuf, ConfigSavePayload> CODEC = CustomPayload.codecOf(
        (payload, buffer) -> buffer.writeString(payload.json, MAX_JSON_LENGTH),
        buffer -> new ConfigSavePayload(buffer.readString(MAX_JSON_LENGTH))
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void registerType() {
        PayloadTypeRegistry.playC2S().register(ID, CODEC);
    }
}

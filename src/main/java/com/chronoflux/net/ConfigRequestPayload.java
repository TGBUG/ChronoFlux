package com.chronoflux.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client -> server: "send me the current config". */
public record ConfigRequestPayload() implements CustomPayload {
    public static final CustomPayload.Id<ConfigRequestPayload> ID =
        new CustomPayload.Id<>(Identifier.of("chronoflux", "config_request"));

    public static final PacketCodec<RegistryByteBuf, ConfigRequestPayload> CODEC =
        CustomPayload.codecOf((payload, buffer) -> { }, buffer -> new ConfigRequestPayload());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void registerType() {
        PayloadTypeRegistry.playC2S().register(ID, CODEC);
    }
}

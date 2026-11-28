package com.chronoflux.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client -> server: "send me the current config". */
public record ConfigRequestPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ConfigRequestPayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("chronoflux", "config_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigRequestPayload> CODEC =
        CustomPacketPayload.codec((payload, buffer) -> { }, buffer -> new ConfigRequestPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

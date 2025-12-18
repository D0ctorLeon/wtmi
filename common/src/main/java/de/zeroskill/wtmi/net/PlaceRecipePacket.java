package de.zeroskill.wtmi.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record PlaceRecipePacket(String recipeName) implements CustomPayload {
    public static final Id<PlaceRecipePacket> ID = new Id<>(Identifier.of("wtmi", "place_recipe"));
    public static final PacketCodec<RegistryByteBuf, PlaceRecipePacket> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, PlaceRecipePacket::recipeName,
            PlaceRecipePacket::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
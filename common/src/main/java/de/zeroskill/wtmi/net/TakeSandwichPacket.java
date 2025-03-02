package de.zeroskill.wtmi.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TakeSandwichPacket() implements CustomPayload {
    public static final Id<TakeSandwichPacket> ID = new Id<>(Identifier.of("wtmi", "take_sandwich"));
    public static final PacketCodec<RegistryByteBuf, TakeSandwichPacket> CODEC = PacketCodec.unit(new TakeSandwichPacket());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
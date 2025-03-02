package de.zeroskill.wtmi.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CreateSandwichPacket() implements CustomPayload {
    public static final Id<CreateSandwichPacket> ID = new Id<>(Identifier.of("wtmi", "make_sandwich"));

    public static final PacketCodec<RegistryByteBuf, CreateSandwichPacket> CODEC = PacketCodec.unit(new CreateSandwichPacket());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}

package de.zeroskill.wtmi.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SyncTableStatePacket(int connectedPlayers, int readyPlayers) implements CustomPayload {
    public static final Id<SyncTableStatePacket> ID = new Id<>(Identifier.of("wtmi", "sync_table_state"));
    public static final PacketCodec<RegistryByteBuf, SyncTableStatePacket> CODEC = PacketCodec.tuple(
            PacketCodecs.INTEGER, SyncTableStatePacket::connectedPlayers,
            PacketCodecs.INTEGER, SyncTableStatePacket::readyPlayers,
            SyncTableStatePacket::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
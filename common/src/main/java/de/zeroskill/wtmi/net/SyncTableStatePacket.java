package de.zeroskill.wtmi.net;

import de.zeroskill.wtmi.Wtmi;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;

public record SyncTableStatePacket(int connectedPlayers, int readyPlayers) {
    public static final Identifier ID = new Identifier(Wtmi.MOD_ID, "sync_table_state");

    public void encode(PacketByteBuf buf) {
        buf.writeVarInt(connectedPlayers);
        buf.writeVarInt(readyPlayers);
    }

    public static SyncTableStatePacket decode(PacketByteBuf buf) {
        return new SyncTableStatePacket(buf.readVarInt(), buf.readVarInt());
    }
}
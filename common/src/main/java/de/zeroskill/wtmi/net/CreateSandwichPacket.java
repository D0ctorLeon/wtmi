package de.zeroskill.wtmi.net;

import de.zeroskill.wtmi.Wtmi;
import dev.architectury.networking.NetworkManager;
import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public record CreateSandwichPacket() {
    public static final Identifier ID = new Identifier(Wtmi.MOD_ID, "make_sandwich");

    public void encode(PacketByteBuf buf) {
        // Server validates the player's currently open SandwichScreenHandler directly.
    }

    public static CreateSandwichPacket decode(PacketByteBuf buf) {
        return new CreateSandwichPacket();
    }

    public static void sendToServer() {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        NetworkManager.sendToServer(ID, buf);
    }

    public static void sendToServer(BlockPos pos) {
        sendToServer();
    }
}

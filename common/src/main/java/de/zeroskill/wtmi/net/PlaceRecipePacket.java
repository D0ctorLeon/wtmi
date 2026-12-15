package de.zeroskill.wtmi.net;

import de.zeroskill.wtmi.Wtmi;
import dev.architectury.networking.NetworkManager;
import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public record PlaceRecipePacket(String recipeName) {
    public static final Identifier ID = new Identifier(Wtmi.MOD_ID, "place_recipe");

    public void encode(PacketByteBuf buf) {
        buf.writeString(recipeName != null ? recipeName : "");
    }

    public static PlaceRecipePacket decode(PacketByteBuf buf) {
        return new PlaceRecipePacket(buf.readString(32767));
    }

    public static void sendToServer(String recipeName) {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        new PlaceRecipePacket(recipeName).encode(buf);
        NetworkManager.sendToServer(ID, buf);
    }

    public static void sendToServer(BlockPos pos, String recipeName) {
        sendToServer(recipeName);
    }
}
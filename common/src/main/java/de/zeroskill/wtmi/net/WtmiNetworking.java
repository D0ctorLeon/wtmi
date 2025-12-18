package de.zeroskill.wtmi.net;

import de.zeroskill.wtmi.client.screen.SandwichScreen;
import de.zeroskill.wtmi.client.screen.SandwichScreenHandler;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

public class WtmiNetworking {
    public static void registerPackets() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, CreateSandwichPacket.ID, CreateSandwichPacket.CODEC,
                (packet, context) -> context.queue(() -> handlePlayerReady(context.getPlayer())));

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, TakeSandwichPacket.ID, TakeSandwichPacket.CODEC,
                (packet, context) -> context.queue(() -> handleTakeSandwich(context.getPlayer())));

        //NetworkManager.registerReceiver(NetworkManager.Side.C2S, DevPreviewPacket.ID, DevPreviewPacket.CODEC,
        //        (packet, context) -> context.queue(() -> handleDevPreview(context.getPlayer())));
    }

    private static void handlePlayerReady(PlayerEntity player) {
        if (player.currentScreenHandler instanceof SandwichScreenHandler handler) {
            if (handler.blockEntity != null) handler.blockEntity.toggleReady(player);
        }
    }

    private static void handleTakeSandwich(PlayerEntity player) {
        if (player.currentScreenHandler instanceof SandwichScreenHandler handler) {
            if (handler.blockEntity != null) {
                handler.blockEntity.attemptTakeSandwich(player);
            }
        }
    }

    private static void handleDevPreview(PlayerEntity player) {
        // Logic to calculate result without consuming, then send S2C packet with item info
    }
}


package de.zeroskill.wtmi.net;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.client.screen.SandwichScreenHandler;
import de.zeroskill.wtmi.data.WtmiDataManager;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public class WtmiNetworking {
    public static void registerPackets() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, CreateSandwichPacket.ID, CreateSandwichPacket.CODEC,
                (packet, context) -> context.queue(() -> handleCraftSandwich(context.getPlayer())));

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, PlaceRecipePacket.ID, PlaceRecipePacket.CODEC,
                (packet, context) -> context.queue(() -> handlePlaceRecipe(context.getPlayer(), packet.recipeName())));

        if (Platform.getEnvironment() == Env.CLIENT) {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, SyncWtmiDataPacket.ID, SyncWtmiDataPacket.CODEC,
                    (packet, context) -> context.queue(() -> {
                        try {
                            WtmiDataManager.applyClientSyncedSnapshot(packet.toSnapshot());
                        } catch (Exception e) {
                            Wtmi.LOGGER.error("[WTMI] Failed to decode server-synced datapack snapshot", e);
                        }
                    }));
        } else {
            NetworkManager.registerS2CPayloadType(SyncWtmiDataPacket.ID, SyncWtmiDataPacket.CODEC);
        }
    }

    private static void handleCraftSandwich(PlayerEntity player) {
        if (player instanceof ServerPlayerEntity serverPlayer
                && serverPlayer.currentScreenHandler instanceof SandwichScreenHandler handler
                && handler.blockEntity != null) {
            handler.blockEntity.craftSandwich(serverPlayer);
        }
    }

    private static void handlePlaceRecipe(PlayerEntity player, String recipeId) {
        if (player instanceof ServerPlayerEntity serverPlayer
                && serverPlayer.currentScreenHandler instanceof SandwichScreenHandler handler
                && handler.blockEntity != null) {
            handler.blockEntity.applyRecipe(serverPlayer, recipeId);
        }
    }
}

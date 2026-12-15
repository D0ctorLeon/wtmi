package de.zeroskill.wtmi.net;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.client.screen.SandwichScreenHandler;
import de.zeroskill.wtmi.data.WtmiDataManager;
import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public class WtmiNetworking {
    public static void init() {
        registerPackets();
    }

    public static void registerPackets() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, CreateSandwichPacket.ID,
                (buf, context) -> context.queue(() -> handleCraftSandwich(context.getPlayer())));

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, PlaceRecipePacket.ID,
                (buf, context) -> {
                    PlaceRecipePacket packet = PlaceRecipePacket.decode(buf);
                    context.queue(() -> handlePlaceRecipe(context.getPlayer(), packet.recipeName()));
                });

        EnvExecutor.runInEnv(Env.CLIENT, () -> () ->
                NetworkManager.registerReceiver(NetworkManager.Side.S2C, SyncWtmiDataPacket.ID,
                        (buf, context) -> {
                            SyncWtmiDataPacket packet = SyncWtmiDataPacket.decode(buf);
                            context.queue(() -> {
                                try {
                                    WtmiDataManager.applyClientSyncedSnapshot(packet.toSnapshot());
                                } catch (Exception e) {
                                    Wtmi.LOGGER.error("[WTMI] Failed to decode server-synced datapack snapshot", e);
                                }
                            });
                        })
        );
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

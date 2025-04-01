package de.zeroskill.wtmi.tradeoffers;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOffers;
import net.minecraft.village.TradedItem;
import org.jetbrains.annotations.Nullable;

import java.io.InputStreamReader;
import java.util.*;

public class TradeOfferUtil {

    private static final String TRADES_PATH = "/data/wtmi/villager_trades/sandwich_maker_profession_trades.json";
    private static final Map<Integer, List<TradeOffers.Factory>> tradeMap = new HashMap<>();

    public static void loadTrades() {
        tradeMap.clear(); // Clear previous trades if reloading
        try (InputStreamReader reader = new InputStreamReader(
                Objects.requireNonNull(TradeOfferUtil.class.getResourceAsStream(TRADES_PATH)))) {

            JsonObject jsonObject = JsonParser.parseReader(reader).getAsJsonObject();
            for (String levelKey : jsonObject.keySet()) {
                int level = Integer.parseInt(levelKey);
                JsonArray trades = jsonObject.getAsJsonArray(levelKey);
                List<TradeOffers.Factory> factories = new ArrayList<>();

                for (JsonElement element : trades) {
                    try { // Add try-catch around individual trade parsing
                        JsonObject tradeObject = element.getAsJsonObject().getAsJsonObject("trade");

                        // --- Parse First Buy Item ---
                        JsonObject buyObject = tradeObject.getAsJsonObject("buy");
                        Item buyItem = getItem(buyObject.get("item").getAsString());
                        int buyCount = buyObject.get("count").getAsInt();
                        TradedItem firstBuy = new TradedItem(buyItem, buyCount); // Create TradedItem directly

                        // --- Parse Optional Second Buy Item (buy_extra) ---
                        Optional<TradedItem> secondBuy = Optional.empty(); // Default to empty
                        if (tradeObject.has("buy_extra")) {
                            JsonObject buyExtraObject = tradeObject.getAsJsonObject("buy_extra");
                            Item buyExtraItem = getItem(buyExtraObject.get("item").getAsString());
                            int buyExtraCount = buyExtraObject.get("count").getAsInt();
                            secondBuy = Optional.of(new TradedItem(buyExtraItem, buyExtraCount));
                        }

                        // --- Parse Sell Item ---
                        JsonObject sellObject = tradeObject.getAsJsonObject("sell");
                        Item sellItem = getItem(sellObject.get("item").getAsString());
                        int sellCount = sellObject.get("count").getAsInt();
                        // We need the ItemStack for the factory/TradeOffer constructor
                        ItemStack sellItemStack = new ItemStack(sellItem, sellCount);

                        // --- Parse Trade Parameters ---
                        int maxUses = tradeObject.get("max_uses").getAsInt();
                        int experience = tradeObject.get("experience").getAsInt();
                        float priceMultiplier = tradeObject.get("price_multiplier").getAsFloat();

                        // --- Parse Optional Sell Extra (For Information/Logging - Cannot be added to vanilla TradeOffer easily) ---
                        Optional<ItemStack> sellExtraStack = Optional.empty();
                        if (tradeObject.has("sell_extra")) {
                            try {
                                JsonObject sellExtraObject = tradeObject.getAsJsonObject("sell_extra");
                                Item sellExtraItem = getItem(sellExtraObject.get("item").getAsString());
                                int sellExtraCount = sellExtraObject.get("count").getAsInt();
                                sellExtraStack = Optional.of(new ItemStack(sellExtraItem, sellExtraCount));
                                // NOTE: We parse sell_extra here, but the standard TradeOffer class
                                // doesn't support it. This info is currently unused but parsed.
                                // Implementing it would require more advanced modding techniques.
                                // System.out.println("Parsed sell_extra: " + sellExtraStack.get()); // Optional: Log if needed
                            } catch (Exception ex) {
                                System.err.println("Failed to parse 'sell_extra' for a trade: " + tradeObject + "\nError: " + ex.getMessage());
                            }
                        }


                        // Prevent identical buy/sell trades (basic check)
                        if (firstBuy.itemStack().getItem().equals(sellItem) && firstBuy.count() == sellCount && secondBuy.isEmpty()) {
                            System.out.println("Skipping identical buy/sell trade: " + tradeObject); // Optional log
                            continue;
                        }

                        // Create the trade offer factory using the parsed data
                        factories.add(createTradeOfferFactory(firstBuy, secondBuy, sellItemStack, maxUses, experience, priceMultiplier));

                    } catch (Exception e) {
                        // Log error for the specific trade and continue with others
                        System.err.println("Failed to parse trade: " + element.toString() + "\nError: " + e.getMessage());
                        // Optionally print stack trace: e.printStackTrace();
                    }
                }
                if (!factories.isEmpty()) {
                    tradeMap.put(level, factories);
                }
            }
        } catch (Exception e) {
            // This catches errors reading the file itself or major JSON structure issues
            throw new RuntimeException("Failed to load villager trades from JSON: " + TRADES_PATH, e);
        }
    }

    // Updated signature to accept TradedItem objects directly
    private static TradeOffers.Factory createTradeOfferFactory(
            TradedItem firstBuy, Optional<TradedItem> secondBuy, ItemStack sellItemStack,
            int maxUses, int experience, float priceMultiplier) {

        Item firstBuyItem = firstBuy.itemStack().getItem(); // Get Item from TradedItem
        Item sellItem = sellItemStack.getItem(); // Get Item from ItemStack

        // --- Logic Adjustment ---
        // If a second buy item exists, OR if it's an item-for-item trade (no emeralds),
        // use our custom factory which supports the second buy item.
        // Otherwise, use vanilla factories for simple emerald trades.

        if (secondBuy.isPresent() || (firstBuyItem != Items.EMERALD && sellItem != Items.EMERALD)) {
            // Use custom factory if second buy item exists or if it's item-for-item
            return new ItemForOtherItemFactory(firstBuy, secondBuy, sellItemStack, maxUses, experience, priceMultiplier);
        } else if (firstBuyItem == Items.EMERALD) {
            // Villager BUYS emeralds (simple trade, no second buy item handled here by vanilla factory)
            // SellItemFactory(ItemConvertible item, int price, int count, int maxUses, int experience, float multiplier)
            return new TradeOffers.SellItemFactory(sellItemStack, firstBuy.count(), sellItemStack.getCount(), maxUses, experience, priceMultiplier);
        } else { // sellItem == Items.EMERALD must be true here
            // Villager SELLS emeralds (simple trade, no second buy item handled here by vanilla factory)
            // BuyItemFactory(ItemConvertible item, int price, int maxUses, int experience, int count) -> Note: 'count' seems incorrect here based on standard usage, price is emeralds? Let's assume price is buyCount
            // Let's try BuyForOneEmeraldFactory as it's common: BuyForOneEmeraldFactory(ItemConvertible item, int count, int maxUses, int experience)
            // Assuming sellCount is the number of emeralds... Need clarification on BuyItemFactory exact params/usage if not BuyForOneEmeraldFactory.
            // For safety, let's use the custom factory if unsure, as it works generally. Reverting to custom factory for now.
            // return new TradeOffers.BuyItemFactory(firstBuyItem, firstBuy.count(), maxUses, experience, sellItemStack.getCount()); // Potentially wrong params for BuyItemFactory

            // Using the custom factory is safer as it correctly handles the TradeOffer constructor
            return new ItemForOtherItemFactory(firstBuy, secondBuy, sellItemStack, maxUses, experience, priceMultiplier);
        }
    }


    private static Item getItem(String id) {
        Identifier identifier = Identifier.of(id);
        Item item = Registries.ITEM.get(identifier);
        if (item == Items.AIR && !id.equals("minecraft:air")) { // Check if lookup failed
            throw new IllegalArgumentException("Unknown item ID: " + id);
        }
        return item;
    }

    public static Map<Integer, TradeOffers.Factory[]> getTradeMap() {
        Map<Integer, TradeOffers.Factory[]> result = new HashMap<>();
        for (Map.Entry<Integer, List<TradeOffers.Factory>> entry : tradeMap.entrySet()) {
            result.put(entry.getKey(), entry.getValue().toArray(new TradeOffers.Factory[0]));
        }
        return result;
    }
    public static Int2ObjectMap<TradeOffers.Factory[]> copyToFastUtilMap(Map<Integer, TradeOffers.Factory[]> map) {
        return new Int2ObjectOpenHashMap<>(map);
    }

    // --- Updated Custom Factory ---
    // Renamed slightly for clarity and updated to handle Optional<TradedItem>
    private static class CustomTradeFactory implements TradeOffers.Factory {
        private final TradedItem firstBuy;
        private final Optional<TradedItem> secondBuy; // Use Optional<>
        private final ItemStack sell; // Store as ItemStack
        private final int maxUses;
        private final int experience;
        private final float priceMultiplier;

        // Updated constructor
        public CustomTradeFactory(TradedItem firstBuy, Optional<TradedItem> secondBuy, ItemStack sellStack, int maxUses, int experience, float priceMultiplier) {
            this.firstBuy = firstBuy;
            this.secondBuy = secondBuy; // Store the Optional directly
            this.sell = sellStack;
            this.maxUses = maxUses;
            this.experience = experience;
            this.priceMultiplier = priceMultiplier;
        }

        @Override
        public @Nullable TradeOffer create(Entity entity, net.minecraft.util.math.random.Random random) {
            // Use the TradeOffer constructor that accepts Optional<TradedItem>
            // TradeOffer(TradedItem firstBuyItem, Optional<TradedItem> secondBuyItem, ItemStack sellItem, int maxUses, int merchantExperience, float priceMultiplier)
            return new TradeOffer(this.firstBuy, this.secondBuy, this.sell, this.maxUses, this.experience, this.priceMultiplier);
        }
    }

    // Keep old name reference if needed elsewhere, or rename all usages to CustomTradeFactory
    private static class ItemForOtherItemFactory extends CustomTradeFactory {
        public ItemForOtherItemFactory(TradedItem firstBuy, Optional<TradedItem> secondBuy, ItemStack sellStack, int maxUses, int experience, float priceMultiplier) {
            super(firstBuy, secondBuy, sellStack, maxUses, experience, priceMultiplier);
        }
        // Overloaded constructor for compatibility if needed, assuming no second buy item
        public ItemForOtherItemFactory(Item buyItem, int buyCount, Item sellItem, int sellCount, int maxUses, int experience, float priceMultiplier) {
            super(new TradedItem(buyItem, buyCount), Optional.empty(), new ItemStack(sellItem, sellCount), maxUses, experience, priceMultiplier);
        }
    }


}


package de.zeroskill.wtmi.tradeoffers;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.data.VillagerTradeDefinition;
import de.zeroskill.wtmi.data.WtmiDataSnapshot;
import de.zeroskill.wtmi.init.VillagerProfessionsInit;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOffers;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Reloadable villager trade helper backed by {@link WtmiDataSnapshot}.
 * Replaces the profession's leveled trade table atomically on each reload without duplicating offers.
 */
public class TradeOfferUtil {

    private static final String DEFAULT_TRADES_PATH = "/data/wtmi/villager_trades/sandwich_maker_profession_trades.json";
    private static volatile Map<Integer, List<TradeOffers.Factory>> tradeMap = new HashMap<>();

    public static void loadTrades() {
        List<VillagerTradeDefinition> defaults = loadBundledDefaultTrades();
        applyDefinitions(defaults);
    }

    public static void applySnapshot(WtmiDataSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        applyDefinitions(snapshot.enabledTrades());
        try {
            VillagerProfession profession = VillagerProfessionsInit.SANDWICH_MAKER.get();
            if (profession != null) {
                TradeOffers.PROFESSION_TO_LEVELED_TRADE.put(profession, copyToFastUtilMap(getTradeMap()));
            }
        } catch (Exception e) {
            Wtmi.LOGGER.warn("[WTMI] Could not refresh TradeOffers.PROFESSION_TO_LEVELED_TRADE on reload: {}", e.getMessage());
        }
    }

    private static void applyDefinitions(List<VillagerTradeDefinition> definitions) {
        Map<Integer, List<TradeOffers.Factory>> nextMap = new HashMap<>();
        for (VillagerTradeDefinition def : definitions) {
            if (!def.isEnabled()) {
                continue;
            }
            try {
                Item buyItem = getItem(def.buyItem());
                TradedItem firstBuy = new TradedItem(buyItem, def.buyCount());

                Optional<TradedItem> secondBuy = Optional.empty();
                if (def.buyExtraItem() != null) {
                    Item buyExtra = getItem(def.buyExtraItem());
                    secondBuy = Optional.of(new TradedItem(buyExtra, def.buyExtraCount()));
                }

                Item sellItem = getItem(def.sellItem());
                ItemStack sellStack = new ItemStack(sellItem, def.sellCount());

                if (firstBuy.itemStack().getItem().equals(sellItem)
                        && firstBuy.count() == def.sellCount()
                        && secondBuy.isEmpty()) {
                    continue;
                }

                TradeOffers.Factory factory = createTradeOfferFactory(
                        firstBuy, secondBuy, sellStack,
                        def.maxUses(), def.experience(), def.priceMultiplier()
                );
                nextMap.computeIfAbsent(def.level(), k -> new ArrayList<>()).add(factory);
            } catch (Exception e) {
                Wtmi.LOGGER.warn("[WTMI] Skipping villager trade {} due to error: {}", def.id(), e.getMessage());
            }
        }
        tradeMap = nextMap;
    }

    private static List<VillagerTradeDefinition> loadBundledDefaultTrades() {
        List<VillagerTradeDefinition> out = new ArrayList<>();
        try (InputStream stream = TradeOfferUtil.class.getResourceAsStream(DEFAULT_TRADES_PATH)) {
            if (stream == null) {
                return out;
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                JsonArray arr = root.getAsJsonArray("trades");
                if (arr == null) {
                    return out;
                }
                for (JsonElement el : arr) {
                    JsonObject t = el.getAsJsonObject();
                    String id = t.get("id").getAsString();
                    int level = t.get("level").getAsInt();
                    boolean enabled = !t.has("enabled") || t.get("enabled").getAsBoolean();
                    JsonObject buy = t.getAsJsonObject("buy");
                    String buyItem = buy.get("item").getAsString();
                    int buyCount = buy.get("count").getAsInt();
                    String buyExtraItem = null;
                    int buyExtraCount = 0;
                    if (t.has("buy_extra") && t.get("buy_extra").isJsonObject()) {
                        JsonObject extra = t.getAsJsonObject("buy_extra");
                        buyExtraItem = extra.get("item").getAsString();
                        buyExtraCount = extra.get("count").getAsInt();
                    }
                    JsonObject sell = t.getAsJsonObject("sell");
                    String sellItem = sell.get("item").getAsString();
                    int sellCount = sell.get("count").getAsInt();
                    int maxUses = t.get("max_uses").getAsInt();
                    int experience = t.get("experience").getAsInt();
                    float priceMultiplier = t.get("price_multiplier").getAsFloat();
                    out.add(new VillagerTradeDefinition(
                            id, level, enabled,
                            buyItem, buyCount, buyExtraItem, buyExtraCount,
                            sellItem, sellCount, maxUses, experience, priceMultiplier
                    ));
                }
            }
        } catch (Exception e) {
            Wtmi.LOGGER.error("[WTMI] Failed to load bundled default villager trades from {}", DEFAULT_TRADES_PATH, e);
        }
        return out;
    }

    private static TradeOffers.Factory createTradeOfferFactory(
            TradedItem firstBuy, Optional<TradedItem> secondBuy, ItemStack sellItemStack,
            int maxUses, int experience, float priceMultiplier) {
        Item firstBuyItem = firstBuy.itemStack().getItem();
        if (secondBuy.isEmpty() && firstBuyItem == Items.EMERALD) {
            return new TradeOffers.SellItemFactory(sellItemStack, firstBuy.count(), sellItemStack.getCount(), maxUses, experience, priceMultiplier);
        }
        return new CustomTradeFactory(firstBuy, secondBuy, sellItemStack, maxUses, experience, priceMultiplier);
    }

    private static Item getItem(String id) {
        Identifier identifier = Identifier.of(id);
        Item item = Registries.ITEM.get(identifier);
        if (item == Items.AIR && !"minecraft:air".equals(id)) {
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

    private static class CustomTradeFactory implements TradeOffers.Factory {
        private final TradedItem firstBuy;
        private final Optional<TradedItem> secondBuy;
        private final ItemStack sell;
        private final int maxUses;
        private final int experience;
        private final float priceMultiplier;

        public CustomTradeFactory(TradedItem firstBuy, Optional<TradedItem> secondBuy, ItemStack sellStack, int maxUses, int experience, float priceMultiplier) {
            this.firstBuy = firstBuy;
            this.secondBuy = secondBuy;
            this.sell = sellStack;
            this.maxUses = maxUses;
            this.experience = experience;
            this.priceMultiplier = priceMultiplier;
        }

        @Override
        public @Nullable TradeOffer create(Entity entity, net.minecraft.util.math.random.Random random) {
            return new TradeOffer(this.firstBuy, this.secondBuy, this.sell.copy(), this.maxUses, this.experience, this.priceMultiplier);
        }
    }
}

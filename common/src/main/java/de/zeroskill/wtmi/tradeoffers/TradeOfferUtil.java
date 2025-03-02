package de.zeroskill.wtmi.tradeoffers;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.village.TradeOffers;

import java.io.InputStreamReader;
import java.util.*;

public class TradeOfferUtil {

    private static final String TRADES_PATH = "/data/wtmi/villager_trades/picnic_table_profession.json";
    private static final Map<Integer, List<TradeOffers.Factory>> tradeMap = new HashMap<>();

    public static void loadTrades() {
        try (InputStreamReader reader = new InputStreamReader(
                Objects.requireNonNull(TradeOfferUtil.class.getResourceAsStream(TRADES_PATH)))) {

            JsonObject jsonObject = JsonParser.parseReader(reader).getAsJsonObject();
            for (String levelKey : jsonObject.keySet()) {
                int level = Integer.parseInt(levelKey);
                JsonArray trades = jsonObject.getAsJsonArray(levelKey);
                List<TradeOffers.Factory> factories = new ArrayList<>();

                for (JsonElement element : trades) {
                    JsonObject tradeObject = element.getAsJsonObject().getAsJsonObject("trade");

                    JsonObject buyObject = tradeObject.getAsJsonObject("buy");
                    Item buyItem = getItem(buyObject.get("item").getAsString());
                    int buyCount = buyObject.get("count").getAsInt();

                    JsonObject sellObject = tradeObject.getAsJsonObject("sell");
                    Item sellItem = getItem(sellObject.get("item").getAsString());
                    int sellCount = sellObject.get("count").getAsInt();

                    int maxUses = tradeObject.get("max_uses").getAsInt();
                    int experience = tradeObject.get("experience").getAsInt();
                    float priceMultiplier = tradeObject.get("price_multiplier").getAsFloat();

                    // Prevent identical buy/sell trades
                    if (buyItem.equals(sellItem) && buyCount == sellCount) {
                        continue;
                    }

                    // Create the trade offer.  This is the core logic.
                    factories.add(createTradeOfferFactory(buyItem, buyCount, sellItem, sellCount, maxUses, experience, priceMultiplier));
                }
                tradeMap.put(level, factories);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load villager trades from JSON", e);
        }
    }


    private static TradeOffers.Factory createTradeOfferFactory(Item buyItem, int buyCount, Item sellItem, int sellCount, int maxUses, int experience, float priceMultiplier) {
        //This is a two-way trade (villager buys AND sells)
        return new TradeOffers.SellItemFactory(sellItem, buyCount, sellCount, maxUses, experience,priceMultiplier);
    }

    private static Item getItem(String id) {
        Identifier identifier = Identifier.of(id);
        return Registries.ITEM.get(identifier);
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
}


package de.zeroskill.wtmi.data;

import de.zeroskill.wtmi.calculator.SandwichCatalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable atomic snapshot of all WTMI datapack data:
 * ingredients, condiments, fixed recipes, calculator rules, power settings, and villager trades.
 */
public final class WtmiDataSnapshot {
    private final SandwichCatalog catalog;
    private final PowerSettings powerSettings;
    private final Map<String, VillagerTradeDefinition> tradesById;
    private final boolean modifiedFromDefault;

    public WtmiDataSnapshot(
            SandwichCatalog catalog,
            PowerSettings powerSettings,
            Map<String, VillagerTradeDefinition> tradesById,
            boolean modifiedFromDefault
    ) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.powerSettings = Objects.requireNonNull(powerSettings, "powerSettings");
        Map<String, VillagerTradeDefinition> sortedTrades = new LinkedHashMap<>();
        if (tradesById != null) {
            List<String> keys = new ArrayList<>(tradesById.keySet());
            Collections.sort(keys);
            for (String key : keys) {
                VillagerTradeDefinition def = tradesById.get(key);
                if (def != null) {
                    sortedTrades.put(def.id(), def);
                }
            }
        }
        this.tradesById = Collections.unmodifiableMap(sortedTrades);
        this.modifiedFromDefault = modifiedFromDefault;
    }

    public SandwichCatalog catalog() {
        return catalog;
    }

    public PowerSettings powerSettings() {
        return powerSettings;
    }

    public Map<String, VillagerTradeDefinition> tradesById() {
        return tradesById;
    }

    public List<VillagerTradeDefinition> enabledTrades() {
        List<VillagerTradeDefinition> result = new ArrayList<>();
        for (VillagerTradeDefinition def : tradesById.values()) {
            if (def.isEnabled()) {
                result.add(def);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public boolean isModifiedFromDefault() {
        return modifiedFromDefault;
    }
}

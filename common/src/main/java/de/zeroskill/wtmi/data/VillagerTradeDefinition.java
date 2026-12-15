package de.zeroskill.wtmi.data;

import java.util.Objects;

/**
 * Immutable datapack-reloadable villager trade definition with stable ID and enable/disable support.
 */
public final class VillagerTradeDefinition {
    private final String id;
    private final int level;
    private final boolean enabled;
    private final String buyItem;
    private final int buyCount;
    private final String buyExtraItem;
    private final int buyExtraCount;
    private final String sellItem;
    private final int sellCount;
    private final int maxUses;
    private final int experience;
    private final float priceMultiplier;

    public VillagerTradeDefinition(
            String id,
            int level,
            boolean enabled,
            String buyItem,
            int buyCount,
            String buyExtraItem,
            int buyExtraCount,
            String sellItem,
            int sellCount,
            int maxUses,
            int experience,
            float priceMultiplier
    ) {
        this.id = Objects.requireNonNull(id, "id");
        if (level < 1 || level > 5) {
            throw new IllegalArgumentException("Trade " + id + " level must be 1..5, got " + level);
        }
        this.level = level;
        this.enabled = enabled;
        this.buyItem = Objects.requireNonNull(buyItem, "buyItem");
        if (buyCount <= 0) {
            throw new IllegalArgumentException("Trade " + id + " buyCount must be > 0, got " + buyCount);
        }
        this.buyCount = buyCount;
        this.buyExtraItem = (buyExtraItem == null || buyExtraItem.isBlank()) ? null : buyExtraItem;
        if (this.buyExtraItem != null && buyExtraCount <= 0) {
            throw new IllegalArgumentException("Trade " + id + " buyExtraCount must be > 0 when buyExtraItem is present");
        }
        this.buyExtraCount = this.buyExtraItem != null ? buyExtraCount : 0;
        this.sellItem = Objects.requireNonNull(sellItem, "sellItem");
        if (sellCount <= 0) {
            throw new IllegalArgumentException("Trade " + id + " sellCount must be > 0, got " + sellCount);
        }
        this.sellCount = sellCount;
        if (maxUses <= 0) {
            throw new IllegalArgumentException("Trade " + id + " maxUses must be > 0, got " + maxUses);
        }
        this.maxUses = maxUses;
        if (experience < 0) {
            throw new IllegalArgumentException("Trade " + id + " experience must be >= 0, got " + experience);
        }
        this.experience = experience;
        if (Float.isNaN(priceMultiplier) || priceMultiplier < 0f) {
            throw new IllegalArgumentException("Trade " + id + " priceMultiplier must be >= 0, got " + priceMultiplier);
        }
        this.priceMultiplier = priceMultiplier;
    }

    public String id() {
        return id;
    }

    public int level() {
        return level;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String buyItem() {
        return buyItem;
    }

    public int buyCount() {
        return buyCount;
    }

    public String buyExtraItem() {
        return buyExtraItem;
    }

    public int buyExtraCount() {
        return buyExtraCount;
    }

    public String sellItem() {
        return sellItem;
    }

    public int sellCount() {
        return sellCount;
    }

    public int maxUses() {
        return maxUses;
    }

    public int experience() {
        return experience;
    }

    public float priceMultiplier() {
        return priceMultiplier;
    }
}

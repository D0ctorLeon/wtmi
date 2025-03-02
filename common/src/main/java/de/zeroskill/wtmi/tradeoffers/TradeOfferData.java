package de.zeroskill.wtmi.tradeoffers;

public class TradeOfferData {
    public String buyItem;
    public int buyCount;
    public String sellItem;
    public int sellCount;
    public int maxUses;
    public int experience;
    public float priceMultiplier;

    public TradeOfferData(String buyItem, int buyCount, String sellItem, int sellCount, int maxUses, int experience, float priceMultiplier) {
        this.buyItem = buyItem;
        this.buyCount = buyCount;
        this.sellItem = sellItem;
        this.sellCount = sellCount;
        this.maxUses = maxUses;
        this.experience = experience;
        this.priceMultiplier = priceMultiplier;
    }
}

package de.zeroskill.wtmi.init;

import com.google.common.collect.ImmutableSet;
import de.zeroskill.wtmi.platform.RegistryHelper;
import de.zeroskill.wtmi.tradeoffers.TradeOfferUtil;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.village.TradeOffers;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.poi.PointOfInterestType;

import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static de.zeroskill.wtmi.Wtmi.createStringID;

public class VillagerProfessionsInit {

    public static final Predicate<RegistryEntry<PointOfInterestType>> SANDWICH_MAKER_PREDICATE = (registryEntry) -> registryEntry.value() ==
            PointOfInterestTypesInit.SANDWICH_BLOCK_POI.get()
            || registryEntry.value() == PointOfInterestTypesInit.ACACIA_SANDWICH_TABLE_POI.get()
            || registryEntry.value() == PointOfInterestTypesInit.BAMBOO_SANDWICH_TABLE_POI.get()
            || registryEntry.value() == PointOfInterestTypesInit.BIRCH_SANDWICH_TABLE_POI.get()
            || registryEntry.value() == PointOfInterestTypesInit.CHERRY_SANDWICH_TABLE_POI.get()
            || registryEntry.value() == PointOfInterestTypesInit.CRIMSON_SANDWICH_TABLE_POI.get()
            || registryEntry.value() == PointOfInterestTypesInit.DARK_OAK_SANDWICH_TABLE_POI.get()
            || registryEntry.value() == PointOfInterestTypesInit.JUNGLE_SANDWICH_TABLE_POI.get()
            || registryEntry.value() == PointOfInterestTypesInit.MANGROVE_SANDWICH_TABLE_POI.get()
            || registryEntry.value() == PointOfInterestTypesInit.OAK_SANDWICH_TABLE_POI.get()
            || registryEntry.value() == PointOfInterestTypesInit.SPRUCE_SANDWICH_TABLE_POI.get()
            || registryEntry.value() == PointOfInterestTypesInit.WARPED_SANDWICH_TABLE_POI.get();

    public static final Supplier<VillagerProfession> SANDWICH_MAKER = RegistryHelper.registerVillagerProfession(
            "sandwich_maker",
            () -> new VillagerProfession(
                    createStringID("sandwich_maker"),
                    SANDWICH_MAKER_PREDICATE,
                    SANDWICH_MAKER_PREDICATE,
                    ImmutableSet.of(),
                    ImmutableSet.of(),
                    SoundEvents.ENTITY_VILLAGER_WORK_FARMER
            )
    );
    public static void init() {
        // Moved trade registration to happen *within* the enqueued task
    }

    // NEW METHOD: This is what will be called during FMLCommonSetupEvent
    public static void registerTrades() {
        TradeOfferUtil.loadTrades();
        Map<Integer, TradeOffers.Factory[]> tradeMap = TradeOfferUtil.getTradeMap();

        TradeOffers.PROFESSION_TO_LEVELED_TRADE.put(SANDWICH_MAKER.get(),
                TradeOfferUtil.copyToFastUtilMap(tradeMap)
        );
    }
}

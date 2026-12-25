package de.zeroskill.wtmi;

import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.calculator.FixedRecipeDefinition;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.VillagerTradeDefinition;
import de.zeroskill.wtmi.data.WtmiDataLoader;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.data.WtmiDataSnapshot;
import de.zeroskill.wtmi.data.WtmiRuntimeOverrides;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies fail-closed datapack validation, atomic snapshot preservation on invalid reload,
 * higher-priority datapack overrides (using the shipped example datapacks), snapshot sync codec,
 * and runtime overrides.
 */
class DatapackValidationTest {

    private static Path bundledDataRoot() {
        return Path.of("src/main/resources/data").toAbsolutePath();
    }

    private static Path examplePackDataRoot(String packName) {
        return Path.of("../docs/example_datapacks", packName, "data").toAbsolutePath().normalize();
    }

    @Test
    void invalidDatapackRejectedWithoutCorruptingActiveSnapshot(@TempDir Path tempDir) throws Exception {
        WtmiDataLoader.LoadResult validLoad = WtmiDataLoader.loadFromDirectories(List.of(bundledDataRoot()));
        assertTrue(validLoad.isSuccess());
        assertTrue(WtmiDataManager.tryApplyResult(validLoad));
        WtmiDataSnapshot before = WtmiDataManager.getSnapshot();

        // Create an invalid overlay with multiple errors (bad probability, bad size range, unknown filling ref, malformed JSON)
        Path badData = tempDir.resolve("data");
        Path badSettings = badData.resolve("wtmi/power_settings/default.json");
        Files.createDirectories(badSettings.getParent());
        Files.writeString(badSettings, """
                {
                  "default_duration_ticks": -10,
                  "encounter": { "force_chances": [0.5, 1.5, 1.0] }
                }
                """, StandardCharsets.UTF_8);

        Path badRecipe = badData.resolve("bad_pack/sandwich_recipes/broken.json");
        Files.createDirectories(badRecipe.getParent());
        Files.writeString(badRecipe, """
                {
                  "recipe_number": 999,
                  "name": "Broken",
                  "enabled": true,
                  "fillings": ["wtmi:does_not_exist"],
                  "condiments": ["wtmi:butter"],
                  "powers": [{ "power": "encounter_power", "type": "fire", "level": 1 }]
                }
                """, StandardCharsets.UTF_8);

        Path malformedJson = badData.resolve("bad_pack/villager_trades/broken_trade.json");
        Files.createDirectories(malformedJson.getParent());
        Files.writeString(malformedJson, "{ not valid json", StandardCharsets.UTF_8);

        WtmiDataLoader.LoadResult failed = WtmiDataLoader.loadFromDirectories(List.of(bundledDataRoot(), badData));
        assertFalse(failed.isSuccess(), "Invalid datapack must be rejected");
        assertTrue(failed.errors().size() >= 3, "Expected all validation errors reported: " + failed.errors());

        // Atomic preservation: applying failed result returns false and keeps previous snapshot intact
        assertFalse(WtmiDataManager.tryApplyResult(failed));
        assertSame(before, WtmiDataManager.getSnapshot(), "Active snapshot must remain unchanged after failed reload");
    }

    @Test
    void exampleDatapacksOverrideRecipesTradesAndPowerSettingsCleanly() {
        // 1. Custom recipe + disabled #1 Jambon-Beurre
        WtmiDataLoader.LoadResult recipeOverlay = WtmiDataLoader.loadFromDirectories(
                List.of(bundledDataRoot(), examplePackDataRoot("wtmi_custom_recipe_example"))
        );
        assertTrue(recipeOverlay.isSuccess(), () -> "Recipe example pack failed: " + recipeOverlay.errors());
        WtmiDataSnapshot recipeSnap = recipeOverlay.snapshot().orElseThrow();
        assertTrue(recipeSnap.isModifiedFromDefault());

        FixedRecipeDefinition jambon = recipeSnap.catalog().recipeById("wtmi:recipe_001_jambon_beurre").orElseThrow();
        assertFalse(jambon.isEnabled(), "Recipe #1 should be disabled by example pack");
        FixedRecipeDefinition dragonFeast = recipeSnap.catalog().recipeById("example_pack:dragon_feast").orElseThrow();
        assertTrue(dragonFeast.isEnabled());
        assertEquals("Dragon Feast Sandwich", dragonFeast.name());

        // 2. Custom trades (disabled ham, modified yogurt, added lvl5 sweet herba)
        WtmiDataLoader.LoadResult tradeOverlay = WtmiDataLoader.loadFromDirectories(
                List.of(bundledDataRoot(), examplePackDataRoot("wtmi_custom_trades_example"))
        );
        assertTrue(tradeOverlay.isSuccess(), () -> "Trades example pack failed: " + tradeOverlay.errors());
        WtmiDataSnapshot tradeSnap = tradeOverlay.snapshot().orElseThrow();

        assertFalse(tradeSnap.tradesById().get("wtmi:lvl1_ham").isEnabled());
        VillagerTradeDefinition yogurtTrade = tradeSnap.tradesById().get("wtmi:lvl1_yogurt");
        assertEquals("minecraft:emerald", yogurtTrade.buyItem());
        assertEquals(4, yogurtTrade.sellCount());
        assertTrue(tradeSnap.tradesById().containsKey("example_pack:lvl5_sweet_herba"));

        // 3. Custom power settings
        WtmiDataLoader.LoadResult powerOverlay = WtmiDataLoader.loadFromDirectories(
                List.of(bundledDataRoot(), examplePackDataRoot("wtmi_custom_power_settings_example"))
        );
        assertTrue(powerOverlay.isSuccess(), () -> "Power settings example pack failed: " + powerOverlay.errors());
        PowerSettings customSettings = powerOverlay.snapshot().orElseThrow().powerSettings();
        assertEquals(24000, customSettings.defaultDurationTicks());
        assertEquals(0.4, customSettings.encounterForceChance(1), 1e-9);
        assertEquals(140, customSettings.humungoRange(1).min());
        assertEquals(48, customSettings.teensyRange(3).max());

        // 4. Removing overlays returns cleanly to defaults
        WtmiDataLoader.LoadResult restored = WtmiDataLoader.loadFromDirectories(List.of(bundledDataRoot()));
        assertTrue(restored.isSuccess());
        assertEquals(36000, restored.snapshot().orElseThrow().powerSettings().defaultDurationTicks());
        assertTrue(restored.snapshot().orElseThrow().catalog().recipeById("wtmi:recipe_001_jambon_beurre").orElseThrow().isEnabled());
    }

    @Test
    void snapshotJsonSyncRoundTripPreservesData() {
        WtmiDataSnapshot original = WtmiDataLoader.loadFromDirectories(List.of(bundledDataRoot())).snapshot().orElseThrow();
        String json = WtmiDataLoader.serializeSnapshotToJson(original);
        WtmiDataSnapshot decoded = WtmiDataLoader.deserializeSnapshotFromJson(json);

        assertEquals(original.catalog().ingredientsById().size(), decoded.catalog().ingredientsById().size());
        assertEquals(original.catalog().condimentsById().size(), decoded.catalog().condimentsById().size());
        assertEquals(original.catalog().recipes().size(), decoded.catalog().recipes().size());
        assertEquals(original.powerSettings().defaultDurationTicks(), decoded.powerSettings().defaultDurationTicks());
        assertEquals(original.powerSettings().humungoRange(3).min(), decoded.powerSettings().humungoRange(3).min());
    }

    @Test
    void runtimeOverridesLayerPersistAndReset(@TempDir Path tempDir) throws Exception {
        PowerSettings base = PowerSettings.scarletVioletDefault();
        WtmiRuntimeOverrides overrides = new WtmiRuntimeOverrides();
        overrides.setDefaultDurationTicks(12000);
        overrides.setPowerEnabled(CalcPowerType.SPARKLING_POWER, false);
        overrides.setCatchingMultipliers(new double[]{1.5, 2.0, 3.0});

        Path file = tempDir.resolve("wtmi_overrides.json");
        overrides.save(file);

        WtmiRuntimeOverrides reloaded = new WtmiRuntimeOverrides();
        reloaded.load(file);

        PowerSettings effective = reloaded.applyTo(base);
        assertEquals(12000, effective.defaultDurationTicks());
        assertFalse(effective.isPowerEnabled(CalcPowerType.SPARKLING_POWER));
        assertTrue(effective.isPowerEnabled(CalcPowerType.ENCOUNTER_POWER));
        assertEquals(3.0, effective.catchingMultiplier(3), 1e-9);

        reloaded.clear();
        assertEquals(36000, reloaded.applyTo(base).defaultDurationTicks());
    }

    @Test
    void foreignNamespaceVillagerTradesAndPowerSettingsAreSafelyIgnored(@TempDir Path tempDir) throws Exception {
        Path foreignPackData = tempDir.resolve("data");

        // Foreign mod villager_trades with completely unrelated schema (no WTMI fields)
        Path foreignClericTrades = foreignPackData.resolve("other_villager_mod/villager_trades/cleric_trades.json");
        Files.createDirectories(foreignClericTrades.getParent());
        Files.writeString(foreignClericTrades, """
                {
                  "profession": "minecraft:cleric",
                  "offers": [
                    { "cost": "minecraft:rotten_flesh", "result": "minecraft:emerald" }
                  ]
                }
                """, StandardCharsets.UTF_8);

        // Foreign mod villager_trades that happens to use a "trades" key with non-WTMI elements
        Path foreignCustomTrades = foreignPackData.resolve("other_villager_mod/villager_trades/farmer_trades.json");
        Files.writeString(foreignCustomTrades, """
                {
                  "trades": [
                    { "wants": "minecraft:wheat", "gives": "minecraft:emerald" }
                  ]
                }
                """, StandardCharsets.UTF_8);

        // Foreign mod power_settings with unrelated schema
        Path foreignPowerSettings = foreignPackData.resolve("other_magic_mod/power_settings/mana_rules.json");
        Files.createDirectories(foreignPowerSettings.getParent());
        Files.writeString(foreignPowerSettings, """
                {
                  "max_mana": 500,
                  "regen_per_second": 5
                }
                """, StandardCharsets.UTF_8);

        WtmiDataLoader.LoadResult result = WtmiDataLoader.loadFromDirectories(List.of(bundledDataRoot(), foreignPackData));
        assertTrue(result.isSuccess(), () -> "Foreign mod files must not break WTMI reload: " + result.errors());
        WtmiDataSnapshot snap = result.snapshot().orElseThrow();
        assertEquals(35, snap.catalog().ingredientsById().size(), "All 35 SV fillings must load");
        assertEquals(23, snap.catalog().condimentsById().size(), "All 23 SV condiments must load");
        assertEquals(151, snap.catalog().recipes().size(), "All 151 SV recipes must load");
        assertEquals(151, snap.catalog().enabledRecipes().size(), "All 151 SV recipes must be enabled");
    }

    @Test
    void bundledDefaultSnapshotLoadsAll151RecipesOutOfTheBox() {
        WtmiDataSnapshot bundled = WtmiDataManager.loadBundledDefaultSnapshot();
        assertNotNull(bundled, "Bundled classpath default snapshot must load without ResourceManager");
        assertEquals(35, bundled.catalog().ingredientsById().size(), "Expected 35 bundled fillings");
        assertEquals(23, bundled.catalog().condimentsById().size(), "Expected 23 bundled condiments");
        assertEquals(151, bundled.catalog().recipes().size(), "Expected 151 bundled recipes");
        assertEquals(151, bundled.catalog().enabledRecipes().size(), "Expected 151 enabled bundled recipes");

        // Also verify WtmiDataManager.getCatalog() returns all 151 recipes immediately
        assertEquals(151, WtmiDataManager.getCatalog().recipes().size());
    }
}

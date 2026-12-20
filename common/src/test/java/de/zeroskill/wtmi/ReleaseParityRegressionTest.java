package de.zeroskill.wtmi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.zeroskill.wtmi.admin.WtmiSettingsMenu;
import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataLoader;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Release regression tests for 1.20.1 / Cobblemon 1.5.2:
 * SV default multipliers, admin multiplier scaling, 180 HUD textures, lang parity,
 * and picnic table loot table conditions.
 */
class ReleaseParityRegressionTest {

    @Test
    void scarletVioletDefaultsAndBundledJsonMatchSpec() {
        PowerSettings codeDefaults = PowerSettings.scarletVioletDefault();
        assertArrayEquals(new double[]{1.1, 1.3, 1.5}, codeDefaults.expPointMultipliers(), 1e-9);
        assertArrayEquals(new double[]{1.25, 1.5, 2.0}, codeDefaults.eggHatchSpeedMultipliers(), 1e-9);
        assertFalse(codeDefaults.isPowerEnabled(CalcPowerType.TITLE_POWER));
        assertFalse(codeDefaults.isPowerEnabled(CalcPowerType.RAID_POWER));
        assertTrue(codeDefaults.isPowerEnabled(CalcPowerType.ENCOUNTER_POWER));
        assertTrue(codeDefaults.isPowerEnabled(CalcPowerType.EGG_POWER));

        WtmiDataLoader.LoadResult loaded = WtmiDataLoader.loadFromDirectories(List.of(Path.of("src/main/resources/data")));
        assertTrue(loaded.isSuccess(), () -> "Bundled data failed to load: " + loaded.errors());
        PowerSettings jsonDefaults = loaded.snapshot().orElseThrow().powerSettings();
        assertArrayEquals(new double[]{1.1, 1.3, 1.5}, jsonDefaults.expPointMultipliers(), 1e-9);
        assertArrayEquals(new double[]{1.25, 1.5, 2.0}, jsonDefaults.eggHatchSpeedMultipliers(), 1e-9);
        assertFalse(jsonDefaults.isPowerEnabled(CalcPowerType.TITLE_POWER));
        assertFalse(jsonDefaults.isPowerEnabled(CalcPowerType.RAID_POWER));
    }

    @Test
    void adminScaleMultipliersScalesBonusDeltaAboveOne() {
        double[] base = {1.1, 1.3, 1.5};
        assertArrayEquals(
                new double[]{1.05, 1.15, 1.25},
                WtmiSettingsMenu.WtmiSettingsScreenHandler.scaleMultipliers(base, 0.5),
                1e-9
        );
        assertArrayEquals(
                new double[]{1.075, 1.225, 1.375},
                WtmiSettingsMenu.WtmiSettingsScreenHandler.scaleMultipliers(base, 0.75),
                1e-9
        );
        assertArrayEquals(
                new double[]{1.1, 1.3, 1.5},
                WtmiSettingsMenu.WtmiSettingsScreenHandler.scaleMultipliers(base, 1.0),
                1e-9
        );
        assertArrayEquals(
                new double[]{1.2, 1.6, 2.0},
                WtmiSettingsMenu.WtmiSettingsScreenHandler.scaleMultipliers(base, 2.0),
                1e-9
        );
    }

    @Test
    void all180StatusEffectTexturesExist() {
        Path texDir = Path.of("src/main/resources/assets/wtmi/textures/mob_effect");
        int checked = 0;
        for (CalcPowerType power : CalcPowerType.values()) {
            for (CalcElementType element : CalcElementType.values()) {
                Path expected = texDir.resolve(power.id() + "_" + element.id() + ".png");
                assertTrue(Files.isRegularFile(expected), "Missing HUD texture: " + expected);
                checked++;
            }
        }
        assertEquals(180, checked);
    }

    @Test
    void enUsAndDeDeLangFilesHaveFullParityAndFixedKeys() throws Exception {
        JsonObject en = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/wtmi/lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject de = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/wtmi/lang/de_de.json"), StandardCharsets.UTF_8)).getAsJsonObject();

        Set<String> enKeys = new TreeSet<>(en.keySet());
        Set<String> deKeys = new TreeSet<>(de.keySet());
        assertEquals(enKeys, deKeys, "en_us.json and de_de.json must have 100% key parity");

        assertTrue(en.has("entity.minecraft.villager.wtmi.sandwich_maker"));
        assertTrue(de.has("entity.minecraft.villager.wtmi.sandwich_maker"));

        for (CalcElementType element : CalcElementType.values()) {
            String key = "effect.wtmi.egg_power_" + element.id();
            assertEquals("Egg Power", en.get(key).getAsString(), "Unexpected en_us value for " + key);
            assertEquals("Ei-Kraft", de.get(key).getAsString(), "Unexpected de_de value for " + key);
        }
    }

    @Test
    void all11PicnicTableLootTablesRequirePartLeft() throws Exception {
        Path lootDir = Path.of("src/main/resources/data/wtmi/loot_tables/blocks");
        try (Stream<Path> files = Files.list(lootDir)) {
            List<Path> tables = files.filter(p -> p.getFileName().toString().endsWith("_picnic_table.json")).toList();
            assertEquals(11, tables.size());
            for (Path table : tables) {
                JsonObject root = JsonParser.parseString(Files.readString(table, StandardCharsets.UTF_8)).getAsJsonObject();
                boolean hasPartLeft = false;
                for (JsonElement condEl : root.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("conditions")) {
                    JsonObject cond = condEl.getAsJsonObject();
                    if ("minecraft:block_state_property".equals(cond.get("condition").getAsString())) {
                        JsonObject props = cond.getAsJsonObject("properties");
                        if (props != null && "left".equals(props.get("part").getAsString())) {
                            hasPartLeft = true;
                        }
                    }
                }
                assertTrue(hasPartLeft, "Loot table missing part=left condition: " + table.getFileName());
            }
        }
    }
}

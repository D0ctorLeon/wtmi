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

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Release regression tests for 1.0.0+1.21.1 fixes:
 * - SV default multipliers ([1.1, 1.3, 1.5] EXP, [1.25, 1.5, 2.0] Egg hatch speed)
 * - Delta-above-1.0 multiplier scaling in WtmiSettingsMenu
 * - Asset completeness (all 180 mob_effect PNGs, square PNG icon, pack.mcmeta)
 * - 100% lang key parity and localized Egg Power / Villager / Tooltip keys
 * - Explosion-safe part=left condition on all 11 picnic table loot tables
 */
class ReleaseRegressionTest {

    @Test
    void scarletVioletDefaultMultipliersMatchOfficialValues() {
        PowerSettings defaults = PowerSettings.scarletVioletDefault();
        assertArrayEquals(new double[]{1.1, 1.3, 1.5}, defaults.expPointMultipliers(), 1e-6);
        assertArrayEquals(new double[]{1.25, 1.5, 2.0}, defaults.eggHatchSpeedMultipliers(), 1e-6);

        WtmiDataLoader.LoadResult loaded = WtmiDataLoader.loadFromDirectories(
                List.of(java.nio.file.Path.of("src/main/resources/data").toAbsolutePath())
        );
        assertTrue(loaded.isSuccess(), "Bundled defaults failed: " + loaded.errors());
        PowerSettings jsonSettings = loaded.snapshot().orElseThrow().powerSettings();
        assertArrayEquals(new double[]{1.1, 1.3, 1.5}, jsonSettings.expPointMultipliers(), 1e-6);
        assertArrayEquals(new double[]{1.25, 1.5, 2.0}, jsonSettings.eggHatchSpeedMultipliers(), 1e-6);
    }

    @Test
    void scaleMultipliersScalesDeltaAboveOneAndNeverCreatesPenalties() {
        double[] expBase = {1.1, 1.3, 1.5};
        double[] half = WtmiSettingsMenu.scaleMultipliers(expBase, 0.5);
        assertArrayEquals(new double[]{1.05, 1.15, 1.25}, half, 1e-6);
        for (double v : half) {
            assertTrue(v >= 1.0, "0.5x scale must never turn a buff into a <1.0x penalty: " + v);
        }

        double[] threeQuarters = WtmiSettingsMenu.scaleMultipliers(expBase, 0.75);
        assertArrayEquals(new double[]{1.075, 1.225, 1.375}, threeQuarters, 1e-6);

        double[] doubled = WtmiSettingsMenu.scaleMultipliers(expBase, 2.0);
        assertArrayEquals(new double[]{1.2, 1.6, 2.0}, doubled, 1e-6);
    }

    @Test
    void all180MobEffectTexturesAndPngIconExist() throws Exception {
        ClassLoader cl = ReleaseRegressionTest.class.getClassLoader();
        int count = 0;
        for (CalcPowerType power : CalcPowerType.values()) {
            for (CalcElementType element : CalcElementType.values()) {
                String path = "assets/wtmi/textures/mob_effect/" + power.id() + "_" + element.id() + ".png";
                assertNotNull(cl.getResource(path), "Missing mob_effect texture: " + path);
                count++;
            }
        }
        assertEquals(180, count);

        try (InputStream iconIn = cl.getResourceAsStream("assets/wtmi/icon.png")) {
            assertNotNull(iconIn, "Missing assets/wtmi/icon.png");
            byte[] header = iconIn.readNBytes(4);
            assertArrayEquals(new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47}, header, "icon.png must be a valid PNG");
        }
        assertNotNull(cl.getResource("pack.mcmeta"), "Missing pack.mcmeta");
    }

    @Test
    void langFilesHaveFullKeyParityAndUpdatedKeys() throws Exception {
        JsonObject en = readJson("assets/wtmi/lang/en_us.json");
        JsonObject de = readJson("assets/wtmi/lang/de_de.json");

        Set<String> enKeys = en.keySet();
        Set<String> deKeys = de.keySet();
        assertEquals(enKeys, deKeys, "en_us.json and de_de.json must have 100% key parity");

        for (CalcElementType element : CalcElementType.values()) {
            String key = "effect.wtmi.egg_power_" + element.id();
            assertEquals("Egg Power", en.get(key).getAsString(), "Unexpected en_us value for " + key);
            assertEquals("Ei-Kraft", de.get(key).getAsString(), "Unexpected de_de value for " + key);
        }

        assertTrue(en.has("entity.minecraft.villager.wtmi.sandwich_maker"));
        assertTrue(de.has("entity.minecraft.villager.wtmi.sandwich_maker"));
        assertTrue(en.has("tooltip.wtmi.duration"));
        assertTrue(en.has("tooltip.wtmi.disabled"));
    }

    @Test
    void all11PicnicTableLootTablesRequirePartLeft() throws Exception {
        List<String> woods = List.of(
                "acacia", "bamboo", "birch", "cherry", "crimson",
                "dark_oak", "jungle", "mangrove", "oak", "spruce", "warped"
        );
        for (String wood : woods) {
            String path = "data/wtmi/loot_table/blocks/" + wood + "_picnic_table.json";
            JsonObject loot = readJson(path);
            var conditions = loot.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("conditions");
            boolean hasPartLeft = false;
            for (JsonElement elem : conditions) {
                JsonObject cond = elem.getAsJsonObject();
                if ("minecraft:block_state_property".equals(cond.get("condition").getAsString())) {
                    JsonObject props = cond.getAsJsonObject("properties");
                    if (props != null && "left".equals(props.get("part").getAsString())) {
                        hasPartLeft = true;
                    }
                }
            }
            assertTrue(hasPartLeft, "Loot table missing part=left condition: " + path);
        }
    }

    private static JsonObject readJson(String resourcePath) throws Exception {
        ClassLoader cl = ReleaseRegressionTest.class.getClassLoader();
        try (InputStream in = cl.getResourceAsStream(resourcePath)) {
            assertNotNull(in, "Missing resource: " + resourcePath);
            try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        }
    }
}

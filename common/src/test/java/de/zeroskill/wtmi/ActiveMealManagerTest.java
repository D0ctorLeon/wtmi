package de.zeroskill.wtmi;

import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.meal.ActiveMeal;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActiveMealManagerTest {

    private PowerSettings defaultSettings;

    @BeforeEach
    void setUp() {
        ActiveMealManager.clearAll();
        defaultSettings = PowerSettings.scarletVioletDefault();
    }

    @AfterEach
    void tearDown() {
        ActiveMealManager.clearAll();
    }

    @Test
    void mealExpiresAfterExactTickCount() {
        UUID player = UUID.randomUUID();
        ActiveMealManager.applyMeal(
                player,
                List.of(new CalculatedPower(CalcPowerType.ENCOUNTER_POWER, CalcElementType.FIRE, 3)),
                5,
                true
        );

        for (int i = 0; i < 4; i++) {
            List<UUID> expired = ActiveMealManager.tickAll();
            assertTrue(expired.isEmpty(), "Should not expire on tick " + (i + 1));
            assertEquals(3, ActiveMealManager.getPowerLevel(player, CalcPowerType.ENCOUNTER_POWER, CalcElementType.FIRE, null, defaultSettings));
        }

        List<UUID> expiredOn5 = ActiveMealManager.tickAll();
        assertEquals(List.of(player), expiredOn5);
        assertTrue(ActiveMealManager.getActiveMeal(player).isEmpty());
        assertEquals(0, ActiveMealManager.getPowerLevel(player, CalcPowerType.ENCOUNTER_POWER, CalcElementType.FIRE, null, defaultSettings));
    }

    @Test
    void eatingNewMealReplacesAllPriorPowers() {
        UUID player = UUID.randomUUID();
        ActiveMealManager.applyMeal(
                player,
                List.of(
                        new CalculatedPower(CalcPowerType.SPARKLING_POWER, CalcElementType.DRAGON, 3),
                        new CalculatedPower(CalcPowerType.TITLE_POWER, CalcElementType.DRAGON, 3),
                        new CalculatedPower(CalcPowerType.ENCOUNTER_POWER, CalcElementType.DRAGON, 3)
                ),
                1000,
                true
        );

        // Eat a different sandwich
        ActiveMealManager.applyMeal(
                player,
                List.of(new CalculatedPower(CalcPowerType.CATCHING_POWER, CalcElementType.WATER, 2)),
                500,
                true
        );

        assertEquals(0, ActiveMealManager.getPowerLevel(player, CalcPowerType.SPARKLING_POWER, CalcElementType.DRAGON, null, defaultSettings));
        assertEquals(0, ActiveMealManager.getPowerLevel(player, CalcPowerType.ENCOUNTER_POWER, CalcElementType.DRAGON, null, defaultSettings));
        assertEquals(2, ActiveMealManager.getPowerLevel(player, CalcPowerType.CATCHING_POWER, CalcElementType.WATER, null, defaultSettings));
        Optional<ActiveMeal> meal = ActiveMealManager.getActiveMeal(player);
        assertTrue(meal.isPresent());
        assertEquals(500, meal.get().remainingTicks());
        assertEquals(1, meal.get().powers().size());
    }

    @Test
    void multiPlayerMealsAreStrictlyIsolated() {
        UUID playerA = UUID.randomUUID();
        UUID playerB = UUID.randomUUID();

        ActiveMealManager.applyMeal(
                playerA,
                List.of(new CalculatedPower(CalcPowerType.ENCOUNTER_POWER, CalcElementType.FIRE, 3)),
                10,
                true
        );
        ActiveMealManager.applyMeal(
                playerB,
                List.of(new CalculatedPower(CalcPowerType.ENCOUNTER_POWER, CalcElementType.WATER, 2)),
                20,
                true
        );

        // Player A has Fire Lv3, NOT Water
        assertEquals(3, ActiveMealManager.getPowerLevel(playerA, CalcPowerType.ENCOUNTER_POWER, CalcElementType.FIRE, null, defaultSettings));
        assertEquals(0, ActiveMealManager.getPowerLevel(playerA, CalcPowerType.ENCOUNTER_POWER, CalcElementType.WATER, null, defaultSettings));

        // Player B has Water Lv2, NOT Fire
        assertEquals(2, ActiveMealManager.getPowerLevel(playerB, CalcPowerType.ENCOUNTER_POWER, CalcElementType.WATER, null, defaultSettings));
        assertEquals(0, ActiveMealManager.getPowerLevel(playerB, CalcPowerType.ENCOUNTER_POWER, CalcElementType.FIRE, null, defaultSettings));

        // Tick 10 times: Player A expires, Player B remains active with 10 ticks left
        for (int i = 0; i < 10; i++) {
            ActiveMealManager.tickAll();
        }
        assertTrue(ActiveMealManager.getActiveMeal(playerA).isEmpty());
        assertTrue(ActiveMealManager.getActiveMeal(playerB).isPresent());
        assertEquals(10, ActiveMealManager.getActiveMeal(playerB).get().remainingTicks());
    }

    @Test
    void dualTypeAndTypelessEggPowerAndDisabledPowerHandling() {
        UUID player = UUID.randomUUID();
        ActiveMealManager.applyMeal(
                player,
                List.of(
                        new CalculatedPower(CalcPowerType.EXP_POINT_POWER, CalcElementType.FLYING, 2),
                        new CalculatedPower(CalcPowerType.EGG_POWER, null, 3)
                ),
                36000,
                true
        );

        // Matches secondary type (e.g. Charizard: Fire / Flying)
        assertEquals(2, ActiveMealManager.getPowerLevel(player, CalcPowerType.EXP_POINT_POWER, CalcElementType.FIRE, CalcElementType.FLYING, defaultSettings));
        // Does not match unrelated dual type
        assertEquals(0, ActiveMealManager.getPowerLevel(player, CalcPowerType.EXP_POINT_POWER, CalcElementType.WATER, CalcElementType.GROUND, defaultSettings));
        // Typeless Egg Power matches directly
        assertEquals(3, ActiveMealManager.getPowerLevel(player, CalcPowerType.EGG_POWER, defaultSettings));

        // Disabled power returns 0
        EnumMap<CalcPowerType, Boolean> enabled = new EnumMap<>(CalcPowerType.class);
        for (CalcPowerType pt : CalcPowerType.values()) {
            enabled.put(pt, pt != CalcPowerType.EXP_POINT_POWER);
        }
        PowerSettings disabledExp = new PowerSettings(
                defaultSettings.defaultDurationTicks(),
                defaultSettings.persistAcrossRestart(),
                defaultSettings.persistAcrossDeath(),
                defaultSettings.replaceActiveMealOnEat(),
                enabled,
                defaultSettings.encounterForceChances(),
                defaultSettings.encounterFallbackStrategy(),
                defaultSettings.catchingMultipliers(),
                defaultSettings.expPointMultipliers(),
                defaultSettings.itemDropExtraChances(),
                defaultSettings.sparklingExtraRolls(),
                defaultSettings.titleExtraRolls(),
                defaultSettings.humungoRanges(),
                defaultSettings.humungoScaleMapping(),
                defaultSettings.teensyRanges(),
                defaultSettings.teensyScaleMapping(),
                defaultSettings.eggHatchSpeedMultipliers(),
                defaultSettings.raidExtraRewards(),
                defaultSettings.calculatorRules()
        );
        assertEquals(0, ActiveMealManager.getPowerLevel(player, CalcPowerType.EXP_POINT_POWER, CalcElementType.FLYING, null, disabledExp));
    }

    @Test
    void clearAllSimulatesServerRestartNonPersistence() {
        UUID player = UUID.randomUUID();
        ActiveMealManager.applyMeal(
                player,
                List.of(new CalculatedPower(CalcPowerType.SPARKLING_POWER, CalcElementType.FAIRY, 3)),
                36000,
                true
        );
        assertEquals(1, ActiveMealManager.getActiveCount());
        assertFalse(defaultSettings.persistAcrossRestart());

        ActiveMealManager.clearAll();
        assertEquals(0, ActiveMealManager.getActiveCount());
        assertTrue(ActiveMealManager.getActiveMeal(player).isEmpty());
    }

    @Test
    void externalEffectAddUpdateAndSinglePowerRemoval() {
        UUID player = UUID.randomUUID();

        // Simulate /effect give @s wtmi:encounter_power_fire 600 2 (Lv 3, 12000 ticks)
        ActiveMealManager.addOrUpdateExternalPower(
                player,
                new CalculatedPower(CalcPowerType.ENCOUNTER_POWER, CalcElementType.FIRE, 3),
                12000
        );
        assertEquals(3, ActiveMealManager.getPowerLevel(player, CalcPowerType.ENCOUNTER_POWER, CalcElementType.FIRE, null, defaultSettings));
        assertEquals(12000, ActiveMealManager.getActiveMeal(player).orElseThrow().remainingTicks());

        // Add a second power (e.g. /effect give @s wtmi:sparkling_power_fire 300 2)
        ActiveMealManager.addOrUpdateExternalPower(
                player,
                new CalculatedPower(CalcPowerType.SPARKLING_POWER, CalcElementType.FIRE, 3),
                6000
        );
        assertEquals(2, ActiveMealManager.getActiveMeal(player).orElseThrow().powers().size());
        assertEquals(12000, ActiveMealManager.getActiveMeal(player).orElseThrow().remainingTicks());

        // Update existing power level (e.g. re-applying Encounter Fire at Lv 1)
        ActiveMealManager.addOrUpdateExternalPower(
                player,
                new CalculatedPower(CalcPowerType.ENCOUNTER_POWER, CalcElementType.FIRE, 1),
                15000
        );
        assertEquals(1, ActiveMealManager.getPowerLevel(player, CalcPowerType.ENCOUNTER_POWER, CalcElementType.FIRE, null, defaultSettings));
        assertEquals(3, ActiveMealManager.getPowerLevel(player, CalcPowerType.SPARKLING_POWER, CalcElementType.FIRE, null, defaultSettings));
        assertEquals(15000, ActiveMealManager.getActiveMeal(player).orElseThrow().remainingTicks());

        // Remove only Encounter Fire -> Sparkling Fire remains intact
        ActiveMealManager.removePower(player, CalcPowerType.ENCOUNTER_POWER, CalcElementType.FIRE);
        assertEquals(0, ActiveMealManager.getPowerLevel(player, CalcPowerType.ENCOUNTER_POWER, CalcElementType.FIRE, null, defaultSettings));
        assertEquals(3, ActiveMealManager.getPowerLevel(player, CalcPowerType.SPARKLING_POWER, CalcElementType.FIRE, null, defaultSettings));
        assertEquals(1, ActiveMealManager.getActiveMeal(player).orElseThrow().powers().size());

        // Remove remaining power -> active meal is cleared completely
        ActiveMealManager.removePower(player, CalcPowerType.SPARKLING_POWER, CalcElementType.FIRE);
        assertTrue(ActiveMealManager.getActiveMeal(player).isEmpty());
        assertEquals(0, ActiveMealManager.getActiveCount());
    }
}

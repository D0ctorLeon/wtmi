package de.zeroskill.wtmi;

import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.calculator.CalculatorInput;
import de.zeroskill.wtmi.calculator.CalculatorResult;
import de.zeroskill.wtmi.calculator.IngredientDefinition;
import de.zeroskill.wtmi.calculator.SandwichCalculator;
import de.zeroskill.wtmi.calculator.SandwichCatalog;
import de.zeroskill.wtmi.data.WtmiDataLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static de.zeroskill.wtmi.calculator.CalcElementType.*;
import static de.zeroskill.wtmi.calculator.CalcPowerType.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies all 25 hand-verified Scarlet/Violet reference cases (TC-01..TC-25) from
 * docs/research/sv_calculator_and_data.md, plus order independence, immutability,
 * and edge cases.
 */
class SandwichCalculatorTest {

    private static SandwichCatalog catalog;

    @BeforeAll
    static void loadCatalog() {
        Path dataRoot = Path.of("src/main/resources/data").toAbsolutePath();
        WtmiDataLoader.LoadResult result = WtmiDataLoader.loadFromDirectories(List.of(dataRoot));
        assertTrue(result.isSuccess(), () -> "Failed to load bundled data: " + result.errors());
        catalog = result.snapshot().orElseThrow().catalog();
    }

    private static CalculatorInput.FillingEntry f(String shortId) {
        String id = "wtmi:" + shortId;
        IngredientDefinition def = catalog.findIngredient(id)
                .orElseThrow(() -> new AssertionError("Missing ingredient: " + id));
        return new CalculatorInput.FillingEntry(id, def.defaultPieces());
    }

    private static CalculatorInput.FillingEntry f(String shortId, int pieces) {
        return new CalculatorInput.FillingEntry("wtmi:" + shortId, pieces);
    }

    private static String c(String shortId) {
        return "wtmi:" + shortId;
    }

    private static CalculatedPower p(CalcPowerType power, CalcElementType type, int level) {
        return new CalculatedPower(power, type, level);
    }

    private static CalculatedPower egg(int level) {
        return new CalculatedPower(EGG_POWER, null, level);
    }

    private static void assertCase(
            CalculatorInput input,
            int expectedStars,
            Integer expectedPresetNumber,
            List<CalculatedPower> expectedPowers
    ) {
        CalculatorResult res = SandwichCalculator.calculate(input, catalog);
        assertTrue(res.isValid(), "Expected valid sandwich result");
        assertEquals(expectedStars, res.stars(), "Star rating mismatch");
        if (expectedPresetNumber == null) {
            assertTrue(res.matchedPresetId().isEmpty(), "Expected custom sandwich, got preset " + res.matchedPresetId());
        } else {
            assertEquals(expectedPresetNumber.intValue(), res.matchedPresetNumber(), "Preset number mismatch");
        }
        assertEquals(expectedPowers, res.powers(), "Calculated powers mismatch");
    }

    @Test
    void tc01_zeroHerbaBasicCustomAndEggPowerTypeless() {
        assertCase(
                new CalculatorInput(List.of(f("banana"), f("banana")), List.of(c("butter")), true),
                3, null,
                List.of(egg(1), p(ITEM_DROP_POWER, ELECTRIC, 1), p(RAID_POWER, NORMAL, 1))
        );
    }

    @Test
    void tc02_directionalFlavorSaltyOverSweet() {
        assertCase(
                new CalculatorInput(List.of(f("ham"), f("ham")), List.of(c("butter")), true),
                3, null,
                List.of(p(ENCOUNTER_POWER, GROUND, 1), p(CATCHING_POWER, GHOST, 1), p(RAID_POWER, BUG, 1))
        );
    }

    @Test
    void tc03_symmetricPairSweetHotAndPowerTie() {
        assertCase(
                new CalculatorInput(List.of(f("banana")), List.of(c("horseradish")), true),
                3, null,
                List.of(p(RAID_POWER, NORMAL, 1), p(ITEM_DROP_POWER, ELECTRIC, 1), p(TEENSY_POWER, BUG, 1))
        );
    }

    @Test
    void tc04_flavorTieBreakSweetOverSalty() {
        assertCase(
                new CalculatorInput(List.of(f("cucumber")), List.of(c("butter")), true),
                3, null,
                List.of(egg(1), p(ENCOUNTER_POWER, GHOST, 1), p(RAID_POWER, BUG, 1))
        );
    }

    @Test
    void tc05_typeTieBreakSixTypesTied() {
        assertCase(
                new CalculatorInput(List.of(f("rice")), List.of(c("butter")), true),
                3, null,
                List.of(egg(1), p(RAID_POWER, FLYING, 1), p(HUMUNGO_POWER, FIGHTING, 1))
        );
    }

    @Test
    void tc06_zeroHerbaLv2BoundaryBelow() {
        assertCase(
                new CalculatorInput(
                        List.of(f("noodles"), f("noodles"), f("noodles"), f("noodles"), f("noodles"), f("chorizo", 2)),
                        List.of(c("salt")),
                        true
                ),
                3, null,
                List.of(p(EXP_POINT_POWER, ELECTRIC, 1), p(HUMUNGO_POWER, PSYCHIC, 1), p(ENCOUNTER_POWER, POISON, 1))
        );
    }

    @Test
    void tc07_zeroHerbaLv2BoundaryExact() {
        assertCase(
                new CalculatorInput(
                        List.of(f("rice"), f("rice"), f("rice"), f("rice"), f("rice"), f("rice")),
                        List.of(c("olive_oil")),
                        true
                ),
                3, null,
                List.of(p(HUMUNGO_POWER, FIRE, 2), p(CATCHING_POWER, NORMAL, 2), p(ENCOUNTER_POWER, GRASS, 1))
        );
    }

    @Test
    void tc08_oneHerbaLv3BoundaryBelow() {
        assertCase(
                new CalculatorInput(
                        List.of(f("cheese", 1), f("rice"), f("rice"), f("rice"), f("rice")),
                        List.of(c("bitter_herba_mystica")),
                        true
                ),
                3, null,
                List.of(p(TITLE_POWER, NORMAL, 2), p(ITEM_DROP_POWER, NORMAL, 2), p(HUMUNGO_POWER, FLYING, 2))
        );
    }

    @Test
    void tc09_oneHerbaLv3BoundaryExactNoSparkling() {
        assertCase(
                new CalculatorInput(
                        List.of(f("cheese", 2), f("rice"), f("rice"), f("rice"), f("rice")),
                        List.of(c("bitter_herba_mystica")),
                        true
                ),
                3, null,
                List.of(p(TITLE_POWER, NORMAL, 3), p(ITEM_DROP_POWER, NORMAL, 3), p(HUMUNGO_POWER, FLYING, 3))
        );
    }

    @Test
    void tc10_oneHerbaSplitTyping() {
        assertCase(
                new CalculatorInput(
                        List.of(f("rice"), f("rice"), f("rice"), f("rice"), f("rice")),
                        List.of(c("bitter_herba_mystica")),
                        true
                ),
                3, null,
                List.of(p(TITLE_POWER, NORMAL, 3), p(HUMUNGO_POWER, NORMAL, 3), p(ITEM_DROP_POWER, FLYING, 3))
        );
    }

    @Test
    void tc11_twoHerbaClassicShinyFireLv3() {
        assertCase(
                new CalculatorInput(
                        List.of(f("red_bell_pepper")),
                        List.of(c("salty_herba_mystica"), c("salty_herba_mystica")),
                        true
                ),
                3, null,
                List.of(p(SPARKLING_POWER, FIRE, 3), p(TITLE_POWER, FIRE, 3), p(EXP_POINT_POWER, FIRE, 3))
        );
    }

    @Test
    void tc12_twoHerbaMixedDragonLv3() {
        assertCase(
                new CalculatorInput(
                        List.of(f("avocado")),
                        List.of(c("sweet_herba_mystica"), c("sour_herba_mystica")),
                        true
                ),
                3, null,
                List.of(p(SPARKLING_POWER, DRAGON, 3), p(TITLE_POWER, DRAGON, 3), p(CATCHING_POWER, DRAGON, 3))
        );
    }

    @Test
    void tc13_repeatedFillingsBelowOverfill() {
        assertCase(
                new CalculatorInput(
                        List.of(f("ham"), f("ham"), f("ham"), f("ham")),
                        List.of(c("salt")),
                        true
                ),
                3, null,
                List.of(p(ENCOUNTER_POWER, GROUND, 1), p(CATCHING_POWER, PSYCHIC, 1), p(EXP_POINT_POWER, ELECTRIC, 1))
        );
    }

    @Test
    void tc14_repeatedFillingsOverfillZeroEffects() {
        assertCase(
                new CalculatorInput(
                        List.of(f("ham"), f("ham"), f("ham"), f("ham"), f("ham")),
                        List.of(c("salt")),
                        true
                ),
                1, null,
                List.of()
        );
    }

    @Test
    void tc15_overfillWithTwoHerbaSingleEffect() {
        assertCase(
                new CalculatorInput(
                        List.of(f("ham"), f("ham"), f("ham"), f("ham"), f("ham")),
                        List.of(c("salty_herba_mystica"), c("salty_herba_mystica")),
                        true
                ),
                1, null,
                List.of(p(SPARKLING_POWER, GROUND, 1))
        );
    }

    @Test
    void tc16_twoStarDroppedPiecesBreadOff() {
        assertCase(
                new CalculatorInput(List.of(f("watercress", 1)), List.of(c("ketchup")), false),
                2, null,
                List.of(p(TEENSY_POWER, FLYING, 1), p(RAID_POWER, POISON, 1), p(EXP_POINT_POWER, NORMAL, 1))
        );
    }

    @Test
    void tc17_breadOnVsOffFlip() {
        assertCase(
                new CalculatorInput(List.of(f("watercress", 1)), List.of(c("ketchup")), true),
                3, null,
                List.of(p(TEENSY_POWER, FLYING, 1), p(RAID_POWER, NORMAL, 1), p(EXP_POINT_POWER, POISON, 1))
        );
    }

    @Test
    void tc18_fourStarSandwichAllFiveFlavorsAtLeast100() {
        assertCase(
                new CalculatorInput(
                        List.of(f("ham"), f("ham"), f("ham"), f("ham")),
                        List.of(
                                c("bitter_herba_mystica"),
                                c("curry_powder"), c("curry_powder"), c("curry_powder"), c("curry_powder"),
                                c("salty_herba_mystica"),
                                c("sour_herba_mystica"),
                                c("sweet_herba_mystica")
                        ),
                        true
                ),
                4, null,
                List.of(p(SPARKLING_POWER, GROUND, 3), p(TITLE_POWER, GROUND, 3), p(ENCOUNTER_POWER, GROUND, 3))
        );
    }

    @Test
    void tc19_multiplayer2P() {
        assertCase(
                new CalculatorInput(
                        List.of(f("rice"), f("rice"), f("rice"), f("rice"), f("rice"), f("rice"), f("rice")),
                        List.of(c("salt"), c("salt"), c("salt"), c("salt"), c("salt")),
                        true
                ),
                3, null,
                List.of(p(ENCOUNTER_POWER, NORMAL, 2), p(HUMUNGO_POWER, FLYING, 2), p(RAID_POWER, FIGHTING, 1))
        );
    }

    @Test
    void tc20_multiplayer3POverfillLimit19() {
        assertCase(
                new CalculatorInput(
                        List.of(
                                f("ham"), f("ham"), f("ham"), f("ham"), f("ham"),
                                f("rice"), f("rice"), f("rice"), f("rice"), f("rice"), f("rice"), f("rice"), f("rice")
                        ),
                        List.of(c("salt")),
                        true
                ),
                3, null,
                List.of(p(ENCOUNTER_POWER, NORMAL, 2), p(HUMUNGO_POWER, FLYING, 2), p(CATCHING_POWER, FIGHTING, 1))
        );
    }

    @Test
    void tc21_negativePowerSumsStopEmission() {
        assertCase(
                new CalculatorInput(List.of(f("tofu", 0)), List.of(c("whipped_cream")), true),
                2, null,
                List.of(egg(1), p(ITEM_DROP_POWER, GROUND, 1))
        );
    }

    @Test
    void tc22_fixedPreset1JambonBeurre() {
        assertCase(
                new CalculatorInput(List.of(f("ham")), List.of(c("butter")), true),
                3, 1,
                List.of(p(ENCOUNTER_POWER, GROUND, 1), p(RAID_POWER, GHOST, 1), p(CATCHING_POWER, BUG, 1))
        );
    }

    @Test
    void tc23_fixedPreset2BitterJambonBeurreBreadOn() {
        assertCase(
                new CalculatorInput(List.of(f("ham")), List.of(c("butter"), c("bitter_herba_mystica")), true),
                3, 2,
                List.of(p(TITLE_POWER, GROUND, 2), p(EXP_POINT_POWER, GHOST, 2), p(ENCOUNTER_POWER, BUG, 2))
        );
    }

    @Test
    void tc24_fixedPreset2BitterJambonBeurreBreadOffFallsBackToCustom() {
        assertCase(
                new CalculatorInput(List.of(f("ham")), List.of(c("butter"), c("bitter_herba_mystica")), false),
                3, null,
                List.of(p(TITLE_POWER, GROUND, 2), p(EXP_POINT_POWER, GHOST, 2), p(ENCOUNTER_POWER, BUG, 1))
        );
    }

    @Test
    void tc25_fixedPreset36DessertSandwichRepeatedApple() {
        assertCase(
                new CalculatorInput(
                        List.of(f("apple"), f("apple")),
                        List.of(c("yogurt"), c("whipped_cream")),
                        true
                ),
                3, 36,
                List.of(p(CATCHING_POWER, FLYING, 1), p(ITEM_DROP_POWER, ICE, 1), egg(1))
        );
    }

    @Test
    void orderIndependenceAndInputImmutability() {
        List<CalculatorInput.FillingEntry> fillings = new ArrayList<>(List.of(f("bacon"), f("lettuce"), f("tomato"), f("basil"), f("cheese")));
        List<String> condiments = new ArrayList<>(List.of(c("mayonnaise"), c("mustard"), c("sweet_herba_mystica")));

        CalculatorResult baseline = SandwichCalculator.calculate(new CalculatorInput(fillings, condiments, true), catalog);
        assertEquals(75, baseline.matchedPresetNumber());

        // Reverse order should still match #75 Master BLT Sandwich identically
        List<CalculatorInput.FillingEntry> revFillings = new ArrayList<>(fillings);
        Collections.reverse(revFillings);
        List<String> revCondiments = new ArrayList<>(condiments);
        Collections.reverse(revCondiments);

        CalculatorResult reversed = SandwichCalculator.calculate(new CalculatorInput(revFillings, revCondiments, true), catalog);
        assertEquals(baseline.stars(), reversed.stars());
        assertEquals(baseline.matchedPresetNumber(), reversed.matchedPresetNumber());
        assertEquals(baseline.powers(), reversed.powers());

        // Custom order independence (bread off)
        CalculatorResult customA = SandwichCalculator.calculate(new CalculatorInput(fillings, condiments, false), catalog);
        CalculatorResult customB = SandwichCalculator.calculate(new CalculatorInput(revFillings, revCondiments, false), catalog);
        assertEquals(customA.powers(), customB.powers());
        assertEquals(customA.stars(), customB.stars());

        // Verify caller lists were not mutated
        assertEquals(5, fillings.size());
        assertEquals(3, condiments.size());
    }

    @Test
    void invalidInputsReturnInvalidResult() {
        CalculatorResult noFillings = SandwichCalculator.calculate(new CalculatorInput(List.of(), List.of(c("butter")), true), catalog);
        assertFalse(noFillings.isValid());
        assertTrue(noFillings.powers().isEmpty());

        CalculatorResult noCondiments = SandwichCalculator.calculate(new CalculatorInput(List.of(f("ham")), List.of(), true), catalog);
        assertFalse(noCondiments.isValid());
        assertTrue(noCondiments.powers().isEmpty());
    }

    @Test
    void eggPowerIsAlwaysTypeless() {
        CalculatedPower eggPower = new CalculatedPower(EGG_POWER, FIRE, 2);
        assertNull(eggPower.elementType(), "Egg Power must always have null elementType");
    }
}

package de.zeroskill.wtmi;

import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.compat.CobbreedingPastureLogic;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataLoader;
import de.zeroskill.wtmi.data.WtmiDataSnapshot;
import de.zeroskill.wtmi.data.WtmiRuntimeOverrides;
import de.zeroskill.wtmi.mixin.WtmiMixinPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies Egg Power Cobbreeding pasture rate math, start-time sentinel safety, owner/proximity
 * attribution, optional mixin guard, and datapack/override round-tripping.
 */
class CobbreedingPastureLogicTest {

    @Test
    void extraBreedingTicksMatchScarletVioletBasketRateMultipliers() {
        PowerSettings sv = PowerSettings.scarletVioletDefault();
        assertArrayEquals(new double[]{5.0, 7.0, 10.0}, sv.eggBasketRateMultipliers(), 1e-9);
        assertEquals(32, sv.eggPastureRangeBlocks());

        int interval = 20; // 1 second cadence
        // Total effective ticks per 20-tick interval = 20 + extraTicks = 20 * multiplier
        assertEquals(80L, CobbreedingPastureLogic.computeExtraBreedingTicks(interval, sv.eggBasketRateMultiplier(1)));
        assertEquals(120L, CobbreedingPastureLogic.computeExtraBreedingTicks(interval, sv.eggBasketRateMultiplier(2)));
        assertEquals(180L, CobbreedingPastureLogic.computeExtraBreedingTicks(interval, sv.eggBasketRateMultiplier(3)));

        // Non-boosting or invalid inputs yield 0 extra ticks
        assertEquals(0L, CobbreedingPastureLogic.computeExtraBreedingTicks(interval, 1.0));
        assertEquals(0L, CobbreedingPastureLogic.computeExtraBreedingTicks(interval, 0.5));
        assertEquals(0L, CobbreedingPastureLogic.computeExtraBreedingTicks(interval, Double.NaN));
        assertEquals(0L, CobbreedingPastureLogic.computeExtraBreedingTicks(interval, Double.POSITIVE_INFINITY));
        assertEquals(0L, CobbreedingPastureLogic.computeExtraBreedingTicks(0, 10.0));
        assertEquals(0L, CobbreedingPastureLogic.computeExtraBreedingTicks(-20, 10.0));
    }

    @Test
    void advanceStartTimePreservesUninitializedSentinelAndAvoidsCollision() {
        // -1L is Cobbreeding's uninitialized/paused sentinel and must NEVER be modified
        assertEquals(-1L, CobbreedingPastureLogic.advanceStartTime(-1L, 180L));

        // Normal shift backward increases elapsed = worldTime - startTime by extraTicks
        assertEquals(920L, CobbreedingPastureLogic.advanceStartTime(1000L, 80L));
        assertEquals(1000L, CobbreedingPastureLogic.advanceStartTime(1000L, 0L));
        assertEquals(1000L, CobbreedingPastureLogic.advanceStartTime(1000L, -10L));

        // Exact collision with -1L sentinel on a fresh world must skip to -2L
        assertEquals(-2L, CobbreedingPastureLogic.advanceStartTime(79L, 80L));
    }

    @Test
    void reduceCountdownClampsPositiveIntAndLeavesOneOrLessUntouched() {
        // Normal positive countdown reduction
        assertEquals(120, CobbreedingPastureLogic.reduceCountdown(200, 80L));
        // Clamped to >= 1 when extraTicks >= currentTime - 1
        assertEquals(1, CobbreedingPastureLogic.reduceCountdown(100, 100L));
        assertEquals(1, CobbreedingPastureLogic.reduceCountdown(100, 180L));
        assertEquals(1, CobbreedingPastureLogic.reduceCountdown(50, Long.MAX_VALUE));
        // Countdown <= 1 is untouched
        assertEquals(1, CobbreedingPastureLogic.reduceCountdown(1, 80L));
        assertEquals(0, CobbreedingPastureLogic.reduceCountdown(0, 80L));
        assertEquals(-1, CobbreedingPastureLogic.reduceCountdown(-1, 80L));
        // Non-positive extraTicks is untouched
        assertEquals(200, CobbreedingPastureLogic.reduceCountdown(200, 0L));
        assertEquals(200, CobbreedingPastureLogic.reduceCountdown(200, -10L));
    }

    @Test
    void ownerAndProximityAttributionSelectsHighestLevelAndRespectsDisabledPower() {
        PowerSettings enabled = PowerSettings.scarletVioletDefault();
        UUID ownerLv1 = UUID.randomUUID();
        UUID ownerNone = UUID.randomUUID();
        UUID nearbyLv3 = UUID.randomUUID();
        UUID nearbyLv2 = UUID.randomUUID();

        Map<UUID, Integer> levels = Map.of(
                ownerLv1, 1,
                ownerNone, 0,
                nearbyLv3, 3,
                nearbyLv2, 2
        );

        // Owner alone (Lv 1)
        assertEquals(1, CobbreedingPastureLogic.resolveEffectiveEggPowerLevel(
                List.of(ownerLv1, ownerNone),
                List.of(),
                enabled,
                id -> levels.getOrDefault(id, 0)
        ));

        // Nearby player with higher Egg Power (Lv 3) upgrades effective level
        assertEquals(3, CobbreedingPastureLogic.resolveEffectiveEggPowerLevel(
                List.of(ownerLv1),
                List.of(nearbyLv2, nearbyLv3),
                enabled,
                id -> levels.getOrDefault(id, 0)
        ));

        // No eligible player with active Egg Power -> 0
        assertEquals(0, CobbreedingPastureLogic.resolveEffectiveEggPowerLevel(
                List.of(ownerNone),
                List.of(),
                enabled,
                id -> levels.getOrDefault(id, 0)
        ));

        // Disabled Egg Power always returns 0 regardless of active players
        EnumMap<CalcPowerType, Boolean> disabledMap = new EnumMap<>(CalcPowerType.class);
        for (CalcPowerType type : CalcPowerType.values()) {
            disabledMap.put(type, type != CalcPowerType.EGG_POWER);
        }
        PowerSettings disabledEgg = new PowerSettings(
                enabled.defaultDurationTicks(),
                enabled.persistAcrossRestart(),
                enabled.persistAcrossDeath(),
                enabled.replaceActiveMealOnEat(),
                disabledMap,
                enabled.encounterForceChances(),
                enabled.encounterFallbackStrategy(),
                enabled.catchingMultipliers(),
                enabled.expPointMultipliers(),
                enabled.itemDropExtraChances(),
                enabled.sparklingExtraRolls(),
                enabled.titleExtraRolls(),
                enabled.humungoRanges(),
                enabled.humungoScaleMapping(),
                enabled.teensyRanges(),
                enabled.teensyScaleMapping(),
                enabled.eggHatchSpeedMultipliers(),
                enabled.eggBasketRateMultipliers(),
                enabled.eggPastureRangeBlocks(),
                enabled.raidExtraRewards(),
                enabled.calculatorRules()
        );
        assertEquals(0, CobbreedingPastureLogic.resolveEffectiveEggPowerLevel(
                List.of(ownerLv1),
                List.of(nearbyLv3),
                disabledEgg,
                id -> levels.getOrDefault(id, 0)
        ));
    }

    @Test
    void pastureRangeCheckHandlesBoundaryAndDisabledProximity() {
        assertTrue(CobbreedingPastureLogic.isWithinPastureRange(32.0, 0.0, 0.0, 32));
        assertFalse(CobbreedingPastureLogic.isWithinPastureRange(32.1, 0.0, 0.0, 32));
        assertTrue(CobbreedingPastureLogic.isWithinPastureRange(10.0, 10.0, 10.0, 32));
        // rangeBlocks == 0 disables proximity attribution (owner-only mode)
        assertFalse(CobbreedingPastureLogic.isWithinPastureRange(0.0, 0.0, 0.0, 0));
    }

    @Test
    void mixinPluginDisablesCobbreedingMixinWhenCobbreedingNotInstalled() {
        WtmiMixinPlugin plugin = new WtmiMixinPlugin();
        assertFalse(
                plugin.shouldApplyMixin(
                        "com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity",
                        "de.zeroskill.wtmi.mixin.CobbreedingPastureTickMixin"
                ),
                "CobbreedingPastureTickMixin must NOT be applied when Cobbreeding is absent"
        );
        assertTrue(
                plugin.shouldApplyMixin("net.minecraft.world.World", "de.zeroskill.wtmi.mixin.SomeOtherMixin"),
                "Non-Cobbreeding mixins should remain enabled"
        );
    }

    @Test
    void runtimeOverridesAndSnapshotRoundTripEggBasketRateAndRange(@TempDir Path tempDir) throws Exception {
        WtmiRuntimeOverrides overrides = new WtmiRuntimeOverrides();
        overrides.setEggBasketRateMultipliers(new double[]{3.0, 6.0, 9.0});
        overrides.setEggPastureRangeBlocks(48);

        Path file = tempDir.resolve("wtmi_overrides.json");
        overrides.save(file);

        WtmiRuntimeOverrides loaded = new WtmiRuntimeOverrides();
        loaded.load(file);

        PowerSettings effective = loaded.applyTo(PowerSettings.scarletVioletDefault());
        assertArrayEquals(new double[]{3.0, 6.0, 9.0}, effective.eggBasketRateMultipliers(), 1e-9);
        assertEquals(48, effective.eggPastureRangeBlocks());

        // Verify bundled datapack default.json loads and snapshot round-trips cleanly
        Path dataRoot = Path.of("src/main/resources/data");
        WtmiDataLoader.LoadResult result = WtmiDataLoader.loadFromDirectories(List.of(dataRoot));
        assertTrue(result.isSuccess(), "Bundled datapack should load cleanly: " + result.errors());
        WtmiDataSnapshot snapshot = result.snapshot().orElseThrow();
        assertArrayEquals(new double[]{5.0, 7.0, 10.0}, snapshot.powerSettings().eggBasketRateMultipliers(), 1e-9);
        assertEquals(32, snapshot.powerSettings().eggPastureRangeBlocks());

        String serialized = WtmiDataLoader.serializeSnapshotToJson(snapshot);
        WtmiDataSnapshot roundTripped = WtmiDataLoader.deserializeSnapshotFromJson(serialized);
        assertArrayEquals(new double[]{5.0, 7.0, 10.0}, roundTripped.powerSettings().eggBasketRateMultipliers(), 1e-9);
        assertEquals(32, roundTripped.powerSettings().eggPastureRangeBlocks());
    }
}

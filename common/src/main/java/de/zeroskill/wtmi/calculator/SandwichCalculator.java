package de.zeroskill.wtmi.calculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Pure Java-17, deterministic Scarlet/Violet sandwich calculator.
 * Implements the exact verified Gen IX evaluation order (Steps 0-6) without
 * any Minecraft, Cobblemon, world, GUI, or network dependencies.
 */
public final class SandwichCalculator {

    private SandwichCalculator() {
    }

    public static CalculatorResult calculate(CalculatorInput input, SandwichCatalog catalog) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(catalog, "catalog");

        List<CalculatorInput.FillingEntry> fillingEntries = input.fillings();
        List<String> condimentIds = input.condiments();
        if (fillingEntries.isEmpty() || condimentIds.isEmpty()) {
            return CalculatorResult.invalid();
        }

        // Resolve all fillings and condiments up front; reject unknown IDs deterministically.
        List<ResolvedFilling> resolvedFillings = new ArrayList<>(fillingEntries.size());
        for (CalculatorInput.FillingEntry entry : fillingEntries) {
            IngredientDefinition def = catalog.findIngredient(entry.ingredientId())
                    .orElseThrow(() -> new IllegalArgumentException("Unknown ingredient: " + entry.ingredientId()));
            resolvedFillings.add(new ResolvedFilling(def, entry.pieces()));
        }

        List<CondimentDefinition> resolvedCondiments = new ArrayList<>(condimentIds.size());
        for (String condimentId : condimentIds) {
            CondimentDefinition def = catalog.findCondiment(condimentId)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown condiment: " + condimentId));
            resolvedCondiments.add(def);
        }

        // Step 1: Sum raw values (also needed for diagnostic totals even on preset match)
        EnumMap<CalcFlavor, Integer> totalFlavors = new EnumMap<>(CalcFlavor.class);
        for (CalcFlavor flavor : CalcFlavor.values()) {
            totalFlavors.put(flavor, 0);
        }
        EnumMap<CalcPowerType, Integer> totalPowers = new EnumMap<>(CalcPowerType.class);
        for (CalcPowerType power : CalcPowerType.values()) {
            totalPowers.put(power, 0);
        }
        EnumMap<CalcElementType, Integer> totalTypes = new EnumMap<>(CalcElementType.class);
        for (CalcElementType type : CalcElementType.values()) {
            totalTypes.put(type, 0);
        }

        Map<String, Integer> piecesByFilling = new HashMap<>();
        int totalDefaultPieces = 0;
        int totalActualPieces = 0;
        boolean allFullPieces = true;

        for (ResolvedFilling rf : resolvedFillings) {
            IngredientDefinition def = rf.definition;
            int pieces = rf.pieces;
            if (pieces != def.defaultPieces()) {
                allFullPieces = false;
            }
            totalDefaultPieces += def.defaultPieces();
            totalActualPieces += pieces;
            piecesByFilling.merge(def.id(), pieces, Integer::sum);

            for (Map.Entry<CalcFlavor, Integer> e : def.flavors().entrySet()) {
                totalFlavors.merge(e.getKey(), e.getValue() * pieces, Integer::sum);
            }
            for (Map.Entry<CalcPowerType, Integer> e : def.powers().entrySet()) {
                totalPowers.merge(e.getKey(), e.getValue() * pieces, Integer::sum);
            }
            for (Map.Entry<CalcElementType, Integer> e : def.types().entrySet()) {
                totalTypes.merge(e.getKey(), e.getValue() * pieces, Integer::sum);
            }
        }

        int herbaCount = 0;
        for (CondimentDefinition def : resolvedCondiments) {
            if (def.isHerba()) {
                herbaCount++;
            }
            for (Map.Entry<CalcFlavor, Integer> e : def.flavors().entrySet()) {
                totalFlavors.merge(e.getKey(), e.getValue(), Integer::sum);
            }
            for (Map.Entry<CalcPowerType, Integer> e : def.powers().entrySet()) {
                totalPowers.merge(e.getKey(), e.getValue(), Integer::sum);
            }
            for (Map.Entry<CalcElementType, Integer> e : def.types().entrySet()) {
                totalTypes.merge(e.getKey(), e.getValue(), Integer::sum);
            }
        }

        // Step 0: Preset Recipe Lookup (only when top bread is on and all fillings have full pieces)
        if (input.isTopBreadOn() && allFullPieces) {
            Optional<FixedRecipeDefinition> matched = findMatchingPresetResolved(resolvedFillings, resolvedCondiments, catalog);
            if (matched.isPresent()) {
                FixedRecipeDefinition preset = matched.get();
                return new CalculatorResult(
                        true,
                        3,
                        preset.id(),
                        preset.name(),
                        preset.recipeNumber(),
                        preset.modelData(),
                        preset.powers(),
                        totalFlavors,
                        totalPowers,
                        totalTypes
                );
            }
        }

        CalculatorRules rules = catalog.rules();

        // Step 2: Deliciousness / Star Rating (0..3 -> 1*..4*)
        int autoPlayers = Math.max(1, Math.max((resolvedFillings.size() + 5) / 6, (resolvedCondiments.size() + 3) / 4));
        int players = input.explicitPlayerCount() > 0 ? Math.max(input.explicitPlayerCount(), autoPlayers) : autoPlayers;
        int ingredientLimit = rules.overfillLimitForPlayers(players);

        boolean overfilled = false;
        for (int count : piecesByFilling.values()) {
            if (count >= ingredientLimit) {
                overfilled = true;
                break;
            }
        }

        int deliciousness;
        if (overfilled) {
            deliciousness = 0; // 1*
        } else if (allFlavorsAtLeast(totalFlavors, rules.fourStarMinFlavor())) {
            deliciousness = 3; // 4*
        } else {
            int dropNum = totalDefaultPieces - (totalActualPieces + (input.isTopBreadOn() ? 1 : 0));
            if (dropNum <= resolvedFillings.size()) {
                deliciousness = 2; // 3*
            } else {
                deliciousness = 1; // 2*
            }
        }

        // Step 3: Flavor Sorting & Directional Flavor Combo Bonus (+100)
        List<CalcFlavor> sortedFlavors = new ArrayList<>(5);
        Collections.addAll(sortedFlavors, CalcFlavor.values());
        sortedFlavors.sort(Comparator.comparingInt((CalcFlavor f) -> totalFlavors.get(f)).reversed()
                .thenComparingInt(Enum::ordinal));

        CalcPowerType comboPower = flavorComboPower(sortedFlavors.get(0), sortedFlavors.get(1));
        totalPowers.merge(comboPower, rules.flavorComboBonus(), Integer::sum);

        // Step 4: Herba Mystica Power Bonuses & Power Sorting
        if (herbaCount >= 1) {
            totalPowers.merge(CalcPowerType.TITLE_POWER, rules.oneHerbaTitleBonus(), Integer::sum);
        }
        if (herbaCount >= 2) {
            totalPowers.merge(CalcPowerType.SPARKLING_POWER, rules.twoHerbaSparklingBonus(), Integer::sum);
        }

        List<CalcPowerType> sortedPowers = new ArrayList<>(10);
        Collections.addAll(sortedPowers, CalcPowerType.values());
        sortedPowers.sort(Comparator.comparingInt((CalcPowerType p) -> totalPowers.get(p)).reversed()
                .thenComparingInt(Enum::ordinal));

        // Step 5: Type Bonus, Sorting & Slot Type Assignment
        int typeBonus = rules.deliciousnessTypeBonus(deliciousness);
        for (CalcElementType type : CalcElementType.values()) {
            totalTypes.merge(type, typeBonus, Integer::sum);
        }

        List<TypeScore> sortedTypes = new ArrayList<>(18);
        for (CalcElementType type : CalcElementType.values()) {
            sortedTypes.add(new TypeScore(type, totalTypes.get(type)));
        }
        sortedTypes.sort(Comparator.comparingInt((TypeScore ts) -> ts.points).reversed()
                .thenComparingInt(ts -> ts.type.ordinal()));

        List<TypeScore> finalTypes = new ArrayList<>(3);
        TypeScore t0 = sortedTypes.get(0);
        TypeScore t1 = sortedTypes.get(1);
        TypeScore t2 = sortedTypes.get(2);

        if (deliciousness == 0) {
            finalTypes.add(t0);
            finalTypes.add(t1);
            finalTypes.add(t2);
        } else {
            finalTypes.add(t0);
            if (t0.points > rules.repeatSecondTypeThreshold()) {
                finalTypes.add(t0);
            }
            if (t0.points > rules.repeatThirdTypeThreshold()) {
                finalTypes.add(t0);
            }
            if (finalTypes.size() < 3) {
                List<FillInScore> fillIn = new ArrayList<>(3);
                fillIn.add(new FillInScore(t0.type, (t0.points / rules.fillInFirstDivisor()) + rules.fillInFirstOffset(), 0));
                fillIn.add(new FillInScore(t1.type, t1.points / rules.fillInSecondDivisor(), 1));
                fillIn.add(new FillInScore(t2.type, t2.points, 2));

                // Stable sort descending by adjusted power (ties preserve [T0, T1, T2] order)
                fillIn.sort(Comparator.comparingInt((FillInScore f) -> f.adjustedPoints).reversed()
                        .thenComparingInt(f -> f.originalIndex));

                for (FillInScore f : fillIn) {
                    if (finalTypes.size() >= 3) {
                        break;
                    }
                    finalTypes.add(new TypeScore(f.type, f.adjustedPoints));
                }
            }
        }

        // Step 6: Effect Emission, Level Thresholds & Egg Power Typelessness
        List<CalculatedPower> emitted = new ArrayList<>(3);
        for (int i = 0; i < 3; i++) {
            CalcPowerType powerType = sortedPowers.get(i);
            int powerPoints = totalPowers.get(powerType);
            TypeScore typeSlot = finalTypes.get(i);
            int level = rules.levelForTypePoints(typeSlot.points);
            if (powerPoints <= 0 || level <= 0) {
                break;
            }
            CalcElementType element = powerType.isTypeless() ? null : typeSlot.type;
            emitted.add(new CalculatedPower(powerType, element, level));
        }

        return new CalculatorResult(
                true,
                deliciousness + 1,
                null,
                null,
                0,
                0,
                emitted,
                totalFlavors,
                totalPowers,
                totalTypes
        );
    }

    public static Optional<FixedRecipeDefinition> findMatchingPreset(
            List<String> fillingIds,
            List<String> condimentIds,
            SandwichCatalog catalog
    ) {
        Map<String, Integer> fillingCounts = toMultiset(fillingIds, catalog, true);
        Map<String, Integer> condimentCounts = toMultiset(condimentIds, catalog, false);
        return matchPresetMultisets(fillingCounts, condimentCounts, catalog);
    }

    private static Optional<FixedRecipeDefinition> findMatchingPresetResolved(
            List<ResolvedFilling> resolvedFillings,
            List<CondimentDefinition> resolvedCondiments,
            SandwichCatalog catalog
    ) {
        Map<String, Integer> fillingCounts = new HashMap<>();
        for (ResolvedFilling rf : resolvedFillings) {
            fillingCounts.merge(rf.definition.id(), 1, Integer::sum);
        }
        Map<String, Integer> condimentCounts = new HashMap<>();
        for (CondimentDefinition cd : resolvedCondiments) {
            condimentCounts.merge(cd.id(), 1, Integer::sum);
        }
        return matchPresetMultisets(fillingCounts, condimentCounts, catalog);
    }

    private static Optional<FixedRecipeDefinition> matchPresetMultisets(
            Map<String, Integer> fillingCounts,
            Map<String, Integer> condimentCounts,
            SandwichCatalog catalog
    ) {
        for (FixedRecipeDefinition recipe : catalog.recipes()) {
            if (!recipe.isEnabled()) {
                continue;
            }
            Map<String, Integer> recipeFillings = toMultiset(recipe.fillings(), catalog, true);
            if (!recipeFillings.equals(fillingCounts)) {
                continue;
            }
            Map<String, Integer> recipeCondiments = toMultiset(recipe.condiments(), catalog, false);
            if (recipeCondiments.equals(condimentCounts)) {
                return Optional.of(recipe);
            }
        }
        return Optional.empty();
    }

    private static Map<String, Integer> toMultiset(List<String> rawIds, SandwichCatalog catalog, boolean isFilling) {
        Map<String, Integer> counts = new HashMap<>();
        for (String raw : rawIds) {
            String canonical = raw;
            if (isFilling) {
                Optional<IngredientDefinition> def = catalog.findIngredient(raw);
                if (def.isPresent()) {
                    canonical = def.get().id();
                }
            } else {
                Optional<CondimentDefinition> def = catalog.findCondiment(raw);
                if (def.isPresent()) {
                    canonical = def.get().id();
                }
            }
            counts.merge(canonical, 1, Integer::sum);
        }
        return counts;
    }

    private static boolean allFlavorsAtLeast(EnumMap<CalcFlavor, Integer> totalFlavors, int minValue) {
        for (CalcFlavor flavor : CalcFlavor.values()) {
            if (totalFlavors.get(flavor) < minValue) {
                return false;
            }
        }
        return true;
    }

    /**
     * Exact Scarlet/Violet directional flavor combo table.
     */
    static CalcPowerType flavorComboPower(CalcFlavor top1, CalcFlavor top2) {
        // Symmetric pairs
        if ((top1 == CalcFlavor.SWEET && top2 == CalcFlavor.HOT) || (top1 == CalcFlavor.HOT && top2 == CalcFlavor.SWEET)) {
            return CalcPowerType.RAID_POWER;
        }
        if ((top1 == CalcFlavor.SWEET && top2 == CalcFlavor.SOUR) || (top1 == CalcFlavor.SOUR && top2 == CalcFlavor.SWEET)) {
            return CalcPowerType.CATCHING_POWER;
        }
        if ((top1 == CalcFlavor.SALTY && top2 == CalcFlavor.BITTER) || (top1 == CalcFlavor.BITTER && top2 == CalcFlavor.SALTY)) {
            return CalcPowerType.EXP_POINT_POWER;
        }
        // Remaining 14 directional pairs depend solely on top1
        switch (top1) {
            case SWEET:
                return CalcPowerType.EGG_POWER;
            case SALTY:
                return CalcPowerType.ENCOUNTER_POWER;
            case SOUR:
                return CalcPowerType.TEENSY_POWER;
            case BITTER:
                return CalcPowerType.ITEM_DROP_POWER;
            case HOT:
                return CalcPowerType.HUMUNGO_POWER;
            default:
                throw new IllegalStateException("Unhandled flavor: " + top1);
        }
    }

    private static final class ResolvedFilling {
        final IngredientDefinition definition;
        final int pieces;

        ResolvedFilling(IngredientDefinition definition, int pieces) {
            this.definition = definition;
            this.pieces = pieces;
        }
    }

    private static final class TypeScore {
        final CalcElementType type;
        final int points;

        TypeScore(CalcElementType type, int points) {
            this.type = type;
            this.points = points;
        }
    }

    private static final class FillInScore {
        final CalcElementType type;
        final int adjustedPoints;
        final int originalIndex;

        FillInScore(CalcElementType type, int adjustedPoints, int originalIndex) {
            this.type = type;
            this.adjustedPoints = adjustedPoints;
            this.originalIndex = originalIndex;
        }
    }
}

package de.zeroskill.wtmi.cobblemon.spawning;

import com.cobblemon.mod.common.api.spawning.SpawnBucket;
import com.cobblemon.mod.common.api.spawning.detail.SpawnAction;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePositionType;
import com.cobblemon.mod.common.api.spawning.selection.FlatSpawnablePositionWeightedSelector;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import de.zeroskill.wtmi.event.ServerLifecycleHooks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class EncounterPowerSelector extends FlatSpawnablePositionWeightedSelector {

    private static final Logger LOGGER = Wtmi.getLogger();

    private static final Set<String> SHOWDOWN_TYPES = Set.of(
            "normal","fire","water","electric","grass","ice","fighting","poison","ground","flying",
            "psychic","bug","rock","ghost","dragon","dark","steel","fairy"
    );

    private static final String CTX_KEY_ADJUSTED = "wtmi:encounter_power:adjusted_total_weights";
    private static final String CTX_KEY_LV3_BLOCKED = "wtmi:encounter_power:lv3_blocked";

    private static final long PLAYER_FEEDBACK_COOLDOWN_MS = 2500L;

    private final UUID ownerPlayerId;
    private static volatile long lastFeedbackAtMs = 0L;

    public EncounterPowerSelector(UUID ownerPlayerId) {
        this.ownerPlayerId = ownerPlayerId == null ? new UUID(0L, 0L) : ownerPlayerId;
    }

    @Override
    public SeparatedSelectionData getSelectionData(@NotNull Spawner spawner, @NotNull SpawnBucket bucket, @NotNull List<? extends SpawnablePosition> spawnablePositions) {
        BasePools basePools = ServerLifecycleHooks.BASE_POOLS;
        if (basePools == null || spawnablePositions == null || spawnablePositions.isEmpty()) {
            return new SeparatedSelectionData(new HashMap<>());
        }

        Map<SpawnablePositionType<?>, SpawnablePositionSelectionData> spawnablePositionTypeToSpawns = new HashMap<>();

        for (SpawnablePosition spawnablePosition : spawnablePositions) {
            if (spawnablePosition == null) continue;

            SpawnablePositionType<?> spawnablePositionType = ContextualPoolResolver.getPositionType(spawnablePosition);
            if (spawnablePositionType == null) continue;

            List<SpawnDetail> possible = ContextualPoolResolver.resolveForPosition(basePools, bucket, spawnablePosition);
            if (possible.isEmpty()) continue;

            SpawnablePositionSelectionData perType = spawnablePositionTypeToSpawns.computeIfAbsent(
                    spawnablePositionType,
                    t -> new SpawnablePositionSelectionData(new HashMap<>(), 0F)
            );

            for (SpawnDetail d : possible) {
                if (d == null) continue;

                if (d.getPercentage() > 0 && !perType.getSpawnToSpawnablePosition().containsKey(d)) {
                    perType.setPercentSum(perType.getPercentSum() + d.getPercentage());
                }

                SelectingSpawnInformation selecting = perType.getSpawnToSpawnablePosition().computeIfAbsent(
                        d,
                        k -> new SelectingSpawnInformation()
                );

                selecting.add(d, spawnablePosition, getWeight(spawnablePositionType));
            }
        }

        SeparatedSelectionData data = new SeparatedSelectionData(spawnablePositionTypeToSpawns);

        ServerPlayerEntity player = resolvePlayer(spawnablePositions);
        EncounterPowerState state = EncounterPowerState.fromPlayer(player);

        if (!state.active) {
            return data;
        }

        Map<SpawnablePositionType<?>, Map<SpawnDetail, Double>> adjustedByType = new IdentityHashMap<>();
        boolean anyLv3Blocked = false;

        for (var entry : spawnablePositionTypeToSpawns.entrySet()) {
            SpawnablePositionType<?> posType = entry.getKey();
            SpawnablePositionSelectionData typeData = entry.getValue();
            if (typeData == null || typeData.getSpawnToSpawnablePosition().isEmpty()) continue;

            Map<SpawnDetail, Float> baseTotalWeights = getProbabilitiesFromSpawnablePositionType(spawner, typeData);
            if (baseTotalWeights == null || baseTotalWeights.isEmpty()) continue;

            EnforcementResult enforced = enforceTypeQuotas(baseTotalWeights, state, posType, bucket, player);
            if (enforced.cleared) {
                typeData.getSpawnToSpawnablePosition().clear();
                typeData.setPercentSum(0F);
                anyLv3Blocked = true;
                continue;
            }

            if (!enforced.adjusted.isEmpty()) {
                adjustedByType.put(posType, enforced.adjusted);
            }
        }

        spawnablePositionTypeToSpawns.entrySet().removeIf(e -> e.getValue() == null || e.getValue().getSpawnToSpawnablePosition().isEmpty());

        data.getContext().put(CTX_KEY_ADJUSTED, adjustedByType);
        if (anyLv3Blocked) data.getContext().put(CTX_KEY_LV3_BLOCKED, Boolean.TRUE);

        return data;
    }

    @Override
    public SpawnAction<?> selectSpawnAction(@NotNull Spawner spawner, @NotNull SpawnBucket bucket, @NotNull SeparatedSelectionData selectionData) {
        if (selectionData == null) return null;

        Map<SpawnablePositionType<?>, SpawnablePositionSelectionData> map = selectionData.getSpawnablePositionTypeToSpawns();
        if (map == null || map.isEmpty()) return null;

        @SuppressWarnings("unchecked")
        Map<SpawnablePositionType<?>, Map<SpawnDetail, Double>> adjustedByType =
                (Map<SpawnablePositionType<?>, Map<SpawnDetail, Double>>) selectionData.getContext().get(CTX_KEY_ADJUSTED);

        var chosenTypeEntry = weightedPickEntry(map.entrySet(), e -> {
            float w = getWeight(e.getKey());
            int size = e.getValue() == null ? 0 : e.getValue().getSize();
            if (w <= 0F || size <= 0) return 0.0;
            return (double) w * (double) size;
        });
        if (chosenTypeEntry == null) return null;

        SpawnablePositionType<?> chosenType = chosenTypeEntry.getKey();
        SpawnablePositionSelectionData typeData = chosenTypeEntry.getValue();
        if (typeData == null || typeData.getSpawnToSpawnablePosition().isEmpty()) return null;

        Map<SpawnDetail, Double> weights01 = null;
        if (adjustedByType != null) {
            weights01 = adjustedByType.get(chosenType);
        }
        if (weights01 == null || weights01.isEmpty()) {
            Map<SpawnDetail, Float> base = getProbabilitiesFromSpawnablePositionType(spawner, typeData);
            weights01 = normalizeTo01(base);
        }
        if (weights01 == null || weights01.isEmpty()) return null;

        SpawnDetail chosenDetail = weightedPick(weights01);
        if (chosenDetail == null) return null;

        SelectingSpawnInformation info = typeData.getSpawnToSpawnablePosition().get(chosenDetail);
        if (info == null) return null;

        SpawnablePosition pos = info.chooseSpawnablePosition();
        if (pos == null) return null;

        return chosenDetail.choose(pos, bucket, selectionData);
    }

    @Override
    public @NotNull Map<SpawnDetail, Float> getTotalWeights(@NotNull Spawner spawner, @NotNull SpawnBucket bucket, @NotNull List<? extends SpawnablePosition> spawnablePositions) {
        SeparatedSelectionData data = getSelectionData(spawner, bucket, spawnablePositions);
        Map<SpawnablePositionType<?>, SpawnablePositionSelectionData> map = data.getSpawnablePositionTypeToSpawns();
        if (map == null || map.isEmpty()) return Map.of();

        float totalSpawnablePositionWeight = 0F;
        for (SpawnablePositionType<?> t : map.keySet()) totalSpawnablePositionWeight += getWeight(t);
        if (totalSpawnablePositionWeight <= 0F) return Map.of();

        @SuppressWarnings("unchecked")
        Map<SpawnablePositionType<?>, Map<SpawnDetail, Double>> adjustedByType =
                (Map<SpawnablePositionType<?>, Map<SpawnDetail, Double>>) data.getContext().get(CTX_KEY_ADJUSTED);

        Map<SpawnDetail, Float> out = new LinkedHashMap<>();

        for (var entry : map.entrySet()) {
            SpawnablePositionType<?> type = entry.getKey();
            SpawnablePositionSelectionData typeData = entry.getValue();
            if (typeData == null || typeData.getSpawnToSpawnablePosition().isEmpty()) continue;

            float correction = getWeight(type) / totalSpawnablePositionWeight;
            if (correction <= 0F) continue;

            Map<SpawnDetail, Double> weights01 = null;
            if (adjustedByType != null) weights01 = adjustedByType.get(type);

            if (weights01 == null || weights01.isEmpty()) {
                Map<SpawnDetail, Float> base = getProbabilitiesFromSpawnablePositionType(spawner, typeData);
                weights01 = normalizeTo01(base);
            }

            if (weights01 == null || weights01.isEmpty()) continue;

            for (var e : weights01.entrySet()) {
                out.put(e.getKey(), (float) (e.getValue() * correction));
            }
        }

        return Collections.unmodifiableMap(out);
    }

    private static final class EncounterPowerState {
        final boolean active;
        final Map<String, Integer> levelByType;
        final boolean hasLv3;

        private EncounterPowerState(boolean active, Map<String, Integer> levelByType, boolean hasLv3) {
            this.active = active;
            this.levelByType = levelByType;
            this.hasLv3 = hasLv3;
        }

        static EncounterPowerState none() {
            return new EncounterPowerState(false, Map.of(), false);
        }

        static EncounterPowerState fromPlayer(ServerPlayerEntity player) {
            if (player == null) return none();

            Map<String, Integer> levels = new LinkedHashMap<>();
            boolean lv3 = false;

            for (StatusEffectInstance inst : player.getStatusEffects()) {
                if (inst == null) continue;
                if (!(inst.getEffectType().value() instanceof SandwichPowerEffect effect)) continue;
                if (effect.getPowerType() != PowerType.ENCOUNTER_POWER) continue;

                String typeId = effect.getElementType().name().toLowerCase(Locale.ROOT);
                if (!SHOWDOWN_TYPES.contains(typeId)) continue;

                int level = clampLevel(inst.getAmplifier() + 1);
                levels.merge(typeId, level, Math::max);
                if (level >= 3) lv3 = true;
            }

            if (levels.isEmpty()) return none();

            if (lv3) {
                Map<String, Integer> onlyLv3 = new LinkedHashMap<>();
                for (var e : levels.entrySet()) {
                    if (e.getValue() >= 3) onlyLv3.put(e.getKey(), 3);
                }
                return new EncounterPowerState(true, Collections.unmodifiableMap(onlyLv3), true);
            }

            return new EncounterPowerState(true, Collections.unmodifiableMap(levels), false);
        }

        private static int clampLevel(int l) {
            if (l < 1) return 1;
            return Math.min(l, 3);
        }
    }

    private static final class EnforcementResult {
        final boolean cleared;
        final Map<SpawnDetail, Double> adjusted; // normalized sum=1

        private EnforcementResult(boolean cleared, Map<SpawnDetail, Double> adjusted) {
            this.cleared = cleared;
            this.adjusted = adjusted;
        }

        static EnforcementResult cleared() {
            return new EnforcementResult(true, Map.of());
        }

        static EnforcementResult ok(Map<SpawnDetail, Double> adjusted) {
            return new EnforcementResult(false, adjusted);
        }
    }

    private static EnforcementResult enforceTypeQuotas(
            Map<SpawnDetail, Float> baseTotalWeights,
            EncounterPowerState state,
            SpawnablePositionType<?> posType,
            SpawnBucket bucket,
            ServerPlayerEntity player
    ) {
        if (state == null || !state.active || baseTotalWeights == null || baseTotalWeights.isEmpty()) {
            return EnforcementResult.ok(normalizeTo01(baseTotalWeights));
        }

        Map<SpawnDetail, Set<String>> detailTypes = new IdentityHashMap<>();
        Map<String, Double> baseShareMass = new LinkedHashMap<>();

        double total = 0.0;
        for (var e : baseTotalWeights.entrySet()) {
            SpawnDetail d = e.getKey();
            if (d == null) continue;
            double w = Math.max(0.0, e.getValue() == null ? 0.0 : e.getValue());
            if (w <= 0.0) continue;

            Set<String> types = extractElementalTypes(d);
            detailTypes.put(d, types);

            double split = 1.0 / (double) types.size();
            for (String t : types) {
                baseShareMass.merge(t, w * split, Double::sum);
            }

            total += w;
        }

        if (total <= 0.0 || baseShareMass.isEmpty()) {
            return EnforcementResult.ok(Map.of());
        }

        Map<String, Integer> requestedLevels = new LinkedHashMap<>(state.levelByType);
        requestedLevels.entrySet().removeIf(e -> baseShareMass.getOrDefault(e.getKey(), 0.0) <= 0.0);

        if (requestedLevels.isEmpty()) {
            return EnforcementResult.ok(normalizeTo01(baseTotalWeights));
        }

        if (state.hasLv3) {
            if (requestedLevels.isEmpty()) {
                logCleared(posType, bucket, "Lv3 active but no matching type exists in context.");
                feedbackLv3Blocked(player);
                return EnforcementResult.cleared();
            }
        }

        double requestedMass = 0.0;
        Map<String, Double> desiredMassRaw = new LinkedHashMap<>();
        for (var e : requestedLevels.entrySet()) {
            double m = levelToDesiredMass(e.getValue());
            desiredMassRaw.put(e.getKey(), m);
            requestedMass += m;
        }

        double totalDesired = Math.min(1.0, Math.max(0.0, requestedMass));
        if (totalDesired <= 0.0) return EnforcementResult.ok(normalizeTo01(baseTotalWeights));

        Map<String, Double> baseShare = new LinkedHashMap<>();
        for (var e : baseShareMass.entrySet()) baseShare.put(e.getKey(), e.getValue() / total);

        double baseTargetSum = 0.0;
        for (String t : requestedLevels.keySet()) baseTargetSum += baseShare.getOrDefault(t, 0.0);

        if (state.hasLv3) {
            if (baseTargetSum <= 0.0) {
                logCleared(posType, bucket, "Lv3 active but no matching type exists in context.");
                feedbackLv3Blocked(player);
                return EnforcementResult.cleared();
            }
            totalDesired = 1.0;
        } else {
            if (baseTargetSum <= 0.0) return EnforcementResult.ok(normalizeTo01(baseTotalWeights));
        }

        Map<String, Double> targetShare = new LinkedHashMap<>();
        double rawSum = 0.0;
        for (double v : desiredMassRaw.values()) rawSum += v;
        if (rawSum <= 0.0) return EnforcementResult.ok(normalizeTo01(baseTotalWeights));

        for (var e : desiredMassRaw.entrySet()) {
            targetShare.put(e.getKey(), (e.getValue() / rawSum) * totalDesired);
        }

        double restTarget = 1.0 - totalDesired;

        double restBaseSum = 0.0;
        for (var e : baseShare.entrySet()) {
            if (!targetShare.containsKey(e.getKey())) restBaseSum += e.getValue();
        }

        if (restBaseSum <= 0.0) {
            for (String t : baseShare.keySet()) {
                if (!targetShare.containsKey(t)) targetShare.put(t, 0.0);
            }
        } else {
            for (var e : baseShare.entrySet()) {
                String t = e.getKey();
                if (targetShare.containsKey(t)) continue;
                targetShare.put(t, (e.getValue() / restBaseSum) * restTarget);
            }
        }

        Map<String, Double> multiplier = new LinkedHashMap<>();
        for (var e : baseShare.entrySet()) {
            double b = e.getValue();
            double tg = targetShare.getOrDefault(e.getKey(), 0.0);
            if (b > 0.0) multiplier.put(e.getKey(), tg / b);
        }

        Map<SpawnDetail, Double> adjusted = new IdentityHashMap<>();
        double sumAdjusted = 0.0;

        for (var e : baseTotalWeights.entrySet()) {
            SpawnDetail d = e.getKey();
            if (d == null) continue;

            double w = Math.max(0.0, e.getValue() == null ? 0.0 : e.getValue());
            if (w <= 0.0) continue;

            Set<String> types = detailTypes.get(d);
            if (types == null || types.isEmpty()) types = Set.of();

            double split = 1.0 / (double) types.size();
            double newW = 0.0;
            for (String t : types) {
                Double m = multiplier.get(t);
                if (m != null) newW += w * split * m;
            }

            if (newW > 0.0) {
                adjusted.put(d, newW);
                sumAdjusted += newW;
            }
        }

        if (sumAdjusted <= 0.0) {
            if (state.hasLv3) {
                logCleared(posType, bucket, "Enforcement produced empty pool under Lv3.");
                feedbackLv3Blocked(player);
                return EnforcementResult.cleared();
            }
            return EnforcementResult.ok(Map.of());
        }

        for (var k : new ArrayList<>(adjusted.keySet())) {
            adjusted.put(k, adjusted.get(k) / sumAdjusted);
        }

        return EnforcementResult.ok(Collections.unmodifiableMap(adjusted));
    }

    private static double levelToDesiredMass(int level) {
        return switch (Math.max(1, Math.min(3, level))) {
            case 1 -> 0.50;
            case 2 -> 0.75;
            case 3 -> 1.00;
            default -> 0.50;
        };
    }

    private static Set<String> extractElementalTypes(SpawnDetail detail) {
        List<String> labels = detail.getLabels();
        if (labels == null || labels.isEmpty()) return Set.of("__unknown__");

        LinkedHashSet<String> out = new LinkedHashSet<>();
        for (String raw : labels) {
            if (raw == null) continue;
            String l = raw.trim().toLowerCase(Locale.ROOT);
            if (SHOWDOWN_TYPES.contains(l)) {
                out.add(l);
                if (out.size() >= 2) break;
            }
        }

        if (out.isEmpty()) return Set.of("__unknown__");
        return Collections.unmodifiableSet(out);
    }

    private static Map<SpawnDetail, Double> normalizeTo01(Map<SpawnDetail, Float> weights) {
        if (weights == null || weights.isEmpty()) return Map.of();
        double sum = 0.0;
        for (Float v : weights.values()) sum += Math.max(0.0, v == null ? 0.0 : v);
        if (sum <= 0.0) return Map.of();

        Map<SpawnDetail, Double> out = new LinkedHashMap<>();
        for (var e : weights.entrySet()) {
            double w = Math.max(0.0, e.getValue() == null ? 0.0 : e.getValue());
            if (w > 0.0) out.put(e.getKey(), w / sum);
        }

        return Collections.unmodifiableMap(out);
    }

    private static SpawnDetail weightedPick(Map<SpawnDetail, Double> weights01) {
        if (weights01 == null || weights01.isEmpty()) return null;
        double sum = 0.0;
        for (double v : weights01.values()) sum += Math.max(0.0, v);
        if (sum <= 0.0) return null;

        double r = ThreadLocalRandom.current().nextDouble(sum);
        double acc = 0.0;
        for (var e : weights01.entrySet()) {
            acc += Math.max(0.0, e.getValue());
            if (acc >= r) return e.getKey();
        }
        return weights01.keySet().iterator().next();
    }

    private static <T> T weightedPickEntry(Collection<T> items, java.util.function.ToDoubleFunction<T> weightFn) {
        if (items == null || items.isEmpty()) return null;
        double sum = 0.0;
        for (T t : items) sum += Math.max(0.0, weightFn.applyAsDouble(t));
        if (sum <= 0.0) return null;

        double r = ThreadLocalRandom.current().nextDouble(sum);
        double acc = 0.0;

        for (T t : items) {
            acc += Math.max(0.0, weightFn.applyAsDouble(t));
            if (acc >= r) return t;
        }

        return items.iterator().next();
    }

    private static void logCleared(SpawnablePositionType<?> posType, SpawnBucket bucket, String reason) {
        String pt = posType == null ? "unknown" : posType.getName();
        String bk = bucket == null ? "unknown" : bucket.getName();
        LOGGER.info("[WTMI] EncounterPower cleared context: posType={}, bucket={}, reason={}", pt, bk, reason);
    }

    private static void feedbackLv3Blocked(ServerPlayerEntity player) {
        if (player == null) return;
        long now = System.currentTimeMillis();
        if (now - lastFeedbackAtMs < PLAYER_FEEDBACK_COOLDOWN_MS) return;
        lastFeedbackAtMs = now;

        try {
            player.sendMessage(Text.literal("§cEncounter Power Lv3: Kein passender Typ an dieser Position. Es spawnt nichts."), true);
        } catch (Throwable ignored) {
        }
    }

    private static ServerPlayerEntity resolvePlayer(List<? extends SpawnablePosition> positions) {
        if (positions == null || positions.isEmpty()) return null;

        for (SpawnablePosition pos : positions) {
            if (pos == null) continue;
            Object entity = null;
            try {
                entity = pos.getCause().getEntity();
            } catch (Throwable ignored) {
            }
            if (entity instanceof ServerPlayerEntity sp) return sp;
        }

        return null;
    }
}

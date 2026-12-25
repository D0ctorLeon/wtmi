package de.zeroskill.wtmi.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcFlavor;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.calculator.CalculatorRules;
import de.zeroskill.wtmi.calculator.CondimentDefinition;
import de.zeroskill.wtmi.calculator.FixedRecipeDefinition;
import de.zeroskill.wtmi.calculator.IngredientDefinition;
import de.zeroskill.wtmi.calculator.SandwichCatalog;

import de.zeroskill.wtmi.Wtmi;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Pure JSON loader, strict validator, and snapshot codec for all WTMI datapack data.
 * Fail-closed: if ANY validation error occurs, {@link LoadResult#isSuccess()} is {@code false}
 * and no partial snapshot is produced.
 */
public final class WtmiDataLoader {
    private static final Gson GSON = new GsonBuilder().create();
    private static final Pattern NAMESPACED_ID = Pattern.compile("^[a-z0-9_.-]+:[a-z0-9_./-]+$");
    private static final Pattern TAG_ID = Pattern.compile("^#?[a-z0-9_.-]+:[a-z0-9_./-]+$");

    public static final String DIR_INGREDIENTS = "sandwich_ingredients";
    public static final String DIR_CONDIMENTS = "sandwich_condiments";
    public static final String DIR_RECIPES = "sandwich_recipes";
    public static final String DIR_POWER_SETTINGS = "power_settings";
    public static final String DIR_VILLAGER_TRADES = "villager_trades";
    public static final String DIR_WTMI_POWER_SETTINGS = "wtmi/power_settings";
    public static final String DIR_WTMI_VILLAGER_TRADES = "wtmi/villager_trades";

    private static final Set<String> KNOWN_POWER_SETTINGS_KEYS = Set.of(
            "default_duration_ticks",
            "lifecycle",
            "enabled_powers",
            "powers",
            "calculator",
            "calculator_rules",
            "encounter",
            "catching",
            "exp_point",
            "item_drop",
            "sparkling",
            "humungo",
            "teensy",
            "title",
            "egg",
            "raid"
    );

    private WtmiDataLoader() {
    }

    /**
     * Returns {@code true} if a JSON file in the generic {@code villager_trades/} directory
     * from a non-{@code wtmi} namespace belongs to another mod's schema and should be skipped
     * rather than failing WTMI's datapack reload.
     */
    public static boolean isForeignVillagerTradesFile(String namespace, String jsonContent) {
        if ("wtmi".equals(namespace)) {
            return false;
        }
        JsonElement parsed;
        try {
            parsed = JsonParser.parseString(jsonContent);
        } catch (Exception e) {
            // Malformed JSON is not a valid foreign schema; let strict validation report it.
            return false;
        }
        if (!parsed.isJsonObject()) {
            return true;
        }
        JsonObject obj = parsed.getAsJsonObject();
        if (!obj.has("trades") || !obj.get("trades").isJsonArray()) {
            return true;
        }
        if (obj.has("profession") && obj.get("profession").isJsonPrimitive()) {
            String prof = obj.get("profession").getAsString();
            if (!"wtmi:sandwich_maker".equals(prof)) {
                return true;
            }
        }
        JsonArray trades = obj.getAsJsonArray("trades");
        if (!trades.isEmpty()) {
            for (JsonElement el : trades) {
                if (!el.isJsonObject()) {
                    return true;
                }
                JsonObject t = el.getAsJsonObject();
                boolean hasWtmiKeys = t.has("id")
                        && (t.has("sell") || t.has("buy") || t.has("buy_a") || t.has("enabled"));
                if (!hasWtmiKeys) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns {@code true} if a JSON file in the generic {@code power_settings/} directory
     * from a non-{@code wtmi} namespace does not contain any known WTMI power_settings keys
     * and should be skipped cleanly.
     */
    public static boolean isForeignPowerSettingsFile(String namespace, String jsonContent) {
        if ("wtmi".equals(namespace)) {
            return false;
        }
        JsonElement parsed;
        try {
            parsed = JsonParser.parseString(jsonContent);
        } catch (Exception e) {
            // Malformed JSON is not a valid foreign schema; let strict validation report it.
            return false;
        }
        if (!parsed.isJsonObject()) {
            return true;
        }
        JsonObject obj = parsed.getAsJsonObject();
        for (String key : KNOWN_POWER_SETTINGS_KEYS) {
            if (obj.has(key)) {
                return false;
            }
        }
        return true;
    }

    public static final class ValidationError {
        private final String sourcePath;
        private final String reason;

        public ValidationError(String sourcePath, String reason) {
            this.sourcePath = sourcePath;
            this.reason = reason;
        }

        public String sourcePath() {
            return sourcePath;
        }

        public String reason() {
            return reason;
        }

        @Override
        public String toString() {
            return sourcePath + ": " + reason;
        }
    }

    public static final class LoadResult {
        private final WtmiDataSnapshot snapshot;
        private final List<ValidationError> errors;

        private LoadResult(WtmiDataSnapshot snapshot, List<ValidationError> errors) {
            this.snapshot = snapshot;
            this.errors = Collections.unmodifiableList(new ArrayList<>(errors));
        }

        public static LoadResult success(WtmiDataSnapshot snapshot) {
            return new LoadResult(snapshot, Collections.emptyList());
        }

        public static LoadResult failure(List<ValidationError> errors) {
            return new LoadResult(null, errors);
        }

        public boolean isSuccess() {
            return snapshot != null && errors.isEmpty();
        }

        public Optional<WtmiDataSnapshot> snapshot() {
            return Optional.ofNullable(snapshot);
        }

        public List<ValidationError> errors() {
            return errors;
        }
    }

    public static final class RawDatapackInputs {
        public final Map<String, String> ingredients = new LinkedHashMap<>();
        public final Map<String, String> condiments = new LinkedHashMap<>();
        public final Map<String, String> recipes = new LinkedHashMap<>();
        public final Map<String, String> powerSettings = new LinkedHashMap<>();
        public final Map<String, String> villagerTrades = new LinkedHashMap<>();
        public boolean modifiedFromDefault = false;
    }

    /**
     * Loads and merges one or more datapack root directories (each containing a {@code data/} folder)
     * in priority order (later roots override earlier roots on identical resource IDs).
     */
    public static LoadResult loadFromDirectories(List<Path> datapackDataRoots) {
        RawDatapackInputs raw = new RawDatapackInputs();
        raw.modifiedFromDefault = datapackDataRoots.size() > 1;
        List<ValidationError> ioErrors = new ArrayList<>();

        for (Path dataRoot : datapackDataRoots) {
            if (!Files.isDirectory(dataRoot)) {
                ioErrors.add(new ValidationError(dataRoot.toString(), "Datapack data root does not exist or is not a directory"));
                continue;
            }
            try (Stream<Path> namespaces = Files.list(dataRoot)) {
                List<Path> sortedNamespaces = namespaces.filter(Files::isDirectory).sorted().toList();
                for (Path nsDir : sortedNamespaces) {
                    String namespace = nsDir.getFileName().toString();
                    collectCategory(nsDir.resolve(DIR_INGREDIENTS), namespace, DIR_INGREDIENTS, raw.ingredients, ioErrors);
                    collectCategory(nsDir.resolve(DIR_CONDIMENTS), namespace, DIR_CONDIMENTS, raw.condiments, ioErrors);
                    collectCategory(nsDir.resolve(DIR_RECIPES), namespace, DIR_RECIPES, raw.recipes, ioErrors);
                    collectCategory(nsDir.resolve(DIR_POWER_SETTINGS), namespace, DIR_POWER_SETTINGS, raw.powerSettings, ioErrors);
                    collectCategory(nsDir.resolve(DIR_WTMI_POWER_SETTINGS), namespace, DIR_WTMI_POWER_SETTINGS, raw.powerSettings, ioErrors);
                    collectCategory(nsDir.resolve(DIR_VILLAGER_TRADES), namespace, DIR_VILLAGER_TRADES, raw.villagerTrades, ioErrors);
                    collectCategory(nsDir.resolve(DIR_WTMI_VILLAGER_TRADES), namespace, DIR_WTMI_VILLAGER_TRADES, raw.villagerTrades, ioErrors);
                }
            } catch (IOException e) {
                ioErrors.add(new ValidationError(dataRoot.toString(), "Failed to scan datapack root: " + e.getMessage()));
            }
        }

        if (!ioErrors.isEmpty()) {
            return LoadResult.failure(ioErrors);
        }
        return parseAndValidate(raw);
    }

    private static void collectCategory(Path dir, String namespace, String directoryKey, Map<String, String> target, List<ValidationError> errors) {
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            List<Path> files = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
            for (Path file : files) {
                String rel = dir.relativize(file).toString().replace('\\', '/');
                String pathWithoutExt = rel.substring(0, rel.length() - ".json".length());
                String resourceId = namespace + ":" + pathWithoutExt;
                try {
                    String content = Files.readString(file, StandardCharsets.UTF_8);
                    if (DIR_VILLAGER_TRADES.equals(directoryKey) && isForeignVillagerTradesFile(namespace, content)) {
                        Wtmi.LOGGER.debug("[WTMI] Skipping foreign villager_trades file: {}", resourceId);
                        continue;
                    }
                    if (DIR_POWER_SETTINGS.equals(directoryKey) && isForeignPowerSettingsFile(namespace, content)) {
                        Wtmi.LOGGER.debug("[WTMI] Skipping foreign power_settings file: {}", resourceId);
                        continue;
                    }
                    target.put(resourceId, content);
                } catch (IOException e) {
                    errors.add(new ValidationError(file.toString(), "Failed to read file: " + e.getMessage()));
                }
            }
        } catch (IOException e) {
            errors.add(new ValidationError(dir.toString(), "Failed to walk directory: " + e.getMessage()));
        }
    }

    public static LoadResult parseAndValidate(RawDatapackInputs raw) {
        List<ValidationError> errors = new ArrayList<>();

        // 1. Ingredients
        Map<String, IngredientDefinition> ingredients = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : raw.ingredients.entrySet()) {
            String resId = entry.getKey();
            String path = DIR_INGREDIENTS + "/" + resId;
            if (!isValidNamespacedId(resId)) {
                errors.add(new ValidationError(path, "Invalid resource ID: " + resId));
                continue;
            }
            try {
                JsonObject obj = parseObject(entry.getValue());
                if (obj.has("enabled") && !obj.get("enabled").getAsBoolean()) {
                    continue;
                }
                IngredientDefinition def = parseIngredient(resId, obj);
                ingredients.put(def.id(), def);
            } catch (Exception e) {
                errors.add(new ValidationError(path, e.getMessage()));
            }
        }

        // 2. Condiments
        Map<String, CondimentDefinition> condiments = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : raw.condiments.entrySet()) {
            String resId = entry.getKey();
            String path = DIR_CONDIMENTS + "/" + resId;
            if (!isValidNamespacedId(resId)) {
                errors.add(new ValidationError(path, "Invalid resource ID: " + resId));
                continue;
            }
            try {
                JsonObject obj = parseObject(entry.getValue());
                if (obj.has("enabled") && !obj.get("enabled").getAsBoolean()) {
                    continue;
                }
                CondimentDefinition def = parseCondiment(resId, obj);
                condiments.put(def.id(), def);
            } catch (Exception e) {
                errors.add(new ValidationError(path, e.getMessage()));
            }
        }

        if (ingredients.isEmpty()) {
            errors.add(new ValidationError(DIR_INGREDIENTS, "No sandwich ingredients loaded"));
        }
        if (condiments.isEmpty()) {
            errors.add(new ValidationError(DIR_CONDIMENTS, "No sandwich condiments loaded"));
        }

        // 3. Power Settings (+ CalculatorRules)
        PowerSettings powerSettings = PowerSettings.scarletVioletDefault();
        if (!raw.powerSettings.isEmpty()) {
            // Prefer wtmi:default if present; apply any other power_settings files in sorted order
            List<String> keys = new ArrayList<>(raw.powerSettings.keySet());
            Collections.sort(keys);
            if (keys.remove("wtmi:default")) {
                keys.add(0, "wtmi:default");
            }
            for (String resId : keys) {
                String path = DIR_POWER_SETTINGS + "/" + resId;
                try {
                    JsonObject obj = parseObject(raw.powerSettings.get(resId));
                    powerSettings = parsePowerSettings(obj, powerSettings);
                } catch (Exception e) {
                    errors.add(new ValidationError(path, e.getMessage()));
                }
            }
        }

        // 4. Fixed Recipes (validate all ingredient/condiment references against loaded catalog!)
        List<FixedRecipeDefinition> recipes = new ArrayList<>();
        for (Map.Entry<String, String> entry : raw.recipes.entrySet()) {
            String resId = entry.getKey();
            String path = DIR_RECIPES + "/" + resId;
            if (!isValidNamespacedId(resId)) {
                errors.add(new ValidationError(path, "Invalid resource ID: " + resId));
                continue;
            }
            try {
                JsonObject obj = parseObject(entry.getValue());
                FixedRecipeDefinition recipe = parseRecipe(resId, obj, ingredients, condiments);
                recipes.add(recipe);
            } catch (Exception e) {
                errors.add(new ValidationError(path, e.getMessage()));
            }
        }

        // 5. Villager Trades (merge by trade ID across files so datapacks can add/replace/disable)
        Map<String, VillagerTradeDefinition> tradesById = new LinkedHashMap<>();
        List<String> tradeFileKeys = new ArrayList<>(raw.villagerTrades.keySet());
        Collections.sort(tradeFileKeys);
        // Ensure wtmi's default file loads first so third-party namespaces override cleanly
        if (tradeFileKeys.remove("wtmi:sandwich_maker_profession_trades")) {
            tradeFileKeys.add(0, "wtmi:sandwich_maker_profession_trades");
        }
        for (String resId : tradeFileKeys) {
            String path = DIR_VILLAGER_TRADES + "/" + resId;
            try {
                JsonObject obj = parseObject(raw.villagerTrades.get(resId));
                List<VillagerTradeDefinition> parsed = parseTradeFile(resId, obj);
                for (VillagerTradeDefinition trade : parsed) {
                    tradesById.put(trade.id(), trade);
                }
            } catch (Exception e) {
                errors.add(new ValidationError(path, e.getMessage()));
            }
        }

        if (!errors.isEmpty()) {
            return LoadResult.failure(errors);
        }

        SandwichCatalog catalog = new SandwichCatalog(ingredients, condiments, recipes, powerSettings.calculatorRules());
        WtmiDataSnapshot snapshot = new WtmiDataSnapshot(catalog, powerSettings, tradesById, raw.modifiedFromDefault);
        return LoadResult.success(snapshot);
    }

    private static JsonObject parseObject(String json) {
        JsonElement el = JsonParser.parseString(json);
        if (!el.isJsonObject()) {
            throw new IllegalArgumentException("Expected JSON object");
        }
        return el.getAsJsonObject();
    }

    private static IngredientDefinition parseIngredient(String id, JsonObject obj) {
        String itemId = obj.has("item") && !obj.get("item").isJsonNull() ? obj.get("item").getAsString() : null;
        String itemTag = obj.has("tag") && !obj.get("tag").isJsonNull() ? obj.get("tag").getAsString() : null;
        if (itemId != null && !isValidNamespacedId(itemId)) {
            throw new IllegalArgumentException("Invalid item ID: " + itemId);
        }
        if (itemTag != null && !TAG_ID.matcher(itemTag).matches()) {
            throw new IllegalArgumentException("Invalid item tag: " + itemTag);
        }
        if (!obj.has("pieces")) {
            throw new IllegalArgumentException("Missing required field 'pieces'");
        }
        int pieces = obj.get("pieces").getAsInt();
        Map<CalcFlavor, Integer> flavors = parseFlavors(obj.getAsJsonObject("flavors"));
        Map<CalcPowerType, Integer> powers = parsePowersMap(obj.getAsJsonObject("powers"));
        Map<CalcElementType, Integer> types = parseTypesMap(obj.getAsJsonObject("types"));
        return new IngredientDefinition(id, itemId, itemTag, pieces, flavors, powers, types);
    }

    private static CondimentDefinition parseCondiment(String id, JsonObject obj) {
        String itemId = obj.has("item") && !obj.get("item").isJsonNull() ? obj.get("item").getAsString() : null;
        String itemTag = obj.has("tag") && !obj.get("tag").isJsonNull() ? obj.get("tag").getAsString() : null;
        if (itemId != null && !isValidNamespacedId(itemId)) {
            throw new IllegalArgumentException("Invalid item ID: " + itemId);
        }
        if (itemTag != null && !TAG_ID.matcher(itemTag).matches()) {
            throw new IllegalArgumentException("Invalid item tag: " + itemTag);
        }
        boolean isHerba = obj.has("is_herba") && obj.get("is_herba").getAsBoolean();
        Map<CalcFlavor, Integer> flavors = parseFlavors(obj.getAsJsonObject("flavors"));
        Map<CalcPowerType, Integer> powers = parsePowersMap(obj.getAsJsonObject("powers"));
        Map<CalcElementType, Integer> types = parseTypesMap(obj.getAsJsonObject("types"));
        return new CondimentDefinition(id, itemId, itemTag, isHerba, flavors, powers, types);
    }

    private static FixedRecipeDefinition parseRecipe(
            String id,
            JsonObject obj,
            Map<String, IngredientDefinition> ingredients,
            Map<String, CondimentDefinition> condiments
    ) {
        boolean enabled = !obj.has("enabled") || obj.get("enabled").getAsBoolean();
        int recipeNumber = obj.has("recipe_number") ? obj.get("recipe_number").getAsInt() : 0;
        String name = obj.has("name") ? obj.get("name").getAsString() : id;
        String translationKey = obj.has("translation_key") ? obj.get("translation_key").getAsString() : "";
        int modelData = obj.has("model_data") ? obj.get("model_data").getAsInt() : 0;

        List<String> fillingList = new ArrayList<>();
        if (obj.has("fillings")) {
            for (JsonElement el : obj.getAsJsonArray("fillings")) {
                String fid = el.getAsString();
                if (!isValidNamespacedId(fid)) {
                    throw new IllegalArgumentException("Invalid filling ID: " + fid);
                }
                if (enabled && !hasIngredient(ingredients, fid)) {
                    throw new IllegalArgumentException("Unknown filling reference in recipe " + id + ": " + fid);
                }
                fillingList.add(fid);
            }
        }
        List<String> condimentList = new ArrayList<>();
        if (obj.has("condiments")) {
            for (JsonElement el : obj.getAsJsonArray("condiments")) {
                String cid = el.getAsString();
                if (!isValidNamespacedId(cid)) {
                    throw new IllegalArgumentException("Invalid condiment ID: " + cid);
                }
                if (enabled && !hasCondiment(condiments, cid)) {
                    throw new IllegalArgumentException("Unknown condiment reference in recipe " + id + ": " + cid);
                }
                condimentList.add(cid);
            }
        }
        if (enabled && (fillingList.isEmpty() || condimentList.isEmpty())) {
            throw new IllegalArgumentException("Enabled recipe " + id + " must have at least 1 filling and 1 condiment");
        }

        List<CalculatedPower> powers = new ArrayList<>();
        if (obj.has("powers")) {
            for (JsonElement el : obj.getAsJsonArray("powers")) {
                JsonObject pObj = el.getAsJsonObject();
                CalcPowerType pType = CalcPowerType.fromId(pObj.get("power").getAsString());
                CalcElementType eType = null;
                if (pObj.has("type") && !pObj.get("type").isJsonNull()) {
                    eType = CalcElementType.fromId(pObj.get("type").getAsString());
                }
                int level = pObj.get("level").getAsInt();
                powers.add(new CalculatedPower(pType, eType, level));
            }
        }

        return new FixedRecipeDefinition(id, recipeNumber, name, translationKey, modelData, enabled, fillingList, condimentList, powers);
    }

    private static PowerSettings parsePowerSettings(JsonObject obj, PowerSettings base) {
        int duration = obj.has("default_duration_ticks") ? obj.get("default_duration_ticks").getAsInt() : base.defaultDurationTicks();

        boolean persistRestart = base.persistAcrossRestart();
        boolean persistDeath = base.persistAcrossDeath();
        boolean replaceOnEat = base.replaceActiveMealOnEat();
        if (obj.has("lifecycle") && obj.get("lifecycle").isJsonObject()) {
            JsonObject lc = obj.getAsJsonObject("lifecycle");
            if (lc.has("persist_across_restart")) persistRestart = lc.get("persist_across_restart").getAsBoolean();
            if (lc.has("persist_across_death")) persistDeath = lc.get("persist_across_death").getAsBoolean();
            if (lc.has("replace_active_meal_on_eat")) replaceOnEat = lc.get("replace_active_meal_on_eat").getAsBoolean();
        }

        EnumMap<CalcPowerType, Boolean> enabledPowers = new EnumMap<>(CalcPowerType.class);
        enabledPowers.putAll(base.enabledPowers());
        if (obj.has("enabled_powers") && obj.get("enabled_powers").isJsonObject()) {
            JsonObject ep = obj.getAsJsonObject("enabled_powers");
            for (String key : ep.keySet()) {
                enabledPowers.put(CalcPowerType.fromId(key), ep.get(key).getAsBoolean());
            }
        }

        double[] encounterChances = base.encounterForceChances();
        PowerSettings.EncounterFallbackStrategy fallback = base.encounterFallbackStrategy();
        if (obj.has("encounter") && obj.get("encounter").isJsonObject()) {
            JsonObject enc = obj.getAsJsonObject("encounter");
            if (enc.has("force_chances")) encounterChances = readDoubleArray(enc.getAsJsonArray("force_chances"), 3);
            if (enc.has("fallback_strategy")) fallback = PowerSettings.EncounterFallbackStrategy.fromId(enc.get("fallback_strategy").getAsString());
        }

        double[] catching = base.catchingMultipliers();
        if (obj.has("catching") && obj.getAsJsonObject("catching").has("multipliers")) {
            catching = readDoubleArray(obj.getAsJsonObject("catching").getAsJsonArray("multipliers"), 3);
        }

        double[] exp = base.expPointMultipliers();
        if (obj.has("exp_point") && obj.getAsJsonObject("exp_point").has("multipliers")) {
            exp = readDoubleArray(obj.getAsJsonObject("exp_point").getAsJsonArray("multipliers"), 3);
        }

        double[] itemDrop = base.itemDropExtraChances();
        if (obj.has("item_drop") && obj.getAsJsonObject("item_drop").has("extra_drop_chances")) {
            itemDrop = readDoubleArray(obj.getAsJsonObject("item_drop").getAsJsonArray("extra_drop_chances"), 3);
        }

        int[] sparkling = base.sparklingExtraRolls();
        if (obj.has("sparkling") && obj.getAsJsonObject("sparkling").has("extra_rolls")) {
            sparkling = readIntArray(obj.getAsJsonObject("sparkling").getAsJsonArray("extra_rolls"), 3);
        }

        int[] title = base.titleExtraRolls();
        if (obj.has("title") && obj.getAsJsonObject("title").has("extra_rolls")) {
            title = readIntArray(obj.getAsJsonObject("title").getAsJsonArray("extra_rolls"), 3);
        }

        PowerSettings.SizeRange[] humungoRanges = base.humungoRanges();
        PowerSettings.ScaleMapping humungoScale = base.humungoScaleMapping();
        if (obj.has("humungo") && obj.get("humungo").isJsonObject()) {
            JsonObject h = obj.getAsJsonObject("humungo");
            if (h.has("size_ranges")) humungoRanges = readSizeRanges(h.getAsJsonArray("size_ranges"));
            if (h.has("scale_mapping")) humungoScale = readScaleMapping(h.getAsJsonObject("scale_mapping"));
        }

        PowerSettings.SizeRange[] teensyRanges = base.teensyRanges();
        PowerSettings.ScaleMapping teensyScale = base.teensyScaleMapping();
        if (obj.has("teensy") && obj.get("teensy").isJsonObject()) {
            JsonObject t = obj.getAsJsonObject("teensy");
            if (t.has("size_ranges")) teensyRanges = readSizeRanges(t.getAsJsonArray("size_ranges"));
            if (t.has("scale_mapping")) teensyScale = readScaleMapping(t.getAsJsonObject("scale_mapping"));
        }

        double[] egg = base.eggHatchSpeedMultipliers();
        double[] eggBasketRate = base.eggBasketRateMultipliers();
        int eggPastureRange = base.eggPastureRangeBlocks();
        if (obj.has("egg") && obj.get("egg").isJsonObject()) {
            JsonObject eggObj = obj.getAsJsonObject("egg");
            if (eggObj.has("hatch_speed_multipliers")) {
                egg = readDoubleArray(eggObj.getAsJsonArray("hatch_speed_multipliers"), 3);
            }
            if (eggObj.has("basket_rate_multipliers")) {
                eggBasketRate = readDoubleArray(eggObj.getAsJsonArray("basket_rate_multipliers"), 3);
            }
            if (eggObj.has("pasture_range_blocks")) {
                eggPastureRange = eggObj.get("pasture_range_blocks").getAsInt();
            }
        }

        int[] raid = base.raidExtraRewards();
        if (obj.has("raid") && obj.getAsJsonObject("raid").has("extra_rewards")) {
            raid = readIntArray(obj.getAsJsonObject("raid").getAsJsonArray("extra_rewards"), 3);
        }

        CalculatorRules calcRules = base.calculatorRules();
        if (obj.has("calculator") && obj.get("calculator").isJsonObject()) {
            calcRules = parseCalculatorRules(obj.getAsJsonObject("calculator"), calcRules);
        }

        return new PowerSettings(
                duration,
                persistRestart,
                persistDeath,
                replaceOnEat,
                enabledPowers,
                encounterChances,
                fallback,
                catching,
                exp,
                itemDrop,
                sparkling,
                title,
                humungoRanges,
                humungoScale,
                teensyRanges,
                teensyScale,
                egg,
                eggBasketRate,
                eggPastureRange,
                raid,
                calcRules
        );
    }

    private static CalculatorRules parseCalculatorRules(JsonObject c, CalculatorRules base) {
        return new CalculatorRules(
                c.has("deliciousness_type_bonus") ? readIntArray(c.getAsJsonArray("deliciousness_type_bonus"), 4) : base.deliciousnessTypeBonusArray(),
                c.has("level_thresholds") ? readIntArray(c.getAsJsonArray("level_thresholds"), 3) : base.levelThresholdsArray(),
                c.has("flavor_combo_bonus") ? c.get("flavor_combo_bonus").getAsInt() : base.flavorComboBonus(),
                c.has("one_herba_title_bonus") ? c.get("one_herba_title_bonus").getAsInt() : base.oneHerbaTitleBonus(),
                c.has("two_herba_sparkling_bonus") ? c.get("two_herba_sparkling_bonus").getAsInt() : base.twoHerbaSparklingBonus(),
                c.has("overfill_limits") ? readIntArray(c.getAsJsonArray("overfill_limits"), 4) : base.overfillLimitsArray(),
                c.has("four_star_min_flavor") ? c.get("four_star_min_flavor").getAsInt() : base.fourStarMinFlavor(),
                c.has("repeat_second_type_threshold") ? c.get("repeat_second_type_threshold").getAsInt() : base.repeatSecondTypeThreshold(),
                c.has("repeat_third_type_threshold") ? c.get("repeat_third_type_threshold").getAsInt() : base.repeatThirdTypeThreshold(),
                c.has("fill_in_first_divisor") ? c.get("fill_in_first_divisor").getAsInt() : base.fillInFirstDivisor(),
                c.has("fill_in_first_offset") ? c.get("fill_in_first_offset").getAsInt() : base.fillInFirstOffset(),
                c.has("fill_in_second_divisor") ? c.get("fill_in_second_divisor").getAsInt() : base.fillInSecondDivisor()
        );
    }

    private static List<VillagerTradeDefinition> parseTradeFile(String resId, JsonObject obj) {
        List<VillagerTradeDefinition> out = new ArrayList<>();
        if (!obj.has("trades") || !obj.get("trades").isJsonArray()) {
            throw new IllegalArgumentException("Villager trade file " + resId + " must contain a 'trades' array");
        }
        JsonArray arr = obj.getAsJsonArray("trades");
        for (JsonElement el : arr) {
            JsonObject t = el.getAsJsonObject();
            String tradeId = t.get("id").getAsString();
            if (!isValidNamespacedId(tradeId)) {
                throw new IllegalArgumentException("Invalid trade ID: " + tradeId);
            }
            int level = t.get("level").getAsInt();
            boolean enabled = !t.has("enabled") || t.get("enabled").getAsBoolean();
            JsonObject buy = t.getAsJsonObject("buy");
            String buyItem = buy.get("item").getAsString();
            int buyCount = buy.get("count").getAsInt();
            if (!isValidNamespacedId(buyItem)) {
                throw new IllegalArgumentException("Invalid buy item ID in trade " + tradeId + ": " + buyItem);
            }

            String buyExtraItem = null;
            int buyExtraCount = 0;
            if (t.has("buy_extra") && t.get("buy_extra").isJsonObject()) {
                JsonObject extra = t.getAsJsonObject("buy_extra");
                buyExtraItem = extra.get("item").getAsString();
                buyExtraCount = extra.get("count").getAsInt();
                if (!isValidNamespacedId(buyExtraItem)) {
                    throw new IllegalArgumentException("Invalid buy_extra item ID in trade " + tradeId + ": " + buyExtraItem);
                }
            }

            JsonObject sell = t.getAsJsonObject("sell");
            String sellItem = sell.get("item").getAsString();
            int sellCount = sell.get("count").getAsInt();
            if (!isValidNamespacedId(sellItem)) {
                throw new IllegalArgumentException("Invalid sell item ID in trade " + tradeId + ": " + sellItem);
            }

            int maxUses = t.get("max_uses").getAsInt();
            int experience = t.get("experience").getAsInt();
            float priceMultiplier = t.get("price_multiplier").getAsFloat();

            if (enabled && buyExtraItem == null && buyItem.equals(sellItem) && buyCount == sellCount) {
                throw new IllegalArgumentException("Identical single-item buy/sell trade is not allowed: " + tradeId);
            }

            out.add(new VillagerTradeDefinition(
                    tradeId, level, enabled,
                    buyItem, buyCount, buyExtraItem, buyExtraCount,
                    sellItem, sellCount, maxUses, experience, priceMultiplier
            ));
        }
        return out;
    }

    private static Map<CalcFlavor, Integer> parseFlavors(JsonObject obj) {
        EnumMap<CalcFlavor, Integer> map = new EnumMap<>(CalcFlavor.class);
        if (obj != null) {
            for (String key : obj.keySet()) {
                map.put(CalcFlavor.fromId(key), obj.get(key).getAsInt());
            }
        }
        return map;
    }

    private static Map<CalcPowerType, Integer> parsePowersMap(JsonObject obj) {
        EnumMap<CalcPowerType, Integer> map = new EnumMap<>(CalcPowerType.class);
        if (obj != null) {
            for (String key : obj.keySet()) {
                map.put(CalcPowerType.fromId(key), obj.get(key).getAsInt());
            }
        }
        return map;
    }

    private static Map<CalcElementType, Integer> parseTypesMap(JsonObject obj) {
        EnumMap<CalcElementType, Integer> map = new EnumMap<>(CalcElementType.class);
        if (obj != null) {
            for (String key : obj.keySet()) {
                map.put(CalcElementType.fromId(key), obj.get(key).getAsInt());
            }
        }
        return map;
    }

    private static double[] readDoubleArray(JsonArray arr, int expectedLen) {
        if (arr.size() != expectedLen) {
            throw new IllegalArgumentException("Expected array of length " + expectedLen + ", got " + arr.size());
        }
        double[] out = new double[expectedLen];
        for (int i = 0; i < expectedLen; i++) {
            out[i] = arr.get(i).getAsDouble();
        }
        return out;
    }

    private static int[] readIntArray(JsonArray arr, int expectedLen) {
        if (arr.size() != expectedLen) {
            throw new IllegalArgumentException("Expected array of length " + expectedLen + ", got " + arr.size());
        }
        int[] out = new int[expectedLen];
        for (int i = 0; i < expectedLen; i++) {
            out[i] = arr.get(i).getAsInt();
        }
        return out;
    }

    private static PowerSettings.SizeRange[] readSizeRanges(JsonArray arr) {
        if (arr.size() != 3) {
            throw new IllegalArgumentException("Expected 3 size_ranges entries, got " + arr.size());
        }
        PowerSettings.SizeRange[] out = new PowerSettings.SizeRange[3];
        for (int i = 0; i < 3; i++) {
            JsonObject r = arr.get(i).getAsJsonObject();
            out[i] = new PowerSettings.SizeRange(r.get("min").getAsInt(), r.get("max").getAsInt());
        }
        return out;
    }

    private static PowerSettings.ScaleMapping readScaleMapping(JsonObject obj) {
        return new PowerSettings.ScaleMapping(obj.get("min_scale").getAsFloat(), obj.get("max_scale").getAsFloat());
    }

    private static boolean hasIngredient(Map<String, IngredientDefinition> ingredients, String idOrItemId) {
        if (ingredients.containsKey(idOrItemId)) return true;
        for (IngredientDefinition def : ingredients.values()) {
            if (idOrItemId.equals(def.itemId())) return true;
        }
        return false;
    }

    private static boolean hasCondiment(Map<String, CondimentDefinition> condiments, String idOrItemId) {
        if (condiments.containsKey(idOrItemId)) return true;
        for (CondimentDefinition def : condiments.values()) {
            if (idOrItemId.equals(def.itemId())) return true;
        }
        return false;
    }

    public static boolean isValidNamespacedId(String id) {
        return id != null && NAMESPACED_ID.matcher(id).matches();
    }

    // --- Snapshot JSON Serialization for S2C Client Sync ---

    public static String serializeSnapshotToJson(WtmiDataSnapshot snapshot) {
        JsonObject root = new JsonObject();
        root.addProperty("modified_from_default", snapshot.isModifiedFromDefault());

        JsonObject ingMap = new JsonObject();
        for (IngredientDefinition def : snapshot.catalog().ingredientsById().values()) {
            JsonObject o = new JsonObject();
            if (def.itemId() != null) o.addProperty("item", def.itemId());
            if (def.itemTag() != null) o.addProperty("tag", def.itemTag());
            o.addProperty("pieces", def.defaultPieces());
            o.add("flavors", serializeFlavorMap(def.flavors()));
            o.add("powers", serializePowerMap(def.powers()));
            o.add("types", serializeTypeMap(def.types()));
            ingMap.add(def.id(), o);
        }
        root.add("ingredients", ingMap);

        JsonObject condMap = new JsonObject();
        for (CondimentDefinition def : snapshot.catalog().condimentsById().values()) {
            JsonObject o = new JsonObject();
            if (def.itemId() != null) o.addProperty("item", def.itemId());
            if (def.itemTag() != null) o.addProperty("tag", def.itemTag());
            o.addProperty("is_herba", def.isHerba());
            o.add("flavors", serializeFlavorMap(def.flavors()));
            o.add("powers", serializePowerMap(def.powers()));
            o.add("types", serializeTypeMap(def.types()));
            condMap.add(def.id(), o);
        }
        root.add("condiments", condMap);

        JsonObject recMap = new JsonObject();
        for (FixedRecipeDefinition rec : snapshot.catalog().recipes()) {
            JsonObject o = new JsonObject();
            o.addProperty("recipe_number", rec.recipeNumber());
            o.addProperty("name", rec.name());
            o.addProperty("translation_key", rec.translationKey());
            o.addProperty("model_data", rec.modelData());
            o.addProperty("enabled", rec.isEnabled());
            JsonArray fa = new JsonArray();
            for (String f : rec.fillings()) fa.add(f);
            o.add("fillings", fa);
            JsonArray ca = new JsonArray();
            for (String c : rec.condiments()) ca.add(c);
            o.add("condiments", ca);
            JsonArray pa = new JsonArray();
            for (CalculatedPower p : rec.powers()) {
                JsonObject po = new JsonObject();
                po.addProperty("power", p.powerType().id());
                if (p.elementType() != null) po.addProperty("type", p.elementType().id());
                po.addProperty("level", p.level());
                pa.add(po);
            }
            o.add("powers", pa);
            recMap.add(rec.id(), o);
        }
        root.add("recipes", recMap);

        root.add("power_settings", serializePowerSettings(snapshot.powerSettings()));
        return GSON.toJson(root);
    }

    public static WtmiDataSnapshot deserializeSnapshotFromJson(String json) {
        JsonObject root = parseObject(json);
        boolean modified = root.has("modified_from_default") && root.get("modified_from_default").getAsBoolean();

        Map<String, IngredientDefinition> ingredients = new LinkedHashMap<>();
        JsonObject ingMap = root.getAsJsonObject("ingredients");
        for (String id : ingMap.keySet()) {
            ingredients.put(id, parseIngredient(id, ingMap.getAsJsonObject(id)));
        }

        Map<String, CondimentDefinition> condiments = new LinkedHashMap<>();
        JsonObject condMap = root.getAsJsonObject("condiments");
        for (String id : condMap.keySet()) {
            condiments.put(id, parseCondiment(id, condMap.getAsJsonObject(id)));
        }

        List<FixedRecipeDefinition> recipes = new ArrayList<>();
        JsonObject recMap = root.getAsJsonObject("recipes");
        for (String id : recMap.keySet()) {
            recipes.add(parseRecipe(id, recMap.getAsJsonObject(id), ingredients, condiments));
        }

        PowerSettings settings = parsePowerSettings(root.getAsJsonObject("power_settings"), PowerSettings.scarletVioletDefault());
        SandwichCatalog catalog = new SandwichCatalog(ingredients, condiments, recipes, settings.calculatorRules());
        return new WtmiDataSnapshot(catalog, settings, Collections.emptyMap(), modified);
    }

    private static JsonObject serializeFlavorMap(Map<CalcFlavor, Integer> map) {
        JsonObject o = new JsonObject();
        for (Map.Entry<CalcFlavor, Integer> e : map.entrySet()) o.addProperty(e.getKey().id(), e.getValue());
        return o;
    }

    private static JsonObject serializePowerMap(Map<CalcPowerType, Integer> map) {
        JsonObject o = new JsonObject();
        for (Map.Entry<CalcPowerType, Integer> e : map.entrySet()) o.addProperty(e.getKey().id(), e.getValue());
        return o;
    }

    private static JsonObject serializeTypeMap(Map<CalcElementType, Integer> map) {
        JsonObject o = new JsonObject();
        for (Map.Entry<CalcElementType, Integer> e : map.entrySet()) o.addProperty(e.getKey().id(), e.getValue());
        return o;
    }

    private static JsonObject serializePowerSettings(PowerSettings ps) {
        JsonObject o = new JsonObject();
        o.addProperty("default_duration_ticks", ps.defaultDurationTicks());

        JsonObject lc = new JsonObject();
        lc.addProperty("persist_across_restart", ps.persistAcrossRestart());
        lc.addProperty("persist_across_death", ps.persistAcrossDeath());
        lc.addProperty("replace_active_meal_on_eat", ps.replaceActiveMealOnEat());
        o.add("lifecycle", lc);

        JsonObject ep = new JsonObject();
        for (Map.Entry<CalcPowerType, Boolean> e : ps.enabledPowers().entrySet()) {
            ep.addProperty(e.getKey().id(), e.getValue());
        }
        o.add("enabled_powers", ep);

        JsonObject enc = new JsonObject();
        enc.add("force_chances", toDoubleArray(ps.encounterForceChances()));
        enc.addProperty("fallback_strategy", ps.encounterFallbackStrategy().id());
        o.add("encounter", enc);

        JsonObject cat = new JsonObject();
        cat.add("multipliers", toDoubleArray(ps.catchingMultipliers()));
        o.add("catching", cat);

        JsonObject exp = new JsonObject();
        exp.add("multipliers", toDoubleArray(ps.expPointMultipliers()));
        o.add("exp_point", exp);

        JsonObject idp = new JsonObject();
        idp.add("extra_drop_chances", toDoubleArray(ps.itemDropExtraChances()));
        o.add("item_drop", idp);

        JsonObject spk = new JsonObject();
        spk.add("extra_rolls", toIntArray(ps.sparklingExtraRolls()));
        o.add("sparkling", spk);

        JsonObject tit = new JsonObject();
        tit.add("extra_rolls", toIntArray(ps.titleExtraRolls()));
        o.add("title", tit);

        JsonObject hum = new JsonObject();
        hum.add("size_ranges", toSizeRangeArray(ps.humungoRanges()));
        hum.add("scale_mapping", toScaleMappingObj(ps.humungoScaleMapping()));
        o.add("humungo", hum);

        JsonObject tee = new JsonObject();
        tee.add("size_ranges", toSizeRangeArray(ps.teensyRanges()));
        tee.add("scale_mapping", toScaleMappingObj(ps.teensyScaleMapping()));
        o.add("teensy", tee);

        JsonObject egg = new JsonObject();
        egg.add("hatch_speed_multipliers", toDoubleArray(ps.eggHatchSpeedMultipliers()));
        egg.add("basket_rate_multipliers", toDoubleArray(ps.eggBasketRateMultipliers()));
        egg.addProperty("pasture_range_blocks", ps.eggPastureRangeBlocks());
        o.add("egg", egg);

        JsonObject raid = new JsonObject();
        raid.add("extra_rewards", toIntArray(ps.raidExtraRewards()));
        o.add("raid", raid);

        CalculatorRules cr = ps.calculatorRules();
        JsonObject calc = new JsonObject();
        calc.add("deliciousness_type_bonus", toIntArray(cr.deliciousnessTypeBonusArray()));
        calc.add("level_thresholds", toIntArray(cr.levelThresholdsArray()));
        calc.addProperty("flavor_combo_bonus", cr.flavorComboBonus());
        calc.addProperty("one_herba_title_bonus", cr.oneHerbaTitleBonus());
        calc.addProperty("two_herba_sparkling_bonus", cr.twoHerbaSparklingBonus());
        calc.add("overfill_limits", toIntArray(cr.overfillLimitsArray()));
        calc.addProperty("four_star_min_flavor", cr.fourStarMinFlavor());
        calc.addProperty("repeat_second_type_threshold", cr.repeatSecondTypeThreshold());
        calc.addProperty("repeat_third_type_threshold", cr.repeatThirdTypeThreshold());
        calc.addProperty("fill_in_first_divisor", cr.fillInFirstDivisor());
        calc.addProperty("fill_in_first_offset", cr.fillInFirstOffset());
        calc.addProperty("fill_in_second_divisor", cr.fillInSecondDivisor());
        o.add("calculator", calc);

        return o;
    }

    private static JsonArray toDoubleArray(double[] values) {
        JsonArray arr = new JsonArray();
        for (double v : values) arr.add(v);
        return arr;
    }

    private static JsonArray toIntArray(int[] values) {
        JsonArray arr = new JsonArray();
        for (int v : values) arr.add(v);
        return arr;
    }

    private static JsonArray toSizeRangeArray(PowerSettings.SizeRange[] ranges) {
        JsonArray arr = new JsonArray();
        for (PowerSettings.SizeRange r : ranges) {
            JsonObject o = new JsonObject();
            o.addProperty("min", r.min());
            o.addProperty("max", r.max());
            arr.add(o);
        }
        return arr;
    }

    private static JsonObject toScaleMappingObj(PowerSettings.ScaleMapping mapping) {
        JsonObject o = new JsonObject();
        o.addProperty("min_scale", mapping.minScale());
        o.addProperty("max_scale", mapping.maxScale());
        return o;
    }
}

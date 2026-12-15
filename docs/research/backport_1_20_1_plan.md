# Step 7 Blueprint: Backporting WTMI to Cobblemon 1.5.2 / Minecraft 1.20.1 (Fabric & Forge)

- **Target Line:** Legacy (`Cobblemon 1.5.2` / `Minecraft 1.20.1` / `Java 17` bytecode / `Fabric` & `Forge` — **NOT NeoForge**)
- **Verified Reference Source:** Shallow clone of Cobblemon tag `1.5.2` (commit `df8f078d13702ab9a000438910b822ceffbb2248`) at `/home/antigravity/cobblemon-1.5.2-src`
- **Modern Baseline Reference:** [`docs/research/cobblemon_1_8_4_hooks.md`](cobblemon_1_8_4_hooks.md), [`docs/VERSION_SUPPORT.md`](../VERSION_SUPPORT.md), [`docs/MECHANICS_REQUIREMENTS.md`](../MECHANICS_REQUIREMENTS.md)
- **Mixins Required on 1.5.2:** **0** — all 7 natively supported Meal Powers work cleanly via public Cobblemon 1.5.2 APIs/events/delegation.
- **Branch / Line Strategy:** Keep the modern `1.21.1` line clean; create a dedicated legacy branch (e.g. `1.20.1-cobblemon-1.5.2`) once the modern line is finalized. Share the pure `de.zeroskill.wtmi.calculator.*`, `SizeAndSparklingMath`, `EncounterSelectionLogic`, and datapack JSON definitions across both lines.

---

## 1. Verified Maven Coordinates & Build Setup (MC 1.20.1 + Cobblemon 1.5.2)

All coordinates below were verified live (HTTP 200) on 2026-12-15 and cross-checked against `/home/antigravity/cobblemon-1.5.2-src/gradle/libs.versions.toml` and `gradle.properties`.

### 1.1 Recommended `gradle.properties` & `gradle/libs.versions.toml`

| Dependency | Maven Coordinate | Verified Version | Notes |
| --- | --- | --- | --- |
| **Minecraft** | `net.minecraft:minecraft` | `1.20.1` | `enabled_platforms=fabric,forge` |
| **Yarn Mappings** | `net.fabricmc:yarn` | `1.20.1+build.10:v2` | **DO NOT** use `yarn-mappings-patch-neoforge` or `yarn-mappings-patch-forge` (does not exist for 1.20.1!). Cobblemon 1.5.2 uses plain `mappings "net.fabricmc:yarn:1.20.1+build.10:v2"` (`build.9` in Cobblemon's own `gradle.properties`). |
| **Architectury Loom** | `dev.architectury:architectury-loom` | `1.7-SNAPSHOT` (or `1.9-SNAPSHOT`) | Cobblemon 1.5.2 used `1.1-SNAPSHOT` on Gradle 8.7; on Gradle 8.12.1 + JDK 21, `1.7-SNAPSHOT` / `1.9-SNAPSHOT` supports MC 1.20.1 + Forge + Fabric. Verify Gradle compatibility during setup. |
| **Architectury Plugin** | `architectury-plugin` | `3.4-SNAPSHOT` | Same as modern line. |
| **Architectury API** | `dev.architectury:architectury`, `architectury-fabric`, `architectury-forge` | `9.2.14` | All 3 POMs verified HTTP 200 on `maven.architectury.dev`. |
| **Cobblemon 1.5.2** | `com.cobblemon:mod`, `com.cobblemon:fabric`, `com.cobblemon:forge` | `1.5.2+1.20.1` | All 3 POMs verified HTTP 200 on `https://maven.impactdev.net/repository/development/`. |
| **Fabric Loader** | `net.fabricmc:fabric-loader` | `0.15.11` (or `0.16.10`) | Cobblemon 1.5.2 tested with `0.15.10`. |
| **Fabric API** | `net.fabricmc.fabric-api:fabric-api` | `0.92.2+1.20.1` | Cobblemon 1.5.2 minimum is `0.89.0+1.20.1`; `0.92.2+1.20.1` is the standard stable 1.20.1 release. |
| **Fabric Language Kotlin** | `net.fabricmc:fabric-language-kotlin` | `1.10.19+kotlin.1.9.23` (or `1.9.3+kotlin.1.8.20`) | Cobblemon 1.5.2 bundles/targets Kotlin `1.8.20` (`1.9.3+kotlin.1.8.20`); `1.10.19+kotlin.1.9.23` is backwards-compatible on Fabric. |
| **MinecraftForge** | `net.minecraftforge:forge` | `1.20.1-47.3.0` (or `1.20.1-47.2.0` / `47.1.0`) | Cobblemon 1.5.2 compiled against `1.20.1-47.1.0`; `47.3.0` is widely used in 1.20.1 modpacks. |
| **Kotlin for Forge** | `thedarkcolour:kotlinforforge` | `4.11.0` (or `4.10.0`) | **NOT** `kotlinforforge-neoforge`! Repo: `https://thedarkcolour.github.io/KotlinForForge/`. |
| **Kotlin Gradle Plugin** | `org.jetbrains.kotlin.jvm` | `1.9.23` (or `1.8.20`) | Match Fabric Language Kotlin / Kotlin for Forge. |
| **toml4j** | `com.moandjiezana.toml:toml4j` | `0.7.2` | Unchanged. |

### 1.2 Java 17 Compatibility Notes
- Set in root `build.gradle`:
  ```groovy
  java {
      withSourcesJar()
      sourceCompatibility = JavaVersion.VERSION_17
      targetCompatibility = JavaVersion.VERSION_17
  }
  tasks.withType(JavaCompile).configureEach {
      it.options.release = 17
  }
  ```
- **Pure logic audit (verified):** `de.zeroskill.wtmi.calculator.*`, `SizeAndSparklingMath`, and `EncounterSelectionLogic` already use only Java 17 features (`record`, `Comparator.reversed()`, no `SequencedCollection.getFirst()` or Java 21 `switch` pattern matching). They can be shared verbatim.
- **VM JDK note:** The current VM has OpenJDK `21.0.13` installed; `javac --release 17` compiles valid Java 17 bytecode directly. If Forge `1.20.1` `runServer` encounters a JDK 21 runtime issue (e.g. ModLauncher / ASM), install `openjdk-17-jdk` via `sudo apt-get` or verify with Java 17 toolchain.
- Update `common/src/main/resources/wtmi.mixins.json`: `"compatibilityLevel": "JAVA_17"`.

---

## 2. Cobblemon 1.5.2 Feature Matrix (All 10 SV Meal Powers)

Every hook below was verified directly against `/home/antigravity/cobblemon-1.5.2-src`.

| # | Meal Power | Status in 1.5.2 | Cobblemon 1.5.2 Native Hook(s) | Mixin? | Key Differences vs. Cobblemon 1.8.4 |
| --- | --- | --- | --- | --- | --- |
| 1 | **Encounter Power** | **Supported (Full)** | Delegating `SpawningSelector` wrapper on `PlayerSpawner` + player-scoped `SpawningInfluence` via `PlayerSpawnerFactory.influenceBuilders` | No | `SpawningSelector` is non-generic, uses `List<SpawningContext>` & returns `Pair<SpawningContext, SpawnDetail>?`; lookup via `CobblemonWorldSpawnerManager.spawnersForPlayers` (no `PlayerExtensionsKt.getSpawner`); no `PokemonHerdSpawnDetail`. |
| 2 | **Catching Power** | **Supported (Full)** | `CobblemonEvents.POKEMON_CATCH_RATE` (`PokemonCatchRateEvent`) | No | Identical event signature (`thrower`, `pokeBallEntity`, `pokemonEntity`, `var catchRate: Float`). |
| 3 | **Exp. Point Power** | **Supported (Full)** | Delegating wrapper around `Cobblemon.INSTANCE.getExperienceCalculator()` (`ExperienceCalculator`) | No | Identical `ExperienceCalculator.calculate(BattlePokemon, BattlePokemon, Double)` and `Pokemon.getOwnerPlayer()`. |
| 4 | **Item Drop Power** | **Supported (Full)** | `CobblemonEvents.LOOT_DROPPED` (`LootDroppedEvent`) (+ optional `POKEMON_CAPTURED`) | No | **`DropTable.getDrops(IntRange)` takes 1 argument** (NO `Pokemon` second parameter!). |
| 5 | **Sparkling Power** | **Supported (Full)** | `CobblemonEvents.POKEMON_ENTITY_SPAWN` (`SpawnEvent<*>`) + `SpawningInfluence.affectAction` (`ThreadLocal` guard for explicit `props.shiny == null`) | No | **`SHINY_CHANCE_CALCULATION` does NOT exist in 1.5.2!** Run `+1/+2/+3` extra independent rolls at `Cobblemon.config.shinyRate` before `world.spawnEntity(e)` if `!pokemon.shiny`. |
| 6 | **Humungo Power** | **Supported (Full)** | `CobblemonEvents.POKEMON_ENTITY_SPAWN` (or `SpawningInfluence.affectSpawn(Entity)`) → `Pokemon.setScaleModifier(float)` | No | `Pokemon.isAlpha()` and `PokemonProperties.scaleModifier` do **NOT** exist in 1.5.2. `scaleModifier` is persisted in NBT (`DataKeys.POKEMON_SCALE_MODIFIER`). |
| 7 | **Teensy Power** | **Supported (Full)** | Same as Humungo Power (`Pokemon.setScaleModifier(float)`) | No | Same as Humungo Power; dual-type 50/50 conflict rule identical via `SizeAndSparklingMath`. |
| 8 | **Title Power** | **UNSUPPORTED (Honest Limitation)** | **None** — `com.cobblemon.mod.common.api.mark` does not exist in Cobblemon 1.5.2 | N/A | **No silent no-op!** Keep calculator 100% SV-faithful, but disable Title Power execution in 1.5.2 `power_settings` and display an explicit UI/tooltip indicator ("Marks not available in Cobblemon 1.5.2"). |
| 9 | **Egg Power** | **Optional Addon (Cobbreeding 1.7.x)** | **None native** (`EGG_HATCH` is commented out at `CobblemonEvents.kt:84`) → optional `Cobbreeding` 1.20.1 `ItemStack` NBT timer | No | No `DataComponentTypes` in 1.20.1; uses `ItemStack.getNbt()` on `cobbreeding:pokemon_egg` (verify exact NBT tag `"timer"` against Cobbreeding 1.7.x before enabling). Show honest tooltip when Cobbreeding is absent. |
| 10 | **Raid Power** | **UNSUPPORTED (No Official 1.20.1 Addon)** | **None native** — official Cobblemon Raid Dens is MC 1.21.1+ only | N/A | **No silent no-op!** Mark unsupported in 1.5.2 Feature Matrix & UI tooltip (an unofficial Fabric-only 1.20.1 port exists, not an official cross-loader target). |

---

## 3. Detailed Cobblemon 1.5.2 Hook Specifications

### 3.1 Encounter Power
- **Verified 1.5.2 Classes:**
  - `PlayerSpawnerFactory.INSTANCE.getInfluenceBuilders()` (`PlayerSpawnerFactory.kt:42`) — `MutableList<(ServerPlayerEntity) -> SpawningInfluence?>`.
  - `CobblemonWorldSpawnerManager.INSTANCE.getSpawnersForPlayers()` (`CobbledWorldSpawnerManager.kt:30`) — `MutableMap<UUID, PlayerSpawner>` (replaces 1.8.4's `PlayerExtensionsKt.getSpawner(player)`).
  - `TickingSpawner` (`TickingSpawner.kt:36, 40-41`): `getSpawningSelector()` / `setSpawningSelector(SpawningSelector)` (replaces `getSelector()` / `setSelector()`). Default is `FlatContextWeightedSelector`.
  - `SpawningSelector` (`SpawningSelector.kt:23-35`):
    ```kotlin
    interface SpawningSelector {
        fun select(spawner: Spawner, contexts: List<SpawningContext>): Pair<SpawningContext, SpawnDetail>?
        fun getTotalWeights(spawner: Spawner, contexts: List<SpawningContext>): Map<SpawnDetail, Float>
        fun getProbabilities(spawner: Spawner, contexts: List<SpawningContext>): Map<SpawnDetail, Float> // default
    }
    ```
  - `SpawningInfluence` (`SpawningInfluence.kt:28-43`):
    - `affectSpawnable(detail: SpawnDetail, ctx: SpawningContext): Boolean` (called in `SpawningContext.preFilter`, `SpawningContext.kt:148-151`).
    - `affectWeight(detail: SpawnDetail, ctx: SpawningContext, weight: Float): Float` (`SpawningContext.kt:163-169`).
    - `affectAction(action: SpawnAction<*>)` (`SpawnAction.kt:42`).
    - `affectSpawn(entity: Entity)` (`SpawningContext.kt:159-161`, called AFTER `ctx.world.spawnEntity(e)`!).
- **Implementation:**
  - `WtmiEncounterSelector implements SpawningSelector` wraps `spawner.getSpawningSelector()` idempotently.
  - Inside `select(Spawner spawner, List<SpawningContext> contexts)`:
    - If no Encounter Power active or Lv 1/2 force roll misses → `return delegate.select(spawner, contexts)`.
    - If forced → set `influence.setEnforcedEncounterType(targetType)` inside `try { Pair<SpawningContext, SpawnDetail> forced = delegate.select(spawner, contexts); ... } finally { influence.clearEnforcedEncounterType(); }`.
    - If `forced != null` → return `forced` (strict 0% non-matching chance, even for `percentage > 0` spawns in `FlatContextWeightedSelector.kt:120-146`!).
    - If `forced == null` → apply `settings.encounterFallbackStrategy()` (`FALLBACK_NORMAL` → `delegate.select(spawner, contexts)`, or `CANCEL_SPAWN` → `return null`).
- **Type Resolution (`WtmiSpawnTypeResolver`):**
  - Only `PokemonSpawnDetail` exists (`PokemonHerdSpawnDetail` does not exist in 1.5.2).
  - Resolve `Species` via `PokemonSpecies.INSTANCE.getByIdentifier(...)`, then `FormData` via `props.getForm()` or `species.getForm(props.getAspects())` (`Species.kt:163`). Do **not** use `detail.getLabels()` (base-form only, `PokemonSpawnDetail.kt:71-80`).

### 3.2 Catching Power
- **Hook:** `CobblemonEvents.POKEMON_CATCH_RATE` (`CobblemonEvents.kt:76`, `PokemonCatchRateEvent.kt:25-30`).
- **Call site:** `CaptureCalculator.getCatchRate(...)` (`CaptureCalculator.kt:48-59`), invoked by `CobblemonCaptureCalculator.kt:62` and all `Gen1`–`Gen9` calculators.
- **Porting effort:** Identical logic to 1.8.4 (`event.getThrower() instanceof ServerPlayerEntity`, multiply `event.setCatchRate(event.getCatchRate() * mult)`).

### 3.3 Exp. Point Power
- **Hook:** Delegating wrapper on `Cobblemon.INSTANCE.getExperienceCalculator()` / `setExperienceCalculator(...)` (`Cobblemon.kt:155`, `ExperienceCalculator.kt:18-20`, called at `PokemonBattle.kt:245`).
- **Porting effort:** Identical to 1.8.4. Use `battlePokemon.getEffectedPokemon().getOwnerPlayer()` (`Pokemon.kt:1056`) and check `opponentPokemon.getEffectedPokemon().getTypes()` (`Pokemon.kt:285`).

### 3.4 Item Drop Power
- **Hook:** `CobblemonEvents.LOOT_DROPPED` (`CobblemonEvents.kt:146`, `LootDroppedEvent.kt:36-41`, called at `DropTable.kt:94`).
- **Signature change vs. 1.8.4:** `event.getTable().getDrops(new IntRange(1, 1))` — **1 parameter only** (`DropTable.kt:47`), no `Pokemon` argument!
- Fallback if `extra.isEmpty() && !event.getTable().getEntries().isEmpty()` → call `event.getTable().getDrops(event.getTable().getAmount())`.

### 3.5 Sparkling Power (CRITICAL 1.5.2 Difference)
- **Why 1.8.4 handler cannot be ported as-is:** `CobblemonEvents.SHINY_CHANCE_CALCULATION` does **NOT** exist in Cobblemon 1.5.2.
- **How 1.5.2 rolls shiny:** `PokemonSpawnAction.createEntity()` (`PokemonSpawnAction.kt:47`) → `props.createEntity(ctx.world)` → `props.create()` → `props.roll(pokemon)` (`PokemonProperties.kt:481`):
  ```kotlin
  if (this.shiny == null) pokemon.shiny = Cobblemon.config.shinyRate.checkRate()
  ```
- **0-Mixin 1.5.2 Implementation (mathematically exact `1 + N` independent rolls):**
  1. In `WtmiSpawningInfluence.affectAction(SpawnAction<?> action)` (runs at `SpawnAction.kt:42`, right before `createEntity()`):
     - If `action instanceof PokemonSpawnAction psa`, record in a `ThreadLocal<Boolean>` whether `psa.getProps().getShiny() == null` (so explicit `shiny=false` or `shiny=true` spawn details are never overridden).
  2. Subscribe to `CobblemonEvents.POKEMON_ENTITY_SPAWN` (`CobblemonEvents.kt:122`, `SpawnEvent<*>` fired at `SingleEntitySpawnAction.kt:34` **BEFORE** `ctx.world.spawnEntity(e)`):
     - Always read & clear the `ThreadLocal` in `finally`.
     - Guard: `event.getEntity() instanceof PokemonEntity pe`, `event.getCtx().getSpawner() instanceof PlayerSpawner ps`, `!pe.getPokemon().getShiny()`, and `explicitShinyWasNull`.
     - Look up active `SPARKLING_POWER` for `ps.getUuid()` matching `pe.getPokemon().getPrimaryType()` / `getSecondaryType()`.
     - Read `float shinyRate = Cobblemon.INSTANCE.getConfig().getShinyRate();` (`CobblemonConfig.kt:181`, default `8192F`).
     - If `shinyRate > 0F`, loop `extraRolls` (`1 / 2 / 3`) times: if `ThreadLocalRandom.current().nextFloat() < (1.0F / shinyRate)`, call `pe.getPokemon().setShiny(true)` and `break`.
  - **Why this is exact:** Cobblemon already performed 1 base roll with probability $p_0 = 1/R$. Performing $n$ independent rerolls upon miss yields total shiny probability $1 - (1 - p_0)^{1+n}$ — identical to SV and 1.8.4, strictly wild-only (`PlayerSpawner`), and executes before `world.spawnEntity(e)` so there is zero client pop-in.

### 3.6 Humungo Power & Teensy Power
- **Hook:** Apply in `CobblemonEvents.POKEMON_ENTITY_SPAWN` (right alongside Sparkling Power, guarded by `event.getCtx().getSpawner() instanceof PlayerSpawner ps`, **BEFORE** `ctx.world.spawnEntity(e)`).
- **1.5.2 Differences:**
  - Remove `pokemon.isAlpha()` check (Alphas do not exist in 1.5.2).
  - Remove `psa.getProps().getScaleModifier() != null` check (`PokemonProperties` has no `scaleModifier` in 1.5.2).
  - Reuse `SizeAndSparklingMath.rollSize(...)` verbatim and call `pokemon.setScaleModifier(roll.scaleModifier())` (`Pokemon.kt:407`).
  - **Persistence verified:** `Pokemon.kt:787, 842` saves/loads `scaleModifier` under `DataKeys.POKEMON_SCALE_MODIFIER` in NBT across chunk reload, capture, PC storage, and buff expiration.

### 3.7 Title Power, Egg Power, Raid Power
- **Title Power:** Marks do not exist in Cobblemon 1.5.2 (`com.cobblemon.mod.common.api.mark` absent). Disable in 1.5.2 default `power_settings` and render an explicit unsupported notice in sandwich tooltips/GUI.
- **Egg Power:** No native breeding in 1.5.2. For optional Cobbreeding `1.7.x` (1.20.1 Fabric/Forge), replace `DataComponentTypes` lookup with `ItemStack.getNbt()` check on item ID `cobbreeding:pokemon_egg` (guard with `Platform.isModLoaded("cobbreeding")`, verify exact int NBT key `"timer"` against Cobbreeding 1.7.x).
- **Raid Power:** No native raids in 1.5.2 and no official Cobblemon Raid Dens for 1.20.1. Disable in 1.5.2 default `power_settings` and mark unsupported in UI/docs.

---

## 4. Minecraft 1.21.1 → 1.20.1 API Migration Checklist (Affected WTMI Files)

| Area | MC 1.21.1 (Current WTMI) | MC 1.20.1 (Legacy Target) | Affected WTMI Files |
| --- | --- | --- | --- |
| **Item Data / NBT** | `DataComponentTypes.CUSTOM_DATA`, `CUSTOM_NAME`, `LORE`, `CUSTOM_MODEL_DATA`, `FOOD` (`NbtComponent`, `LoreComponent`, `CustomModelDataComponent`) | `ItemStack.getOrCreateNbt()` (`NbtCompound`), `stack.setCustomName(Text)`, `stack.hasCustomName()`, `nbt.putInt("CustomModelData", int)`, `display.Lore` (`NbtList` of JSON `Text.Serializer.toJson`), `item.getFoodComponent()` | `SandwichUtil.java`, `SandwichItem.java`, `PicnicTableBlock.java`, `WtmiSettingsMenu.java`, `CobbreedingCompat.java` |
| **Networking** | `CustomPayload`, `PacketCodec`, `NetworkManager.registerReceiver(Side, Id, Codec, handler)` + `registerS2CPayloadType` | Architectury 9.2.14 `NetworkManager.registerReceiver(Side, Identifier, (PacketByteBuf buf, PacketContext ctx) -> ...)` + `NetworkManager.sendToPlayer(player, id, buf)` / `sendToServer(id, buf)` (remove `CustomPayload` & `PacketCodec`) | `WtmiNetworking.java`, `CreateSandwichPacket.java`, `PlaceRecipePacket.java`, `SyncTableStatePacket.java`, `SyncWtmiDataPacket.java`, `SandwichScreen.java`, `WtmiDataManager.java` |
| **Identifiers** | `Identifier.of(ns, path)` & `Identifier.of(id)` | `new Identifier(ns, path)` & `new Identifier(id)` (or `Identifier.tryParse(id)`) | ~15 files (`Wtmi`, `init/*`, `util/*`, `data/*`, `meal/*`, `client/*`, `tradeoffers/*`) |
| **Status Effects** | `RegistryEntry<StatusEffect>`, `Registries.STATUS_EFFECT.getEntry(id)`, `effectInstance.getEffectType()` returning `RegistryEntry` | `StatusEffect` directly (`Registries.STATUS_EFFECT.get(id)`, `new StatusEffectInstance(StatusEffect, ...)`, `effectInstance.getEffectType()` returns `StatusEffect`) | `ActiveMealManager.java`, `SandwichPowerHelper.java`, `StatusEffectInit.java`, `SandwichPowerEffect.java` |
| **Block Codec & `onUse`** | `BlockWithEntity.getCodec()` + `MapCodec`; `onUse(BlockState, World, BlockPos, PlayerEntity, BlockHitResult)` | Remove `CODEC` & `getCodec()` (not in 1.20.1); `onUse(BlockState, World, BlockPos, PlayerEntity, Hand, BlockHitResult)` | `PicnicTableBlock.java` |
| **NBT `WrapperLookup`** | `readNbt(NbtCompound, RegistryWrapper.WrapperLookup)`, `writeNbt(NbtCompound, RegistryWrapper.WrapperLookup)`, `Inventories.readNbt/writeNbt(..., lookup)`, `PersistentState.Type` | `readNbt(NbtCompound)` / `writeNbt(NbtCompound)` (no `WrapperLookup`!), `Inventories.readNbt(nbt, inv)` / `writeNbt(nbt, inv)`, `stateManager.getOrCreate(nbt -> createFromNbt(nbt), TableLimitManager::new, ID)` | `PicnicTableBlockEntity.java`, `TableLimitManager.java` |
| **FoodComponent** | `net.minecraft.component.type.FoodComponent` (constructor / `.nutrition()`) | `net.minecraft.item.FoodComponent` (`new FoodComponent.Builder().hunger(...).saturationModifier(...).alwaysEdible().build()`) | `ItemsInit.java`, `SandwichItem.java`, `BaseFoodItem.java` |
| **Item Tooltips** | `appendTooltip(ItemStack, TooltipContext, List<Text>, TooltipType)` | `appendTooltip(ItemStack, @Nullable World, List<Text>, TooltipContext)` | `SandwichItem.java`, `BaseFoodItem.java` |
| **Villager Trades** | `net.minecraft.village.TradedItem` + `Optional<TradedItem>` in `TradeOffer` | `ItemStack` directly in `new TradeOffer(ItemStack firstBuy, ItemStack secondBuy, ItemStack sell, int maxUses, int experience, float priceMultiplier)` (use `ItemStack.EMPTY` when no second buy) | `TradeOfferUtil.java` |
| **Access Widener** | Check `TradeOffers$BuyItemFactory` & `PointOfInterestTypes` signatures | Verify Yarn `1.20.1+build.10` descriptors in `wtmi.accesswidener` (especially `BuyItemFactory.<init>`) | `common/src/main/resources/wtmi.accesswidener` |
| **Datapack Folders** | Singular in 1.21.1: `data/wtmi/recipe/`, `data/wtmi/loot_table/`, `data/wtmi/tags/item/`, `data/wtmi/tags/block/` | **PLURAL in 1.20.1:** `data/wtmi/recipes/`, `data/wtmi/loot_tables/`, `data/wtmi/tags/items/`, `data/wtmi/tags/blocks/` (and `data/wtmi/advancements/` is already plural! Check recipe JSON `result.id` → `result.item` in 1.20.1!) | `common/src/main/resources/data/wtmi/*` |
| **Recipe JSON Schema** | 1.21.1 crafting recipes use `"result": { "id": "...", "count": 1 }` | **1.20.1 uses `"result": { "item": "...", "count": 1 }`** | `data/wtmi/recipes/*.json` |
| **ItemStack Comparison** | `ItemStack.areItemsAndComponentsEqual(a, b)` | `ItemStack.canCombine(a, b)` | Check `PicnicTableBlockEntity.java` / `SandwichScreenHandler.java` |

---

## 5. Forge Module Replacing NeoForge Module (`forge/` instead of `neoforge/`)

- **`settings.gradle`:** Replace `include 'neoforge'` with `include 'forge'`.
- **`gradle.properties`:** `enabled_platforms=fabric,forge`.
- **`forge/build.gradle`:**
  - `architectury { platformSetupLoomIde(); forge() }`
  - `loom { forge { mixinConfig "wtmi.mixins.json"; convertAccessWideners = true; extraAccessWideners.add loom.accessWidenerPath.get().asFile.name } }`
  - `configurations`: `developmentForge.extendsFrom common`, `shadowBundle project(path: ':common', configuration: 'transformProductionForge')`.
  - Dependencies: `forge(libs.forge)`, `modImplementation(libs.bundles.forge.modImplementation)`, `implementation(libs.kotlin.forge)`, `forgeRuntimeLibrary(libs.toml4j)` + `include(libs.toml4j)`.
  - `processResources`: expand `META-INF/mods.toml` (NOT `META-INF/neoforge.mods.toml`!).
- **Metadata (`forge/src/main/resources/META-INF/mods.toml`):**
  - `modLoader="javafml"`, `loaderVersion="[47,)"`, dependencies on `forge` (`[47.1.0,)`), `minecraft` (`[1.20.1,1.21)`), `architectury` (`[9.2.14,)`), `cobblemon` (`[1.5.2,1.6)`).
- **Entrypoint (`WtmiForge.java`):**
  - Constructor takes **no arguments** (`public WtmiForge()`) — obtain bus via `IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();`.
  - **CRITICAL:** Call `EventBuses.registerModEventBus(Wtmi.MOD_ID, modEventBus);` (`dev.architectury.platform.forge.EventBuses`) **BEFORE** `Wtmi.init()`!
  - Replace `net.neoforged.*` imports with `net.minecraftforge.*` (`MinecraftForge.EVENT_BUS`, `FMLCommonSetupEvent`, `BuildCreativeModeTabContentsEvent`, `DeferredRegister.create(ForgeRegistries.* / Registries.*, Wtmi.MOD_ID)`).
  - Client registration (`WtmiForgeClient.java`): subscribe `FMLClientSetupEvent` on `modEventBus` guarded by `DistExecutor` / `EnvType.CLIENT` (zero client classloading on Dedicated Server!).

---

## 6. Verification & Acceptance Checklist for Step 7 Implementation

1. `./gradlew :common:test` passes all SV calculator reference cases (identical results to 1.8.4) + Java 17 bytecode verification.
2. `./gradlew :fabric:build :forge:build` produce separate, clean remapped JARs (`wtmi-fabric` and `wtmi-forge`).
3. Dedicated server smoke boot on both Fabric 1.20.1 and Forge 1.20.1 (no client classloading crashes, POI/villager trades/datapack reload succeed).
4. In-game / integration verification of:
   - Encounter Lv 3 strict exclusion + Lv 1/2 odds + fallback when 0 matching candidates exist.
   - Catching, Exp. Point (including Exp. Share), Item Drop, Sparkling (`1+N` wild-only rolls before `spawnEntity`), Humungo/Teensy (`scaleModifier` persistence).
   - Title Power & Raid Power clearly shown as unsupported in 1.5.2 (no silent no-op).
   - Sandwich NBT persistence, `/reload`, and multiplayer table crafting/withdrawal atomicity.

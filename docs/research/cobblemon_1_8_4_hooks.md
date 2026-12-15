# Cobblemon 1.8.4 Native Hook Specification (All 10 SV Meal Powers)

- **Verified against:** Cobblemon `1.8.4` (git tag `1.8.4`, commit `b79dbcca`, Minecraft `1.21.1`, Java 21)
- **Mechanics reference:** [`docs/research/sv_powers_and_addons.md`](sv_powers_and_addons.md) and [`docs/MECHANICS_REQUIREMENTS.md`](../MECHANICS_REQUIREMENTS.md)
- **Mixins required:** **0** — all 8 native Meal Powers can be implemented cleanly via public Cobblemon 1.8.4 APIs/events/delegation while preserving third-party influences, selectors, and modifiers.

---

## Summary Matrix

| # | Meal Power | Cobblemon 1.8.4 Native Hook(s) | Mixin? | Wild-Only / Player-Scoped? |
| --- | --- | --- | --- | --- |
| 1 | **Encounter Power** | Delegating `SpawningSelector` wrapper on `PlayerSpawner` + player-scoped `SpawningInfluence` via `PlayerSpawnerFactory.influenceBuilders` | No | Yes (`PlayerSpawner.uuid`) |
| 2 | **Catching Power** | `CobblemonEvents.POKEMON_CATCH_RATE` (`PokemonCatchRateEvent`) | No | Yes (`event.getThrower()`) |
| 3 | **Exp. Point Power** | Delegating wrapper around `Cobblemon.INSTANCE.getExperienceCalculator()` (`ExperienceCalculator`) | No | Yes (`battlePokemon.getEffectedPokemon().getOwnerPlayer()`) |
| 4 | **Item Drop Power** | `CobblemonEvents.LOOT_DROPPED` (`LootDroppedEvent`) (+ optional `POKEMON_CAPTURED` if capture drops enabled) | No | Yes (`event.getPlayer()`, `pokemon.isWild()`) |
| 5 | **Sparkling Power** | `CobblemonEvents.SHINY_CHANCE_CALCULATION` (`ShinyChanceCalculationEvent`) + wild-spawn guard in `SpawningInfluence.affectAction` | No | Yes (`sourcePlayer` + wild-spawn guard) |
| 6 | **Humungo Power** | `SpawningInfluence.affectSpawn(SpawnAction, Entity)` → `Pokemon.setScaleModifier(float)` | No | Yes (`PlayerSpawner` wild spawn only) |
| 7 | **Teensy Power** | `SpawningInfluence.affectSpawn(SpawnAction, Entity)` → `Pokemon.setScaleModifier(float)` | No | Yes (`PlayerSpawner` wild spawn only) |
| 8 | **Title Power** | `SpawningInfluence.affectSpawn(SpawnAction, Entity)` → `Pokemon.getPotentialMarks()` + `Pokemon.applyPotentialMarks(1.0)` | No | Yes (`PlayerSpawner` wild spawn only) |
| 9 | **Egg Power** | **None native** (only addon-facing `COLLECT_EGG` / `HATCH_EGG_PRE`/`POST` events exist) → optional Cobbreeding `cobbreeding:timer` DataComponent | No | Optional addon compat |
| 10 | **Raid Power** | **None native** → optional Cobblemon Raid Dens `RaidEvents.OPEN_POUCH` | No | Optional addon compat |

---

## 1. Encounter Power

### Verified Cobblemon 1.8.4 Classes & Call Sites
- **`PlayerSpawner`** (`com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner`, extends `BasicSpawner` implements `Spawner`):
  - `public final UUID getUuid()` (`PlayerSpawner.kt:42`).
  - Stored on every `ServerPlayer` via `com.cobblemon.mod.common.PlayerSpawnerAccessor` (public Java interface: `PlayerSpawner getPlayerSpawner()`, `void setPlayerSpawner(PlayerSpawner)`).
  - Mutable public fields inherited from `BasicSpawner.kt:31-34`:
    - `public SpawningSelector<?> getSelector()` / `public void setSelector(SpawningSelector<?>)` (default `SpawningSelector.DEFAULT`, an instance of `FlatSpawnablePositionWeightedSelector`).
    - `public List<SpawningInfluence> getInfluences()`.
- **`PlayerSpawnerFactory`** (`com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawnerFactory`):
  - `PlayerSpawnerFactory.INSTANCE.getInfluenceBuilders()` (`MutableList<Function1<ServerPlayer, SpawningInfluence>>`, `PlayerSpawnerFactory.kt:41`).
  - `create(ServerPlayer)` (`PlayerSpawnerFactory.kt:48-56`) runs all `influenceBuilders` and adds non-null results to `playerSpawner.influences`.
- **`SpawningInfluence`** (`com.cobblemon.mod.common.api.spawning.influence.SpawningInfluence`):
  - `boolean isExpired()` (default `false`)
  - `boolean affectSpawnable(SpawnDetail detail, SpawnablePosition spawnablePosition)` (default `true`) — called inside `SpawnablePosition.preFilter(detail)` (`SpawnablePosition.kt:162-165`), which is called FIRST inside `SpawnDetail.isSatisfiedBy(spawnablePosition)` (`SpawnDetail.kt:112-126`).
  - `float affectWeight(SpawnDetail detail, SpawnablePosition spawnablePosition, float weight)` (default `weight`) — called in `SpawnablePosition.getWeight(detail)` (`SpawnablePosition.kt:177-181`).
  - `void affectAction(SpawnAction<?> action)` — called in `SpawnAction.complete()` BEFORE `run()` / `createEntity()` (`SpawnAction.kt:44`).
  - `void affectSpawn(SpawnAction<?> action, Entity entity)` — called in `SingleEntitySpawnAction.run()` via `this.entity.emit(e)` → `spawnablePosition.afterSpawn(action, entity)` AFTER `POKEMON_ENTITY_SPAWN` succeeds and BEFORE `world.addFreshEntity(e)` (`SingleEntitySpawnAction.kt:37-42, 59-61`).
- **`SpawningSelector` & `FlatSpawnablePositionWeightedSelector`**:
  - `Spawner.calculateSpawnActionsForArea` (`Spawner.kt:138-143`) calls `selector.select(spawner, bucketSelector, spawnablePositions, maxSpawns)`.
  - `SpawningSelector.select` (`SpawningSelector.kt:39-65`) loops up to `maxSpawns`, calling `selectSpawnAction(spawner, bucket, selectionData)`.
  - `FlatSpawnablePositionWeightedSelector.SeparatedSelectionData.getDataForBucket(bucket)` (`FlatSpawnablePositionWeightedSelector.kt:124-142`) calls `spawner.getMatchingSpawns(bucket, spawnablePosition)` (`Spawner.kt:70-80`), which filters `spawnPool.retrieve(bucket, spawnablePosition)` by `detail.isSatisfiedBy(spawnablePosition)` (which invokes `affectSpawnable`).
  - **Why `SpawningInfluence` alone CANNOT implement Encounter Power Lv 1/2/3 strictly:**
    1. `affectSpawnable` and `affectWeight` only inspect **one `SpawnDetail` at a time** — they cannot know whether at least 1 valid matching-type candidate exists in the current zone/bucket.
    2. Returning `false` from `affectSpawnable` when 0 matching candidates exist causes a **spawn stall** (0 spawns) instead of falling back to the normal pool.
    3. Weight multiplication via `affectWeight` fails **Lv 3 strict 0% non-matching exclusion** AND is bypassed by `FlatSpawnablePositionWeightedSelector`'s `percentSum` pre-selection pass (`FlatSpawnablePositionWeightedSelector.kt:171-201`), which runs before `highestWeight`!

### Recommended Hook Design (0 Mixins, Preserves Existing Selector & Influences)
1. **Register a player-scoped `WtmiPlayerSpawningInfluence`** via `PlayerSpawnerFactory.INSTANCE.getInfluenceBuilders().add(...)` (and also ensure it is attached on player login / buff activation if the `PlayerSpawner` already existed).
2. **Wrap `playerSpawner.getSelector()`** with a thin **delegating** `EncounterDelegatingSelector implements SpawningSelector<SpawnSelectionData>` (idempotent — do not double-wrap; delegates `getSelectionData`, `selectSpawnAction`, `getTotalWeights`, `getProbabilities` directly to the original `delegate` selector so any custom third-party selector stays intact!).
3. Inside `EncounterDelegatingSelector.select(spawner, bucketSelector, spawnablePositions, maxSpawns)`:
   - Look up the player's active Encounter Power (`PlayerSpawner.getUuid()`).
   - If **no Encounter Power is active**, call `delegate.select(...)` directly (zero overhead, 100% vanilla behavior).
   - Roll enforcement once per spawn pass: `boolean enforce = random.nextDouble() < forceChance` (`0.50` / `0.75` / `1.00` for Lv 1 / 2 / 3, read from datapack config).
   - If `!enforce` (Lv 1/2 miss): call `delegate.select(...)` directly (unfiltered normal pool — which may still pick matching types, matching SV).
   - If `enforce`:
     - Set a scoped `enforcedType = targetType` flag on that player's `WtmiPlayerSpawningInfluence` (in a `try { ... } finally { influence.clearEnforcedType(); }` block).
     - While `enforcedType != null`, `WtmiPlayerSpawningInfluence.affectSpawnable(detail, pos)` returns `matchesElementalType(detail, enforcedType)`.
     - Call `List<SpawnAction<?>> forced = delegate.select(spawner, bucketSelector, spawnablePositions, maxSpawns)`.
     - **Result:**
       - If at least 1 valid matching candidate exists, `forced` is non-empty; **non-matching types have strictly 0% chance** (even percentage-based spawns!), all other influences/conditions/biomes/times/buckets/herds remain active, and relative weights among matching candidates are 100% preserved.
       - If `forced.isEmpty()` (0 valid matching candidates in the chosen bucket/positions), clear `enforcedType` and fall back to `delegate.select(spawner, bucketSelector, spawnablePositions, maxSpawns)` (or per datapack fallback policy).
   - **Caveat (Bucket vs. Zone fallback):** `bucketSelector.invoke()` picks one bucket (e.g. `common`, `uncommon`, `rare`, `ultra-rare`) per iteration. If `ultra-rare` is rolled and has no matching-type candidate in that biome, `forced` will be empty and fall back to normal selection for that pass. Document this clearly; optionally, datapack config can allow retrying across buckets or keeping per-bucket fallback.

### Resolving Exact `ElementalType`s of a `SpawnDetail` (Respecting Forms & Herds)
- **DO NOT** use `detail.getLabels()`! `PokemonSpawnDetail.autoLabel()` (`PokemonSpawnDetail.kt:78-84`) only writes `species.primaryType` / `species.secondaryType` (the **base** species, ignoring regional/alternate forms!).
- **Correct resolution for `PokemonSpawnDetail`:**
  1. Get `PokemonProperties props = detail.getPokemon()`.
  2. Resolve `Species`: `props.getSpecies()` → `PokemonSpecies.INSTANCE.getByIdentifier(ResourceLocation.tryParse(...))` (using Cobblemon namespace default if no `:`). Return `false` for `"random"` or null.
  3. Resolve `FormData`:
     - If `props.getForm() != null`: find `FormData` in `species.getForms()` where `form.formOnlyShowdownId().equalsIgnoreCase(props.getForm())`.
     - Otherwise: call `species.getForm(props.getAspects())` (same pattern Cobblemon uses in `SpawnBaitInfluence.kt:83`).
     - Note: if `props.getCustomProperties()` includes regional/form features not yet in `props.getAspects()`, call `props.updateAspects()` on a copy or cache `Set<ElementalType>` per `SpawnDetail` (invalidated on resource reload) by applying `props.apply(dummyPokemon)` (without `roll()`).
  4. Check `formData.getPrimaryType()` and `formData.getSecondaryType()` (or iterate `formData.getTypes()`).
- **For `PokemonHerdSpawnDetail`** (`PokemonHerdSpawnDetail.kt:41-67`):
  - Check whether any `Herdable` in `detail.getHerdablePokemon()` matches the target type (using the same `PokemonProperties` form-aware check).
- **Non-Pokémon details** (`NPCSpawnDetail`, `EmptySpawnDetail`): return `false` during enforced filtering.

---

## 2. Catching Power

### Verified Cobblemon 1.8.4 Hook & Call Sites
- **Event:** `CobblemonEvents.POKEMON_CATCH_RATE` (`@JvmField`, `EventObservable<PokemonCatchRateEvent>`, `CobblemonEvents.kt:114`).
- **Event class:** `com.cobblemon.mod.common.api.events.pokeball.PokemonCatchRateEvent` (`PokemonCatchRateEvent.kt:28-33`):
  - `public final LivingEntity getThrower()`
  - `public final EmptyPokeBallEntity getPokeBallEntity()`
  - `public final PokemonEntity getPokemonEntity()`
  - `public float getCatchRate()` / `public void setCatchRate(float value)`
- **Call site:** `CaptureCalculator.getCatchRate(...)` (`CaptureCalculator.kt:48-59`), invoked by **all** calculators (`CobblemonCaptureCalculator.kt:63`, `Gen9CaptureCalculator.kt:50`, `Gen8`–`Gen1`).
  - Note: Both `CobblemonCaptureCalculator.kt:72` and `Gen9CaptureCalculator.kt:59` literally contain `// ToDo implement bonusMisc when we have sandwich powers`.

### Implementation & Caveats
- Check `event.getThrower() instanceof ServerPlayer player`.
- Check target Pokémon's form-accurate types via `event.getPokemonEntity().getPokemon().getTypes()` (or `getPrimaryType()` / `getSecondaryType()`).
- Multiply `event.setCatchRate(event.getCatchRate() * multiplier)` (`×1.1` / `×1.25` / `×2.0` from datapack config).
- **Caveats:**
  - `catchRate` is NOT clamped to 255 before `mutator`, so multiplying `catchRate` scales `modifiedCatchRate` linearly for all standard multiplicative Poké Balls (identical to SV `bonus_misc`).
  - For additive-modifier balls (e.g. Heavy Ball), multiplying `catchRate` before `mutator` differs slightly from multiplying `modifiedCatchRate` after `mutator`; document as a minor Cobblemon API boundary.
  - Master Ball / guaranteed balls return early before `getCatchRate` (`CobblemonCaptureCalculator.kt:57-59`), so they are safely unaffected.

---

## 3. Exp. Point Power

### Verified Cobblemon 1.8.4 Hooks & Call Sites
- **Why `CobblemonEvents.EXPERIENCE_GAINED_EVENT_PRE` alone is insufficient:**
  - `ExperienceGainedEvent.Pre` (`ExperienceGainedEvent.kt:46-50`) exposes `pokemon`, `source: ExperienceSource`, `var experience: Int`.
  - In `PlayerBattleActor.awardExperience` (`PlayerBattleActor.kt:54-65`), Cobblemon constructs `BattleExperienceSource(battle, battlePokemon.facedOpponents.toList())`.
  - **Two critical bugs if relying on `BattleExperienceSource.facedOpponents`:**
    1. In `PokemonBattle.kt:279-313`, `awardExperience` is called per `(faintedPokemon, opponentPokemon)` pair, **including sidelined Exp. Share holders** whose `facedOpponents` list is **empty**!
    2. In multi-Pokémon trainer battles, `facedOpponents` contains **all** opponents that `battlePokemon` ever faced, not the single `faintedPokemon` whose XP is being awarded right now!
- **Verified Native Hook (Recommended): `Cobblemon.experienceCalculator`**
  - `com.cobblemon.mod.common.Cobblemon.INSTANCE.getExperienceCalculator()` / `setExperienceCalculator(ExperienceCalculator)` (`Cobblemon.kt:165`).
  - `com.cobblemon.mod.common.api.pokemon.experience.ExperienceCalculator` (`ExperienceCalculator.kt:19-21`, Kotlin `fun interface`):
    - `int calculate(BattlePokemon battlePokemon, BattlePokemon opponentPokemon, double participationMultiplier)`
  - **Exact call site:** `PokemonBattle.kt:309`:
    ```kotlin
    val experience = Cobblemon.experienceCalculator.calculate(opponentPokemon, faintedPokemon, multiplier)
    ```
    Here, `battlePokemon` (`opponentPokemon`) is the **XP recipient** and `opponentPokemon` (`faintedPokemon`) is the **exact defeated Pokémon**!

### Implementation & Caveats
- Wrap the existing `Cobblemon.INSTANCE.getExperienceCalculator()` with a delegating `ExperienceCalculator` (preserving any custom calculator installed by another mod, and avoiding double-wrapping).
- Call `int baseExp = delegate.calculate(recipient, defeated, participationMultiplier);`.
- Resolve recipient owner: `ServerPlayer owner = recipient.getEffectedPokemon().getOwnerPlayer();` (`Pokemon.kt:1554`).
- Check **defeated Pokémon's** types: `defeated.getEffectedPokemon().getTypes()` (primary + secondary, respecting form — **NOT** the recipient's types!).
- If `owner != null && baseExp > 0` and `owner` has active Exp. Point Power matching any type of `defeated.getEffectedPokemon()`:
  - Return `(int) Math.round(baseExp * multiplier)` (`×1.1` / `×1.3` / `×1.5` from datapack config).
- **Advantages:** Works identically for active battlers AND Exp. Share holders, handles multi-Pokémon trainer battles accurately, never triggers on Rare Candies / Exp. Candies / commands (which do not call `experienceCalculator`), and scopes strictly to the recipient's owner.

---

## 4. Item Drop Power

### Verified Cobblemon 1.8.4 Hook & Call Sites
- **Event:** `CobblemonEvents.LOOT_DROPPED` (`@JvmField`, `CancelableObservable<LootDroppedEvent>`, `CobblemonEvents.kt:270`).
- **Event class:** `com.cobblemon.mod.common.api.events.drops.LootDroppedEvent` (`LootDroppedEvent.kt:42-47`):
  - `public final DropTable getTable()`
  - `public final ServerPlayer getPlayer()` (nullable — set on player kill in `PokemonServerDelegate.kt:406-409` AND on battle victory in `WinInstruction.kt:52`)
  - `public final LivingEntity getEntity()` (nullable)
  - `public final List<DropEntry> getDrops()` (mutable per-drop list — **safe to append to!**)
- **Call site:** `PokemonServerDelegate.doDeathDrops()` (`PokemonServerDelegate.kt:412-426`) → `dropTable.postLootDroppedEvent(drops, entity, level, pos, entity.killer)` (`DropTable.kt:99-110`).
- **`DropTable.getDrops`** (`DropTable.kt:48-77`):
  - Java signature: `public final List<DropEntry> getDrops(IntRange amount, Pokemon pokemon)` (no `@JvmOverloads` — from Java pass both `new IntRange(1, 1)` and `pokemon`).
  - Does **not** mutate `DropTable.entries` (reads into a fresh local `possibleDrops` list).

### Implementation & Caveats
- Guard: `event.getPlayer() != null && event.getEntity() instanceof PokemonEntity pe && pe.getPokemon().isWild()`.
- Check `pe.getPokemon().getTypes()` against the player's active Item Drop Power.
- Roll `random.nextDouble() < bonusChance` (`0.25` / `0.50` / `1.00` for Lv 1 / 2 / 3).
- On success, roll 1 extra drop without mutating `event.getTable()`:
  - `List<DropEntry> extra = event.getTable().getDrops(new IntRange(1, 1), pe.getPokemon());`
  - **Caveat:** `DropTable.getDrops` filters `it.quantity <= chosenAmount`. If a species' `DropTable` only has entries with `quantity > 1`, `new IntRange(1, 1)` returns empty; if `extra.isEmpty() && !event.getTable().getEntries().isEmpty()`, fall back to taking 1 entry from `event.getTable().getDrops(event.getTable().getAmount(), pe.getPokemon())`.
  - Append `event.getDrops().addAll(extra)`.
- **Capture drops caveat:** Cobblemon 1.8.4 (`EmptyPokeBallEntity.kt:353-373`) does **not** roll `DropTable` when catching a wild Pokémon — only on defeat/death. If SV-parity capture bonus drops are desired, subscribe to `CobblemonEvents.POKEMON_CAPTURED` (`PokemonCapturedEvent(pokemon, player, pokeBallEntity)`) and drop 1 bonus roll from `pokemon.getForm().getDrops()` at the player's position (make this datapack-configurable, noting the Cobblemon baseline difference).

---

## 5. Sparkling Power

### Verified Cobblemon 1.8.4 Hook & Call Sites
- **Event:** `CobblemonEvents.SHINY_CHANCE_CALCULATION` (`@JvmField`, `EventObservable<ShinyChanceCalculationEvent>`, `CobblemonEvents.kt:209`).
- **Event class:** `com.cobblemon.mod.common.api.events.pokemon.ShinyChanceCalculationEvent` (`ShinyChanceCalculationEvent.kt:17-57`):
  - `public final float getBaseChance()` (denominator, e.g. `8192F` or `4096F`)
  - `public final Pokemon getPokemon()`
  - `public final void addModifier(float modifier)` (additive to denominator — applied first)
  - `public final void addModificationFunction(Function3<? super Float, ? super ServerPlayer, ? super Pokemon, Float> function)` (applied in registration order to `(currentRate, player, pokemon)`)
  - `public final float calculate(ServerPlayer player)`
- **Exact call site:** `PokemonProperties.roll(pokemon, player)` (`PokemonProperties.kt:652-658`):
  ```kotlin
  var shinyRate = config.shinyRate
  CobblemonEvents.SHINY_CHANCE_CALCULATION.post(ShinyChanceCalculationEvent(shinyRate, pokemon)) { event ->
      shinyRate = event.calculate(player)
  }
  if (this.shiny == null) pokemon.shiny = shinyRate.checkRate()
  // where Float.checkRate(): this > 0 && (Random.nextFloat() < 1 / this)
  ```
- **Wild-only verification (CRITICAL):**
  - `PokemonSpawnAction.createEntity()` (`PokemonSpawnAction.kt:43-44`) passes `sourcePlayer = spawnablePosition.cause.entity as? ServerPlayer` to `props.createEntity(world, sourcePlayer)` → `roll(pokemon, sourcePlayer)`.
  - However, **`CobbledStarterHandler.kt:69`** ALSO calls `properties.create(player)` with a non-null `ServerPlayer` (and addons like Cobbreeding may too)!
  - **Solution (0 Mixins):** In `WtmiPlayerSpawningInfluence.affectAction(SpawnAction<?> action)`, when `action instanceof PokemonSpawnAction` and `action.getSpawnablePosition().getCause().getEntity() instanceof ServerPlayer sp`, set a `ThreadLocal<UUID>` (storing `sp.getUUID()`) right before `createEntity()` runs, and clear it in `affectSpawn` (or immediately after consuming in `SHINY_CHANCE_CALCULATION` + cleanup guard). Inside `SHINY_CHANCE_CALCULATION`, only apply Sparkling Power if `player != null && player.getUUID().equals(wildSpawnPlayer.get())`. This guarantees starters, eggs, gifts, commands, and fossils are **never** affected!

### Exact Mathematical Formula for `+n` Extra Independent Shiny Rolls (`n = 1 / 2 / 3`)
In Cobblemon, `shinyRate` is the denominator $R$ with probability $p = 1/R$.
Given `baseChance` ($R_0$) and incoming `currentRate` ($R_{\text{cur}}$) after any earlier modifiers (e.g. Shiny Charm):
- If $R_{\text{cur}} \le 0$ or $R_0 \le 0$: shiny is disabled → return `currentRate` unchanged.
- If $R_{\text{cur}} \le 1$: already guaranteed shiny → return `1.0F`.
- Let $p_0 = \min(1.0, 1.0 / R_0)$ and $q_{\text{cur}} = \max(0.0, 1.0 - 1.0 / R_{\text{cur}})$.
- Adding $n$ independent base rolls multiplies the non-shiny survival probability by $(1 - p_0)^n$:
  $$p_{\text{new}} = 1 - q_{\text{cur}} \cdot (1 - p_0)^n, \qquad R_{\text{new}} = \frac{1}{p_{\text{new}}}$$
- **Verification:**
  - Base $R_0 = 4096$, no other mods, Lv 3 ($n = 3$): $p_{\text{new}} = 1 - (1 - 1/4096)^4 \approx 1 / 1024.375$ (exact 4 independent rolls).
  - Stacks **additively** in roll count with other independent-roll mods (e.g. Shiny Charm $+2$ rolls + Lv 3 $+3$ rolls = $6$ total rolls, NOT $3 \times 4 = 12$!).

---

## 6. Humungo Power & Teensy Power

### Verified Cobblemon 1.8.4 Size API & Persistence
- **`Pokemon.scaleModifier`** (`Pokemon.kt:601-607`):
  - `public final float getScaleModifier()` / `public final void setScaleModifier(float value)`
  - Setter automatically clamps `value.coerceAtLeast(0.05F)` and dispatches `ScaleModifierUpdatePacket` to clients.
- **Native Cobblemon 1.8.4 size initialization:**
  - `PokemonProperties.roll(pokemon, player)` (`PokemonProperties.kt:669-671`) calls `pokemon.initializeScale()` if `props.scaleModifier == null`.
  - `Pokemon.initializeScale()` (`Pokemon.kt:275-282`) skips Alphas (`isAlpha == true` → `scaleModifier = 1F`; Alpha visual scale comes from `effectiveScale` via `getAlphaScaleMultiplier()`, `Pokemon.kt:609-637`), otherwise rolls uniformly in `[config.pokemonIntrinsicSizeMin, config.pokemonIntrinsicSizeMax]` (defaults: **`0.95F` .. `1.05F`**, `CobblemonConfig.kt:250-253`).
  - `PokemonSizeCategory.fromScale(scaleModifier)` (`PokemonSizeCategory.kt:23-32`) maps `scaleModifier` against `[pokemonIntrinsicSizeMin, pokemonIntrinsicSizeMax]` into `XS`, `S`, `M`, `L`, `XL` (shown in Summary UI & Pokédex scanner).
- **NBT Persistence (Verified):**
  - Persisted in `PokemonP1` (`PokemonP1.kt:50, 98, 122, 149`) under `DataKeys.POKEMON_SCALE_MODIFIER`, synced to clients via `ClientPokemonP1` (`ClientPokemonP1.kt:47, 124`), saved on `PokemonEntity` (`PokemonEntity.kt:950`), and preserved across `clone` (`Pokemon.kt:1498`), capture, PC storage, chunk reload, and buff expiration!

### Recommended Hook & Mapping
- **Hook:** `WtmiPlayerSpawningInfluence.affectSpawn(SpawnAction<?> action, Entity entity)` (runs ONLY for wild spawns from `PlayerSpawner`, after `createEntity()`/`roll()`/`isAlpha`, before `world.addFreshEntity(e)`).
- **Guards:**
  - `entity instanceof PokemonEntity pe`
  - `!pe.getPokemon().isAlpha()` (preserve Cobblemon Alpha scale, analogous to SV fixed-size Titans)
  - If `action instanceof PokemonSpawnAction psa && psa.getProps().getScaleModifier() != null`: do **not** override explicitly fixed-size spawn details!
- **Distribution (per `MECHANICS_REQUIREMENTS.md`):**
  - First draw the exact SV integer `scale` uniformly in the inclusive interval:
    - **Humungo:** Lv 1 `[128, 255]`, Lv 2 `[160, 255]`, Lv 3 `[192, 255]`
    - **Teensy:** Lv 1 `[0, 127]`, Lv 2 `[0, 95]`, Lv 3 `[0, 63]`
    - **Dual-type conflict (both Humungo and Teensy match):** 50/50 random choice between the two active intervals (matches SV behavior; configurable via datapack).
  - Then map `scale ∈ [0, 255]` to `scaleModifier` via a **datapack-configurable linear mapping** `[minVisualScale, maxVisualScale]` (SV default: **`0.80F` .. `1.20F`**, i.e. `0.80F + (scale / 255.0F) * 0.40F`, matching SV's ±20% visual height variation; note that because Cobblemon's default `pokemonIntrinsicSizeMin/Max` is `0.95..1.05`, scales ≥ `1.05` display as `XL` and ≤ `0.95` display as `XS` in Cobblemon's `PokemonSizeCategory`).
  - Call `pe.getPokemon().setScaleModifier(mappedScale)`. Never re-roll on load/catch/release.

---

## 7. Title Power

### Verified Cobblemon 1.8.4 Mark System & Critical Caveat
- **How Cobblemon 1.8.4 rolls wild marks:**
  1. At wild spawn (`CobblemonEvents.POKEMON_ENTITY_SPAWN`, `Priority.NORMAL`), `CallbackHandler.kt:27` runs `data/cobblemon/callbacks/pokemon_entity_spawn/apply_potential_marks.molang`, which populates `pokemon.potentialMarks` (`MutableSet<Mark>`) with **only** eligible wild marks (weather, time-of-day, `mark_rare`, `mark_uncommon`, and all 28 personality marks).
  2. At capture (`CobblemonEvents.POKEMON_CAPTURED`, `Priority.NORMAL`), `CallbackHandler.kt:26` runs `data/cobblemon/callbacks/pokemon_captured/apply_marks.molang`, which calls `pokemon.applyPotentialMarks(1.0)` (1 base roll).
- **CRITICAL CAVEAT in `Pokemon.applyPotentialMarks(chance: Double = 1.0)` (`Pokemon.kt:1389-1413`):**
  - Line 1406 **unconditionally clears** `potentialMarks = mutableSetOf()` even when no mark was selected!
  - Calling `applyPotentialMarks()` multiple times in a loop WITHOUT restoring `potentialMarks` will silently do **nothing** after the first call!
  - Also note: `applyPotentialMarks` has NO `@JvmOverloads` — from Java, always pass the explicit `double` argument: `pokemon.applyPotentialMarks(1.0)`.

### Recommended Hook Design (0 Mixins, Exact `+1 / +2 / +3` Extra Wild Rolls)
- **Hook:** `WtmiPlayerSpawningInfluence.affectSpawn(SpawnAction<?> action, Entity entity)`.
  - Verified execution order (`SingleEntitySpawnAction.kt:37-43`): `POKEMON_ENTITY_SPAWN` (and `CallbackHandler`'s `apply_potential_marks.molang`) runs **BEFORE** `this.entity.emit(e)` → `affectSpawn(action, entity)`.
  - Therefore `pe.getPokemon().getPotentialMarks()` is **already populated** with the exact eligible wild marks for that spawn's weather/time/biome, and **never** contains non-wild marks (Partner, Gourmand, Jumbo, Mini, etc.)!
- **Algorithm (for `extraRolls = 1 / 2 / 3` at Lv 1 / 2 / 3):**
  1. Snapshot `Set<Mark> savedPotentials = new LinkedHashSet<>(pokemon.getPotentialMarks());`
  2. If `savedPotentials.isEmpty()`, return.
  3. Loop `i = 0 .. extraRolls - 1`:
     - Ensure `pokemon.setPotentialMarks(new LinkedHashSet<>(savedPotentials));`
     - If `pokemon.applyPotentialMarks(1.0)` returns `true`:
       - A wild mark was awarded and `potentialMarks` is now cleared (so Cobblemon's capture-time roll will NOT award a second wild mark). Break!
  4. If all `extraRolls` missed, **restore** `pokemon.setPotentialMarks(new LinkedHashSet<>(savedPotentials));` so Cobblemon's native capture-time `applyPotentialMarks(1.0)` still performs the 1 base roll!
- **Result:** Exact `1 + N` (`2 / 3 / 4`) independent wild mark rolls, evaluated at wild-spawn time (so buff expiry before capture does not lose the Title Power roll), strictly wild-only, and reuses Cobblemon's exact mark chance groups without reimplementing mark logic.

---

## 8. Egg Power & Raid Power (Native Status in Cobblemon 1.8.4)

- **Egg Power — Confirmed NO native breeding/egg system in Cobblemon 1.8.4:**
  - `CobblemonEvents.COLLECT_EGG`, `HATCH_EGG_PRE`, and `HATCH_EGG_POST` (`CobblemonEvents.kt:376-379`) exist solely as API/callback/stat/advancement hooks for third-party breeding addons (subscribed to by `StatHandler`, `AdvancementHandler`, `CallbackHandler`, never posted by Cobblemon itself).
  - Use the optional, zero-dependency Cobbreeding integration (`cobbreeding:timer` DataComponent) documented in [`sv_powers_and_addons.md`](sv_powers_and_addons.md#42-egg-power-cobbreeding).
- **Raid Power — Confirmed NO native raid system in Cobblemon 1.8.4:**
  - No raid classes, events, or managers exist in Cobblemon 1.8.4.
  - Use the optional, soft-guarded Cobblemon Raid Dens integration (`RaidEvents.OPEN_POUCH`) documented in [`sv_powers_and_addons.md`](sv_powers_and_addons.md#41-raid-power-cobblemon-raid-dens).

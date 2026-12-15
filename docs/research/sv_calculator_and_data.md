# Pokémon Scarlet & Violet Sandwich Data, Calculator & 151 Recipes

Research date: 2026-12-15. Target original game profile: **Pokémon Scarlet & Violet (Gen IX)**.

## 1. Sources, Verification & License Notes

| Source | Role | Pin / Revision | License / Usage Policy |
| --- | --- | --- | --- |
| [Bulbapedia: Sandwich](https://bulbapedia.bulbagarden.net/wiki/Sandwich) | Flavor combo table, Meal Power rules, general overview | Rev. 2026-11-10 | CC BY-NC-SA 2.5 — factual rules cross-checked |
| [Bulbapedia: Sandwich recipe](https://bulbapedia.bulbagarden.net/wiki/Sandwich_recipe) | Independent verification of all 151 fixed recipes (#1–#151) | Rev. 2024-12-29 | CC BY-NC-SA 2.5 — factual recipe catalog |
| [Serebii: Sandwich Ingredients](https://www.serebii.net/scarletviolet/sandwichingredients.shtml) | Independent cross-check of all 35 fillings & 23 condiments | Checked 2026-12-15 | Proprietary — factual numeric values cross-checked only |
| [cecilbowen/pokemon-sandwich-simulator](https://github.com/cecilbowen/pokemon-sandwich-simulator) | Executable oracle & datamined SV algorithm verification | Commit `ed87eaebf9282e3f87b871ccd2c26f65c9026d14` | **No license (All Rights Reserved)** — read-only oracle ONLY; **do NOT copy code or files into WTMI**. Our clean-room reimplementation passed **147/147** of its in-game-verified test cases. |

### Resolved Discrepancies Between Wiki Summaries and Actual SV Game Logic
1. **Herba Mystica `Sparkling` base value**: Serebii lists `Sparkling: 1000` on each Herba Mystica item, which would erroneously activate Sparkling Power with 1 Herba Mystica. In actual SV game data, each Herba Mystica carries only `Title: 1000` (+250 to all 18 types, +500 to its flavor), while the calculator adds `+10,000` to `Title` when `herbaCount >= 1` and `+20,000` to `Sparkling` when `herbaCount >= 2`.
2. **Level thresholds (`SKILL_LEVEL_POINT_TABLE`)**: Bulbapedia approximates levels as `Power < 100 / 100–1999 / 2000+` and `Type < 180 / 180+ / 500+`. In actual SV game code, each effect slot level depends **solely on that slot's assigned type points** after the deliciousness bonus: `>= 400` → Lv. 3, `>= 200` → Lv. 2, `>= 1` → Lv. 1, `<= 0` → Lv. 0 (stops emitting effects). (With 3★ `+20` type bonus, 180 base type points becomes 200 → Lv. 2; and Lv. 3 is achievable even with 1 Herba Mystica or 0 Herba in multiplayer!)
3. **Type slot assignment**: Bulbapedia simplifies slot order to `(Type A, Type C, Type B)` unless 2+ Herba are used. In actual SV code, `slot[0] = type[0]`; if `type[0] > 300`, `slot[1] = type[0]`; if `type[0] > 500`, `slot[2] = type[0]`; remaining slots are filled from `[trunc(type[0]/3) - 20, trunc(type[1]/2), trunc(type[2]/1)]` sorted descending. This explains both why Type C frequently beats Type B AND why 1-Herba sandwiches with `type[0] ∈ (300, 500]` produce split typing `(A, A, C)`.
4. **Preset recipes (#1–#151) vs Custom calculation**: In SV, **115 of the 151** fixed preset recipes have ROM-defined effects that differ from running the custom formula on the same ingredients (e.g. `#2 Bitter Jambon-Beurre` gives Lv. 2/2/2 as a preset, vs Lv. 2/2/1 as a custom sandwich if top bread is omitted). Both Recipe Mode and Creative Mode check the preset table first when exact fillings (full pieces), exact condiments, and top bread match.

## 2. Existing WTMI Item ID Inventory & Audit

Inspected `common/src/main/java/de/zeroskill/wtmi/init/ItemsInit.java`, `assets/wtmi/models/item/`, `assets/wtmi/textures/item/`, and `assets/wtmi/lang/en_us.json`:

- **Fillings**: **35 / 35** SV fillings are registered in `ItemsInit.java` and match SV per-piece values & piece counts 100%.
  - ID mapping notes: SV `Cherry Tomatoes` → `wtmi:cherry_tomato`; SV `Sliced Egg` → `wtmi:egg`.
- **Condiments**: **22 / 23** SV condiments are registered in `ItemsInit.java`.
  - **BUG 1 — Missing item**: `wtmi:yogurt` (SV `Yogurt`) is **not registered** in `ItemsInit.java`, even though `models/item/yogurt.json`, `textures/item/yogurt.png`, and `en_us.json` (`"item.wtmi.yogurt": "Yogurt"`) already exist! Required by 9 fixed recipes (#13–15, #36–39, #98–99).
  - **BUG 2 — Wrong flavor value**: `wtmi:mustard` in `ItemsInit.java` omits `BITTER: 8` (SV has `Sweet: 4, Salty: 8, Sour: 8, Bitter: 8, Hot: 16`).
  - **BUG 3 — Wrong Herba Mystica power**: All 5 `*_herba_mystica` condiments in `ItemsInit.java` include `SPARKLING_POWER: 1000`. Remove `SPARKLING_POWER` from the item data (keep `TITLE_POWER: 1000` only; Sparkling is granted by the `herbaCount >= 2` calculator rule).
- **Other WTMI items**: `wtmi:sandwich`, plus 11 `*_picnic_table` wood variants.

## 3. Complete SV Ingredients (Fillings) & Condiments Tables

### 3.1 Fillings (35 items — all values are PER PIECE; multiply by actual pieces on sandwich)

| SV Name | WTMI ID | Pieces/Serving | Flavors (per piece) | Powers (per piece) | Types (per piece) |
| --- | --- | ---: | --- | --- | --- |
| Apple | `wtmi:apple` | 3 | Sweet: 4, Sour: 3, Bitter: 1 | Egg: 4, Catch: -1, Item: 7, Humungo: -5 | Flying: 7, Steel: 7, Ice: 7 |
| Avocado | `wtmi:avocado` | 3 | Sweet: 3, Sour: 1 | Catch: 4, Raid: -1, Encounter: 7 | Dragon: 6 |
| Bacon | `wtmi:bacon` | 3 | Sweet: 1, Salty: 5, Sour: 1, Bitter: 4 | Catch: 4, Raid: -1, Encounter: 7 | Rock: 6 |
| Banana | `wtmi:banana` | 3 | Sweet: 4, Sour: 1 | Egg: 4, Catch: -1, Item: 7, Humungo: -5 | Normal: 7, Bug: 7, Electric: 7 |
| Basil | `wtmi:basil` | 4 | Salty: 1, Sour: 1, Bitter: 4 | Egg: 2, Raid: 2, Encounter: -2 | Fire: 1, Water: 1, Grass: 1, Electric: 1, Psychic: 1, Ice: 1, Dragon: 1, Dark: 1, Fairy: 1 |
| Cheese | `wtmi:cheese` | 3 | Sweet: 1, Salty: 3 | Catch: 2, Exp: 2, Item: 2, Encounter: -2 | All 18: 5 |
| Cherry Tomatoes | `wtmi:cherry_tomato` | 3 | Sweet: 3, Sour: 5, Bitter: 1 | Catch: 4, Raid: -1, Encounter: 7 | Bug: 6 |
| Chorizo | `wtmi:chorizo` | 3 | Salty: 4, Bitter: 2, Hot: 4 | Exp: 7, Item: -1, Encounter: 4 | Normal: 12, Poison: 12, Bug: 12, Fire: 12, Electric: 12, Dragon: 12 |
| Cucumber | `wtmi:cucumber` | 3 | Sour: 1, Bitter: 1 | Catch: 4, Raid: -1, Encounter: 7 | Water: 6 |
| Fried Fillet | `wtmi:fried_fillet` | 1 | Sweet: 2, Salty: 3, Bitter: 3 | Catch: 21, Raid: 12, Encounter: -3 | Normal: 20, Flying: 20, Ground: 20, Bug: 20, Steel: 20, Water: 20, Electric: 20, Ice: 20, Dark: 20 |
| Green Bell Pepper | `wtmi:green_bell_pepper` | 3 | Sweet: 1, Sour: 1, Bitter: 5 | Catch: 4, Raid: -1, Encounter: 7 | Poison: 6 |
| Ham | `wtmi:ham` | 3 | Sweet: 1, Salty: 5 | Catch: 4, Raid: -1, Encounter: 7 | Ground: 6 |
| Hamburger | `wtmi:hamburger` | 1 | Sweet: 6, Salty: 12, Bitter: 9 | Catch: 12, Raid: -3, Encounter: 21 | Steel: 18 |
| Herbed Sausage | `wtmi:herbed_sausage` | 3 | Sweet: 1, Salty: 4, Bitter: 4 | Exp: 7, Item: -1, Encounter: 4 | Fighting: 12, Ground: 12, Ghost: 12, Water: 12, Psychic: 12, Dark: 12 |
| Jalapeno | `wtmi:jalapeno` | 3 | Sour: 2, Hot: 5 | Egg: 4, Catch: -1, Item: 7, Humungo: -5 | Rock: 7, Grass: 7, Fairy: 7 |
| Kiwi | `wtmi:kiwi` | 3 | Sweet: 2, Sour: 5, Bitter: 1 | Egg: 4, Catch: -1, Item: 7, Humungo: -5 | Poison: 7, Fire: 7, Dragon: 7 |
| Klawf Stick | `wtmi:klawf_stick` | 3 | Sweet: 4, Salty: 4 | Catch: 4, Raid: -1, Encounter: 7 | Ice: 6 |
| Lettuce | `wtmi:lettuce` | 3 | Sweet: 1, Bitter: 2 | Catch: 4, Raid: -1, Encounter: 7 | Grass: 6 |
| Noodles | `wtmi:noodles` | 1 | Salty: 4 | Humungo: 21, Teensy: -3, Encounter: 12 | Poison: 30, Ground: 30, Rock: 30, Electric: 30, Psychic: 30, Ice: 30 |
| Onion | `wtmi:onion` | 3 | Sweet: 2, Bitter: 1, Hot: 3 | Catch: 4, Raid: -1, Encounter: 7 | Psychic: 6 |
| Pickle | `wtmi:pickle` | 3 | Sweet: 1, Sour: 4, Bitter: 2 | Catch: 4, Raid: -1, Encounter: 7 | Fighting: 6 |
| Pineapple | `wtmi:pineapple` | 3 | Sweet: 3, Sour: 5, Bitter: 1 | Egg: 4, Catch: -1, Item: 7, Humungo: -5 | Ground: 7, Water: 7, Dark: 7 |
| Potato Salad | `wtmi:potato_salad` | 1 | Sweet: 2, Salty: 3, Sour: 4, Bitter: 1 | Humungo: 21, Teensy: -3, Encounter: 12 | Bug: 30, Ghost: 30, Steel: 30, Dragon: 30, Dark: 30, Fairy: 30 |
| Potato Tortilla | `wtmi:potato_tortilla` | 1 | Sweet: 3, Salty: 4, Sour: 1, Bitter: 3, Hot: 1 | Catch: 21, Raid: 12, Encounter: -3 | Fighting: 20, Poison: 20, Rock: 20, Ghost: 20, Fire: 20, Grass: 20, Psychic: 20, Dragon: 20, Fairy: 20 |
| Prosciutto | `wtmi:prosciutto` | 3 | Sweet: 2, Salty: 4, Sour: 1 | Catch: 4, Raid: -1, Encounter: 7 | Flying: 6 |
| Red Bell Pepper | `wtmi:red_bell_pepper` | 3 | Sweet: 1, Sour: 1, Bitter: 3 | Catch: 4, Raid: -1, Encounter: 7 | Fire: 6 |
| Red Onion | `wtmi:red_onion` | 3 | Sweet: 3, Bitter: 1 | Catch: 4, Raid: -1, Encounter: 7 | Ghost: 6 |
| Rice | `wtmi:rice` | 1 | Sweet: 3, Sour: 1 | Humungo: 21, Teensy: -3, Encounter: 12 | Normal: 30, Fighting: 30, Flying: 30, Fire: 30, Water: 30, Grass: 30 |
| Sliced Egg | `wtmi:egg` | 3 | Sweet: 1, Salty: 2, Bitter: 1 | Exp: 7, Item: -1, Encounter: 4 | Flying: 12, Rock: 12, Steel: 12, Grass: 12, Ice: 12, Fairy: 12 |
| Smoked Fillet | `wtmi:smoked_fillet` | 3 | Sweet: 1, Salty: 3, Sour: 2, Bitter: 3 | Catch: 4, Raid: -1, Encounter: 7 | Dark: 6 |
| Strawberry | `wtmi:strawberry` | 3 | Sweet: 4, Sour: 4 | Egg: 4, Catch: -1, Item: 7, Humungo: -5 | Fighting: 7, Ghost: 7, Psychic: 7 |
| Tofu | `wtmi:tofu` | 3 | Sweet: 3 | Catch: 4, Raid: -1, Encounter: 7 | Normal: 6 |
| Tomato | `wtmi:tomato` | 3 | Sweet: 2, Sour: 4, Bitter: 1 | Catch: 4, Raid: -1, Encounter: 7 | Fairy: 6 |
| Watercress | `wtmi:watercress` | 3 | Salty: 1, Sour: 2, Bitter: 5, Hot: 1 | Egg: 2, Raid: 2, Encounter: -2 | Normal: 1, Fighting: 1, Flying: 1, Poison: 1, Ground: 1, Rock: 1, Bug: 1, Ghost: 1, Steel: 1 |
| Yellow Bell Pepper | `wtmi:yellow_bell_pepper` | 3 | Sweet: 1, Sour: 1, Bitter: 3 | Catch: 4, Raid: -1, Encounter: 7 | Electric: 6 |

### 3.2 Condiments (23 items — all values are PER SERVING)

| SV Name | WTMI ID | Herba? | Flavors (per serving) | Powers (per serving) | Types (per serving) |
| --- | --- | :---: | --- | --- | --- |
| Bitter Herba Mystica | `wtmi:bitter_herba_mystica` | Yes | Bitter: 500 | Title: 1000 | All 18: 250 |
| Butter | `wtmi:butter` | No | Sweet: 12, Salty: 12 | Egg: -3, Exp: 12, Raid: 21 | Bug: 2, Ghost: 2 |
| Chili Sauce | `wtmi:chili_sauce` | No | Sweet: 8, Salty: 12, Sour: 8, Hot: 20 | Egg: -3, Exp: 12, Raid: 21 | Water: 2, Grass: 2 |
| Cream Cheese | `wtmi:cream_cheese` | No | Sweet: 12, Salty: 12, Sour: 12 | Egg: 5, Exp: -3, Item: 12, Teensy: -15 | Bug: 4, Steel: 4, Water: 4 |
| Curry Powder | `wtmi:curry_powder` | No | Sweet: 4, Salty: 4, Sour: 4, Bitter: 12, Hot: 30 | Humungo: -3, Teensy: 21, Encounter: 12 | Bug: 2, Ghost: 2, Steel: 2, Fire: 2, Water: 2, Grass: 2 |
| Horseradish | `wtmi:horseradish` | No | Sweet: 4, Hot: 16 | Humungo: -3, Teensy: 21, Encounter: 12 | Normal: 2, Fighting: 2, Flying: 2, Poison: 2, Ground: 2, Rock: 2 |
| Jam | `wtmi:jam` | No | Sweet: 16, Salty: 4, Sour: 16 | Egg: 5, Exp: -3, Item: 12, Teensy: -15 | Electric: 4, Ice: 4, Dark: 4 |
| Ketchup | `wtmi:ketchup` | No | Sweet: 8, Salty: 16, Sour: 16 | Egg: -3, Exp: 12, Raid: 21 | Flying: 2, Poison: 2 |
| Marmalade | `wtmi:marmalade` | No | Sweet: 12, Salty: 4, Sour: 16, Bitter: 20 | Egg: 5, Exp: -3, Item: 12, Teensy: -15 | Fighting: 4, Poison: 4, Rock: 4 |
| Mayonnaise | `wtmi:mayonnaise` | No | Salty: 8, Sour: 20 | Egg: -3, Exp: 12, Raid: 21 | Normal: 2, Fighting: 2 |
| Mustard | `wtmi:mustard` | No | Sweet: 4, Salty: 8, Sour: 8, Bitter: 8, Hot: 16 | Egg: -3, Exp: 12, Raid: 21 | Ground: 2, Rock: 2 |
| Olive Oil | `wtmi:olive_oil` | No | Sour: 4, Bitter: 4 | Egg: 5, Exp: -3, Item: 12, Teensy: -15 | Ghost: 4, Fire: 4, Grass: 4 |
| Peanut Butter | `wtmi:peanut_butter` | No | Sweet: 16, Salty: 12 | Egg: -3, Exp: 12, Raid: 21 | Steel: 2, Fire: 2 |
| Pepper | `wtmi:pepper` | No | Salty: 4, Bitter: 8, Hot: 16 | Egg: -3, Exp: 12, Raid: 21 | Ice: 2, Dragon: 2 |
| Salt | `wtmi:salt` | No | Salty: 20, Bitter: 4 | Egg: -3, Exp: 12, Raid: 21 | Electric: 2, Psychic: 2 |
| Salty Herba Mystica | `wtmi:salty_herba_mystica` | Yes | Salty: 500 | Title: 1000 | All 18: 250 |
| Sour Herba Mystica | `wtmi:sour_herba_mystica` | Yes | Sour: 500 | Title: 1000 | All 18: 250 |
| Spicy Herba Mystica | `wtmi:spicy_herba_mystica` | Yes | Hot: 500 | Title: 1000 | All 18: 250 |
| Sweet Herba Mystica | `wtmi:sweet_herba_mystica` | Yes | Sweet: 500 | Title: 1000 | All 18: 250 |
| Vinegar | `wtmi:vinegar` | No | Sweet: 4, Sour: 20, Bitter: 4 | Egg: 5, Exp: -3, Item: 12, Teensy: -15 | Psychic: 4, Dragon: 4, Fairy: 4 |
| Wasabi | `wtmi:wasabi` | No | Sweet: 4, Salty: 4, Hot: 20 | Humungo: -3, Teensy: 21, Encounter: 12 | Electric: 2, Psychic: 2, Ice: 2, Dragon: 2, Dark: 2, Fairy: 2 |
| Whipped Cream | `wtmi:whipped_cream` | No | Sweet: 20 | Egg: 5, Exp: -3, Item: 12, Teensy: -15 | Normal: 4, Flying: 4, Ground: 4 |
| Yogurt | `wtmi:yogurt **(MISSING in ItemsInit!)**` | No | Sweet: 16, Sour: 16 | Egg: -3, Exp: 12, Raid: 21 | Dark: 2, Fairy: 2 |

## 4. Complete Calculator Algorithm (Exact Evaluation Order)

### Valid Inputs & Solo/Multiplayer Limits
- A valid sandwich requires **at least 1 filling** and **at least 1 condiment**.
- **Player count** (for multiplayer limits): `players = max(1, ceil(fillings.length / 6), ceil(condiments.length / 4))`.
  - Solo (1P): max 6 fillings, max 4 condiments.
  - 2P: max 12 fillings, max 8 condiments; 3P: max 18 / 12; 4P: max 24 / 16.
- **WTMI Minecraft Context (No Stacking Physics)**: Because WTMI has no 3D dropping minigame, default crafting uses `pieces = filling.defaultPieces` for every filling and `hasBread = true`. The calculator MUST still accept per-filling `pieces` and `hasBread` as explicit parameters so all SV rules and reference tests are 100% verifiable without hidden random drops.

### Step 0: Preset Recipe Lookup
If `hasBread == true`, every filling has `pieces == defaultPieces`, and the multiset of fillings + multiset of condiments exactly matches one of the 151 fixed recipes (#1–#151):
- Return that preset sandwich with **3★** and its **exact fixed recipe effects** (do not overwrite with custom effects).
- Otherwise, proceed to Steps 1–6 (Custom Sandwich).

### Step 1: Summing Raw Values
Initialize all 5 flavors, 10 powers, and 18 types to `0`.
- For each filling instance `(def, pieces)`: add `value * pieces` to each flavor, power, and type. Track total `piecesByFilling[id] += pieces`, `totalDefaultPieces += def.pieces`, `totalActualPieces += pieces`.
- For each condiment instance `def`: add `value` (per serving) to each flavor, power, and type. Count `herbaCount` (condiments flagged `isHerba == true`).

### Step 2: Deliciousness / Star Rating (`0..3` → `1★..4★`)
Evaluate in strict priority order:
1. **Overfill check (1★, `deliciousness = 0`)**: `ingredientLimit = (players <= 2) ? 13 : (players == 3 ? 19 : 25)`. If ANY single filling type has `piecesByFilling[id] >= ingredientLimit`, set `deliciousness = 0`.
2. **4★ check (`deliciousness = 3`)**: Else if ALL FIVE flavors (`Sweet, Salty, Sour, Bitter, Hot`) have `points >= 100`, set `deliciousness = 3`.
3. **3★ vs 2★ check**: Else compute `dropNum = totalDefaultPieces - (totalActualPieces + (hasBread ? 1 : 0))`.
   - If `dropNum <= fillings.length`, set `deliciousness = 2` (3★).
   - Else set `deliciousness = 1` (2★).
- **Deliciousness Type Bonus** (added to ALL 18 types in Step 5): `1★: -500`, `2★: 0`, `3★: +20`, `4★: +100`.

### Step 3: Flavor Sorting & Directional Flavor Combo Bonus
Sort all 5 flavors descending by total points. **Tie-breaker (canonical order)**: `Sweet > Salty > Sour > Bitter > Hot`.
Let `(top1, top2)` be the #1 and #2 flavors. Add **+100** to exactly ONE power:
- Symmetric pairs (either order of `top1, top2`):
  - `{Sweet, Hot}` → **Raid Power +100**
  - `{Sweet, Sour}` → **Catching Power +100**
  - `{Salty, Bitter}` → **Exp. Point Power +100**
- All other 14 directional pairs depend ONLY on `top1`:
  - `top1 == Sweet` (with Salty or Bitter) → **Egg Power +100**
  - `top1 == Salty` (with Sweet, Sour, or Hot) → **Encounter Power +100**
  - `top1 == Sour` (with Salty, Bitter, or Hot) → **Teensy Power +100**
  - `top1 == Bitter` (with Sweet, Sour, or Hot) → **Item Drop Power +100**
  - `top1 == Hot` (with Salty, Sour, or Bitter) → **Humungo Power +100**

### Step 4: Herba Mystica Power Bonuses & Power Sorting
- If `herbaCount >= 1`: `Title Power += 10,000`.
- If `herbaCount >= 2`: `Sparkling Power += 20,000`.
- Sort all 10 powers descending by total points. **Tie-breaker (canonical order)**:
  `Egg > Catching > Exp. Point > Item Drop > Raid > Sparkling > Title > Humungo > Teensy > Encounter`.

### Step 5: Type Bonus, Sorting & Slot Type Assignment
- Add `DELICIOUSNESS_TYPE_BONUS[deliciousness]` (`-500 / 0 / +20 / +100`) to all 18 types.
- Sort all 18 types descending by total points. **Tie-breaker (canonical order)**:
  `Normal > Fighting > Flying > Poison > Ground > Rock > Bug > Ghost > Steel > Fire > Water > Grass > Electric > Psychic > Ice > Dragon > Dark > Fairy`.
- Let `T0, T1, T2` be the top 3 sorted types. Build `finalTypes` (length 3):
  - If `deliciousness == 0` (1★): `finalTypes = [T0, T1, T2]`.
  - Else (`deliciousness >= 1`):
    1. Push `T0`.
    2. If `T0.power > 300`: push `T0` again (slot 2 gets `T0`).
    3. If `T0.power > 500`: push `T0` again (slot 3 gets `T0`).
    4. Compute `fillIn` from copies of `[T0, T1, T2]`:
       - `fillIn[0] = (T0.type, trunc(T0.power / 3) - 20)`
       - `fillIn[1] = (T1.type, trunc(T1.power / 2))`
       - `fillIn[2] = (T2.type, trunc(T2.power / 1))`
    5. **Stable-sort** `fillIn` descending by adjusted power (ties preserve `[T0, T1, T2]` order!).
    6. Append from `fillIn[0], fillIn[1], ...` until `finalTypes.length == 3`.

### Step 6: Effect Emission, Level Thresholds & Egg Power Typelessness
For `i = 0, 1, 2`:
- `power = sortedPowers[i]`, `typeSlot = finalTypes[i]`.
- `level = (typeSlot.power >= 400) ? 3 : (typeSlot.power >= 200 ? 2 : (typeSlot.power >= 1 ? 1 : 0))`.
- If `power.points <= 0` OR `level == 0`: **stop immediately** (`break`) — fewer than 3 effects (or 0 effects) are emitted.
- If `power == Egg Power`: emit **typeless** (`type = null / none`); otherwise attach `typeSlot.type`.

## 5. Hand-Verified Reference Test Cases (25 Cases)

All 25 cases below were verified with our clean-room implementation and cross-checked against the pinned oracle (`ed87eaeb`, 147/147 suite pass).

| ID | Scenario | Input (Fillings / Condiments / Bread) | Stars / Match | Expected Effects (Ordered) |
| --- | --- | --- | --- | --- |
| TC-01 | 0 Herba basic custom + Egg Power typeless (Sweet>Salty) | **F:** Banana, Banana / **C:** Butter / bread=true | 3★ | Egg Power Lv. 1; Item Drop Power: Electric Lv. 1; Raid Power: Normal Lv. 1 |
| TC-02 | 0 Herba directional flavor: Salty>Sweet -> Encounter | **F:** Ham, Ham / **C:** Butter / bread=true | 3★ | Encounter Power: Ground Lv. 1; Catching Power: Ghost Lv. 1; Raid Power: Bug Lv. 1 |
| TC-03 | 0 Herba symmetric pair Sweet+Hot -> Raid; power tie Item==Teensy==21 | **F:** Banana / **C:** Horseradish / bread=true | 3★ | Raid Power: Normal Lv. 1; Item Drop Power: Electric Lv. 1; Teensy Power: Bug Lv. 1 |
| TC-04 | 0 Herba flavor tie-break: Sweet==Salty==12 -> Sweet>Salty -> Egg | **F:** Cucumber / **C:** Butter / bread=true | 3★ | Egg Power Lv. 1; Encounter Power: Ghost Lv. 1; Raid Power: Bug Lv. 1 |
| TC-05 | 0 Herba type tie-break: 6 types tied at 50 -> Normal>Fighting>Flying | **F:** Rice / **C:** Butter / bread=true | 3★ | Egg Power Lv. 1; Raid Power: Flying Lv. 1; Humungo Power: Fighting Lv. 1 |
| TC-06 | 0 Herba Lv.2 boundary BELOW (type=196 < 200 -> Lv.1) | **F:** Noodles, Noodles, Noodles, Noodles, Noodles, Chorizo(2pc) / **C:** Salt / bread=true | 3★ | Exp. Point Power: Electric Lv. 1; Humungo Power: Psychic Lv. 1; Encounter Power: Poison Lv. 1 |
| TC-07 | 0 Herba Lv.2 boundary EXACT (Normal=200 -> Lv.2) | **F:** Rice, Rice, Rice, Rice, Rice, Rice / **C:** Olive Oil / bread=true | 3★ | Humungo Power: Fire Lv. 2; Catching Power: Normal Lv. 2; Encounter Power: Grass Lv. 1 |
| TC-08 | 1 Herba Lv.3 boundary BELOW (Normal=395 < 400 -> Lv.2) | **F:** Cheese(1pc), Rice, Rice, Rice, Rice / **C:** Bitter Herba Mystica / bread=true | 3★ | Title Power: Normal Lv. 2; Item Drop Power: Normal Lv. 2; Humungo Power: Flying Lv. 2 |
| TC-09 | 1 Herba Lv.3 boundary EXACT (Normal=400 -> Lv.3, NO Sparkling!) | **F:** Cheese(2pc), Rice, Rice, Rice, Rice / **C:** Bitter Herba Mystica / bread=true | 3★ | Title Power: Normal Lv. 3; Item Drop Power: Normal Lv. 3; Humungo Power: Flying Lv. 3 |
| TC-10 | 1 Herba split-typing (Normal=420 ∈ (300,500] -> Normal/Normal/Flying) | **F:** Rice, Rice, Rice, Rice, Rice / **C:** Bitter Herba Mystica / bread=true | 3★ | Title Power: Normal Lv. 3; Humungo Power: Normal Lv. 3; Item Drop Power: Flying Lv. 3 |
| TC-11 | 2 Herba classic Shiny Fire Lv.3 (Fire=538 > 500 -> all 3 Fire Lv.3) | **F:** Red Bell Pepper / **C:** Salty Herba Mystica, Salty Herba Mystica / bread=true | 3★ | Sparkling Power: Fire Lv. 3; Title Power: Fire Lv. 3; Exp. Point Power: Fire Lv. 3 |
| TC-12 | 2 Herba mixed (Sweet+Sour -> Catching + Sparkling + Title Dragon Lv.3) | **F:** Avocado / **C:** Sweet Herba Mystica, Sour Herba Mystica / bread=true | 3★ | Sparkling Power: Dragon Lv. 3; Title Power: Dragon Lv. 3; Catching Power: Dragon Lv. 3 |
| TC-13 | Repeated fillings OK (4x Ham = 12 pcs < 13 -> 3★) | **F:** Ham, Ham, Ham, Ham / **C:** Salt / bread=true | 3★ | Encounter Power: Ground Lv. 1; Catching Power: Psychic Lv. 1; Exp. Point Power: Electric Lv. 1 |
| TC-14 | Repeated fillings OVERFILL (5x Ham = 15 pcs >= 13 -> 1★, -500 type -> 0 effects) | **F:** Ham, Ham, Ham, Ham, Ham / **C:** Salt / bread=true | 1★ | *(none)* |
| TC-15 | 1★ overfill + 2 Herba (+500 cancels -500 -> only 1 effect, Ground=90 Lv.1) | **F:** Ham, Ham, Ham, Ham, Ham / **C:** Salty Herba Mystica, Salty Herba Mystica / bread=true | 1★ | Sparkling Power: Ground Lv. 1 |
| TC-16 | 2★ dropped pieces (1pc Watercress, bread=false -> dropNum=2 > 1 -> 2★, Poison>Normal) | **F:** Watercress(1pc) / **C:** Ketchup / bread=false | 2★ | Teensy Power: Flying Lv. 1; Raid Power: Poison Lv. 1; Exp. Point Power: Normal Lv. 1 |
| TC-17 | Bread ON vs OFF flip (1pc Watercress, bread=true -> dropNum=1 <= 1 -> 3★, Normal>Poison) | **F:** Watercress(1pc) / **C:** Ketchup / bread=true | 3★ | Teensy Power: Flying Lv. 1; Raid Power: Normal Lv. 1; Exp. Point Power: Poison Lv. 1 |
| TC-18 | 4★ sandwich (all 5 flavors >= 100 -> +100 type bonus, 2P) | **F:** Ham, Ham, Ham, Ham / **C:** Bitter Herba Mystica, Curry Powder, Curry Powder, Curry Powder, Curry Powder, Salty Herba Mystica, Sour Herba Mystica, Sweet Herba Mystica / bread=true | 4★ | Sparkling Power: Ground Lv. 3; Title Power: Ground Lv. 3; Encounter Power: Ground Lv. 3 |
| TC-19 | Multiplayer 2P (7 fillings, 5 condiments -> P=2, limit=13) | **F:** Rice, Rice, Rice, Rice, Rice, Rice, Rice / **C:** Salt, Salt, Salt, Salt, Salt / bread=true | 3★ | Encounter Power: Normal Lv. 2; Humungo Power: Flying Lv. 2; Raid Power: Fighting Lv. 1 |
| TC-20 | Multiplayer 3P (13 fillings -> P=3, limit=19 -> 5x Ham=15 pcs is 3★!) | **F:** Ham, Ham, Ham, Ham, Ham, Rice, Rice, Rice, Rice, Rice, Rice, Rice, Rice / **C:** Salt / bread=true | 3★ | Encounter Power: Normal Lv. 2; Humungo Power: Flying Lv. 2; Catching Power: Fighting Lv. 1 |
| TC-21 | Negative/zero power sums stop emission (0pc Tofu + Whipped Cream -> only 2 effects) | **F:** Tofu(0pc) / **C:** Whipped Cream / bread=true | 2★ | Egg Power Lv. 1; Item Drop Power: Ground Lv. 1 |
| TC-22 | Fixed preset #1 Jambon-Beurre (preset matches custom) | **F:** Ham / **C:** Butter / bread=true | 3★ (#1 Jambon-Beurre) | Encounter Power: Ground Lv. 1; Raid Power: Ghost Lv. 1; Catching Power: Bug Lv. 1 |
| TC-23 | Fixed preset #2 Bitter Jambon-Beurre (bread ON -> preset Lv.2/2/2) | **F:** Ham / **C:** Butter, Bitter Herba Mystica / bread=true | 3★ (#2 Bitter Jambon-Beurre) | Title Power: Ground Lv. 2; Exp. Point Power: Ghost Lv. 2; Encounter Power: Bug Lv. 2 |
| TC-24 | Fixed preset #2 Bitter Jambon-Beurre (bread OFF -> custom Lv.2/2/1!) | **F:** Ham / **C:** Butter, Bitter Herba Mystica / bread=false | 3★ | Title Power: Ground Lv. 2; Exp. Point Power: Ghost Lv. 2; Encounter Power: Bug Lv. 1 |
| TC-25 | Fixed preset #36 Dessert Sandwich (repeated Apple x2 + Yogurt + Whipped Cream) | **F:** Apple, Apple / **C:** Yogurt, Whipped Cream / bread=true | 3★ (#36 Dessert Sandwich) | Catching Power: Flying Lv. 1; Item Drop Power: Ice Lv. 1; Egg Power Lv. 1 |

## 6. Complete Catalog of All 151 Fixed Scarlet/Violet Recipes (#1–#151)

All 151 official recipes verified against Bulbapedia and SV ROM tables. `Custom?` indicates whether the custom formula produces the exact same effects (`Yes`, 36 recipes) or whether the preset ROM table overrides it (`Preset`, 115 recipes). Repeated fillings (12 recipes) are shown with `×2` and MUST be preserved as multisets (never deduplicated into Sets).

| # | Name | Fillings (WTMI IDs) | Condiments (WTMI IDs) | Resulting Meal Powers | Custom? |
| ---: | --- | --- | --- | --- | :---: |
| 1 | Jambon-Beurre | `ham` | `butter` | Encounter Power: Ground Lv. 1; Raid Power: Ghost Lv. 1; Catching Power: Bug Lv. 1 | Yes |
| 2 | Bitter Jambon-Beurre | `ham` | `butter`, `bitter_herba_mystica` | Title Power: Ground Lv. 2; Exp. Point Power: Ghost Lv. 2; Encounter Power: Bug Lv. 2 | Preset |
| 3 | Sweet Jambon-Beurre | `ham` | `butter`, `sweet_herba_mystica` | Title Power: Ground Lv. 2; Egg Power Lv. 2; Encounter Power: Bug Lv. 2 | Preset |
| 4 | Salty Jambon-Beurre | `ham` | `butter`, `salty_herba_mystica` | Title Power: Ground Lv. 2; Encounter Power: Ghost Lv. 2; Raid Power: Bug Lv. 2 | Preset |
| 5 | Sour Jambon-Beurre | `ham` | `butter`, `sour_herba_mystica` | Title Power: Ground Lv. 2; Teensy Power: Ghost Lv. 2; Encounter Power: Bug Lv. 2 | Preset |
| 6 | Spicy Jambon-Beurre | `ham` | `butter`, `spicy_herba_mystica` | Title Power: Ground Lv. 2; Humungo Power: Ghost Lv. 2; Encounter Power: Bug Lv. 2 | Preset |
| 7 | Legendary Bitter Sandwich | `lettuce`, `bacon` | `bitter_herba_mystica`, `pepper` | Title Power: Rock Lv. 2; Exp. Point Power: Ice Lv. 2; Encounter Power: Grass Lv. 2 | Preset |
| 8 | Legendary Salty Sandwich | `lettuce`, `bacon` | `salty_herba_mystica`, `pepper` | Title Power: Rock Lv. 2; Exp. Point Power: Ice Lv. 2; Encounter Power: Grass Lv. 2 | Preset |
| 9 | Legendary Sweet Sandwich | `lettuce`, `bacon` | `sweet_herba_mystica`, `pepper` | Title Power: Rock Lv. 2; Egg Power Lv. 2; Encounter Power: Grass Lv. 2 | Preset |
| 10 | Legendary Sour Sandwich | `lettuce`, `bacon` | `sour_herba_mystica`, `pepper` | Title Power: Rock Lv. 2; Teensy Power: Ice Lv. 2; Encounter Power: Grass Lv. 2 | Preset |
| 11 | Legendary Spicy Sandwich | `lettuce`, `bacon` | `spicy_herba_mystica`, `pepper` | Title Power: Rock Lv. 2; Humungo Power: Ice Lv. 2; Encounter Power: Grass Lv. 2 | Preset |
| 12 | Jam Sandwich | `strawberry` | `jam` | Catching Power: Fighting Lv. 1; Item Drop Power: Psychic Lv. 1; Egg Power Lv. 1 | Yes |
| 13 | Great Jam Sandwich | `strawberry` | `jam`, `yogurt` | Catching Power: Fighting Lv. 2; Item Drop Power: Psychic Lv. 1; Raid Power: Ghost Lv. 1 | Preset |
| 14 | Ultra Jam Sandwich | `strawberry`, `pineapple` | `jam`, `yogurt` | Catching Power: Dark Lv. 2; Item Drop Power: Ground Lv. 2; Egg Power Lv. 1 | Preset |
| 15 | Master Jam Sandwich | `strawberry`, `pineapple` | `jam`, `yogurt`, `sweet_herba_mystica` | Title Power: Dark Lv. 2; Catching Power: Ground Lv. 2; Item Drop Power: Fighting Lv. 2 | Preset |
| 16 | Peanut Butter Sandwich | `banana` | `peanut_butter` | Egg Power Lv. 1; Item Drop Power: Electric Lv. 1; Raid Power: Bug Lv. 1 | Yes |
| 17 | Great Peanut Butter Sandwich | `banana` | `peanut_butter`, `butter` | Egg Power Lv. 2; Raid Power: Electric Lv. 1; Exp. Point Power: Normal Lv. 1 | Preset |
| 18 | Ultra Peanut Butter Sandwich | `banana` | `peanut_butter`, `butter`, `jam` | Egg Power Lv. 2; Raid Power: Normal Lv. 2; Item Drop Power: Bug Lv. 1 | Preset |
| 19 | Master Peanut Butter Sandwich | `banana` | `peanut_butter`, `butter`, `jam`, `spicy_herba_mystica` | Title Power: Electric Lv. 2; Raid Power: Normal Lv. 2; Item Drop Power: Bug Lv. 2 | Preset |
| 20 | Pickle Sandwich | `pickle` | `olive_oil` | Teensy Power: Fighting Lv. 1; Encounter Power: Fire Lv. 1; Catching Power: Ghost Lv. 1 | Yes |
| 21 | Great Pickle Sandwich | `pickle`, `watercress` | `olive_oil` | Item Drop Power: Fighting Lv. 2; Encounter Power: Fire Lv. 1; Catching Power: Ghost Lv. 1 | Preset |
| 22 | Ultra Pickle Sandwich | `pickle`, `watercress`, `basil` | `olive_oil` | Item Drop Power: Fighting Lv. 2; Egg Power Lv. 2; Catching Power: Fire Lv. 1 | Preset |
| 23 | Master Pickle Sandwich | `pickle`, `watercress`, `basil` | `olive_oil`, `sour_herba_mystica` | Title Power: Fighting Lv. 2; Teensy Power: Grass Lv. 2; Egg Power Lv. 2 | Preset |
| 24 | Marmalade Sandwich | `cheese` | `marmalade` | Item Drop Power: Fighting Lv. 1; Catching Power: Rock Lv. 1; Egg Power Lv. 1 | Yes |
| 25 | Great Marmalade Sandwich | `cheese` | `marmalade`, `butter` | Egg Power Lv. 2; Raid Power: Rock Lv. 1; Item Drop Power: Poison Lv. 1 | Preset |
| 26 | Ultra Marmalade Sandwich | `cheese` | `marmalade`, `butter`, `cream_cheese` | Egg Power Lv. 2; Item Drop Power: Poison Lv. 2; Raid Power: Fighting Lv. 1 | Preset |
| 27 | Master Marmalade Sandwich | `cheese` | `marmalade`, `butter`, `cream_cheese`, `salty_herba_mystica` | Title Power: Bug Lv. 2; Encounter Power: Poison Lv. 2; Item Drop Power: Fighting Lv. 2 | Preset |
| 28 | Herbed-Sausage Sandwich | `herbed_sausage` | `ketchup` | Encounter Power: Fighting Lv. 1; Exp. Point Power: Ghost Lv. 1; Raid Power: Ground Lv. 1 | Yes |
| 29 | Great Herbed-Sausage Sandwich | `herbed_sausage` | `ketchup`, `mustard` | Encounter Power: Ground Lv. 2; Exp. Point Power: Ghost Lv. 1; Raid Power: Fighting Lv. 1 | Preset |
| 30 | Ultra Herbed-Sausage Sandwich | `herbed_sausage`, `lettuce` | `ketchup`, `mustard` | Exp. Point Power: Ground Lv. 2; Raid Power: Ghost Lv. 2; Encounter Power: Fighting Lv. 1 | Preset |
| 31 | Master Herbed-Sausage Sandwich | `herbed_sausage`, `lettuce` | `ketchup`, `mustard`, `bitter_herba_mystica` | Title Power: Ground Lv. 2; Exp. Point Power: Fighting Lv. 2; Raid Power: Normal Lv. 2 | Preset |
| 32 | Curry-and-Rice-Style Sandwich | `rice` | `curry_powder`, `mayonnaise` | Humungo Power: Normal Lv. 1; Encounter Power: Fire Lv. 1; Raid Power: Fighting Lv. 1 | Yes |
| 33 | Great Curry-and-Rice-Style Sandwich | `rice`, `jalapeno` | `curry_powder`, `mayonnaise` | Humungo Power: Grass Lv. 2; Encounter Power: Fighting Lv. 1; Item Drop Power: Normal Lv. 1 | Preset |
| 34 | Ultra Curry-and-Rice-Style Sandwich | `rice`, `jalapeno`, `tomato` | `curry_powder`, `mayonnaise` | Humungo Power: Grass Lv. 2; Encounter Power: Normal Lv. 2; Item Drop Power: Fairy Lv. 1 | Preset |
| 35 | Master Curry-and-Rice-Style Sandwich | `rice`, `jalapeno`, `tomato` | `curry_powder`, `mayonnaise`, `spicy_herba_mystica` | Title Power: Grass Lv. 2; Humungo Power: Fairy Lv. 2; Encounter Power: Normal Lv. 2 | Preset |
| 36 | Dessert Sandwich | `apple` ×2 | `yogurt`, `whipped_cream` | Catching Power: Flying Lv. 1; Item Drop Power: Ice Lv. 1; Egg Power Lv. 1 | Yes |
| 37 | Great Dessert Sandwich | `apple` ×2, `kiwi` | `yogurt`, `whipped_cream` | Catching Power: Flying Lv. 2; Item Drop Power: Ice Lv. 1; Egg Power Lv. 1 | Preset |
| 38 | Ultra Dessert Sandwich | `apple` ×2, `kiwi`, `strawberry` | `yogurt`, `whipped_cream` | Item Drop Power: Flying Lv. 2; Catching Power: Ice Lv. 2; Egg Power Lv. 1 | Preset |
| 39 | Master Dessert Sandwich | `apple` ×2, `kiwi`, `strawberry` | `yogurt`, `whipped_cream`, `sweet_herba_mystica` | Title Power: Flying Lv. 2; Item Drop Power: Poison Lv. 2; Catching Power: Fighting Lv. 2 | Preset |
| 40 | Tropical Sandwich | `klawf_stick`, `avocado` | `marmalade` | Egg Power Lv. 1; Encounter Power: Fighting Lv. 1; Catching Power: Dragon Lv. 1 | Yes |
| 41 | Great Tropical Sandwich | `klawf_stick`, `avocado`, `pineapple` | `marmalade` | Catching Power: Ground Lv. 2; Encounter Power: Dark Lv. 1; Item Drop Power: Water Lv. 1 | Preset |
| 42 | Ultra Tropical Sandwich | `klawf_stick`, `avocado`, `pineapple`, `jalapeno` | `marmalade` | Catching Power: Rock Lv. 2; Item Drop Power: Water Lv. 2; Encounter Power: Ground Lv. 1 | Preset |
| 43 | Master Tropical Sandwich | `klawf_stick`, `avocado`, `pineapple`, `jalapeno` | `marmalade`, `sour_herba_mystica` | Title Power: Rock Lv. 2; Catching Power: Water Lv. 2; Item Drop Power: Ground Lv. 2 | Preset |
| 44 | Avocado Sandwich | `avocado`, `smoked_fillet` | `salt` | Exp. Point Power: Dragon Lv. 1; Encounter Power: Electric Lv. 1; Catching Power: Dark Lv. 1 | Yes |
| 45 | Great Avocado Sandwich | `avocado`, `smoked_fillet`, `tomato` | `salt` | Encounter Power: Dragon Lv. 2; Catching Power: Fairy Lv. 1; Exp. Point Power: Dark Lv. 1 | Preset |
| 46 | Ultra Avocado Sandwich | `avocado`, `smoked_fillet`, `tomato`, `lettuce` | `salt` | Exp. Point Power: Grass Lv. 2; Encounter Power: Dark Lv. 2; Catching Power: Dragon Lv. 1 | Preset |
| 47 | Master Avocado Sandwich | `avocado`, `smoked_fillet`, `tomato`, `lettuce` | `salt`, `salty_herba_mystica` | Title Power: Grass Lv. 2; Exp. Point Power: Dark Lv. 2; Encounter Power: Dragon Lv. 2 | Preset |
| 48 | Noodle Sandwich | `noodles` | `olive_oil`, `ketchup` | Encounter Power: Poison Lv. 1; Raid Power: Rock Lv. 1; Humungo Power: Ground Lv. 1 | Yes |
| 49 | Great Noodle Sandwich | `noodles`, `lettuce` | `olive_oil`, `ketchup` | Encounter Power: Poison Lv. 2; Humungo Power: Rock Lv. 1; Raid Power: Ground Lv. 1 | Preset |
| 50 | Ultra Noodle Sandwich | `noodles`, `lettuce`, `chorizo` | `olive_oil`, `ketchup` | Encounter Power: Poison Lv. 2; Exp. Point Power: Fire Lv. 2; Humungo Power: Electric Lv. 1 | Preset |
| 51 | Master Noodle Sandwich | `noodles`, `lettuce`, `chorizo` | `olive_oil`, `ketchup`, `bitter_herba_mystica` | Title Power: Poison Lv. 2; Exp. Point Power: Electric Lv. 2; Encounter Power: Normal Lv. 2 | Preset |
| 52 | Potato Salad Sandwich | `potato_salad`, `cucumber`, `red_bell_pepper` | `mayonnaise` | Teensy Power: Bug Lv. 1; Encounter Power: Steel Lv. 1; Catching Power: Ghost Lv. 1 | Yes |
| 53 | Great Potato Salad Sandwich | `potato_salad`, `cucumber`, `red_bell_pepper`, `avocado` | `mayonnaise` | Catching Power: Dragon Lv. 2; Encounter Power: Ghost Lv. 1; Humungo Power: Bug Lv. 1 | Preset |
| 54 | Ultra Potato Salad Sandwich | `potato_salad`, `cucumber`, `red_bell_pepper`, `avocado`, `red_onion` | `mayonnaise` | Catching Power: Ghost Lv. 2; Encounter Power: Bug Lv. 2; Humungo Power: Dragon Lv. 1 | Preset |
| 55 | Master Potato Salad Sandwich | `potato_salad`, `cucumber`, `red_bell_pepper`, `avocado`, `red_onion` | `mayonnaise`, `sweet_herba_mystica` | Title Power: Ghost Lv. 2; Catching Power: Dragon Lv. 2; Encounter Power: Normal Lv. 2 | Preset |
| 56 | Zesty Sandwich | `jalapeno`, `onion`, `herbed_sausage` | `chili_sauce` | Humungo Power: Psychic Lv. 1; Exp. Point Power: Fighting Lv. 1; Encounter Power: Water Lv. 1 | Yes |
| 57 | Great Zesty Sandwich | `jalapeno`, `onion`, `herbed_sausage`, `green_bell_pepper` | `chili_sauce` | Humungo Power: Psychic Lv. 2; Encounter Power: Fighting Lv. 1; Exp. Point Power: Water Lv. 1 | Preset |
| 58 | Ultra Zesty Sandwich | `jalapeno`, `onion`, `herbed_sausage`, `green_bell_pepper`, `watercress` | `chili_sauce` | Humungo Power: Psychic Lv. 2; Encounter Power: Ground Lv. 2; Exp. Point Power: Fighting Lv. 1 | Preset |
| 59 | Master Zesty Sandwich | `jalapeno`, `onion`, `herbed_sausage`, `green_bell_pepper`, `watercress` | `chili_sauce`, `sour_herba_mystica` | Title Power: Psychic Lv. 2; Teensy Power: Fighting Lv. 2; Encounter Power: Normal Lv. 2 | Preset |
| 60 | Egg Sandwich | `egg`, `cucumber` | `salt`, `mayonnaise` | Encounter Power: Flying Lv. 1; Exp. Point Power: Steel Lv. 1; Raid Power: Rock Lv. 1 | Yes |
| 61 | Great Egg Sandwich | `egg`, `cucumber`, `red_onion` | `salt`, `mayonnaise` | Encounter Power: Flying Lv. 2; Exp. Point Power: Steel Lv. 1; Raid Power: Rock Lv. 1 | Preset |
| 62 | Ultra Egg Sandwich | `egg`, `cucumber`, `red_onion`, `cheese` | `salt`, `mayonnaise` | Encounter Power: Flying Lv. 2; Exp. Point Power: Steel Lv. 2; Raid Power: Rock Lv. 1 | Preset |
| 63 | Master Egg Sandwich | `egg`, `cucumber`, `red_onion`, `cheese` | `salt`, `mayonnaise`, `salty_herba_mystica` | Title Power: Flying Lv. 2; Encounter Power: Rock Lv. 2; Exp. Point Power: Normal Lv. 2 | Preset |
| 64 | Classic Bocadillo | `prosciutto`, `cheese`, `potato_tortilla` | `olive_oil` | Encounter Power: Ghost Lv. 1; Catching Power: Grass Lv. 1; Item Drop Power: Fire Lv. 1 | Yes |
| 65 | Great Classic Bocadillo | `prosciutto`, `cheese`, `potato_tortilla` | `olive_oil`, `curry_powder` | Humungo Power: Ghost Lv. 2; Catching Power: Grass Lv. 1; Encounter Power: Fire Lv. 1 | Preset |
| 66 | Ultra Classic Bocadillo | `prosciutto`, `cheese`, `potato_tortilla`, `avocado` | `olive_oil`, `curry_powder` | Humungo Power: Dragon Lv. 2; Catching Power: Fire Lv. 2; Encounter Power: Ghost Lv. 1 | Preset |
| 67 | Master Classic Bocadillo | `prosciutto`, `cheese`, `potato_tortilla`, `avocado` | `olive_oil`, `curry_powder`, `bitter_herba_mystica` | Title Power: Dragon Lv. 2; Item Drop Power: Ghost Lv. 2; Catching Power: Normal Lv. 2 | Preset |
| 68 | Refreshing Sandwich | `cherry_tomato`, `avocado` | `marmalade`, `salt` | Catching Power: Bug Lv. 1; Encounter Power: Fighting Lv. 1; Raid Power: Dragon Lv. 1 | Yes |
| 69 | Great Refreshing Sandwich | `cherry_tomato`, `avocado`, `kiwi` | `marmalade`, `salt` | Catching Power: Dragon Lv. 2; Encounter Power: Fire Lv. 1; Item Drop Power: Poison Lv. 1 | Preset |
| 70 | Ultra Refreshing Sandwich | `cherry_tomato`, `avocado`, `kiwi`, `pickle` | `marmalade`, `salt` | Catching Power: Dragon Lv. 2; Encounter Power: Fighting Lv. 2; Item Drop Power: Poison Lv. 1 | Preset |
| 71 | Master Refreshing Sandwich | `cherry_tomato`, `avocado`, `kiwi`, `pickle` | `marmalade`, `salt`, `spicy_herba_mystica` | Title Power: Dragon Lv. 2; Humungo Power: Poison Lv. 2; Encounter Power: Normal Lv. 2 | Preset |
| 72 | BLT Sandwich | `bacon`, `lettuce`, `tomato` | `mayonnaise`, `mustard` | Teensy Power: Rock Lv. 1; Encounter Power: Fairy Lv. 1; Catching Power: Grass Lv. 1 | Yes |
| 73 | Great BLT Sandwich | `bacon`, `lettuce`, `tomato`, `basil` | `mayonnaise`, `mustard` | Teensy Power: Grass Lv. 2; Encounter Power: Rock Lv. 1; Raid Power: Fairy Lv. 1 | Preset |
| 74 | Ultra BLT Sandwich | `bacon`, `lettuce`, `tomato`, `basil`, `cheese` | `mayonnaise`, `mustard` | Teensy Power: Grass Lv. 2; Encounter Power: Rock Lv. 2; Catching Power: Fairy Lv. 1 | Preset |
| 75 | Master BLT Sandwich | `bacon`, `lettuce`, `tomato`, `basil`, `cheese` | `mayonnaise`, `mustard`, `sweet_herba_mystica` | Title Power: Grass Lv. 2; Catching Power: Fairy Lv. 2; Encounter Power: Normal Lv. 2 | Preset |
| 76 | Fried Fillet Sandwich | `fried_fillet`, `potato_salad` | `mayonnaise`, `ketchup` | Teensy Power: Bug Lv. 1; Raid Power: Dark Lv. 1; Exp. Point Power: Steel Lv. 1 | Yes |
| 77 | Great Fried Fillet Sandwich | `fried_fillet`, `potato_salad`, `lettuce` | `mayonnaise`, `ketchup` | Teensy Power: Bug Lv. 2; Raid Power: Dark Lv. 1; Catching Power: Steel Lv. 1 | Preset |
| 78 | Ultra Fried Fillet Sandwich | `fried_fillet`, `potato_salad`, `lettuce` | `mayonnaise`, `ketchup`, `horseradish` | Teensy Power: Bug Lv. 2; Raid Power: Dark Lv. 2; Encounter Power: Steel Lv. 1 | Preset |
| 79 | Master Fried Fillet Sandwich | `fried_fillet`, `potato_salad`, `lettuce` | `mayonnaise`, `ketchup`, `horseradish`, `spicy_herba_mystica` | Title Power: Bug Lv. 2; Humungo Power: Steel Lv. 2; Raid Power: Normal Lv. 2 | Preset |
| 80 | Ham Sandwich | `pickle`, `ham` | `mayonnaise`, `mustard` | Teensy Power: Fighting Lv. 1; Encounter Power: Normal Lv. 1; Raid Power: Ground Lv. 1 | Yes |
| 81 | Great Ham Sandwich | `pickle`, `ham`, `prosciutto` | `mayonnaise`, `mustard` | Encounter Power: Fighting Lv. 2; Catching Power: Flying Lv. 1; Raid Power: Ground Lv. 1 | Preset |
| 82 | Ultra Ham Sandwich | `pickle`, `ham`, `prosciutto`, `jalapeno` | `mayonnaise`, `mustard` | Teensy Power: Rock Lv. 2; Encounter Power: Fairy Lv. 2; Catching Power: Grass Lv. 1 | Preset |
| 83 | Master Ham Sandwich | `pickle`, `ham`, `prosciutto`, `jalapeno` | `mayonnaise`, `mustard`, `salty_herba_mystica` | Title Power: Rock Lv. 2; Encounter Power: Fairy Lv. 2; Catching Power: Grass Lv. 2 | Preset |
| 84 | Cheese Sandwich | `cheese` | `cream_cheese`, `pepper`, `salt` | Encounter Power: Bug Lv. 1; Raid Power: Water Lv. 1; Exp. Point Power: Steel Lv. 1 | Yes |
| 85 | Great Cheese Sandwich | `cheese`, `avocado` | `cream_cheese`, `pepper`, `salt` | Encounter Power: Dragon Lv. 2; Raid Power: Steel Lv. 1; Exp. Point Power: Bug Lv. 1 | Preset |
| 86 | Ultra Cheese Sandwich | `cheese`, `avocado`, `basil` | `cream_cheese`, `pepper`, `salt` | Exp. Point Power: Dragon Lv. 2; Raid Power: Electric Lv. 2; Catching Power: Water Lv. 1 | Preset |
| 87 | Master Cheese Sandwich | `cheese`, `avocado`, `basil` | `cream_cheese`, `pepper`, `salt`, `salty_herba_mystica` | Title Power: Dragon Lv. 2; Exp. Point Power: Electric Lv. 2; Raid Power: Water Lv. 2 | Preset |
| 88 | Hamburger Patty Sandwich | `hamburger`, `onion` | `vinegar`, `pepper` | Humungo Power: Psychic Lv. 1; Encounter Power: Dragon Lv. 1; Catching Power: Steel Lv. 1 | Yes |
| 89 | Great Hamburger Patty Sandwich | `hamburger`, `onion` | `vinegar`, `pepper`, `horseradish` | Humungo Power: Psychic Lv. 2; Encounter Power: Dragon Lv. 1; Catching Power: Steel Lv. 1 | Preset |
| 90 | Ultra Hamburger Patty Sandwich | `hamburger`, `onion`, `watercress` | `vinegar`, `pepper`, `horseradish` | Humungo Power: Psychic Lv. 2; Encounter Power: Dragon Lv. 2; Catching Power: Steel Lv. 1 | Preset |
| 91 | Master Hamburger Patty Sandwich | `hamburger`, `onion`, `watercress` | `vinegar`, `pepper`, `horseradish`, `sweet_herba_mystica` | Title Power: Psychic Lv. 2; Raid Power: Dragon Lv. 2; Encounter Power: Steel Lv. 2 | Preset |
| 92 | Smoky Sandwich | `smoked_fillet`, `watercress` | `vinegar`, `pepper`, `salt` | Exp. Point Power: Dark Lv. 1; Raid Power: Dragon Lv. 1; Encounter Power: Psychic Lv. 1 | Yes |
| 93 | Great Smoky Sandwich | `smoked_fillet`, `watercress`, `red_onion` | `vinegar`, `pepper`, `salt` | Exp. Point Power: Ghost Lv. 2; Raid Power: Psychic Lv. 1; Encounter Power: Dark Lv. 1 | Preset |
| 94 | Ultra Smoky Sandwich | `smoked_fillet`, `watercress`, `red_onion`, `basil` | `vinegar`, `pepper`, `salt` | Exp. Point Power: Dark Lv. 2; Raid Power: Psychic Lv. 2; Encounter Power: Ghost Lv. 1 | Preset |
| 95 | Master Smoky Sandwich | `smoked_fillet`, `watercress`, `red_onion`, `basil` | `vinegar`, `pepper`, `salt`, `salty_herba_mystica` | Title Power: Dark Lv. 2; Exp. Point Power: Psychic Lv. 2; Raid Power: Ghost Lv. 2 | Preset |
| 96 | Fruit Sandwich | `banana`, `apple`, `pineapple`, `kiwi` | `whipped_cream` | Item Drop Power: Normal Lv. 1; Catching Power: Ground Lv. 1; Egg Power Lv. 1 | Yes |
| 97 | Great Fruit Sandwich | `banana`, `apple`, `pineapple`, `kiwi` | `whipped_cream`, `marmalade` | Item Drop Power: Normal Lv. 2; Catching Power: Poison Lv. 1; Egg Power Lv. 1 | Preset |
| 98 | Ultra Fruit Sandwich | `banana`, `apple`, `pineapple`, `kiwi` | `whipped_cream`, `marmalade`, `yogurt` | Item Drop Power: Normal Lv. 2; Catching Power: Poison Lv. 2; Egg Power Lv. 1 | Preset |
| 99 | Master Fruit Sandwich | `banana`, `apple`, `pineapple`, `kiwi` | `whipped_cream`, `marmalade`, `yogurt`, `sweet_herba_mystica` | Title Power: Normal Lv. 2; Item Drop Power: Poison Lv. 2; Catching Power: Flying Lv. 2 | Preset |
| 100 | Variety Sandwich | `prosciutto`, `cherry_tomato`, `smoked_fillet` | `salt`, `vinegar` | Teensy Power: Flying Lv. 1; Encounter Power: Dark Lv. 1; Catching Power: Bug Lv. 1 | Yes |
| 101 | Great Variety Sandwich | `prosciutto`, `cherry_tomato`, `smoked_fillet`, `potato_salad` | `salt`, `vinegar` | Teensy Power: Bug Lv. 2; Encounter Power: Dragon Lv. 1; Catching Power: Dark Lv. 1 | Preset |
| 102 | Ultra Variety Sandwich | `prosciutto`, `cherry_tomato`, `smoked_fillet`, `potato_salad`, `hamburger` | `salt`, `vinegar` | Encounter Power: Bug Lv. 2; Catching Power: Dark Lv. 2; Humungo Power: Steel Lv. 1 | Preset |
| 103 | Master Variety Sandwich | `prosciutto`, `cherry_tomato`, `smoked_fillet`, `potato_salad`, `hamburger` | `salt`, `vinegar`, `bitter_herba_mystica` | Title Power: Bug Lv. 2; Exp. Point Power: Steel Lv. 2; Encounter Power: Normal Lv. 2 | Preset |
| 104 | Klawf Claw Sandwich | `klawf_stick`, `tomato`, `lettuce` | `salt`, `olive_oil` | Encounter Power: Grass Lv. 1; Catching Power: Fairy Lv. 1; Item Drop Power: Ice Lv. 1 | Yes |
| 105 | Great Klawf Claw Sandwich | `klawf_stick`, `tomato`, `lettuce` | `salt`, `olive_oil`, `wasabi` | Encounter Power: Grass Lv. 2; Catching Power: Fairy Lv. 1; Item Drop Power: Ice Lv. 1 | Preset |
| 106 | Ultra Klawf Claw Sandwich | `klawf_stick`, `tomato`, `lettuce`, `yellow_bell_pepper` | `salt`, `olive_oil`, `wasabi` | Encounter Power: Grass Lv. 2; Catching Power: Ice Lv. 2; Item Drop Power: Electric Lv. 1 | Preset |
| 107 | Master Klawf Claw Sandwich | `klawf_stick`, `tomato`, `lettuce`, `yellow_bell_pepper` | `salt`, `olive_oil`, `wasabi`, `spicy_herba_mystica` | Title Power: Grass Lv. 2; Humungo Power: Ice Lv. 2; Encounter Power: Electric Lv. 2 | Preset |
| 108 | Sweet Sandwich | `banana`, `apple`, `cheese` | `whipped_cream`, `butter` | Egg Power Lv. 1; Item Drop Power: Bug Lv. 1; Raid Power: Flying Lv. 1 | Yes |
| 109 | Great Sweet Sandwich | `banana`, `apple`, `cheese` | `whipped_cream`, `butter`, `salt` | Egg Power Lv. 2; Item Drop Power: Bug Lv. 1; Raid Power: Flying Lv. 1 | Preset |
| 110 | Ultra Sweet Sandwich | `banana`, `apple`, `cheese`, `basil` | `whipped_cream`, `butter`, `salt` | Egg Power Lv. 2; Item Drop Power: Flying Lv. 2; Raid Power: Normal Lv. 1 | Preset |
| 111 | Master Sweet Sandwich | `banana`, `apple`, `cheese`, `basil` | `whipped_cream`, `butter`, `salt`, `sour_herba_mystica` | Title Power: Electric Lv. 2; Catching Power: Normal Lv. 2; Item Drop Power: Fighting Lv. 2 | Preset |
| 112 | Vegetable Sandwich | `green_bell_pepper`, `cherry_tomato`, `cucumber` | `salt`, `olive_oil`, `vinegar` | Teensy Power: Poison Lv. 1; Encounter Power: Water Lv. 1; Catching Power: Bug Lv. 1 | Yes |
| 113 | Great Vegetable Sandwich | `green_bell_pepper`, `cherry_tomato`, `cucumber`, `red_onion` | `salt`, `olive_oil`, `vinegar` | Encounter Power: Ghost Lv. 2; Teensy Power: Bug Lv. 1; Catching Power: Poison Lv. 1 | Preset |
| 114 | Ultra Vegetable Sandwich | `green_bell_pepper`, `cherry_tomato`, `cucumber`, `red_onion`, `watercress` | `salt`, `olive_oil`, `vinegar` | Encounter Power: Ghost Lv. 2; Teensy Power: Bug Lv. 2; Catching Power: Poison Lv. 1 | Preset |
| 115 | Master Vegetable Sandwich | `green_bell_pepper`, `cherry_tomato`, `cucumber`, `red_onion`, `watercress` | `salt`, `olive_oil`, `vinegar`, `salty_herba_mystica` | Title Power: Ghost Lv. 2; Encounter Power: Bug Lv. 2; Catching Power: Poison Lv. 2 | Preset |
| 116 | Hefty Sandwich | `potato_tortilla`, `fried_fillet`, `prosciutto`, `potato_salad` | `salt`, `peanut_butter` | Encounter Power: Steel Lv. 1; Raid Power: Ghost Lv. 1; Catching Power: Bug Lv. 1 | Yes |
| 117 | Great Hefty Sandwich | `potato_tortilla`, `fried_fillet`, `prosciutto`, `potato_salad`, `herbed_sausage` | `salt`, `peanut_butter` | Encounter Power: Ghost Lv. 2; Raid Power: Psychic Lv. 1; Catching Power: Dark Lv. 1 | Preset |
| 118 | Ultra Hefty Sandwich | `potato_tortilla`, `fried_fillet`, `prosciutto`, `potato_salad`, `herbed_sausage`, `hamburger` | `salt`, `peanut_butter` | Encounter Power: Ghost Lv. 2; Catching Power: Steel Lv. 2; Raid Power: Dark Lv. 1 | Preset |
| 119 | Master Hefty Sandwich | `potato_tortilla`, `fried_fillet`, `prosciutto`, `potato_salad`, `herbed_sausage`, `hamburger` | `salt`, `peanut_butter`, `sour_herba_mystica` | Title Power: Ghost Lv. 2; Teensy Power: Dark Lv. 2; Catching Power: Normal Lv. 2 | Preset |
| 120 | Five-Alarm Sandwich | `chorizo`, `onion`, `green_bell_pepper` | `mustard`, `chili_sauce`, `pepper` | Humungo Power: Poison Lv. 1; Exp. Point Power: Normal Lv. 1; Raid Power: Dragon Lv. 1 | Yes |
| 121 | Great Five-Alarm Sandwich | `chorizo`, `onion`, `green_bell_pepper`, `basil` | `mustard`, `chili_sauce`, `pepper` | Humungo Power: Poison Lv. 2; Raid Power: Fire Lv. 1; Exp. Point Power: Dragon Lv. 1 | Preset |
| 122 | Ultra Five-Alarm Sandwich | `chorizo`, `onion`, `green_bell_pepper`, `basil`, `jalapeno` | `mustard`, `chili_sauce`, `pepper` | Humungo Power: Poison Lv. 2; Raid Power: Fire Lv. 2; Exp. Point Power: Dragon Lv. 1 | Preset |
| 123 | Master Five-Alarm Sandwich | `chorizo`, `onion`, `green_bell_pepper`, `basil`, `jalapeno` | `mustard`, `chili_sauce`, `pepper`, `spicy_herba_mystica` | Title Power: Poison Lv. 2; Humungo Power: Dragon Lv. 2; Raid Power: Normal Lv. 2 | Preset |
| 124 | Nouveau Veggie Sandwich | `watercress`, `yellow_bell_pepper`, `onion`, `tomato` | `olive_oil`, `wasabi` | Item Drop Power: Electric Lv. 1; Encounter Power: Fairy Lv. 1; Catching Power: Psychic Lv. 1 | Yes |
| 125 | Great Nouveau Veggie Sandwich | `watercress`, `yellow_bell_pepper`, `onion`, `tomato`, `cucumber` | `olive_oil`, `wasabi` | Item Drop Power: Electric Lv. 2; Encounter Power: Fairy Lv. 1; Catching Power: Psychic Lv. 1 | Preset |
| 126 | Ultra Nouveau Veggie Sandwich | `watercress`, `yellow_bell_pepper`, `onion`, `tomato`, `cucumber` | `olive_oil`, `wasabi`, `mayonnaise` | Teensy Power: Electric Lv. 2; Encounter Power: Fairy Lv. 2; Catching Power: Psychic Lv. 1 | Preset |
| 127 | Master Nouveau Veggie Sandwich | `watercress`, `yellow_bell_pepper`, `onion`, `tomato`, `cucumber` | `olive_oil`, `wasabi`, `mayonnaise`, `sweet_herba_mystica` | Title Power: Electric Lv. 2; Catching Power: Fairy Lv. 2; Encounter Power: Psychic Lv. 2 | Preset |
| 128 | Spicy-Sweet Sandwich | `hamburger`, `tomato`, `kiwi`, `pineapple` | `butter`, `horseradish` | Catching Power: Poison Lv. 1; Encounter Power: Fire Lv. 1; Item Drop Power: Ground Lv. 1 | Yes |
| 129 | Great Spicy-Sweet Sandwich | `hamburger`, `tomato`, `kiwi`, `pineapple`, `avocado` | `butter`, `horseradish` | Catching Power: Dragon Lv. 2; Encounter Power: Ground Lv. 1; Item Drop Power: Poison Lv. 1 | Preset |
| 130 | Ultra Spicy-Sweet Sandwich | `hamburger`, `tomato`, `kiwi`, `pineapple`, `avocado`, `cheese` | `butter`, `horseradish` | Catching Power: Dragon Lv. 2; Encounter Power: Ground Lv. 2; Item Drop Power: Poison Lv. 1 | Preset |
| 131 | Master Spicy-Sweet Sandwich | `hamburger`, `tomato`, `kiwi`, `pineapple`, `avocado`, `cheese` | `butter`, `horseradish`, `bitter_herba_mystica` | Title Power: Dragon Lv. 2; Item Drop Power: Poison Lv. 2; Encounter Power: Normal Lv. 2 | Preset |
| 132 | Decadent Sandwich | `smoked_fillet`, `klawf_stick`, `watercress`, `basil` | `vinegar`, `olive_oil`, `salt` | Exp. Point Power: Ice Lv. 1; Raid Power: Psychic Lv. 1; Encounter Power: Dark Lv. 1 | Yes |
| 133 | Great Decadent Sandwich | `smoked_fillet`, `klawf_stick`, `watercress`, `basil`, `tofu` | `vinegar`, `olive_oil`, `salt` | Exp. Point Power: Ice Lv. 2; Encounter Power: Normal Lv. 1; Catching Power: Dark Lv. 1 | Preset |
| 134 | Ultra Decadent Sandwich | `smoked_fillet`, `klawf_stick`, `watercress`, `basil`, `tofu`, `red_onion` | `vinegar`, `olive_oil`, `salt` | Exp. Point Power: Ghost Lv. 2; Encounter Power: Dark Lv. 2; Catching Power: Ice Lv. 1 | Preset |
| 135 | Master Decadent Sandwich | `smoked_fillet`, `klawf_stick`, `watercress`, `basil`, `tofu`, `red_onion` | `vinegar`, `olive_oil`, `salt`, `spicy_herba_mystica` | Title Power: Ghost Lv. 2; Humungo Power: Dark Lv. 2; Encounter Power: Ice Lv. 2 | Preset |
| 136 | Tofu Sandwich | `tofu` ×2, `rice`, `lettuce`, `avocado` | `wasabi`, `salt` | Encounter Power: Normal Lv. 1; Egg Power Lv. 1; Catching Power: Grass Lv. 1 | Yes |
| 137 | Great Tofu Sandwich | `tofu` ×2, `rice`, `lettuce`, `avocado` | `wasabi`, `salt`, `horseradish` | Encounter Power: Normal Lv. 2; Raid Power: Fighting Lv. 1; Catching Power: Grass Lv. 1 | Preset |
| 138 | Ultra Tofu Sandwich | `tofu` ×2, `rice`, `lettuce`, `avocado`, `watercress` | `wasabi`, `salt`, `horseradish` | Raid Power: Normal Lv. 2; Encounter Power: Fighting Lv. 2; Catching Power: Grass Lv. 1 | Preset |
| 139 | Master Tofu Sandwich | `tofu` ×2, `rice`, `lettuce`, `avocado`, `watercress` | `wasabi`, `salt`, `horseradish`, `salty_herba_mystica` | Title Power: Normal Lv. 2; Encounter Power: Grass Lv. 2; Catching Power: Fighting Lv. 2 | Preset |
| 140 | Curry-and-Noodle Sandwich | `noodles`, `red_bell_pepper`, `bacon`, `yellow_bell_pepper` | `olive_oil`, `salt`, `curry_powder` | Exp. Point Power: Electric Lv. 1; Encounter Power: Psychic Lv. 1; Catching Power: Rock Lv. 1 | Yes |
| 141 | Great Curry-and-Noodle Sandwich | `noodles`, `red_bell_pepper`, `bacon`, `yellow_bell_pepper`, `jalapeno` | `olive_oil`, `salt`, `curry_powder` | Item Drop Power: Rock Lv. 2; Encounter Power: Psychic Lv. 1; Catching Power: Electric Lv. 1 | Preset |
| 142 | Ultra Curry-and-Noodle Sandwich | `noodles`, `red_bell_pepper`, `bacon`, `yellow_bell_pepper`, `jalapeno`, `egg` | `olive_oil`, `salt`, `curry_powder` | Exp. Point Power: Rock Lv. 2; Encounter Power: Grass Lv. 2; Catching Power: Ice Lv. 1 | Preset |
| 143 | Master Curry-and-Noodle Sandwich | `noodles`, `red_bell_pepper`, `bacon`, `yellow_bell_pepper`, `jalapeno`, `egg` | `olive_oil`, `salt`, `curry_powder`, `sweet_herba_mystica` | Title Power: Rock Lv. 2; Egg Power Lv. 2; Encounter Power: Normal Lv. 2 | Preset |
| 144 | Tower Sandwich | `hamburger`, `noodles`, `potato_salad`, `rice` | `olive_oil`, `salt`, `curry_powder` | Exp. Point Power: Steel Lv. 1; Encounter Power: Fire Lv. 1; Humungo Power: Ghost Lv. 1 | Yes |
| 145 | Great Tower Sandwich | `hamburger`, `noodles`, `potato_salad`, `rice`, `klawf_stick` | `olive_oil`, `salt`, `curry_powder` | Exp. Point Power: Steel Lv. 2; Encounter Power: Ghost Lv. 1; Humungo Power: Ice Lv. 1 | Preset |
| 146 | Ultra Tower Sandwich | `hamburger`, `noodles`, `potato_salad`, `rice`, `klawf_stick`, `tofu` | `olive_oil`, `salt`, `curry_powder` | Encounter Power: Steel Lv. 2; Humungo Power: Ice Lv. 2; Catching Power: Normal Lv. 1 | Preset |
| 147 | Master Tower Sandwich | `hamburger`, `noodles`, `potato_salad`, `rice`, `klawf_stick`, `tofu` | `olive_oil`, `salt`, `curry_powder`, `bitter_herba_mystica` | Title Power: Steel Lv. 2; Encounter Power: Normal Lv. 2; Exp. Point Power: Fighting Lv. 2 | Preset |
| 148 | Sushi Sandwich | `rice`, `smoked_fillet` ×2, `klawf_stick` | `salt`, `vinegar`, `wasabi` | Encounter Power: Dark Lv. 1; Catching Power: Fighting Lv. 1; Humungo Power: Normal Lv. 1 | Yes |
| 149 | Great Sushi Sandwich | `rice`, `smoked_fillet` ×2, `klawf_stick`, `watercress` | `salt`, `vinegar`, `wasabi` | Exp. Point Power: Dark Lv. 2; Encounter Power: Fighting Lv. 1; Catching Power: Normal Lv. 1 | Preset |
| 150 | Ultra Sushi Sandwich | `rice`, `smoked_fillet` ×2, `klawf_stick` ×2, `watercress` | `salt`, `vinegar`, `wasabi` | Encounter Power: Ice Lv. 2; Catching Power: Normal Lv. 2; Humungo Power: Dark Lv. 1 | Preset |
| 151 | Master Sushi Sandwich | `rice`, `smoked_fillet` ×2, `klawf_stick` ×2, `watercress` | `salt`, `vinegar`, `wasabi`, `sour_herba_mystica` | Title Power: Ice Lv. 2; Teensy Power: Dark Lv. 2; Encounter Power: Normal Lv. 2 | Preset |

## 7. Clean Datapack JSON Generation Strategy

To keep WTMI license-clean and 100% datapack-driven (per `AGENTS.md` and `docs/MECHANICS_REQUIREMENTS.md`):
1. **Ingredients & Condiments**: Generate `data/wtmi/wtmi/ingredients/*.json` (35 files) and `data/wtmi/wtmi/condiments/*.json` (23 files, including `yogurt`) from the verified factual tables in Section 3.
2. **151 Fixed Recipes**: Generate `data/wtmi/wtmi/recipes/recipe_001_jambon_beurre.json` … `recipe_151_master_sushi_sandwich.json` (151 files, or grouped catalog with override/disable support) storing `recipe_number` (1–151), stable ID, translation key, filling list with counts, condiment list with counts, and fixed `effects` array.
3. **Calculator Tables**: Store `DELICIOUSNESS_TYPE_BONUS` (`[-500, 0, 20, 100]`), `SKILL_LEVEL_POINT_TABLE` (`[1, 200, 400]`), `flavor_combo_bonus` (`+100`), `herba_bonuses` (`+10000` / `+20000`), and `overfill_limits` (`13/13/19/25`) in a reloadable datapack JSON (`data/wtmi/wtmi/calculator_rules.json`) so server operators can customize rules while keeping the verified SV profile as default.
4. **Unit Tests**: Encode all 25 reference test cases (Section 5) plus a full 151-recipe catalog completeness test (checking #1–#151 with zero gaps, zero duplicates, all item IDs resolved, and repeated fillings preserved) in `common` JUnit tests.

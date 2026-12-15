# Pokémon Scarlet & Violet Meal Powers & Optional Cobblemon Addon Research

Stand: 15.12.2026  
Referenz-Spielversion: **Pokémon Scarlet & Violet (Generation IX, Patch 1.2.0+ / The Hidden Treasure of Area Zero)**  
Ziel-Mod-Linie (primär): **Cobblemon 1.8.x / Minecraft 1.21.1 (Fabric & NeoForge)**

Dieses Dokument fasst die belegten Originalmechaniken aller 10 Meal Powers aus Pokémon Scarlet & Violet, die Lebenszyklusregeln aktiver Mahlzeiten sowie die Prüfung optionaler Cobblemon-1.21.1-Addons für Raid Power und Egg Power zusammen.

---

## 1. Übersicht der 10 Scarlet/Violet Meal Powers

| Power | Typbezogen | Lv. 1 | Lv. 2 | Lv. 3 | Betroffener Auslöser (SV) |
| --- | --- | --- | --- | --- | --- |
| **Encounter Power** | Ja | 50 % Typ-Erzwingung | 75 % Typ-Erzwingung | 100 % Typ-Erzwingung | Wilde Overworld-Spawns |
| **Catching Power** | Ja | ×1,1 Fangrate | ×1,25 Fangrate | ×2,0 Fangrate | Fangversuch gegen wilde Pokémon |
| **Exp. Point Power** | Ja | ×1,1 EP | ×1,3 EP | ×1,5 EP | Besiegen/Fangen von Pokémon des Zieltyps |
| **Item Drop Power** | Ja | +25 % Chance auf +1 Drop | +50 % Chance auf +1 Drop | +100 % Chance auf +1 Drop | Besiegen/Fangen wilder Pokémon des Zieltyps |
| **Sparkling Power** | Ja | +1 Shiny-Roll (2 gesamt) | +2 Shiny-Rolls (3 gesamt) | +3 Shiny-Rolls (4 gesamt) | Wilde Overworld-Spawns |
| **Humungo Power** | Ja | Scale 128–255 (uniform) | Scale 160–255 (uniform) | Scale 192–255 (uniform) | Wilde Overworld-Spawns |
| **Teensy Power** | Ja | Scale 0–127 (uniform) | Scale 0–95 (uniform) | Scale 0–63 (uniform) | Wilde Overworld-Spawns |
| **Title Power** | Ja | +1 Mark-Roll (2 gesamt) | +2 Mark-Rolls (3 gesamt) | +3 Mark-Rolls (4 gesamt) | Wilde Overworld-Spawns |
| **Egg Power** | **Nein** | ~×5 Eier / ×1,25 Schlupf (80 % Zeit) | ~×7 Eier / ×1,50 Schlupf (66,7 % Zeit) | ~×10 Eier / ×2,00 Schlupf (50 % Zeit) | Picknickkorb & Ei-Zyklen |
| **Raid Power** | Ja (Tera-Typ) | +1 Belohnungs-Slot | +2 Belohnungs-Slots | +3 Belohnungs-Slots | Sieg in Tera-Raid-Kämpfen |

---

## 2. Detaillierte Originalmechaniken je Power

### 2.1 Encounter Power

- **Quellen:** [Bulbapedia: Sandwich#Encounter Power](https://bulbapedia.bulbagarden.net/wiki/Sandwich#Encounter_Power), [Serebii: Sandwiches](https://www.serebii.net/scarletviolet/sandwich.shtml), Datamine-Referenzen Anubis/`@Sibuna_Switch` (`1640102649897922561`, `1639063140334723095`).
- **Exakte Wirkung:** Bei jedem wilden Spawn-Versuch würfelt das Spiel eine Typ-Erzwingung:
  - **Lv. 1:** 50 % Chance, einen Kandidaten des Zieltyps zu erzwingen.
  - **Lv. 2:** 75 % Chance, einen Kandidaten des Zieltyps zu erzwingen.
  - **Lv. 3:** 100 % Chance, einen Kandidaten des Zieltyps zu erzwingen.
- **Typprüfung (Dualtypen & Formen):** Ein Kandidat passt, wenn sein **Primär- oder Sekundärtyp** dem Power-Typ entspricht. Maßgeblich sind die Typen der **konkreten Form** (z. B. Regionalformen wie Alola-/Galar-/Hisui-/Paldea-Formen), nicht pauschal die Basisart.
- **„Sofern möglich“ & Fallback:**
  - Die Erzwingung filtert ausschließlich die **im aktuellen Kontext bereits gültigen Spawn-Kandidaten** (Biom, Tageszeit, Dimension, Positionstyp/Bucket). Es werden niemals unzulässige Arten neu erzeugt.
  - Unter den passenden Kandidaten bleiben deren **relative Gewichte** erhalten.
  - **Kein Zieltyp-Kandidat vorhanden:** Wenn in der aktuellen Spawn-Tabelle kein gültiger Kandidat dem Zieltyp entspricht, schlägt die Erzwingung fehl und das Spiel fällt auf die normale, ungefilterte Spawn-Auswahl zurück (kein Spawn-Stillstand).
  - **Konsequenz für Lv. 1 und Lv. 2:** Schlägt der 50-%- bzw. 75-%-Wurf fehl, wählt das Spiel aus der vollständigen normalen Tabelle — diese enthält den Zieltyp oft ebenfalls. Die reale Gesamtquote des Zieltyps liegt daher bei Lv. 1/2 typischerweise *über* 50 % bzw. 75 %.
  - **Konsequenz für Lv. 3:** Sobald mindestens ein gültiger Zieltyp-Kandidat existiert, haben typfremde Kandidaten **0 % Auswahlchance** (ein großer Gewichtsmultiplikator genügt nicht).
- **Ausnahmen in SV:** Betrifft keine festen/statischen Spawns (z. B. feste Overworld-Symbole, Wild Tera Pokémon, Titanen) und verändert keinen Mass-Outbreak-Pool selbst.

---

### 2.2 Catching Power

- **Quellen:** [Bulbapedia: Catch rate#Pokémon Scarlet and Violet](https://bulbapedia.bulbagarden.net/wiki/Catch_rate#Pok%C3%A9mon_Scarlet_and_Violet), [Bulbapedia: Sandwich#Catching Power](https://bulbapedia.bulbagarden.net/wiki/Sandwich#Catching_Power), [Serebii](https://www.serebii.net/scarletviolet/sandwich.shtml), Datamine `@Sibuna_Switch` (`1610341810655608833`, `1640096177826807811`).
- **Exakte Formel (Gen IX SV):**
  $$a = \left\lfloor \frac{3 \cdot HP_{\max} - 2 \cdot HP_{\text{cur}}}{3 \cdot HP_{\max}} \cdot 4096 \cdot \text{darkGrass} \cdot \text{rate}_{\text{mod}} \cdot \text{bonus}_{\text{ball}} \cdot \text{badgePenalty} \right\rfloor \cdot \text{bonus}_{\text{level}} \cdot \text{bonus}_{\text{status}} \cdot \text{bonus}_{\text{misc}}$$
- **Multiplikator (`bonus_misc`):**
  - **Lv. 1:** `×1.1`
  - **Lv. 2:** `×1.25`
  - **Lv. 3:** `×2.0`
  - *(Abgrenzung: Nicht mit Pokémon Legends: Z-A verwechseln, wo Donut-Catching-Power +10/+20/+30 addiert.)*
- **Zuständigkeit & Typprüfung:** Geprüft wird der aktive Buff des **werfenden Spielers** gegen **Primär- oder Sekundärtyp des Ziel-Pokémon**.
- **Kombination & Ausnahmen:** Multipliziert sich mit Pokéball-Bonus, Status-Bonus, HP-Faktor und Back-Strike (`×2`). In SV ist `bonus_misc` gegen statische Begegnungen immer `1` (und Tera-Raid-Fänge sind ohnehin garantiert).

---

### 2.3 Exp. Point Power

- **Quellen:** [Bulbapedia: Sandwich#Exp. Point Power](https://bulbapedia.bulbagarden.net/wiki/Sandwich#Exp._Point_Power), [Bulbapedia: Experience](https://bulbapedia.bulbagarden.net/wiki/Experience), [Serebii](https://www.serebii.net/scarletviolet/sandwich.shtml), Datamine `@Sibuna_Switch` (`1640096180649566210`).
- **Exakte Multiplikatoren:**
  - **Lv. 1:** `×1.1`
  - **Lv. 2:** `×1.3`
  - **Lv. 3:** `×1.5`
- **Welcher Typ wird geprüft? (Wichtige Klarstellung!):**
  - Geprüft wird der Typ des **besiegten (bzw. gefangenen) Gegner-Pokémon**, **NICHT** der Typ des EP-empfangenden eigenen Pokémon!
  - Beleg: Bulbapedia formuliert explizit *„Increases the Experience received for defeating a specific type of Pokémon“* (und die bekannte SV-Methode zum Leveln beliebiger Pokémon ist *Normal Encounter + Normal Exp. Point Power* gegen Chansey/Blissey).
  - Dualtypen zählen, wenn Primär- oder Sekundärtyp des besiegten Pokémon zum Power-Typ passt.
- **Spielerzuordnung:** Der Bonus gilt ausschließlich für EP-Empfänger, deren Besitzer (Trainer) die aktive Power besitzt. Fremde Kampfteilnehmer erhalten keinen Bonus.
- **Ausnahmen in SV:** Wirkt nicht auf Auto-Battle-EP (Let's Go!) und nicht auf EP-Bonbons/Sonderbonbons.

---

### 2.4 Item Drop Power

- **Quellen:** [Bulbapedia: Sandwich#Item Drop Power](https://bulbapedia.bulbagarden.net/wiki/Sandwich#Item_Drop_Power), [Bulbapedia: TM Material](https://bulbapedia.bulbagarden.net/wiki/TM_Material), [Serebii](https://www.serebii.net/scarletviolet/sandwich.shtml), Datamine `@Sibuna_Switch` (`1640096185242333185`).
- **Exakte Wirkung in SV:** Erhöht die Wahrscheinlichkeit, dass ein besiegtes oder gefangenes wildes Pokémon des passenden Typs **1 zusätzliches Item (TM-Material)** fallen lässt:
  - **Lv. 1:** +25 % Chance auf 1 zusätzliches Item
  - **Lv. 2:** +50 % Chance auf 1 zusätzliches Item
  - **Lv. 3:** +100 % Chance (garantiert 1 zusätzliches Item)
- **Typprüfung & Spielerzuordnung:** Geprüft wird Primär- oder Sekundärtyp des besiegten/gefangenen wilden Pokémon; maßgeblich ist die aktive Power des Spielers, der den Kampf/Fang ausgelöst bzw. gewonnen hat.
- **Ausnahmen in SV:** Kein Effekt auf Gimmighoul-Münzen (Truhenform).
- **Hinweis für Cobblemon-Portierung:** Da Cobblemon allgemeine `DropTable`s statt eines einzelnen TM-Materials pro Evolutionslinie nutzt, ist ein zusätzlicher Drop-Roll (bzw. +1 Drop aus dem Drop-Pool des Pokémon) bei 25 % / 50 % / 100 % Chance die sauberste und datapack-konfigurierbare Abbildung.

---

### 2.5 Sparkling Power

- **Quellen:** [Bulbapedia: Sandwich#Sparkling Power](https://bulbapedia.bulbagarden.net/wiki/Sandwich#Sparkling_Power), [Bulbapedia: Shiny Pokémon#Generation IX](https://bulbapedia.bulbagarden.net/wiki/Shiny_Pok%C3%A9mon#Generation_IX), [Serebii: Shiny Pokémon](https://www.serebii.net/scarletviolet/shinypokemon.shtml), Datamine `@Sibuna_Switch` (`1640100954593714177`, `1602047739751432192`).
- **Exakte Wirkung:** Gewährt zusätzliche unabhängige Shiny-Würfe (Rerolls) für wilde Pokémon des passenden Typs (Primär- oder Sekundärtyp):
  - **Lv. 1:** `+1` Zusatzwurf (gesamt 2 Würfe bei Basis 1/4096 → ≈ 1/2048,25)
  - **Lv. 2:** `+2` Zusatzwürfe (gesamt 3 Würfe → ≈ 1/1365,67)
  - **Lv. 3:** `+3` Zusatzwürfe (gesamt 4 Würfe → ≈ 1/1024,38)
- **Kombination:** Additiv auf die Roll-Anzahl (in SV kombinierbar mit Schillerpin `+2` und Mass Outbreak `+1/+2`, bis max. 8 Würfe ≈ 1/512,44). Die exakte Wahrscheinlichkeit bei Basisrate $p = 1/R$ und $n$ Zusatzwürfen ist $1 - (1 - p)^{1+n}$ (bzw. in Cobblemon über den entsprechenden `ShinyChanceCalculationEvent`-Modifikator exakt auf die Basisrate anrechnen).
- **Ausnahmen in SV:** Nur wilde Overworld-Spawns. Wirkt **nicht** auf Eier, Tera-Raids, Geschenke, In-Game-Tausche oder statische/gescriptete Begegnungen.

---

### 2.6 Humungo Power & Teensy Power

- **Quellen:** [Bulbapedia: Sandwich#Humungo Power](https://bulbapedia.bulbagarden.net/wiki/Sandwich#Humungo_Power), [Bulbapedia: Size and weight variation#Pokémon Scarlet and Violet](https://bulbapedia.bulbagarden.net/wiki/Size_and_weight_variation#Pok%C3%A9mon_Scarlet_and_Violet), Datamine `@Sibuna_Switch` (`1593324825409462272`, `1602863369249488896`).
- **Exakte inklusive Wertebereiche (Ganzzahl-Scale 0–255):**

| Stufe | Humungo Power (inklusiv) | Anzahl Werte | Teensy Power (inklusiv) | Anzahl Werte |
| --- | --- | --- | --- | --- |
| **Lv. 1** | `128–255` | 128 | `0–127` | 128 |
| **Lv. 2** | `160–255` | 96 | `0–95` | 96 |
| **Lv. 3** | `192–255` | 64 | `0–63` | 64 |

> **Quellenkonflikt geklärt:** Serebii listet für Teensy Lv. 3 fälschlich `0–60`. Bulbapedia (`Sandwich` sowie `Size and weight variation` Patch 1.2+ Tabelle mit `XXXS (0) = 1.563% = 1/64`) und die Datamine-Tabellen belegen eindeutig **`0–63`** (exakt symmetrisch zu Humungo Lv. 3 `192–255`).

- **Verteilung:**
  - Ohne Power: Dreiecksverteilung `rand(0..127) + rand(0..128)` (Mittelwert 127,5; Extremwerte 0 und 255 je 1/16512 ≈ 0,006 %).
  - Mit Humungo oder Teensy Power: **Ein einzelner gleichverteilter (uniformer) Zufallswert** im inklusiven Zielintervall `[min, max]`.
  - **Gleichzeitiges Humungo + Teensy** (möglich bei Dualtypen, z. B. Humungo Feuer + Teensy Flug): Laut Bulbapedia kann der Scale-Wert in SV in einem der beiden Bereiche generiert werden (50/50 Wahl zwischen beiden Bereichen oder dokumentierte deterministische Priorität).
- **Skalierung & Persistenz:**
  - In SV variiert die sichtbare Höhe um ±20 % (`0,8×` bis `1,2×` der Basisgröße).
  - Der Größenwert wird **einmalig beim wilden Spawn** bestimmt und dauerhaft auf dem Pokémon gespeichert. Ein Ablauf der Spieler-Power ändert bereits gespawnte/gefangene Pokémon nicht mehr.
- **Ausnahmen in SV:** Nur wilde Begegnungen. Wirkt **nicht** auf Eier, Tera-Raids, Geschenke, Wild Tera Pokémon (immer uniform `200–255`), ehemalige Titanen (immer `255`) oder größenfixierte Pokémon.

---

### 2.7 Title Power

- **Quellen:** [Bulbapedia: Sandwich#Title Power](https://bulbapedia.bulbagarden.net/wiki/Sandwich#Title_Power), [Bulbapedia: Mark#Generation IX](https://bulbapedia.bulbagarden.net/wiki/Mark#Generation_IX), [Serebii](https://www.serebii.net/scarletviolet/sandwich.shtml), Datamine `@Sibuna_Switch` (`1640096188031442945`, `1625345500869271553`).
- **Exakte Wirkung:** Gewährt zusätzliche unabhängige Mark-Würfe bei der Generierung wilder Pokémon des passenden Typs:
  - **Lv. 1:** `+1` Zusatzwurf (2 Würfe gesamt)
  - **Lv. 2:** `+2` Zusatzwürfe (3 Würfe gesamt)
  - **Lv. 3:** `+3` Zusatzwürfe (4 Würfe gesamt)
- **Kombination:** Additiv mit dem Mark-Pin (`Mark Charm`, `+2` Würfe) bis maximal 6 Würfe gesamt. In Gen IX werden Mark-Kategorien nicht mehr absteigend priorisiert, sodass gleich seltene Kategorien (Zeit, Wetter, Uncommon = je 1/50) identische Chancen behalten.
- **Berechtigte Marks:** Nur wilde Spawn-Marks (Tageszeit-, Wetter-, Uncommon-, Rare-, Persönlichkeits- und Destiny-Mark). Nicht betroffen sind nachträglich verdiente Marks (Partner, Gourmand, Itemfinder, Jumbo, Mini).
- **Ausnahmen in SV:** Wirkt **nicht** auf feste Symbol-Spawns, Wild Tera Pokémon, Titanen, Tera-Raids, Eier, Geschenke, In-Game-Tausche oder statische Begegnungen.

---

### 2.8 Egg Power

- **Quellen:** [Bulbapedia: Sandwich#Egg Power](https://bulbapedia.bulbagarden.net/wiki/Sandwich#Egg_Power), [Bulbapedia: Egg cycle](https://bulbapedia.bulbagarden.net/wiki/Egg_cycle), [Serebii](https://www.serebii.net/scarletviolet/sandwich.shtml), Datamine `@Sibuna_Switch` (`1628463982875930625`, `1640096166179229703`).
- **Typbezug:** **Typunabhängig** (einzige Meal Power ohne Pokémon-Typ).
- **Exakte Wirkung in SV:**
  1. **Ei-Erzeugung im Picknickkorb:**
     - Verkürzt das Prüfintervall von 60 s auf **10 s** (auf allen Stufen) und reduziert die Item-Prüfung auf jeden 6. Zyklus.
     - Erhöht die Ei-Erzeugungsrate auf ca. **×5** (Lv. 1), **×7** (Lv. 2), **×10** (Lv. 3).
  2. **Schlupfgeschwindigkeit (Egg Cycles, in SV 128 Schritte pro Zyklus):**
     - **Lv. 1:** **×1,25** Schlupfgeschwindigkeit (= **80 %** bzw. 4/5 der Schlupfzeit)
     - **Lv. 2:** **×1,50** Schlupfgeschwindigkeit (= **66,67 %** bzw. 2/3 der Schlupfzeit)
     - **Lv. 3:** **×2,00** Schlupfgeschwindigkeit (= **50 %** bzw. 1/2 der Schlupfzeit)
- **Cobblemon-Basisstatus:** Cobblemon selbst hat in 1.7.x/1.8.x kein eigenes Zucht-/Ei-System. Siehe Abschnitt 4.2 zur optionalen Integration mit **Cobbreeding**.

---

### 2.9 Raid Power

- **Quellen:** [Bulbapedia: Sandwich#Raid Power](https://bulbapedia.bulbagarden.net/wiki/Sandwich#Raid_Power), [Serebii](https://www.serebii.net/scarletviolet/sandwich.shtml), Datamine `@Sibuna_Switch` (`1640096185242333185`).
- **Exakte Wirkung in SV:** Gewährt zusätzliche Item-Belohnungs-Slots nach dem Sieg in einem Tera-Raid-Kampf:
  - **Lv. 1:** `+1` zusätzlicher Belohnungs-Slot
  - **Lv. 2:** `+2` zusätzliche Belohnungs-Slots
  - **Lv. 3:** `+3` zusätzliche Belohnungs-Slots
- **Typprüfung:** Maßgeblich ist in SV der **Tera-Typ** des Raid-Bosses (nicht der Art-Typ des Pokémon).
- **Zeitpunkt:** In SV wird Raid Power beim Start des Raids geprüft; läuft der Timer während des Kampfes ab, bleiben die Zusatzslots für diesen Raid erhalten.
- **Cobblemon-Basisstatus:** Cobblemon selbst hat kein eingebautes Raid-System. Siehe Abschnitt 4.1 zur optionalen Integration mit **Cobblemon Raid Dens**.

---

## 3. Lebenszyklus-Regeln aktiver Mahlzeiten (Scarlet & Violet)

| Ereignis | Verhalten in Pokémon Scarlet & Violet | Empfohlene Abbildung in WTMI (Minecraft/Cobblemon) |
| --- | --- | --- |
| **Dauer** | **30 Minuten** aktive Spielzeit (Timer einsehbar über Steuerkreuz rechts) | **36.000 Ticks** (30 min bei 20 TPS), datapack-konfigurierbar; Server-Tick-basiert |
| **Maximale Anzahl** | Maximal **3 Meal Powers** gleichzeitig (aus einer Mahlzeit) | Maximal 3 aktive Powers je Spieler |
| **Neues Sandwich / Mahlzeit** | **Ersetzt** sofort alle aktiven Meal Powers vollständig (kein Stapeln, kein Verlängern) | Vollständige Ersetzung des Spieler-Buff-Sets beim Essen |
| **Spiel beenden / Neustart** | **Wird NICHT gespeichert** — beim Schließen & Neustarten des Spiels verfallen aktive Meal Powers | **Kein Überleben über Server-Neustarts** (nur In-Memory im Server-Zustand; erfüllt `AGENTS.md`) |
| **Tod / Ohnmacht (Blackout)** | Ohnmacht im Kampf löscht Meal Powers **nicht**; Timer läuft weiter | **Bleibt bei Tod & Respawn erhalten** (nicht an Vanilla-Potion-Effekte koppeln, da diese beim Tod/Milchtrinken gelöscht werden!) |
| **Dimensionswechsel** | Gebietswechsel/Fast-Travel erhält Meal Powers | **Bleibt bei Dimensionswechsel erhalten** (UUID-gekoppelter Server-Manager) |
| **Logout / Rejoin (MP)** | In SV bedeutet Beenden Spielschluss (= Verlust); im Switch-Sleep pausiert der Timer | **Empfehlung:** Standardmäßig In-Memory bis Ablauf oder optional bei Logout verwerfen (explizit dokumentieren & konfigurierbar machen; kein Disk-NBT-Speichern über Neustarts) |
| **Multiplayer (Union Circle)** | Bis zu 4 Spieler bereiten gemeinsam ein Sandwich zu; **alle beteiligten Spieler** erhalten dieselben 3 Meal Powers jeweils für 30 Minuten | Beim gemeinsamen Tisch-Herstellen erhalten alle teilnehmenden Spieler je ein fertiges Sandwich bzw. die berechneten Powers; nach dem Essen sind alle Powers strikt spielerbezogen |

---

## 4. Optionale Cobblemon-1.21.1-Addons (Raid & Egg Power)

Gemäß `AGENTS.md` dürfen Raid Power und Egg Power keine wirkungslose oder eigene globale Raid-/Zucht-Engine vortäuschen. Beide Powers werden vom Calculator 1:1 originalgetreu berechnet und im Spiel als „ohne kompatibles Addon inaktiv“ ausgewiesen — können aber bei installiertem Addon über **optionale, rein weiche Kompatibilitätsmodule** (ohne Pflichtabhängigkeit) real wirken.

### 4.1 Raid Power: **Cobblemon Raid Dens**

- **Projekt:** [Modrinth: Cobblemon Raid Dens](https://modrinth.com/mod/cobblemonraiddens) (`cobblemonraiddens`, Autor: `necroso1`)
- **Quellcode & Lizenz:** [github.com/necro50n3/cobblemon-raiddens](https://github.com/necro50n3/cobblemon-raiddens) — **MIT-Lizenz**
- **Verbreitung & Support:** ~5,84 Mio. Downloads; **Minecraft 1.21.1 (Fabric & NeoForge)**, aktiv gepflegt (bis Nov 2026, v0.14.4+).
- **Öffentliche Java-Event-API (geprüft im Quellcode):**
  - Event-Bus: `com.necro.raid.dens.common.events.RaidEvents` (nutzt Cobblemons `SimpleObservable` / `ResultCancelableObservable`).
  - **`RaidEvents.OPEN_POUCH`** → `OpenPouchEvent`:
    - `ServerPlayer getPlayer()`
    - `ItemStack getPouch()` — trägt DataComponents `ModComponents.TYPE_COMPONENT` (`RaidType` Enum mit allen 18 Pokémon-Typen + `NONE`/`STELLAR`), `ModComponents.TIER_COMPONENT` (`RaidTier`) und `ModComponents.BOSS_COMPONENT` (`ResourceLocation`).
    - `List<ItemStack> getRewards()` und **`void addReward(ItemStack stack)`**!
  - **`RaidEvents.RAID_REWARD_POST`** → `RaidRewardPostEvent(RaidBoss raidBoss, boolean itemReward, ServerPlayer player)`.
  - *(Hinweis: `MODIFY_CATCH_RATE` und `MODIFY_SHINY_RATE` existieren ebenfalls, sollten aber im SV-Originalprofil **nicht** für Catching/Sparkling Power genutzt werden, da diese in SV nicht auf Raids wirken.)*
- **Bewertung & Integrationsstrategie (ohne Pflichtabhängigkeit):**
  - **Sehr gut geeignet!** Saubere öffentliche Java-API, MIT-Lizenz, keine Mixins nötig.
  - Guard via Plattform-Mod-Check (`cobblemonraiddens`) und isolierte Compat-Klasse (damit ohne installierte Mod keine Raid-Dens-Klassen geladen werden).
  - Bei `OpenPouchEvent`: Prüfen, ob der Spieler aktive **Raid Power** hat, deren Typ mit dem `RaidType` des Beutels übereinstimmt. Falls ja, für Lv. 1 / 2 / 3 genau `+1` / `+2` / `+3` zusätzliche Belohnungs-Items aus der jeweiligen Tier-/Boss-Loot-Table ziehen und über `event.addReward(...)` hinzufügen.

### 4.2 Egg Power: **Cobbreeding**

- **Projekt:** [Modrinth: Cobbreeding](https://modrinth.com/mod/cobbreeding) (`cobbreeding`, Autor: `ludichat`)
- **Quellcode & Lizenz:** [gitlab.com/ludichat/Cobbreeding](https://gitlab.com/ludichat/Cobbreeding) — **LicenseRef-MIT-no-AI-no-reupload** *(Wichtig: keinen Code aus Cobbreeding übernehmen; nur öffentliche Minecraft-Registries/DataComponents ansprechen!)*
- **Verbreitung & Support:** ~9,41 Mio. Downloads (de-facto Standard-Breeding-Mod für Cobblemon); **Minecraft 1.20.1 & 1.21.1 (Fabric, Forge, NeoForge)**.
- **Öffentliche Schnittstellen & geprüfte Bytecode-Signaturen (Cobbreeding 2.4.1, MC 1.21.1 Fabric & NeoForge):**
  - Kein eigener öffentlicher Event-Bus für Ei-Erzeugung oder Schlupf-Tick (feuert erst beim Schlüpfen Cobblemons `HatchEggEvent`).
  - **Standard Minecraft DataComponent (`cobbreeding:timer`):**
    - `PokemonEgg.inventoryTick` dekrementiert `cobbreeding:timer` (`DataComponentType<Integer>`) alle 20 Ticks um `20` (bzw. `40` mit Flame Body / Magma Armor / Steam Engine).
    - Über `Registries.DATA_COMPONENT_TYPE.getOrEmpty(Identifier.of("cobbreeding", "timer"))` lässt sich der Timer **komplett ohne Compile-Abhängigkeit, ohne Mixin und ohne Code-Kopie** lesen und reduzieren.
  - **Pasture-Ei-Erzeugung (`ludichat.cobbreeding.PastureBreedingData`):**
    - Cobbreeding injiziert selbst in `com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity` (`TICKER$lambda$0`) und prüft alle `Cobblemon.config.getPastureBlockUpdateTicks()` Ticks `PastureBreedingData.registry` (`public static final Map<BlockPos, PastureBreedingData>`).
    - `PastureBreedingData` hält auf Fabric und NeoForge identisch benannte öffentliche Methoden: `long getTime()` / `void setTime(long)` (Start-Zeitstempel des aktuellen Ei-Zyklus; `-1L` als Sentinel für inaktiv/pausiert), `int getRequiredTicks()` und `getEggs()` (`DefaultedList`/`NonNullList` — beides `java.util.List<ItemStack>`).
    - Ein Ei wird erzeugt, sobald `worldTime - data.getTime() >= data.getRequiredTicks()` und mindestens ein leerer Slot in `getEggs()` existiert.
- **Bewertung & Integrationsstrategie (100 % optional, null Pflichtabhängigkeit):**
  - **1. Schlupfgeschwindigkeit (Hatch Speed, ohne Mixin):** Wenn `cobbreeding` geladen ist, cacht `CobbreedingCompat` einmalig die `ComponentType<Integer>` für `cobbreeding:timer`. Alle 20 Server-Ticks (nur für Online-Spieler mit aktiver **Egg Power**, kein Welt-Scan) wird bei Inventar-Stacks mit `cobbreeding:timer > 20` der Zusatzfortschritt abgezogen (`round(20 * (mult - 1.0))`, geklemmt auf `>= 1`), damit `PokemonEgg.inventoryTick` sauber schlüpft und Cobblemons `HatchEggEvent` auslöst.
  - **2. Pasture-Ei-Erzeugungsrate (optionaler Mixin mit `IMixinConfigPlugin`-Guard):**
    - **Fehlender öffentlicher Hook:** Weder Cobblemon (`PokemonPastureBlockEntity.TICKER`) noch Cobbreeding (`PastureBreedingData`) bieten ein öffentliches Tick- oder Egg-Rate-Event.
    - **Geprüfte Alternativen:**
      - *Reiner Server-Tick über `PastureBreedingData.registry`:* Verworfen, weil die Map nur nach `BlockPos` (ohne `World`/Dimension) indiziert ist und ein Welt-Scan/Chunk-Lookup drohen würde.
      - *Verkürzung von `requiredTicks`:* Verworfen, weil ein Unterschreiten von `<= 0` in Cobbreedings `while (elapsed >= requiredTicks)`-Schleife eine Endlosschleife riskieren würde.
      - *Rückverschieben von `startTime` (`data.setTime(currentTime - extraTicks)` mit Schutz gegen den `-1L`-Sentinel):* Sicher gegen Endlosschleifen, da `requiredTicks` unverändert bleibt (`> 0`), und behält bereits verdienten Fortschritt beim Ablauf der Power bei.
    - **Engster Injection-Punkt:** `de.zeroskill.wtmi.mixin.CobbreedingPastureTickMixin` injiziert mit `@Inject(method = "TICKER$lambda$0", at = @At("TAIL"), require = 0)` auf `com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity` und delegiert an `CobbreedingCompat.onPastureTick(...)`.
    - **Versionsbindung:** Cobblemon `1.8.4+1.21.1` (`PokemonPastureBlockEntity.TICKER$lambda$0`), Cobbreeding `2.x` für `1.21.1` (geprüft gegen `2.4.1` Fabric & NeoForge). Dank `require = 0` und fail-closed Reflection bricht ein künftiger Refactor niemals den Serverstart.
    - **Optional-Guard (`WtmiMixinPlugin`):** `de.zeroskill.wtmi.mixin.WtmiMixinPlugin` (`IMixinConfigPlugin` in `wtmi.mixins.json`) prüft per Classloader-Ressourcencheck (`getResource("ludichat/cobbreeding/PastureBreedingData.class") != null`), sodass das Mixin ohne installiertes Cobbreeding **gar nicht erst angewendet** wird.
    - **Spielerzuordnung & Performance:** O(1)-Abbruch, wenn kein Spieler ein aktives Sandwich hat; nur im `pastureBlockUpdateTicks`-Takt. Berücksichtigt den höchsten aktiven Egg-Power-Level aller **Online-Besitzer angeleinter Pokémon** (`tethering.getPlayerId()`) sowie **Online-Spieler mit aktivem Sandwich im konfigurierbaren Radius** (`egg.pasture_range_blocks`, Standard `32`, `0` = nur Besitzer). Standard-Multiplikatoren gemäß SV: `egg.basket_rate_multipliers = [5.0, 7.0, 10.0]` (konfigurierbar via Datapack-JSON und `WtmiRuntimeOverrides`).
    - **Entfernbarkeit:** Sobald Cobblemon offizielles Breeding oder Cobbreeding ein öffentliches Egg-Rate-Event anbietet, kann `CobbreedingPastureTickMixin` ersatzlos entfernt werden.

### 4.3 Weitere geprüfte Addons

- **Very Scuffed Cobblemon Breeding** (`veryscuffedcobblemonbreeding`, ~5k Downloads, 1.21.1 Fabric/NeoForge): Deutlich geringere Verbreitung als Cobbreeding (9,4 Mio.); keine priorisierte Integration nötig.
- **Cobblemon Incubator** (`cobblemon_incubator`): Baut selbst auf Cobbreeding und dessen `cobbreeding:timer`-DataComponent auf — bestätigt, dass der DataComponent-Ansatz der etablierte Weg im Ökosystem ist.

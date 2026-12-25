# Way Too Many Ingredients (WTMI) v1.0.1 — Testgruppen-Prüfleitfaden

Willkommen im **WTMI v1.0.1** Test!  
**Way Too Many Ingredients** bringt das Sandwich-System und alle 10 Meal Powers aus *Pokémon Scarlet & Violet* so originalgetreu wie möglich nach **Cobblemon** — inklusive aller **151 offiziellen Rezepte**, Picknicktisch in 11 Holzarten, Dorfbewohner-Beruf *Sandwich-Macher*, Datapack-Anpassbarkeit und optionaler Addon-Unterstützung.

Dieser Leitfaden enthält alles, was du zum Testen brauchst: Ziel-Umgebungen, Schnellstart-Befehle, exakte Erwartungswerte für alle 10 Kräfte, Stabilitäts-/Anti-Dupe-Checks und eine kopierbare Feedback-Vorlage für Discord/GitHub.

---

## 1. Überblick & Test-Umgebungen (4 Ziel-JARs)

WTMI v1.0.1 wird als **4 separate, geprüfte Artefakte** ausgeliefert (keine Universal-JAR):

| Linie | Minecraft | Cobblemon | Loader | JAR-Datei | Pflicht-Abhängigkeiten |
| --- | --- | --- | --- | --- | --- |
| **Modern** | `1.21.1` | `1.8.4` | **Fabric** | `wtmi-fabric-1.0.1+1.21.1.jar` | Fabric API, Architectury API, Cobblemon `1.8.4+1.21.1` |
| **Modern** | `1.21.1` | `1.8.4` | **NeoForge** | `wtmi-neoforge-1.0.1+1.21.1.jar` | Architectury API, Kotlin for Forge, Cobblemon `1.8.4+1.21.1` |
| **Legacy** | `1.20.1` | `1.5.2` | **Fabric** | `wtmi-fabric-1.0.1+1.20.1.jar` | Fabric API, Architectury API, Cobblemon `1.5.2+1.20.1` |
| **Legacy** | `1.20.1` | `1.5.2` | **Forge** | `wtmi-forge-1.0.1+1.20.1.jar` | Architectury API, Kotlin for Forge, Cobblemon `1.5.2+1.20.1` |

### Optionale Addons (keine Pflicht — bitte **mit UND ohne** testen!)
WTMI muss **ohne** diese Addons fehlerfrei starten und spielbar sein. Wenn sie installiert sind, werden die jeweiligen Meal Powers automatisch aktiv:

- **Cobbreeding** *(für Egg Power — Schlüpfzeit + Weideblock/Pasture-Ei-Rate)*:
  - Auf `1.21.1`: **Cobbreeding v2.4.x** (Fabric / NeoForge)
  - Auf `1.20.1`: **Cobbreeding v1.7.x** (Fabric / Forge)
- **Cobblemon Raid Dens** *(für Raid Power — Bonus-Belohnungen im Raid Pouch)*:
  - Nur auf `1.21.1`: **Cobblemon Raid Dens** (Fabric / NeoForge)
  - Auf `1.20.1`: Nicht verfügbar (Raid Power wird dort ehrlich als *nicht unterstützt* angezeigt).

---

## 2. Schnellstart-Befehle & Normaler Survival-Spielerweg

### 2.1 Schnellstart-Befehle für Tester (alle mit Tab-Auto-Complete!)
Zum schnellen Durchtesten einzelner Kräfte ohne erst ein Sandwich zu bauen (OP/Cheats erforderlich):

- `/wtmi give <power> [type] <level> [seconds]`  
  Verleiht dir direkt eine Meal Power. Tab-Completion schlägt alle Power-IDs und Pokémon-Typen vor!
  - Beispiele mit Typ:
    - `/wtmi give encounter_power fire 3 600` (Begegnungskraft Feuer Lv. 3 für 10 Min.)
    - `/wtmi give sparkling_power water 3 600` (Schillerkraft Wasser Lv. 3 für 10 Min.)
    - `/wtmi give humungo_power dragon 3 600` (Riesenkraft Drache Lv. 3 für 10 Min.)
  - Beispiel für typunabhängige **Egg Power** (funktioniert direkt ohne Dummy-Typ!):
    - `/wtmi give egg_power 3 600` *(oder `/wtmi give egg_power none 3 600`)*
- `/wtmi powers` — Zeigt deine aktuell aktiven Meal Powers, Stufen und Restlaufzeit im Chat.
- `/wtmi clear` — Entfernt alle aktiven Meal Powers sofort.
- `/wtmi settings` — Öffnet das Ingame-Admin-Menü (Dauer, Multiplikatoren, Power-Toggles, Reload-Button).
- `/wtmi reload` — Lädt WTMI-Datapacks (Zutaten, Rezepte, Power-Settings, Trades) live neu.
- Cobblemons `/checkspawn common`, `/checkspawn uncommon`, `/checkspawn rare`, `/checkspawn ultra-rare` — Perfekt zum exakten Prüfen der **Encounter Power**-Wahrscheinlichkeiten!

### 2.2 Normaler Survival-Spielerweg (bitte komplett durchspielen!)
1. **Picknicktisch craften:** In 11 Holzarten verfügbar (`oak`, `spruce`, `birch`, `jungle`, `acacia`, `dark_oak`, `mangrove`, `cherry`, `bamboo`, `crimson`, `warped`). Tisch platzieren (belegt 2 Blöcke: linke + rechte Hälfte).
2. **Dorfbewohner-Beruf „Sandwich-Macher“ (`sandwich_maker`):**
   - Ein arbeitsloser Dorfbewohner nimmt den Picknicktisch als Arbeitsblock an.
   - Prüfe alle **5 Handelsstufen** (Novize bis Meister): Zutaten, Gewürze und auf Meisterstufe auch **Herba Mystica**.
3. **Rezeptbuch im Picknicktisch:**
   - Öffne den Tisch → Rezeptbuch aufklappen.
   - Prüfe, dass alle **151 Originalrezepte** aus Scarlet/Violet vorhanden sind.
   - **Suchleiste testen:** Tippe z. B. `Jambon` oder `Dessert` — die Taste `E` darf das GUI dabei **nicht** schließen, `ESC` hebt den Fokus auf.
   - **Grün/Rot-Zutatenprüfung & Auto-Fill:** Fehlende Zutaten werden rot markiert, vorhandene grün. Ein Klick auf ein Rezept füllt die Zutaten automatisch aus dem Inventar in die Slots (auch bei doppelten Zutaten wie `2× Apfel` im Rezept `#36 Dessert Sandwich`).
4. **Freies Sandwich-Bauen & Vorschau:**
   - Lege beliebige Zutaten (bis zu 6 Füllungen, 4 Gewürze) ein.
   - Die Live-Vorschau rechts zeigt exakt die resultierenden Meal Powers, Typen, Stufen und Sterne (`1★` bis `4★`).
   - *Schnelltest-Rezept für Lv. 3 Shiny Feuer:* `1× Rote Paprika` + `2× Salzige Herba Mystica` → muss **Schillerkraft: Feuer Lv. 3**, **Titelkraft: Feuer Lv. 3** und **EP-Kraft: Feuer Lv. 3** ergeben.
   - *Schnelltest 1-Herba-Regel:* `1× Herba Mystica` allein darf **keine** Schillerkraft auslösen (nur Titelkraft)!
5. **Herstellen, Entnehmen & Essen:**
   - Herstellen verbraucht pro Slot genau 1 Item (überschüssige Stacks bleiben erhalten).
   - Das fertige Sandwich zeigt im Tooltip alle Kräfte + Dauer **genau einmal** (keine doppelten Zeilen).
   - **Essen bei vollem Hunger:** Sandwiches müssen sich **auch bei voller Hungerleiste** essen lassen!
   - Nach dem Essen erscheinen die aktiven Kräfte im HUD (Standarddauer: **30 Minuten**).

---

## 3. Detaillierte Prüfszenarien für alle 10 Meal Powers

### Übersicht der exakten SV-Erwartungswerte

| # | Meal Power | Typbezogen? | Lv. 1 | Lv. 2 | Lv. 3 | 1.21.1 (1.8.4) | 1.20.1 (1.5.2) |
| --- | --- | :---: | --- | --- | --- | :---: | :---: |
| 1 | **Encounter Power** (Begegnungskraft) | Ja | 50 % Erzwingung | 75 % Erzwingung | 100 % Erzwingung | ✅ | ✅ |
| 2 | **Sparkling Power** (Schillerkraft) | Ja | +1 Shiny-Roll | +2 Shiny-Rolls | +3 Shiny-Rolls | ✅ | ✅ |
| 3 | **Catching Power** (Fangkraft) | Ja | ×1,1 Fangrate | ×1,25 Fangrate | ×2,0 Fangrate | ✅ | ✅ |
| 4 | **Exp. Point Power** (EP-Kraft) | Ja *(Besiegter)* | ×1,1 EP | ×1,3 EP | ×1,5 EP | ✅ | ✅ |
| 5 | **Item Drop Power** (Item-Fundkraft) | Ja | +25 % (+1 Drop) | +50 % (+1 Drop) | +100 % (+1 Drop) | ✅ | ✅ |
| 6 | **Humungo Power** (Riesenkraft) | Ja | Scale `128–255` | Scale `160–255` | Scale `192–255` | ✅ | ✅ |
| 7 | **Teensy Power** (Winzkraft) | Ja | Scale `0–127` | Scale `0–95` | Scale `0–63` | ✅ | ✅ |
| 8 | **Title Power** (Titelkraft) | Ja | +1 Mark-Roll | +2 Mark-Rolls | +3 Mark-Rolls | ✅ | ❌ *(ehrlich deaktiviert)* |
| 9 | **Egg Power** (Ei-Kraft) | **Nein** | ×1,25 Schlupf / ×5 Pasture | ×1,50 Schlupf / ×7 Pasture | ×2,00 Schlupf / ×10 Pasture | ✅ *(mit Cobbreeding)* | ✅ *(mit Cobbreeding)* |
| 10 | **Raid Power** (Raid-Kraft) | Ja *(Raid-Typ)* | +1 Bonus-Slot | +2 Bonus-Slots | +3 Bonus-Slots | ✅ *(mit Raid Dens)* | ❌ *(ehrlich deaktiviert)* |

---

### Szenario 1 — Encounter Power (Begegnungskraft Lv. 1 / 2 / 3)
- **Vorbereitung:** Stehe in einem Biom mit gemischten Typen (z. B. Ebene/Wald/Strand). Führe zuerst `/checkspawn common` (und `uncommon` / `rare`) **ohne** Power aus und merke dir die Anteile.
- **Test Lv. 1 / 2 / 3:**
  - `/wtmi give encounter_power grass 1 300` → `/checkspawn common`: Zieltyp steigt deutlich (50 % Erzwingung + normale Quote).
  - `/wtmi give encounter_power grass 2 300` → `/checkspawn common`: Zieltyp weiter erhöht (75 % Erzwingung + normale Quote).
  - `/wtmi give encounter_power grass 3 300` → `/checkspawn common`: **100 % Zieltyp (0 % Fremdtypen!)** — sowohl im `/checkspawn` als auch bei echten wilden Spawns!
- **Dualtypen & Regionalformen:** Pokémon mit dem Zieltyp als Zweittyp oder Regionalform (z. B. Alola-/Paldea-Form) müssen korrekt eingeschlossen werden.
- **Gegenprobe (kein gültiger Zieltyp im Biom/Bucket):**
  - Wähle einen Typ, der in deinem aktuellen Biom/Bucket überhaupt nicht spawnen kann (z. B. `dragon` in `common` auf einer normalen Ebene).
  - **Erwartung Standard:** Fallback auf den normalen Spawn-Pool (es werden **keine** ungültigen Biom-Spawns erzwungen und die Welt bleibt nicht leer).
  - **Optionaler Admin-Test:** In `/wtmi settings` auf `CANCEL_SPAWN` umstellen → in diesem Fall bricht der Spawn ab, wenn kein Zieltyp existiert.
- **Multiplayer-Isolation:** Spieler A hat `encounter_power fire 3`, Spieler B daneben hat `encounter_power water 3` (oder keine Kraft). Beide testen `/checkspawn` und Spawns → sie dürfen sich **nicht** gegenseitig beeinflussen.
- *(Hinweis: Auf 1.21.1 wirkt Encounter Power wie im Original auf wilde Overworld-Spawns, nicht auf Pokérod-Angeln oder Poké-Snack-Blöcke.)*

### Szenario 2 — Sparkling Power (Schillerkraft Lv. 1 / 2 / 3)
- **Tipp für schnellen Praxistest:** Setze in der Cobblemon-Config deiner Testwelt temporär `shinyRate` z. B. auf `20` (Basis 1/20 = 5 %).
- **Test:** `/wtmi give sparkling_power fire 3 600` (am besten kombiniert mit `encounter_power fire 3` oder im Nether/Savanne).
- **Erwartung:**
  - Lv. 1 = `+1` Zusatzroll (~2× Chance), Lv. 2 = `+2` Zusatzrolls (~3×), Lv. 3 = `+3` Zusatzrolls (~4×, bei `shinyRate=20` also ~18,5 % Shinies).
  - Fremdtypen bleiben auf der normalen Basisrate.
  - **Nicht geboostet:** Starter, `/pokespawn`, Fossilien und Eier bleiben auf Basisrate.
  - **Spezial-Check 1.20.1:** Wilde Shinies, die durch Sparkling Power ausgelöst werden, müssen **sofort beim Spawnen** ihre Shiny-Textur zeigen (kein Relog nötig!).

### Szenario 3 — Catching Power (Fangkraft Lv. 1 / 2 / 3)
- **Test:** `/wtmi give catching_power normal 3 600` und wirf normale Pokébälle auf wilde Pokémon des Zieltyps vs. Fremdtypen.
- **Erwartung:** Spürbar höhere Fangquote (`×1,1` / `×1,25` / `×2,0`) ausschließlich für den werfenden Spieler und nur bei wilden Pokémon des passenden Typs (Primär- oder Sekundärtyp).

### Szenario 4 — Exp. Point Power (EP-Kraft Lv. 1 / 2 / 3)
- **Wichtig für Tester (Originalregel Scarlet/Violet!):** Es zählt der Typ des **besiegten** Pokémon, **NICHT** der Typ deines eigenen Pokémon!
- **Test:** `/wtmi give exp_point_power normal 3 600`. Besiege mit einem beliebigen Pokémon (z. B. Feuer-Starter) ein wildes **Normal**-Pokémon (gleiches Level wie Kontrollkampf ohne Power).
- **Erwartung:**
  - Exakt **×1,1** (Lv. 1), **×1,3** (Lv. 2) bzw. **×1,5** (Lv. 3) EP.
  - Funktioniert auch für Team-Pokémon, die EP über den **EP-Teiler (Exp. Share)** erhalten.
  - Fremde Spieler im Kampf ohne Power erhalten keinen Bonus.

### Szenario 5 — Item Drop Power (Item-Fundkraft Lv. 1 / 2 / 3)
- **Test:** `/wtmi give item_drop_power normal 3 600`. Besiege wilde Pokémon des Zieltyps (z. B. Wooloo/Miltank/Chansey) sowohl im **Pokémon-Kampf** als auch direkt in der Overworld.
- **Erwartung:**
  - `+25 %` (Lv. 1) / `+50 %` (Lv. 2) / `+100 %` (Lv. 3) Chance auf **1 zusätzlichen Drop** aus der Drop-Tabelle des Pokémon.
  - Seltene Drops (`< 100 %`) werden dabei fair einmal zusätzlich gewürfelt (keine künstliche Mehrfach-Inflation).

### Szenario 6 — Humungo & Teensy Power (Riesenkraft & Winzkraft Lv. 1 / 2 / 3)
- **Test:** `/wtmi give humungo_power grass 3 600` (und danach Gegenprobe mit `/wtmi give teensy_power grass 3 600`).
- **Erwartung:**
  - Wilde Pokémon des Zieltyps spawnen sichtbar deutlich größer (Humungo: Scale `128–255` / `160–255` / `192–255`) bzw. kleiner (Teensy: Scale `0–127` / `0–95` / `0–63`).
  - **Hitbox-Check:** Die Hitbox (z. B. mit `F3+B` sichtbar) passt sofort beim Spawnen zur neuen Größe (auch bei Pokéball-Treffern).
  - **Persistenz-Check:** Fange ein Riesen-/Winz-Pokémon, lagere es im PC ein, hol es wieder raus, mach einen Chunk-Reload und lass die Power ablaufen (`/wtmi clear`) → die Größe bleibt **dauerhaft erhalten**!
  - **Spezial-Check 1.21.1 (Marks):** Bei Extremwerten (`0` bzw. `255`, je 1/64 Chance auf Lv. 3) kann das `Mini`- bzw. `Jumbo`-Mark vergeben werden. Es dürfen **niemals** falsche `Mini`-Marks auf Humungo-Pokémon (oder `Jumbo`-Marks auf Teensy-Pokémon) landen!

### Szenario 7 — Title Power (Titelkraft Lv. 1 / 2 / 3)
- **Auf `1.21.1` (Cobblemon 1.8.4):**
  - `/wtmi give title_power fire 3 600` → wilde Pokémon des Zieltyps erhalten `+1` / `+2` / `+3` zusätzliche Mark-Würfe (wilde Spawn-Marks wie Tageszeit, Wetter, Persönlichkeit).
- **Auf `1.20.1` (Cobblemon 1.5.2):**
  - Cobblemon 1.5.2 hat noch kein Mark-System. Prüfe, dass Title Power im Sandwich-Tooltip, in der Vorschau und in `/wtmi powers` **ehrlich als nicht unterstützt** markiert wird und **kein** falsches aktives Effekt-Icon im HUD erscheint!

### Szenario 8 — Egg Power (Ei-Kraft Lv. 1 / 2 / 3 — typunabhängig)
- **Test A (OHNE Cobbreeding):**
  - Spiel & Dedicated Server starten komplett ohne Fehler.
  - Im HUD/Tooltip wird „Ei-Kraft“ **ohne** `(Normal)` angezeigt. Im Admin-Menü (`/wtmi settings`) erscheint ein Hinweis, dass das optionale Addon nicht installiert ist.
- **Test B (MIT Cobbreeding — v2.4.x auf 1.21.1 / v1.7.x auf 1.20.1):**
  - `/wtmi give egg_power 3 600` (ohne Typ-Angabe!).
  - **Schlüpfzeit (Inventar):** Trage ein Pokémon-Ei im Inventar → Timer zählt **×1,25** (Lv. 1), **×1,50** (Lv. 2) bzw. **×2,00** (Lv. 3) schneller herunter und das Ei schlüpft normal.
  - **Weideblock (Pasture Block):** Zuchtpaar im Pasture Block → produziert **×5** (Lv. 1), **×7** (Lv. 2) bzw. **×10** (Lv. 3) schneller Eier (sowohl für den Besitzer als auch für Spieler mit aktiver Egg Power im konfigurierten Radius).

### Szenario 9 — Raid Power (Raid-Kraft Lv. 1 / 2 / 3)
- **Auf `1.21.1` (Cobblemon 1.8.4):**
  - **Ohne *Cobblemon Raid Dens*:** Kein Crash, sauber als inaktiv/optional markiert.
  - **Mit *Cobblemon Raid Dens*:** `/wtmi give raid_power <raid_typ> 3 600` und öffne einen **Raid Pouch** des passenden Raid-Typs → du erhältst `+1` (Lv. 1), `+2` (Lv. 2) bzw. `+3` (Lv. 3) zusätzliche Belohnungs-Items. Bei falschem Raid-Typ gibt es keinen Bonus.
- **Auf `1.20.1` (Cobblemon 1.5.2):**
  - Ehrlich als *nicht unterstützt* gekennzeichnet, kein falsches aktives HUD-Icon.

---

## 4. Addon-Kompatibilität, Admin-Menü & Datapacks

- **Native EMI-Integration (optional, keine Pflicht):**
  - **Kein Überlappen (Exclusion Zones):** Öffne den Picknicktisch mit aktiviertem EMI (linke Favoriten + rechte Item-Suche). EMI weicht dem linken Rezeptbuch und der rechten Sandwich-Vorschau automatisch aus; auch der `[<->]`-Sortierbutton von *Inventory Profiles Next* hat Platz.
  - **`[i]`-Vorschau-Toggle:** Über den `i`-Button oben rechts am Picknicktisch lässt sich die rechte Vorschau jederzeit ein-/ausklappen.
  - **Alle 151 Rezepte & `[+]`-Auto-Fill direkt in EMI:** Rechtsklick/`R`/`U` auf Zutaten, Gewürze oder Picknicktische zeigt alle Sandwich-Rezepte inkl. Kräften direkt in EMI; ein Klick auf EMIs `[+]`-Button füllt die Zutaten direkt in den offenen Picknicktisch!
- **Weitere Cobblemon- & QoL-Mods:** Teste WTMI gerne zusammen mit euren üblichen Server-Mods (z. B. Shiny-Charm-/Outbreak-Addons, Minimap/Spawn-Radar, Claim-Mods, JEI/EMI/REI). Bestehende Modifikatoren anderer Mods müssen erhalten bleiben.
- **Ingame-Admin-Menü (`/wtmi settings`):**
  - Versuche, Icons aus dem Kisten-Menü zu stehlen: Linksklick, Rechtsklick, **Shift-Klick**, Zahlentasten **`1–9`**, **`F`** (Offhand), **`Q`** (Wegwerfen) und Mittelklick → **kein einziges Item** darf im Inventar oder auf dem Cursor hängen bleiben!
  - Ändere Dauer, Multiplikatoren und Power-Toggles live → Änderungen greifen sofort.
  - **Skalierungs-Check:** Ein Herunterregeln von Multiplikatoren (z. B. `0,5×` bei EP-/Fang-/Ei-Kraft) darf einen Buff niemals in einen Debuff (`< 1,0×`) verwandeln.
  - Klicke den Reload-Button (oder `/wtmi reload`) → Datapacks werden sauber neu geladen.
- **Datapack-Anpassbarkeit (`docs/example_datapacks/`):**
  - Kopiere ein Beispiel-Datapack aus `docs/example_datapacks/` in `world/datapacks/` und führe `/reload` aus.
  - Prüfe, ob eigene Rezepte, geänderte Power-Werte oder Händler-Trades korrekt übernommen werden (Server-Datapacks bestimmen im Multiplayer immer die Ergebnisse).

---

## 5. Stabilitäts-, Lebenszyklus- & Anti-Dupe-Checks

Bitte gezielt diese kritischen Kantenfälle prüfen:

1. **Lebenszyklus aktiver Kräfte:**
   - **Tod & Respawn:** Stirb mit aktiver Meal Power → nach dem Respawn bleibt die Kraft standardmäßig aktiv.
   - **Dimensionenwechsel:** Reise in den Nether / das End und zurück → Kraft bleibt unverändert aktiv (kein Verlust, keine Verlängerung).
   - **Server-Neustart:** Starte den Server/die Welt neu → aktive Kräfte laufen standardmäßig **nicht** über einen Neustart weiter (originalgetreu zu SV; über `/wtmi settings` optional änderbar).
   - **Neues Sandwich essen:** Iss ein zweites Sandwich, während noch Kräfte laufen → das neue Sandwich **ersetzt** alle alten Kräfte sofort vollständig (maximal 3 Kräfte gleichzeitig, kein Stapeln!).
2. **Picknicktisch-Sicherheit & Anti-Dupe:**
   - **Abbau links & rechts:** Baue den Tisch im Survival (linke Hälfte, dann neuer Versuch rechte Hälfte) und im Creative ab → im Survival droppt immer **genau 1 Tisch**, im Creative **0 Tische**.
   - **Explosion (TNT / Creeper):** Sprenge einen Picknicktisch → es darf maximal **1 Tisch** droppen (niemals 2!).
   - **Abbau bei offenem GUI (Multiplayer!):** Spieler A öffnet den Tisch, Spieler B baut ihn ab → bei Spieler A schließt sich das GUI sauber und es entsteht **kein Ghost-Block**!
   - **Trichter (Hopper):** Setze Trichter an die linke und rechte Hälfte des Tisches → keine Items dürfen in der rechten Hälfte verschwinden, und Slots überfüllen sich nicht.
   - **Rezept-Auto-Fill bei vollem Inventar:** Fülle dein Inventar komplett mit Blöcken, lege bereits Zutaten in den Tisch und klicke dann ein anderes Rezept im Rezeptbuch an → ausgetauschte Zutaten werden sicher ins Inventar gelegt oder sauber vor dir gedroppt (**kein Itemverlust!**).

---

## 6. Kopierbare Feedback-Vorlage (Discord / GitHub)

Kopiere einfach diesen Block für deinen Testbericht:

```markdown
### WTMI v1.0.1 Testbericht
- **Linie & Loader:** [ ] 1.21.1 Fabric | [ ] 1.21.1 NeoForge | [ ] 1.20.1 Fabric | [ ] 1.20.1 Forge
- **Modus:** [ ] Singleplayer | [ ] Dedicated Server (Multiplayer)
- **Optionale Addons getestet:**
  - Cobbreeding: [ ] Nein | [ ] Ja (Version: ___)
  - Cobblemon Raid Dens: [ ] Nein | [ ] Ja (Version: ___)
  - Weitere Mods: ___

#### Prüfergebnisse (✅ Bestanden / ❌ Fehler / ⏭️ Nicht getestet)
- [ ] Survival-Flow (Tisch, Villager, 151 Rezepte, Suche, Auto-Fill, Essen bei vollem Hunger)
- [ ] Encounter Power (Lv. 1/2/3, `/checkspawn`, Fallback, MP-Isolation)
- [ ] Sparkling Power (Lv. 1/2/3, Zieltyp vs. Fremdtyp, Sofort-Textur)
- [ ] Catching Power (Lv. 1/2/3)
- [ ] Exp. Point Power (Lv. 1/2/3, Typ des besiegten Pokémon, EP-Teiler)
- [ ] Item Drop Power (Lv. 1/2/3, Kampf & Overworld)
- [ ] Humungo & Teensy Power (Größe, Hitbox, Persistenz, 1.21.1 Marks)
- [ ] Title Power (1.21.1 Marks / 1.20.1 ehrlich deaktiviert)
- [ ] Egg Power (ohne & mit Cobbreeding: Schlupf + Pasture)
- [ ] Raid Power (1.21.1 ohne & mit Raid Dens / 1.20.1 ehrlich deaktiviert)
- [ ] `/wtmi settings`, `/wtmi give` Tab-Complete & Datapack-Reload
- [ ] Lebenszyklus (Tod, Dimension, Neustart, Ersetzen) & Anti-Dupe (Abbau, TNT, MP-GUI, Hopper, volles Inventar)

#### Auffälligkeiten / Bugs
1. **Kurzbeschreibung:**
   - **Schritte zur Reproduktion:**
   - **Erwartet vs. Tatsächlich:**
   - **Log / Screenshot angehängt:** [ ] Ja | [ ] Nein
```

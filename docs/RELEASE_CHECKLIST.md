# WTMI v1.0.0 — Release & Upload Checklist (Owner: D0ctorLeon)

Kompakte Upload-Checkliste für **Modrinth**, **CurseForge** und **GitHub Releases** für die 4 geprüften Ziel-Artefakte von **Way Too Many Ingredients v1.0.0**.

---

## 1. Die 4 Release-Artefakte & Version-Tags

| # | Datei | Version-Tag | Minecraft | Loader | Cobblemon | Java |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | `wtmi-fabric-1.0.0+1.21.1.jar` | `1.0.0+1.21.1` | `1.21.1` | Fabric | `1.8.4` | Java 21 |
| 2 | `wtmi-neoforge-1.0.0+1.21.1.jar` | `1.0.0+1.21.1` | `1.21.1` | NeoForge | `1.8.4` | Java 21 |
| 3 | `wtmi-fabric-1.0.0+1.20.1.jar` | `1.0.0+1.20.1` | `1.20.1` | Fabric | `1.5.2` | Java 17 |
| 4 | `wtmi-forge-1.0.0+1.20.1.jar` | `1.0.0+1.20.1` | `1.20.1` | Forge | `1.5.2` | Java 17 |

*(Hinweis: Keine Universal-JAR behaupten — jede Ziel-/Loader-Kombination als eigene Datei mit exakt zugeordnetem Loader- und MC-Version-Tag hochladen.)*

---

## 2. Abhängigkeiten je Plattform (Modrinth / CurseForge)

### Modern (`1.21.1` / Cobblemon `1.8.4`)
- **Required (Fabric):**
  - `Cobblemon` (`1.8.4+1.21.1`)
  - `Fabric API`
  - `Architectury API`
- **Required (NeoForge):**
  - `Cobblemon` (`1.8.4+1.21.1`)
  - `Architectury API`
  - `Kotlin for Forge`
- **Optional (Fabric & NeoForge):**
  - `Cobbreeding` (`2.4.x`) — aktiviert **Egg Power** (Schlüpfzeit + Pasture-Ei-Rate)
  - `Cobblemon Raid Dens` — aktiviert **Raid Power** (+1/+2/+3 Bonus-Belohnungen im Raid Pouch)

### Legacy (`1.20.1` / Cobblemon `1.5.2`)
- **Required (Fabric):**
  - `Cobblemon` (`1.5.2+1.20.1`)
  - `Fabric API`
  - `Architectury API`
- **Required (Forge):**
  - `Cobblemon` (`1.5.2+1.20.1`)
  - `Architectury API`
  - `Kotlin for Forge`
- **Optional (Fabric & Forge):**
  - `Cobbreeding` (`1.7.x`) — aktiviert **Egg Power** (Schlüpfzeit + Pasture-Ei-Rate)

---

## 3. Feature-Matrix (`1.8.4` vs. `1.5.2`) für Release-Notes

| Feature / Meal Power | `1.21.1` (Cobblemon `1.8.4`) | `1.20.1` (Cobblemon `1.5.2`) |
| --- | :---: | :---: |
| 151 SV-Originalrezepte, 1:1 Calculator, 11 Picknicktische, Villager `sandwich_maker`, Datapacks, `/wtmi settings` | ✅ | ✅ |
| **Encounter Power** (`50% / 75% / 100%` Erzwingung, `/checkspawn`-kompatibel) | ✅ | ✅ |
| **Sparkling Power** (`+1 / +2 / +3` Shiny-Rolls, wilde Spawns) | ✅ | ✅ |
| **Catching Power** (`×1.1 / ×1.25 / ×2.0` Fangrate) | ✅ | ✅ |
| **Exp. Point Power** (`×1.1 / ×1.3 / ×1.5` EP nach Typ des besiegten Pokémon, inkl. Exp. Share) | ✅ | ✅ |
| **Item Drop Power** (`+25% / +50% / +100%` auf +1 Drop) | ✅ | ✅ |
| **Humungo & Teensy Power** (SV-Uniform-Verteilung, Hitbox-Sync, persistent) | ✅ *(inkl. Mini/Jumbo-Marks)* | ✅ |
| **Title Power** (`+1 / +2 / +3` Mark-Rolls) | ✅ | ❌ *(Cobblemon 1.5.2 hat keine Marks; ehrlich deaktiviert)* |
| **Egg Power** (`×1.25 / ×1.50 / ×2.00` Schlupf, `×5 / ×7 / ×10` Pasture) | ✅ *(optional: Cobbreeding 2.4.x)* | ✅ *(optional: Cobbreeding 1.7.x)* |
| **Raid Power** (`+1 / +2 / +3` Raid-Pouch-Slots) | ✅ *(optional: Cobblemon Raid Dens)* | ❌ *(ehrlich deaktiviert)* |

---

## 4. Vor dem Veröffentlichen prüfen

- [ ] Alle 4 JARs frisch aus einem sauberen `clean build` gebaut (keine alten `SNAPSHOT`-Artefakte).
- [ ] Modrinth- & CurseForge-Metadaten: Environment = **Client & Server** (Required on both).
- [ ] Abhängigkeiten (Required vs. Optional) pro Datei korrekt verknüpft (insbesondere `Cobblemon Raid Dens` **nicht** auf `1.20.1` verlinken).
- [ ] `TEST_GROUP_GUIDE.md` an die Testgruppe / Discord verteilt und Feedback-Runde abgewartet.
- [ ] Git-Tags `v1.0.0+1.21.1` und `v1.0.0+1.20.1` gesetzt und GitHub Release mit Changelog + allen 4 JARs veröffentlicht.

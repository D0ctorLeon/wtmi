# Way Too Many Ingredients (WTMI)

WTMI überträgt die Sandwich-Berechnung, alle **151 offiziellen Sandwich-Rezepte** und alle **Meal Powers** aus *Pokémon Scarlet & Violet* nativ auf **Cobblemon** — inklusive Picknicktisch in 11 Holzarten, Dorfbewohner-Beruf *Sandwich-Macher* (`sandwich_maker`), vollständiger Datapack-Anpassbarkeit, Ingame-Admin-Menü (`/wtmi settings`) und optionaler Addon-Unterstützung (*Cobbreeding* & *Cobblemon Raid Dens*).

---

## Unterstützte Versionslinien (v1.0.0)

Jede Ziel-/Loader-Kombination wird als eigenes geprüftes Artefakt gebaut (keine Universal-JAR):

| Linie | Branch | Version | Minecraft | Cobblemon | Java | Loader |
| --- | --- | --- | --- | --- | --- | --- |
| **Modern** | `main` | `1.0.0+1.21.1` | `1.21.1` | `1.8.4` | Java 21 | **Fabric**, **NeoForge** |
| **Legacy** | `mc-1.20.1-cobblemon-1.5.2` | `1.0.0+1.20.1` | `1.20.1` | `1.5.2` | Java 17 | **Fabric**, **Forge** |

### Optionale Addon-Integrationen (keine Pflichtabhängigkeiten)
- **Cobbreeding** (`2.4.x` auf `1.21.1` / `1.7.x` auf `1.20.1`): aktiviert **Egg Power** (Schlüpfgeschwindigkeit im Inventar `×1.25 / ×1.50 / ×2.00` + Weideblock/Pasture-Eierzeugungsrate `×5 / ×7 / ×10`).
- **Cobblemon Raid Dens** (nur `1.21.1`): aktiviert **Raid Power** (`+1 / +2 / +3` zusätzliche Raid-Pouch-Belohnungen passend zum Raid-Typ).
- Auf Cobblemon `1.5.2` (`1.20.1`) sind **Title Power** (kein Mark-System in 1.5.2) und **Raid Power** ehrlich als nicht unterstützt ausgewiesen.

---

## Dokumentation & Prüfleitfaden

- [**Testgruppen-Prüfleitfaden (`docs/TEST_GROUP_GUIDE.md`)**](docs/TEST_GROUP_GUIDE.md): Kompletter Ingame-Testplan mit Schnellstart-Befehlen, allen 10 Meal-Power-Szenarien, Erwartungswerten, Anti-Dupe-Checks und kopierbarer Feedback-Vorlage.
- [**Release- & Upload-Checkliste (`docs/RELEASE_CHECKLIST.md`)**](docs/RELEASE_CHECKLIST.md): Übersicht der 4 Artefakte, Modrinth-/CurseForge-Abhängigkeiten und Feature-Matrix.
- [**Beispiel-Datapacks (`docs/example_datapacks/`)**](docs/example_datapacks/README.md): Eigene Rezepte, Power-Werte und Dorfbewohner-Trades per Datapack anpassen.
- [Recherche-Nachweise (`docs/research/`)](docs/research/): Belegte SV-Calculator-Daten, Meal-Power-Regeln, Cobblemon-1.8.4-Hooks und 1.20.1-Backport-Spezifikation.
- [Agentenauftrag (`AGENTS.md`)](AGENTS.md), [Umsetzungsplan (`docs/IMPLEMENTATION_PLAN.md`)](docs/IMPLEMENTATION_PLAN.md) & [Versionsstrategie (`docs/VERSION_SUPPORT.md`)](docs/VERSION_SUPPORT.md).

---

## Build & Tests

### Moderne Linie (`main` — MC 1.21.1 / Cobblemon 1.8.4, Java 21)
```bash
./gradlew clean test build
```
Erzeugt:
- `fabric/build/libs/wtmi-fabric-1.0.0+1.21.1.jar`
- `neoforge/build/libs/wtmi-neoforge-1.0.0+1.21.1.jar`

### Legacy-Linie (`mc-1.20.1-cobblemon-1.5.2` — MC 1.20.1 / Cobblemon 1.5.2, Java 17+)
```bash
./gradlew clean test build
```
Erzeugt:
- `fabric/build/libs/wtmi-fabric-1.0.0+1.20.1.jar`
- `forge/build/libs/wtmi-forge-1.0.0+1.20.1.jar`

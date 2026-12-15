# Umsetzungsplan

Stand: Vorbereitung vom 15.12.2026. Das ist die Arbeitsreihenfolge für kommende
Implementierungen. Abgeschlossene Dokumentation ist keine fertige Spielmechanik.
Bestehenden Code schrittweise ersetzen, IDs/Assets weiterverwenden und
Fortschritt mit tatsächlicher Evidenz aktualisieren.

Verbindliche Reihenfolge: Schritt 0 und anschließend Schritte 1–6 für die
aktuelle stabile Cobblemon-Version; danach Schritt 7 für Cobblemon 1.5.2 auf
Minecraft 1.20.1. Die [Versionsstrategie](VERSION_SUPPORT.md) definiert Ziele,
Loader, gemeinsame Mechanik und Abnahme. Keine parallele Legacy-Implementierung,
bevor die moderne Linie stabil ist.

## Vorbereitung

- [x] Git-Historie und betroffene Kernklassen untersuchen.
- [x] Agentenauftrag auf Originaltreue, Tisch-UX und Serverbetrieb ausrichten.
- [x] Befunde, Quellen und Abnahmekriterien festhalten.
- [x] Kompilierende Baseline auf beiden Loadern bestätigen (`bash ./gradlew :common:compileJava :fabric:compileJava :neoforge:compileJava` erfolgreich).

## 0. Zuerst auf die aktuelle stabile Cobblemon-Version modernisieren

- [x] Neueste stabile Version anhand offizieller Releases bestätigt und festgeschrieben: **Cobblemon 1.8.4+1.21.1** (Release 27.10.2026, GitLab-Tag `1.8.4` Commit `b79dbcca`).
- [x] Abhängigkeiten, Metadaten (`gradle/libs.versions.toml`, `fabric.mod.json`, `neoforge.mods.toml`) und Cobblemon-1.8.4-APIs (`SpawnBucket` entfernt, `applyPotentialMarks(double)`) angepasst.
- [x] Cobblemon-1.8.4-Quellcode analysiert und Hook-Nachweise in `docs/research/cobblemon_1_8_4_hooks.md` dokumentiert (0 Mixins benötigt).
- [x] Fabric und NeoForge kompiliert und gebaut; laufender Ingame-Client-/Dedicated-Server-Start steht noch als manuelle Laufzeitprüfung aus.

Abnahme: moderne Linie auf konkret festgeschriebener stabiler Cobblemon-Version 1.8.4+1.21.1 gebaut.

## 1. Originaldaten und Referenzfälle

- [x] Vollständige Zutaten- (35) und Gewürzliste (23 inkl. 5 Herba Mystica & fehlendem `wtmi:yogurt`) recherchiert und abgeglichen (`docs/research/sv_calculator_and_data.md`).
- [x] Calculator-Regeln mit Reihenfolge, Gleichständen, Schwellen und Sonderfällen belegt (`docs/research/sv_calculator_and_data.md`).
- [x] Referenzrevision festgelegt (`cecilbowen/pokemon-sandwich-simulator` Commit `ed87eaeb` als reines Read-Only-Orakel) und 25+ handgeprüfte Referenzfälle erstellt.
- [x] Alle 151 festen Originalrezepte (#1–#151) ohne Lücken und Dubletten erfasst (`common/src/main/resources/data/wtmi/sandwich_recipes/`).

## 2. Datenmodell und reiner Calculator

- [x] Fachliche Werte aus Java in validierte, überschreibbare Datapack-JSONs verschoben (`sandwich_ingredients/`, `sandwich_condiments/`, `sandwich_recipes/`, `power_settings/`, `villager_trades/`).
- [x] Reinen, Java-17-kompatiblen Calculator (`de.zeroskill.wtmi.calculator.*`) ohne Minecraft-/Cobblemon-Abhängigkeit implementiert und mit 28 JUnit-Tests (`SandwichCalculatorTest`) verifiziert.
- [x] Vorschau und Herstellung an denselben Calculator angeschlossen; Preset-Rezepte werden originalgetreu vor Custom-Berechnung geprüft.
- [x] Atomares `WtmiDataManager`-Reload (fail-closed bei ungültigen Datapacks) + GZip-S2C-Sync (`SyncWtmiDataPacket`) + Runtime-Overrides (`WtmiRuntimeOverrides`) implementiert und getestet (`DatapackValidationTest`).
- [x] Alle 151 Originalrezepte automatisiert geprüft (`RecipeCatalogTest`: 0 Lücken, 0 Dubletten, alle Item-IDs auflösbar, exakte Ergebnisse).
- [x] Händlerangebote auf ID-basierte Datapack-Ressourcen mit atomarem Reload ohne Verdopplung umgestellt.
- [x] 3 funktionierende Beispiel-Datapacks unter `docs/example_datapacks/` mitgeliefert und im Test validiert.

## 3. Sicherer Tisch und einfacher Solo-Flow

- [x] Herstellung/Entnahme vollständig serverseitig und atomar gemacht; doppelten `TakeSandwichPacket`-Pfad und fehlerhaften `SecureSlot`-Lock entfernt.
- [x] Rezeptwahl (`PlaceRecipePacket`) und atomares Platzieren aus dem Inventar (inkl. wiederholter Zutaten) implementiert.
- [x] Live-Vorschau von Rezeptname, Sternen, Typ, Power, Level und Dauer vor Verbrauch im `SandwichScreen` eingebaut.
- [x] Shift-Klick (`quickMove`), Slotfilter und volle Inventare behandelt; `PicnicTableBlock.getCodec()` korrigiert.
- [x] Solo-Herstellung ohne Partyverwaltung direkt nutzbar; optionale Mehrspieler-Synchronisation über gemeinsame Tisch-Viewer erhalten.

## 4. Aktive Mahlzeit und Cobblemon-Powers

- [x] Spielerbezogenes `ActiveMealManager`-System (serverseitig, UUID-basiert, O(aktive Spieler), Standard: überlebt Dimensionenwechsel & Tod, überlebt keinen Server-Neustart, neue Mahlzeit ersetzt alte) implementiert und getestet (`ActiveMealManagerTest`).
- [x] Catching (`POKEMON_CATCH_RATE`) und Exp. Point (`WtmiExperienceCalculator`-Wrapper mit Typprüfung am besiegten Pokémon inkl. Exp. Share) umgesetzt.
- [x] Encounter als `WtmiSpawningInfluence` + dünner delegierender `WtmiEncounterSelector`-Wrapper umgesetzt (FormData-Typauflösung, Lv 1/2/3 Erzwingung 50/75/100%, Lv 3 schließt typfremde Kandidaten deterministisch aus, dokumentierter Fallback bei 0 Treffern; getestet in `EncounterSelectionTest`).
- [x] Humungo/Teensy mit originaler Gleichverteilung (128–255 / 160–255 / 192–255 bzw. 0–127 / 0–95 / 0–63) über `WtmiSpawningInfluence.affectSpawn` -> persistentes `Pokemon.setScaleModifier` umgesetzt und getestet (`SizeAndSparklingMathTest`).
- [x] Item Drop (`LOOT_DROPPED`), Sparkling (`SHINY_CHANCE_CALCULATION` + Wild-Spawn-Guard + exakte Zusatzroll-Formel) und Title (`affectSpawn` mit `potentialMarks`-Snapshot/Restore) umgesetzt.
- [x] Optionale, nicht-verpflichtende Addon-Integrationen umgesetzt: Raid Power via `CobblemonRaidDensCompat` (`cobblemonraiddens`, reflektiv) und Egg Power Hatch-Speed via `CobbreedingCompat` (`cobbreeding`, `cobbreeding:timer` DataComponent).
- [x] Leeres `LivingEntityMixin`, veraltete `BasePools`/`ContextualPoolResolver`/`EncounterPowerSelector`/`SpawnDetailMatcher` und fremde Meltan-Dateien unter `data/cobblemon/` entfernt.

## 5. Kooperation, Bedienung und Ingame-Anpassbarkeit

- [x] `SandwichScreen` um durchsuchbaren 151+-Rezeptbrowser, Live-Power-Vorschau, fehlende-Zutaten-Tooltips und responsive Skalierung erweitert.
- [x] Ingame-Admin-Settings-Chest-GUI (`WtmiSettingsMenu`, `/wtmi settings`, OP-Level >= 2 / Singleplayer) zum Live-Anpassen von Dauer, Power-Toggles/Multiplikatoren, Lifecycle-Flags, Encounter-Fallback sowie Datapack-/Config-Reload umgesetzt.
- [x] Vollständige Lokalisierung in Englisch (`en_us.json`) und Deutsch (`de_de.json`, 391 Schlüssel, 100% Parität).
- [ ] Manuelle Ingame-Prüfung (GUI-Skalierungen, kleine Fenster, Multiplayer-Session) im laufenden Spiel durchführen.

## 6. Server- und Releaseprüfung

- [x] Fabric und NeoForge gebaut; 49/49 JUnit-5-Tests bestanden.
- [x] Client-Klassen aus serverseitigen Ladepfaden entfernt (`RegistryHelper`, `RegistryHelperImpl`, `WtmiNetworking` geprüft: 0 `net.minecraft.client`-Referenzen außerhalb `client/`).
- [ ] Live-Dedicated-Server-Start und Ingame-Laufzeitprüfung auf Fabric und NeoForge in einer Laufzeitumgebung mit Client/Server-Start durchführen.

## 7. Danach Port auf Cobblemon 1.5.2 / Minecraft 1.20.1

- [ ] Stabile moderne Linie als Referenz markieren; getrennte Legacy-Linie
  mit Fabric und Forge sowie passendem Java-/Gradle-/Architectury-Setup anlegen.
- [ ] Calculator, Originaldaten und Referenzfälle gemeinsam übernehmen;
  gemeinsam genutzten Java-Code mit Java 17 kompilierbar halten.
- [ ] Cobblemon-1.5.2-Hooks separat prüfen und Adapter implementieren; fehlende
  APIs/Funktionen in einer Feature-Matrix dokumentieren, keine stillen No-ops.
- [ ] Komponenten/NBT, Netzwerk, GUI, Registrierungen und Datapack-Formate
  gezielt portieren; gemeinsame Quelldaten bei Bedarf versionsbezogen ausgeben.
- [ ] Fabric- und Forge-Clients sowie Dedicated Server prüfen. Sämtliche
  Calculator-Referenzfälle auf beiden Linien mit identischen Sollwerten ausführen.
- [ ] Für jede Linie/Loader-Kombination eigene Artefakte und bestätigte
  Abhängigkeiten dokumentieren; spätere Mechanikfixes auf beide Linien übertragen.

Abnahme: zwei geprüfte Versionslinien mit vier Ziel-/Loader-Artefakten;
gleiches belegtes Calculator-Verhalten, gesondert bestätigte Power-Unterstützung
und vollständige Server-/Tischprüfung pro Ziel. Keine automatische Zusage für
Zwischenversionen oder Welt-Downgrades.

## Nächster konkreter Einstieg

Baseline-Build ermöglichen und zuerst Schritt 0 abschließen, danach Schritt 1.
Anschließend den
Calculator aus SandwichUtil herauslösen und gegen die belegten Fälle portieren.
Kein zweiter paralleler Calculator und keine weiteren Encounter-Speziallösungen,
bevor der gemeinsame fachliche Kern überprüfbar ist.

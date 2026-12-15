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
- [ ] Kompilierende Baseline auf beiden Loadern bestätigen. Der erste Versuch
  scheiterte vor Kompilierung am Gradle-Cachezugriff, siehe BASELINE.md.

## 0. Zuerst auf die aktuelle stabile Cobblemon-Version modernisieren

- [ ] Neueste stabile Version anhand offizieller Releases erneut bestätigen
  und Ziel festschreiben; Recherchestand 15.12.2026: 1.8.4 / Minecraft 1.21.1.
- [ ] Ausgangszustand und Buildfehler erfassen; anschließend Abhängigkeiten,
  Metadaten, Toolchain und tatsächliche Cobblemon-Aufrufe auf das neue Ziel
  abstimmen. Artefaktkoordinaten vor Übernahme prüfen.
- [ ] Bisherige 1.7.1-Hook-Recherche für die neue Zielversion erneuern;
  weggefallene/geänderte APIs und bessere Erweiterungspunkte dokumentieren.
- [ ] Fabric und NeoForge kompilieren, Clients und Dedicated Server starten;
  Tisch, Inventar, Sandwich-Verzehr und registrierte Handler auf Laufzeitfehler prüfen.

Abnahme: moderne Linie auf konkret festgeschriebener stabiler Cobblemon-Version
gebaut und gestartet; keine bloße Versionsnummer-Änderung. Bekannte fachliche
Prototypfehler bleiben sichtbar erfasst und werden in den folgenden Schritten
behoben. Das Upgrade allein ist kein Nachweis der Originaltreue.

## 1. Originaldaten und Referenzfälle

Erstes fachliches Ziel nach dem Upgrade: ein belegter Datensatz und ausführbare,
unabhängige Referenzfälle. Mit ItemsInit, SandwichUtil und den vorhandenen
Rezeptdaten beginnen; die Rechercheanforderungen stehen in RESEARCH.md.

- [ ] Vollständige Zutaten-/Gewürzliste einschließlich Herba und Stückbezug
  recherchieren; vorhandene IDs und Abweichungen zuordnen.
- [ ] Calculator-Regeln mit Reihenfolge, Gleichständen, Schwellen und
  Sonderfällen belegen; offene Punkte konkret benennen.
- [ ] Referenzrevision festlegen und handgeprüfte Ergebnisfälle erstellen.
- [ ] Alle 151 festen Originalrezepte anhand ihrer Spielnummern erfassen:
  Mengen, Varianten, Namen, Powers und gegebenenfalls Freischaltung; keine
  Lücken oder Dubletten. Bestehende zwei Prototyprezepte nicht als Referenz nutzen.

Abnahme: Jede übernommene Zahl hat Herkunft und Bezugsgröße. Fälle für normale
und Herba-Sandwiches, wiederholte Zutaten, Gleichstände und Grenzwerte besitzen
unabhängig belegte Sollwerte. Kein Import unklar lizenzierter Implementierung.

## 2. Datenmodell und reiner Calculator

Vorgesehene Verantwortlichkeiten, keine Pflicht zu einem großen Framework:

| Bereich | Verantwortung |
| --- | --- |
| Daten | Unveränderliche Zutaten-/Gewürzdefinitionen, Rezepte und Regeltabellen; Codecs und atomarer Reload |
| Calculator | Eingabe mit Mengen/Stücken/Kontext → Ergebnis mit Qualität und geordneten Kräften |
| Herstellung | Validierte Inventartransaktion, verbraucht erst nach erfolgreicher Prüfung |
| Aktive Mahlzeit | Spielerzustand, Ersetzung, Restdauer und Lebenszyklus |
| Cobblemon-Anbindung | Kleine Adapter auf belegte Hooks; keine zweite Mechanikengine |
| Bildschirm/Netzwerk | Serverzustand darstellen und Absichten übertragen |

- [ ] Fachliche Werte aus Java in validierte, überschreibbare Daten verschieben.
  Itemregistrierung und Berechnungsdaten sauber trennen.
- [ ] Reinen Calculator implementieren; keine Mutation der Eingabemaps und
  kein zufälliges Tie-Breaking durch Iterationsreihenfolgen.
- [ ] Vorschau und Herstellung an denselben Calculator anschließen.
  Rezeptmodus ebenfalls darüber führen, außer belegte Original-Sonderregeln.
- [ ] Ungültige Datapacks mit konkretem Dateipfad/Fehler melden und ohne
  teilweise übernommene Daten behandeln; Client-Datenstand synchronisieren.
- [ ] Vorhandene Sandwich-Daten beim Lesen validieren und Migration regeln.
- [ ] Händlerangebote ebenso auf echte Datapack-Ressourcen umstellen:
  Ergänzen, Ersetzen, Deaktivieren und atomarer Reload. Verhalten bereits
  erzeugter Händlerangebote dokumentieren und prüfen.
- [ ] Beispiel-Datapacks für eigenes Rezept, geänderten Trade, Encounter-Regel
  und Größenverteilung mitliefern; gemeinsame Fachdaten für beide Versionslinien.

Abnahme: Referenzfälle exakt gleich, Grenzwerte geprüft, reproduzierbarer
Vergleich größerer Eingabemengen mit der Referenz, keine ungewollte Änderung
durch Map- oder Slotreihenfolge. Datapack-Override und fehlerhafter Reload sind
geprüft. Vorschau und Herstellung liefern identische Kräfte.
Zusätzlich sind Original-Rezeptnummern 1–151 vollständig und alle Item-IDs
auflösbar. Sämtliche Originalrezepte werden gegen ihre belegten Ergebnisse
geprüft. Ein höher priorisiertes Datapack ändert tatsächlich Rezept/Trade/Power-
Daten; Rücknahme des Packs und Reload stellen den Standard wieder her.

## 3. Sicherer Tisch und einfacher Solo-Flow

- [ ] Herstellung/Entnahme vollständig serverseitig und atomar machen;
  normalen Slotzugriff und Take-Paket auf einen Entnahmeweg zusammenführen.
- [ ] Rezeptwahl und tatsächliches Platzieren aus dem Inventar implementieren;
  fehlende Zutaten verständlich anzeigen. Bestehende Platzhalter ersetzen.
- [ ] Vorschau von Typ, Power, Level und Dauer vor Verbrauch anzeigen.
- [ ] Shift-Klick, Slotfilter, volle Inventare und Fehlversuche korrekt behandeln.
- [ ] Ergebnis ohne Partyverwaltung solo herstellen und nehmen können.
- [ ] Schließen, Entfernen eines Tischteils, Chunk-Unload und Inventarpersistenz
  ohne verlorene oder doppelte Items behandeln; vorhandene Limits prüfen.

Abnahme: Zutaten werden genau einmal verbraucht, Ergebnis genau einmal
ausgegeben. Wiederholte Pakete, ungültige Handler und zwei gleichzeitige
Entnahmen erzeugen keine Duplikate. Fehlende Zutaten/veraltete Vorschau führen
zu keiner Teilherstellung. Slot-/Inventarinteraktionen funktionieren normal.

## 4. Aktive Mahlzeit und erste Cobblemon-Powers

- [ ] Persistenzentscheidungen aus RESEARCH.md festlegen und dokumentieren;
  kontrollierte Ersetzung einer Mahlzeit und zentrale Abfrage aktiver Kräfte.
- [ ] Catching und Exp. Point anhand bestätigter Events umsetzen; Originalwerte
  und Typ-/Besitzerzuordnung zuvor belegen.
- [ ] Encounter als Modifier/Influence untersuchen und damit implementieren,
  soweit Originalmechanik darstellbar. Vorhandenen Selektor nicht blind ersetzen.
- [ ] Encounter Level 3 deterministisch prüfen: keine typfremde Auswahl bei
  gültigen Zieltyp-Kandidaten; auch Dualtypen, Formen, Spielerüberlappung und
  leerer Zieltyp-Pool. Level 1/2 nicht mit bloßen Quoten verwechseln.
- [ ] Größenbereiche aus Originaldaten gleichverteilt ziehen; Cobblemon-Mapping
  und Speicherung am Pokémon separat nachweisen. Grenzwerte und Verteilung,
  Spawnquellen, Typzuordnung und Verhalten nach Fang/Reload/Ablauf prüfen.
- [ ] Item Drop, Sparkling, Größen- und Title-Powers jeweils erst nach eigenem
  Hook-/Mechaniknachweis umsetzen. Egg/Raid auf verfügbare Basissysteme prüfen.
- [ ] Leeres LivingEntityMixin und nicht mehr benötigte Spawn-Infrastruktur
  nach Funktionsprüfung entfernen; notwendige Restzugriffe dokumentieren.

Abnahme je Power: mit/ohne Buff, falscher Typ, zwei Spieler mit unterschiedlichen
Kräften, Ablauf, Dimensionenwechsel und Neustart prüfen. Passive Baseline und
vorhandene Fremdmodifikatoren bleiben erhalten. Keine Kräfte fremder Spieler;
keine global veränderten Spawn-Definitionen oder nach Ablauf aktiven Caches.
Für Encounter und Größen gelten zusätzlich die vollständigen Fälle aus
[MECHANICS_REQUIREMENTS.md](MECHANICS_REQUIREMENTS.md).

## 5. Kooperation und Cobblemon-Bediengefühl

- [ ] Aktuelle Cobblemon-GUIs als visuelle/interaktive Referenz ansehen und den
  Tisch daran ausrichten; bestehende Picknicktextur als Ausgangspunkt bewerten.
- [ ] Gemeinsames Herstellen optional anbieten. Teilnahme/Bereitschaft
  synchronisieren, Mengen nach belegter Multiplayer-Regel behandeln.
- [ ] Wenn Einladungen/Slotbesitz bleiben: ohne Befehle bedienbar machen und
  sämtliche Rechte, Abbruch- und Persistenzpfade vervollständigen.
- [ ] DE-/EN-Texte, lange Namen, kleine Fenster, mehrere GUI-Skalierungen,
  Tastaturfokus, Tooltips und volle Inventare im Spiel prüfen.

Abnahme: Ein neuer Spieler kann ohne Wiki ein Sandwich herstellen und seine
Kräfte verstehen. Zwei Spieler sehen konsistente Zustände. Spielerwechsel,
Disconnect und neue Herstellungsrunden umgehen keine Ergebnisansprüche.
Screenshot-/Ingame-Prüfung mit konkreten Beobachtungen dokumentieren.

## 6. Server- und Releaseprüfung

- [ ] Fabric und NeoForge bauen; beide Clients und Dedicated Server starten.
- [ ] Client-Klassen aus serverseitigem Ladepfad ausschließen und prüfen.
- [ ] Reload, Stop/Start, Logout/Rejoin und Dimensionenwechsel testen; keine
  alten Listener-, Spieler- oder Poolreferenzen nach Lifecycle-Wechseln.
- [ ] Aufwändige Spawn-Scans vermeiden; unter dokumentierter Spieler-/Spawnlast
  messen, bevor Performanceversprechen gemacht werden.
- [ ] Serverkonfiguration, Datapack-Beispiele und Grenzen unterstützter Powers
  dokumentieren; optionale Integrationen dürfen keine Pflichtabhängigkeit sein.

Abnahme: nachvollziehbarer Prüfbericht pro Loader mit Umgebung und Ergebnissen;
bekannte Abweichungen vom Original und nicht unterstützte Kräfte offen benennen.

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

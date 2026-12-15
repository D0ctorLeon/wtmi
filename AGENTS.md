# WTMI – Arbeitsauftrag für Coding-Agenten

## Produktziel

Way Too Many Ingredients bringt die Sandwich-Berechnung und Meal Powers aus
Pokémon Scarlet und Violet so originalgetreu wie möglich nach Cobblemon.
Ein verständlicher Picknicktisch, überprüfbare Originalmechaniken und
zuverlässiger Serverbetrieb sind gemeinsame Anforderungen.

WTMI ist eine Mechanik-Portierung. Zutaten, Gewürze, Sandwiches und der Tisch
gehören dazu; sachfremde Pokémon-Mechaniken gehören nicht dazu. Kräfte verändern
Wahrscheinlichkeiten, Raten und Ergebnisse über vorhandene Cobblemon-Systeme.

## Einstieg und bisherige Absicht

1. Lies [README.md](README.md), [Bestandsaufnahme](docs/BASELINE.md),
   [Umsetzungsplan](docs/IMPLEMENTATION_PLAN.md) und die für die Aufgabe
   relevanten [Rechercheanforderungen](docs/RESEARCH.md).
   Für Encounter, Größen, Rezeptvollständigkeit und Anpassbarkeit zusätzlich
   die [konkreten Mechanikanforderungen](docs/MECHANICS_REQUIREMENTS.md) lesen.
2. Prüfe Git-Status und Historie der betroffenen Dateien. Commit-Nachrichten
   allein erklären die bisherigen Versuche nicht.
3. Verwende bestehende Assets, IDs, Tischvarianten und gute Implementierungen
   weiter. Alte Versuche zeigen die Absicht, beweisen aber keine korrekte
   Mechanik. Kein pauschales Zurücksetzen oder blindes Neuschreiben.
4. Arbeite in kleinen, vollständigen Schritten. Recherche mündet in
   Implementierung, sobald die benötigten Regeln belegt sind. Pflege den
   Fortschritt im Umsetzungsplan; vermeide endlose Planungsschleifen.

## Versionsstrategie und technischer Rahmen

- Verbindliche Reihenfolge: zuerst die aktuelle stabile Cobblemon-Version
  modernisieren und fertigstellen, danach Cobblemon 1.5.2 auf Minecraft 1.20.1
  portieren. Siehe [Versionsstrategie](docs/VERSION_SUPPORT.md).
- Stand 15.12.2026: modernes Ziel Cobblemon 1.8.4 / Minecraft 1.21.1 / Java 21 /
  Fabric und NeoForge. Vor Beginn eines Upgrades das neueste stabile Release
  erneut anhand offizieller Quellen prüfen und konkret festschreiben.
- Legacy-Ziel: Cobblemon 1.5.2 / Minecraft 1.20.1 / Java-17-kompatibler Build /
  Fabric und Forge. Forge und NeoForge nicht gleichsetzen.
- Der aktuelle Prototyp deklariert noch 1.7.1+1.21.1 in gradle/libs.versions.toml.
  Das ist der Ausgangszustand, nicht das neue Entwicklungsziel.
- Gemeinsame Mechanik in common, Plattform-Glue in den Loader-Modulen.
- Das Upgrade auf die aktuelle stabile Zielversion ist beauftragt und hat
  Vorrang vor den fachlichen Implementierungsschritten. Versionswechsel samt
  API-Anpassungen und Tests dokumentieren; kein bloßes Anheben der Versionszahl.
- Calculator, Originaldaten und Referenzfälle gemeinsam pflegen. Minecraft-,
  Loader- und Cobblemon-Anbindung versionsbezogen trennen. Geteilter Java-Code
  muss zum Legacy-Ziel passen; Java-21-spezifischen Code dort nicht voraussetzen.
- Keine Universal-JAR oder pauschale Unterstützung aller Zwischenversionen
  behaupten. Für jede Ziel-/Loader-Kombination ein eigenes geprüftes Artefakt.
- Bestehende Welten, Item-IDs und gespeicherte Sandwich-Daten bei Migrationen beachten.

## Recherche vor Mechanikänderungen

Für alle Zutaten und Gewürze die Originalwerte recherchieren: Geschmack,
Power-Punkte, Typ-Punkte, Stückzahl und Bezugsgröße der Werte. Negative und
fehlende Werte unterscheiden. Herba Mystica und Sonderfälle ausdrücklich
erfassen. Bestehende Java-Werte nicht ungeprüft als Originaldaten übernehmen.

Für jede Calculator-Regel Quelle, Versionsstand und erwartete Referenzfälle
dokumentieren. Gleichstände, Reihenfolgen, Rundung, Grenzwerte, Stückverluste,
Qualität, Multiplayer und Sonderregeln gehören zur Berechnung. Ein bekannter
Simulator ist eine Vergleichsreferenz; seine Übereinstimmung mit dem Spiel ist
zu prüfen. Konflikte zwischen Quellen sichtbar auflösen.

Für jede Power vor Umsetzung festhalten:

- belegtes Verhalten in Scarlet/Violet und betroffene Pokémon bzw. Spieler;
- Cobblemon-Klasse/Methode/Event mit versionsgebundenem Quelllink;
- Datenfluss und Aufrufort: Zeitpunkt, zuständiger Spieler, Änderbarkeit;
- warum der Hook passt und wie vorhandene Modifikatoren erhalten bleiben;
- Grenzen der Portierung und passende Tests.

Öffentlich lesbarer Code ist kein Freibrief zum Kopieren. Bei Übernahmen
Lizenzbedingungen und Attribution prüfen; vorzugsweise die API direkt nutzen.
Referenz-Repositories ausschließlich lesen. Die früheren Pfade
/home/jules/reference-repos/cobblemon und .../cobblemon-showdown sind optionale
Umgebungspfade, keine Voraussetzung. Lokale Sources/JAR-Sources oder den
öffentlichen Quellcode der passenden Version verwenden.

## Calculator: überprüfbare 1:1-Portierung

- Reine, deterministische Berechnung ohne World-, GUI-, Netzwerk- oder
  Inventarzugriffe; Eingaben nicht verändern.
- Tatsächlich verwendete Mengen/Stücke und alle recherchierten Kontextwerte
  berücksichtigen. Keine Abhängigkeit von HashMap-Iteration oder GUI-Slotreihenfolge,
  außer die Originalregel verlangt diese Reihenfolge.
- Vorschau, freie Herstellung und Rezeptmodus verwenden dieselbe geprüfte
  Berechnung. Belegte Original-Sonderregeln explizit modellieren.
- Rezeptnamen oder hinterlegte Ergebnislisten dürfen Berechnungsfehler nicht
  verdecken. Rezeptabgleich muss Mengen korrekt berücksichtigen.
- Keine pauschale Regel wie „Herba bedeutet Level 3“ ohne Beleg.
- Originaltreue erst behaupten, wenn Referenzfälle und Grenzfälle bestehen.
  Bewusste Cobblemon-Anpassungen getrennt dokumentieren.

## Daten statt Balance im Java-Code

Zutatenwerte, Gewürzwerte, Rezeptdaten, numerische Calculator-Tabellen,
Power-Werte und Dauer gehören in validierte Daten, vorzugsweise Datapack-JSON
mit Codecs. Java implementiert Algorithmus und Integration. Statische
Minecraft-Itemregistrierung darf Java benötigen; fachliche Werte davon trennen.

Resource-Reload statt ausschließlich Classpath-Laden verwenden. IDs,
Wertebereiche, Referenzen, Datenversion und vollständige Tabellen prüfen.
Ein fehlerhafter Reload darf keinen teilweise aktualisierten Zustand freigeben.
Serverdaten bestimmen Ergebnisse; Clients erhalten den benötigten Datenstand.
Serverbetreiber können Werte überschreiben. Abweichungen vom Originalprofil
müssen erkennbar sein. Keine externen Datenbank- oder Webdienstpflichten.

Datapack-Anpassbarkeit ist eine Kernfunktion: auch Händlerangebote, feste
Sandwich-Rezepte, Encounter-Regeln und Größenverteilungen einbeziehen.
Standardmäßig alle 151 festen Scarlet/Violet-Rezepte mit Mengen und belegten
Ergebnissen ausliefern; Vollständigkeit über Originalnummern nachweisen.
Eigene Rezepte/Trades ergänzen, vorhandene ersetzen oder deaktivieren können.
Überschreibungs-/Reload-Verhalten und Auswirkungen auf bestehende Händler
ausdrücklich dokumentieren. Eine JSON innerhalb der JAR allein ist kein
Datapack-Support. Serverdatapacks bestimmen Multiplayer-Ergebnisse.

## Cobblemon zuerst, Mixins nur für belegte Lücken

Zuerst Events, öffentliche Methoden, Properties, Aspekte und vorhandene
Modifier-/Influence-Systeme untersuchen und passend verwenden. Keine parallele
Spawn-, Capture-, XP-, Mark- oder Loot-Engine pflegen.

Ziel: keine zusätzlichen Mixins, sofern öffentliche Erweiterungspunkte genügen.
Für eine unvermeidbare Lücke dokumentieren: fehlender Hook, geprüfte
Alternativen, engster Injection-Punkt, Versionsbindung und Prüfung der
Entfernbarkeit. Kein pauschales Verbot, das zu einer größeren Kopie des
Cobblemon-Systems führt. Leere/überflüssige Mixins nach Prüfung entfernen.

Vorhandene Selektoren und Modifikatoren anderer Mods erhalten. Ohne aktive
Power muss Cobblemons normales Verhalten erhalten bleiben. Keine globalen
Buffs oder Mutation geteilter Spawn-Definitionen.

Encounter Level 3 muss bei vorhandenen gültigen Zieltyp-Kandidaten die Auswahl
anderer Typen ausschließen; ein großer Gewichtsmultiplikator reicht nicht.
Die genaue Originalregel einschließlich „wenn möglich“ und Sonderfällen
recherchieren. Keine ungültigen Biome-/Zeit-/Dimensionsspawns erzwingen.
Humungo/Teensy anhand der belegten Originalverteilungen implementieren;
Level 3 bedeutet nicht automatisch Maximal-/Minimalgröße. Ein Größenwert des
erzeugten Pokémon bleibt nach Ablauf der Spieler-Power erhalten. Details und
Abnahmefälle stehen in den Mechanikanforderungen.

## Picknicktisch und Bedienung

Der normale Weg ist: öffnen → Rezept wählen oder Zutaten einsetzen → Kräfte
mit Typ, Stufe und Dauer sehen → herstellen → nehmen/essen.
Solo erfordert keine Party-Verwaltung. Gemeinsames Herstellen ist optional;
keine Konsolenbefehle für den normalen Weg.

Rezeptsuche, fehlende Zutaten, Vorschau, Slot-Hinweise und Shift-Klick sinnvoll
umsetzen. Geschmackstabellen und Debug-Werte müssen nicht im Hauptbildschirm
stehen. Cobblemon-Bildschirme als konkrete Gestaltungsreferenz untersuchen.
Texte lokalisieren, mindestens Deutsch und Englisch berücksichtigen.

GUI-Arbeit auch im laufenden Spiel prüfen: kleine Fenster, GUI-Skalierung,
lange Texte, Tastaturfokus, Inventarinteraktionen und Multiplayer. Eine Textur
oder ein erfolgreicher Build allein belegt kein gutes Bediengefühl.

## Server und Lebenszyklus

- Herstellung, Inventaränderungen und Effekte sind serverautoritativ. Pakete
  enthalten Absichten; der Server prüft Handler, Zugriff, Entfernung, Tischzustand,
  Mengen, Rezept-ID und wiederholte/veraltete Aktionen.
- Herstellung und Entnahme atomar ausführen. Zutaten genau einmal verbrauchen;
  kein Duplizieren über Ergebnis-Slot, Shift-Klick oder Entnahme-Paket.
- Kein Client-Klassenladen auf Dedicated Servern. Beide Loader prüfen.
- Kräfte sind spielerbezogen und zeitlich begrenzt. Dimensionenwechsel darf
  sie nicht verlieren lassen oder verlängern.
- Aktive Kräfte überleben standardmäßig keinen Server-Neustart. Vor Umsetzung
  Logout, Tod, Respawn und neues Sandwich ausdrücklich regeln und mit dem
  Original abgleichen. Vanilla-Status-Effekt-NBT allein erfüllt die Neustartregel nicht.
- Zusammensetzung mit anderen Mods ermöglichen; mehrere Mahlzeiten dürfen
  nicht unkontrolliert Kräfte akkumulieren. Ersetzungsregeln recherchieren.
- Tisch-/Inventarpersistenz und aktive Buffs getrennt behandeln. Cache-,
  Listener- und Spielerreferenzen bei Stop/Logout/Reload korrekt aufräumen.
- Keine Vollscans von Welt, Spielern oder allen Spawns pro Tick. Aufwand an
  tatsächliche Ereignisse binden; Reload-/Cache-Invalidierung dokumentieren.

## Abnahme und Berichte

Tests auf Verhalten ausrichten: Calculator gegen unabhängige Referenzfälle,
Multiplayer-Zuordnung, Ablauf und Herstellungstransaktionen. Für UI zusätzlich
manuelle Spielszenarien. Auf beiden Loadern kompilieren und Dedicated-Server-
Start prüfen, soweit die Umgebung es ermöglicht. Blockierte Prüfungen samt
Ursache melden; nicht als bestanden verbuchen.

Für Änderungen kurz berichten: Ergebnis, Mechanikquellen, genutzter Cobblemon-
Hook, ausgeführte Prüfungen und verbleibende Grenzen. Keine unbelegten
„1:1“, „fertig“ oder „serveroptimiert“-Behauptungen.

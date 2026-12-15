# Recherchegrundlage und Nachweise

Stand: 15.12.2026. Diese Datei bereitet die vollständige Recherche vor.
Es wurden noch kein vollständiger Originaldatensatz und kein validierter
Calculator importiert. Vorhandene Zahlen im Prototyp sind keine Referenz.

Die [Mechanikanforderungen](MECHANICS_REQUIREMENTS.md) konkretisieren die
besonders wichtigen Fälle für Encounter, Größen und vollständige Spielrezepte.
Sie enthalten erste recherchierte Originalregeln; Hook-Eignung und sämtliche
Sonderfälle müssen auf beiden Zielversionen nachgewiesen werden.

## Quellen für Scarlet/Violet

| Quelle | Zweck | Stand dieser Vorbereitung |
| --- | --- | --- |
| [Serebii: Sandwich Ingredients](https://www.serebii.net/scarletviolet/sandwichingredients.shtml) | Zutaten-/Gewürzwerte und Stückzahlen vergleichen | Als Datenquelle gefunden; vollständiger Abgleich offen |
| [Bulbapedia: Sandwich](https://bulbapedia.bulbagarden.net/wiki/Sandwich) | Einstieg in Geschmacks-, Power-, Typ- und Ergebnisregeln | Regelrecherche und Grenzfallprüfung offen |
| [cecilbowen: pokemon-sandwich-simulator](https://github.com/cecilbowen/pokemon-sandwich-simulator) | Unabhängige ausführbare Vergleichsreferenz und Datenhinweise | Repository/README angesehen; Algorithmus, Lizenz und Fehlerfälle noch prüfen |
| [Simulator: Rezeptdaten](https://github.com/cecilbowen/pokemon-sandwich-simulator/blob/master/src/data/sandwiches.json) | Rezeptkatalog mit eigener Berechnung abgleichen | Gefunden; nicht importiert |
| [Bulbapedia: Sandwich recipe](https://bulbapedia.bulbagarden.net/wiki/Sandwich_recipe) | Vollständiger Katalog der 151 festen Rezepte | Katalogumfang bestätigt; Einzelabgleich und Import offen |
| [Bulbapedia: Size and weight variation](https://bulbapedia.bulbagarden.net/wiki/Size_and_weight_variation#Pokémon_Scarlet_and_Violet) | Größenverteilung, Spielversionsunterschiede und Ausnahmen | Gleichverteilung im Power-Bereich nachgelesen; Cobblemon-Mapping offen |

Referenz-Simulator auf einen konkreten Commit festlegen, bevor erwartete
Testresultate daraus erzeugt werden. Zusätzlich Beispiele mit dokumentiertem
Spielergebnis oder einer weiteren unabhängigen Quelle bestätigen. Bei
Widersprüchen Ursache und Entscheidung festhalten; kein Simulator allein
beweist vollständige Originaltreue. Für kopierte Daten/Code Lizenz und
Attribution dokumentieren. Externe Quellen werden nur in der Entwicklung
benötigt, niemals beim normalen Serverstart oder Herstellen.

## Erster Rechercheauftrag: Daten und Calculator

Ein Inventar aller Originalzutaten und Gewürze erstellen und mit bestehenden
WTMI-IDs abgleichen. Je Eintrag erfassen:

- Original-ID/Name, WTMI-ID und Kategorie;
- Stückzahl je Portion und Bezugsgröße der Werte: Stück oder Portion;
- alle Geschmacks-, Power- und Typwerte einschließlich negativer Werte;
- Sonderkennzeichen, etwa Herba Mystica;
- Quelle mit Abschnitt/Dateipfad, Revision oder Abrufdatum und Prüfstatus.

Algorithmus in Auswertungsreihenfolge dokumentieren: gültige Eingabe und
Solo-/Multiplayer-Limits, Summierung, Geschmackskombinationen und ihre
Richtung, Gleichstandsregeln, Sonderboni, Qualität, Typzuordnung,
Stufengrenzen und abschließende Powers. Auch Egg Power und gegebenenfalls
typunabhängige Ausgaben ausdrücklich modellieren.

Abdecken: kein/ein/mehrere Herba, negative Summen, identische Zutaten,
Gleichstände in jeder Rangliste, jede Stufengrenze knapp darunter/darauf/darüber,
verlorene Stücke und oberes Brot, soweit rechnerisch relevant. Für eine
Minecraft-Bedienung ohne Stapelphysik den verwendeten Originalkontext festlegen;
keine versteckten Zufallsverluste erfinden. Mehrspieler-Mengen und Verteilung
der Portionen separat recherchieren.

Referenzfälle enthalten Eingabe, Kontext, erwartete Qualität und geordnete
Kräfte mit Typ/Stufe sowie Beleg und Referenzrevision. Erwartete Werte werden
nicht mit WTMI selbst erzeugt. Größerer Vergleich mit dem festgelegten Simulator
ergänzt die handgeprüften Fälle; Zufallseingaben reproduzierbar erzeugen.

## Cobblemon-Version und bisher bestätigte Erweiterungspunkte

Die folgenden Nachweise stammen aus dem alten Prototypziel 1.7.1. Das neue
Primärziel ist die aktuelle stabile Version, Stand 15.12.2026: 1.8.4.
Vor Implementierungen alle benötigten Klassen und Aufrufpfade für diese
Version erneut prüfen. Für den späteren 1.5.2-Port sind eigene Nachweise nötig;
API-Verfügbarkeit nicht aus der modernen Linie ableiten.
Releasequellen und Plattformen stehen in der [Versionsstrategie](VERSION_SUPPORT.md).

Die Projektabhängigkeit nennt 1.7.1+1.21.1. Der öffentliche
[Tag 1.7.1](https://gitlab.com/cable-mc/cobblemon/-/tags/1.7.1) ist vorhanden.
Die folgenden versionierten Quellen wurden gelesen. Das bestätigt ihre
Existenz und die beschriebenen Schnittstellen, noch nicht jeden Aufrufpfad
oder die Eignung für eine exakte Scarlet/Violet-Portierung.

- [CobblemonEvents.kt](https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.1/common/src/main/kotlin/com/cobblemon/mod/common/api/events/CobblemonEvents.kt):
  enthält Catch-, XP-, Loot-, Shiny- und Spawn-Events.
- [PokemonCatchRateEvent.kt](https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.1/common/src/main/kotlin/com/cobblemon/mod/common/api/events/pokeball/PokemonCatchRateEvent.kt):
  Fangrate ist veränderbar; Werfer und Ziel-Pokémon sind zugänglich. Daher ein
  geeigneter Kandidat für einen spieler-/typbezogenen Fangratenmodifikator.
- [ExperienceGainedEvent.kt](https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.1/common/src/main/kotlin/com/cobblemon/mod/common/api/events/pokemon/ExperienceGainedEvent.kt):
  Pre erlaubt Mengenänderung und liefert Empfänger und Quelle. Gegnerbezug und
  berechtigten Besitzer zusätzlich über den Kampfkontext untersuchen.
- [ShinyChanceCalculationEvent.kt](https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.1/common/src/main/kotlin/com/cobblemon/mod/common/api/events/pokemon/ShinyChanceCalculationEvent.kt):
  bietet Modifikationsfunktionen mit Spieler und Pokémon. Roll-Semantik und
  tatsächliche Auswertung am Aufrufort prüfen, bevor eine Formel gewählt wird.
- [SpawningInfluence.kt](https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.1/common/src/main/kotlin/com/cobblemon/mod/common/api/spawning/influence/SpawningInfluence.kt):
  bietet unter anderem affectWeight, affectAction und isExpired. Das ist der
  erste Kandidat für Encounter-Modifikation ohne Ersatz der gesamten Selektion.

Die Quellen verwenden Cobblemons eigene Mapping-Namen. Java-Aufrufe müssen
zusätzlich gegen die tatsächlich remappte Projektabhängigkeit kompilieren.

## Nachweis je Power

| Power | Ausgangspunkt | Vor Implementierung noch klären |
| --- | --- | --- |
| Encounter | SpawningInfluence.affectWeight; bestehende WTMI-Selektoren als Absichtshinweis | Originalverteilung, geeigneter Anbindungsort, Ablauf, kein Zieltyp vorhanden, Spawn-Bedingungen/Buckets/andere Mods erhalten |
| Catching | POKEMON_CATCH_RATE / PokemonCatchRateEvent | Originalmultiplikator und Reihenfolge, Ratenlimits, betroffener Werfer und Zieltyp |
| Exp. Point | EXPERIENCE_GAINED_EVENT_PRE / ExperienceGainedEvent.Pre | Welches besiegte Pokémon den Typ bestimmt; Zuordnung zum Empfängerbesitzer; keine Boni fremder Kampfteilnehmer |
| Item Drop | LOOT_DROPPED; Klasse und Aufrufpfad noch lesen | Originalmaterialien versus Cobblemon-Loot, Mengen-/Roll-Semantik, Spielerverantwortung und mutable Drops |
| Sparkling | SHINY_CHANCE_CALCULATION / ShinyChanceCalculationEvent | Exakte zusätzliche Versuche, Kombination mit bestehenden Chancen, relevante Spawnarten |
| Humungo / Teensy | SpawningInfluence und POKEMON_ENTITY_SPAWN als Kandidaten | Originalverteilung und Cobblemon-Größenmodell; kein angenommenes lineares Mapping |
| Title | Mark-System und Spawn-Kontext untersuchen | Anwendbare Marks, Bedingungen, normale Rolls und Zusatzrolls, Zeitpunkt der Markvergabe |
| Egg | Zucht-/Ei-System der Zielversion untersuchen | Gibt es eine passende Basismechanik? Ohne diese keine eigene globale Zuchtengine vortäuschen |
| Raid | Raid-/Belohnungssystem der Zielversion untersuchen | Verfügbarkeit eines passenden Basissystems; optionale Integration ausdrücklich benennen |

Fehlt ein Basissystem, Power als noch nicht unterstützt dokumentieren. Kein
wirkungsloses Spielergebnis als fertige Power ausgeben. Calculator-Originaltreue
und tatsächlich verfügbare Cobblemon-Effekte getrennt ausweisen.

Ein abgeschlossener Power-Nachweis enthält Originalquelle, genaue
Cobblemon-Methode und Aufrufort, Zuordnung des Spielers/Targets, Modifikations-
reihenfolge, Ablaufstrategie, Abweichungen sowie Prüfung mit und ohne Buff.

## Persistenzentscheidungen

Fest steht: spielerbezogener, zeitlich begrenzter Zustand; Dimensionenwechsel
erhält ihn; aktive Kräfte werden standardmäßig nicht über Neustarts gespeichert.
Vor Implementierung in einer kurzen Entscheidung ergänzen: Tick- oder Echtzeit,
Logout/Rejoin, Tod/Respawn, Ersetzung durch neue Mahlzeit und Verhalten bei
Datapack-Reload. Tischinventare und fertige Sandwich-Items sind davon getrennt.

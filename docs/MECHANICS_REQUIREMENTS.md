# Konkrete Anforderungen an Originaltreue und Anpassbarkeit

Stand: 15.12.2026. Diese Anforderungen ergänzen AGENTS.md und den Umsetzungsplan.
Zuerst die aktuelle stabile Cobblemon-Version modernisieren, anschließend die
Mechaniken implementieren, danach auf 1.5.2 / Minecraft 1.20.1 portieren.
Die folgenden Originalregeln sind recherchierte Ausgangspunkte, noch keine
Bestätigung einer funktionierenden Cobblemon-Implementierung.

## Jede Power bekommt einen fachlichen Nachweis

Nicht nur Calculator-Eingaben, auch die tatsächliche Wirkung recherchieren:
betroffenes Pokémon, zuständiger Spieler, Trigger, Stufenwerte, Sonderfälle,
Wahrscheinlichkeitsmodell und Zusammensetzung mit anderen Effekten. Dabei
Scarlet/Violet von anderen Pokémon-Spielen und gegebenenfalls verschiedenen
Spielpatches unterscheiden. Die Ziel-Spielversion des Originalprofils festhalten.

Erst danach den passenden öffentlichen Cobblemon-Hook der jeweiligen Linie
belegen. Annäherungen als solche dokumentieren und nicht als Originalmechanik
ausliefern. Originalprofil und vom Server angepasste Daten unterscheiden.

## Encounter Power: Typ erzwingen statt nur stärker gewichten

Die [Originalbeschreibung](https://bulbapedia.bulbagarden.net/wiki/Sandwich#Encounter_Power)
nennt eine Chance von 50 / 75 / 100 Prozent, einen Typ zu erzwingen, sofern
möglich. Das ist keine einfache Multiplikation der Typgewichte.

Für die Umsetzung die gültigen Begegnungen zunächst durch Cobblemons normale
Spawn-Bedingungen bestimmen lassen. Im belegten Auswahlkontext prüfen, welche
Kandidaten zum Power-Typ passen. Form und beide Typen berücksichtigen.
Die Zuordnung erfolgt zum verantwortlichen Spieler-Spawner, nicht zum globalen
Spawn-Pool oder pauschal zum nächstgelegenen beliebigen Spieler.

Bei Level 3 und vorhandenen gültigen passenden Kandidaten dürfen typfremde
Kandidaten keine Auswahlchance haben. Passende Kandidaten behalten untereinander
die vorgesehenen relativen Gewichte und sonstigen Bedingungen, soweit die
recherchierte Originalregel das verlangt. Kandidaten nicht außerhalb ihrer
zulässigen Biome, Tageszeiten, Dimensionen oder Positionstypen neu erzeugen.

Vor Implementierung besonders untersuchen: auf welcher Ebene Scarlet/Violet
„wenn möglich“ prüft und wie Cobblemons Positionen, Buckets und Gruppen dazu
passen. Verhalten ohne gültigen Zieltyp-Kandidaten anhand der Originalquelle
klären und ausdrücklich festlegen. Weder globaler Spawnstillstand noch ein
beliebiger Fallback darf unbemerkt als Originalverhalten angenommen werden.
Eine einstellbare abweichende Strategie ist als Serveranpassung kenntlich.

Level 1 und 2 als recherchierten Erzwingungsversuch plus normalen Auswahlweg
modellieren. Die Gesamtquote passender Pokémon darf dadurch höher als 50/75
Prozent liegen: Der normale Auswahlweg kann ebenfalls denselben Typ liefern.
Eine feste Gesamtquote wäre daher nicht automatisch originalgetreu.

Abnahmefälle:

- Kontrollierter gemischter Pool: bei erfolgreichem Erzwingen nur passende
  Kandidaten; für Level 3 auch bei jedem deterministischen Zufallszweig.
- Dualtypen und formabhängige Typen; extrem seltene passende Kandidaten.
- Keine gültigen passenden Kandidaten, leere Gewichte, blockierte Positionen,
  mehrere Buckets und Gruppen-Spawns: Verhalten gemäß dokumentierter Entscheidung.
- Zwei benachbarte Spieler mit verschiedenen Kräften; Spieler ohne Kraft.
  Buff A verändert die Selektion von Spieler B nicht.
- Ablauf, Dimensionenwechsel und Reload: keine verbliebenen Filter, mutierten
  Spawn-Definitionen oder gecachten Buff-Ergebnisse.
- Bestehende Fremd-Influences/Selektoren bleiben wirksam. Kein unnötiger Ersatz
  der gesamten Cobblemon-Selektion.

## Humungo und Teensy: Verteilung vor Darstellung

Die [Originalbereiche](https://bulbapedia.bulbagarden.net/wiki/Sandwich#Humungo_Power)
für den Größenwert sind inklusive ihrer Grenzen:

| Stufe | Humungo | Teensy |
| --- | --- | --- |
| 1 | 128–255 | 0–127 |
| 2 | 160–255 | 0–95 |
| 3 | 192–255 | 0–63 |

Laut [Größenmechanik](https://bulbapedia.bulbagarden.net/wiki/Size_and_weight_variation#Pokémon_Scarlet_and_Violet)
wird bei passender Power ein einzelner Zufallswert gleichverteilt im Bereich
gezogen; die natürliche Verteilung ohne Power folgt einem anderen Verfahren.
Die Wirkung ist typbezogen und betrifft wilde Begegnungen; Eier, Geschenke und
Raids werden nicht einfach ebenso behandelt. Sonderbegegnungen, feste Größen
und gleichzeitige Humungo-/Teensy-Anwendbarkeit gesondert untersuchen.

Keine gerundeten Prozenttabellen mit nextInt(100) nachbauen. Das bisherige
WTMI-Größenmapping von 0.6 bis 1.4 ist eine Annahme und keine belegte
Scarlet/Violet- oder Cobblemon-Formel. Für jede Cobblemon-Zielversion prüfen,
welcher persistente Größenwert/API bereits existiert und wie artspezifische
Grundgröße, sichtbare Skalierung und andere Modifikatoren zusammenspielen.

Den Original-Größenwert bzw. die daraus abgeleitete Größe einmal bei einer
berechtigten Erzeugung bestimmen. Sie ist danach eine Eigenschaft dieses
Pokémon: Ablauf der Spieler-Power macht bereits erzeugte Pokémon nicht wieder
normal groß. Kein erneutes Würfeln bei Chunk-Reload, Fang, Aussetzen oder
erneutem Öffnen einer Darstellung. Notwendige Abweichungen zwischen
Originalwert und Cobblemon-Darstellung ausdrücklich beschreiben.

Abnahme: Randwerte über kontrollierte Zufallswerte prüfen, Gleichverteilung
im inklusiven Intervall unabhängig vom visuellen Mapping bestätigen. Kein
typfremdes Pokémon verändern. Darstellung und persistente Größe nach Fang,
Speichern/Laden und Buff-Ablauf prüfen. Ohne aktive Power Cobblemons eigene
Größenmechanik erhalten. Beide Versionslinien separat prüfen.

## Vollständiger fester Rezeptkatalog

Alle [151 festen Spielrezepte](https://bulbapedia.bulbagarden.net/wiki/Sandwich_recipe)
gehören zum ausgelieferten Standarddatensatz, einschließlich ihrer Varianten.
Das ist ein Pflichtumfang, kein optionaler späterer Beispielkatalog.

Je Rezept Originalnummer, stabile WTMI-ID, übersetzbaren Namen, Zutaten und
Gewürze mit exakten Mengen sowie belegte resultierende Powers erfassen.
Freischaltungsbedingungen recherchieren und eine etwaige Minecraft-Anpassung
sichtbar festlegen. Eine Originalnummer dient dem Vollständigkeitsnachweis,
nicht als technische Erkennung über einen übersetzten Namen.

Ein Katalogtest weist die vollständige Menge 1–151 ohne Lücken oder Dubletten
nach, löst alle Itemreferenzen auf und vergleicht jedes Rezept mit dem belegten
Ergebnis. Wiederholte Zutaten nicht durch Sets verlieren. Rezeptvorschau,
Herstellung und freie Berechnung dürfen sich nicht widersprechen. Tatsächliche
Originalunterschiede zwischen Rezeptmodus und freiem Modus müssen zuerst
belegt und danach explizit modelliert werden.

## Datapacks als reguläre Anpassungsschnittstelle

Standarddaten im Mod ausliefern; Anpassungen über normale Server-/Weltdatapacks
zulassen. Im Multiplayer entscheidet der Server, im Einzelspieler das Weltdatapack.
Clients benötigen für fachliche Änderungen keinen eigenen Mod-Build.

| Anpassbar | Erforderlicher Umfang |
| --- | --- |
| Zutaten/Gewürze | Werte, Stückzahlen und Zuordnung zu bestehenden Item-IDs/geeigneten Tags |
| Feste Rezepte | Eigene IDs hinzufügen, Standardrezepte ersetzen/deaktivieren, Mengen und Anzeige ändern |
| Händlerangebote | Kauf-/Verkaufsitems, Mengen, Händlerstufe, Nutzungslimits, XP, Preismultiplikator; Angebote hinzufügen/ersetzen/deaktivieren |
| Powers | Stufenwerte, Dauer, Encounter-Erzwingung und dokumentierter Fallback, Größenbereiche/Verteilungen und Größenmapping soweit fachlich sinnvoll |

Für numerische Daten keine versteckten Java-Fallbacks, die Datapack-Werte
überschreiben. Beliebige neue Java-Algorithmen und neue Registry-Items allein
durch JSON sind damit nicht versprochen; die bereitgestellten Datenmodelle
und unterstützten Regeloptionen verständlich dokumentieren.

Stabile Namespaced-IDs und klare Prioritäts-/Ersetzungsregeln definieren. Beim
Reload alle Daten zunächst vollständig validieren und erst dann gemeinsam
übernehmen. Keine Verdopplung von Trades bei wiederholtem Reload. Festlegen,
ob bestehende Händlerangebote erhalten bleiben, neu erstellt oder erst beim
nächsten regulären Angebotswechsel aktualisiert werden. Das gilt ebenso für
aktive Mahlzeiten, fertige Sandwich-Items und offene Tischvorschauen nach Reload.

Mitliefern: kleine funktionierende Beispielpacks für ein eigenes Rezept,
einen geänderten/deaktivierten Trade, Encounter-Regeln und Größenbereiche.
Ein Testpack mit höherer Priorität muss Änderungen tatsächlich wirksam machen;
nach Entfernen und Reload muss der Standard zurückkehren. Ungültige IDs,
Mengen, Bereiche, unvollständige Tabellen und ungültige Wahrscheinlichkeiten
liefern klare Fehler ohne teilweise aktualisierten Zustand.

Die Legacy-Linie übernimmt dieselben fachlichen Anpassungsmöglichkeiten.
Unterschiedliche Pack-/Ressourcenformate versionsbezogen dokumentieren und
entsprechende Beispiele aus gemeinsamen Fachdaten ableiten.

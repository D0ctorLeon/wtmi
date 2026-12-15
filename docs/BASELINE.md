# Bestandsaufnahme

Stand: 15.12.2026, untersuchter HEAD `8dc2807`. Statische Quellcode- und
Historienprüfung; kein durchgeführter Ingame-Test. Pfade unten sind relativ
zu `common/src/main`, sofern nicht anders angegeben.

## Was die Historie erkennen lässt

| Commit | Beobachtung aus den Änderungen | Für die Neuausrichtung |
| --- | --- | --- |
| `9a09b36` | Zutaten, Gewürze, Powers, Tisch, GUI, Rezepte und erste Cobblemon-Anbindungen vorhanden | Bestehende IDs und Assets als Ausgangspunkt nutzen |
| `3517506` | Tischteile, Trades und Effekt-Anbindung weiterentwickelt | Platzierung und Mehrblock-Verhalten mitprüfen |
| `cd7e4fe`, `6a80888`, `019565e` | Mehrere Encounter-Influence- und Gewichtungsversuche | Gewünschte Typbeeinflussung rekonstruieren, keine Variante ungeprüft übernehmen |
| `7e8250b`, `60e8bf8` | Alternative Encounter-Ansätze entfernt, Tisch und Rezepte überarbeitet | Ergebnisse anhand Verhalten statt Umfang bewerten |
| `4de1f93` | Spawn-Pools, Selektion und Gewichtung aufgeteilt; Spieler-/Server-Hooks und Tischpakete ausgebaut | Zuständigkeit, Zusammensetzbarkeit und Reload untersuchen |
| `12680d1` | Spawn-Architektur erneut vereinfacht; Catch/XP im Battle-Handler, weitere Power-Handler | Aktueller Prototyp als Ausgangspunkt |
| `8dc2807` | Bisherige AGENTS.md hinzugefügt | Diese Vorbereitung ersetzt deren zu schmalen Arbeitsauftrag |

Die Absicht ist ein zusammenhängender Picknick-/Sandwich-Loop mit
typbezogenen Kräften und Multiplayer. Commit-Namen wie „Should work now“
sind keine Testnachweise.

## Konkrete Befunde

| Bereich / Datei | Beobachtung | Nötige Arbeit |
| --- | --- | --- |
| `java/de/zeroskill/wtmi/init/ItemsInit.java` | Geschmacks-, Power-, Typwerte und Stückzahlen stehen in Java | Mit Originaldaten abgleichen und in reloadbare Daten auslagern; Item-IDs erhalten |
| `java/de/zeroskill/wtmi/util/SandwichUtil.java` | Explizit vereinfachte Stufen-/Herba-Regeln, feste Zahlen und veränderte Eingabemaps | Reinen Calculator mit unabhängigen Referenzfällen bauen |
| gleiche Datei, `FLAVOR_COMBINATION_BONUSES` | `Set.of(SWEET, SALTY)` und umgekehrte Kombination sind derselbe Schlüssel; spätere Einträge überschreiben frühere | Gerichtete Regeln und Gleichstände recherchieren und ausdrücklich modellieren |
| gleiche Datei, Rezeptabgleich | Zutatenliste enthält auch Gewürze; Gewürze werden zusätzlich separat übergeben; Rezeptresultate umgehen den Calculator | Datenfluss korrigieren, Mengen und Original-Sonderfälle belegen |
| `java/de/zeroskill/wtmi/recipe/SandwichRecipe.java` | Listenvergleich verlangt dieselbe Reihenfolge | Prüfen, ob Originalmechanik das verlangt; andernfalls mengenbasiert abgleichen |
| `java/de/zeroskill/wtmi/util/SandwichRecipesUtil.java` | Statisches Laden einer gebündelten JSON über Classpath | Datapack-Reload und Validierung fehlen |
| `resources/data/wtmi/sandwich_recipes/sandwich_recipes.json` | Nur zwei Rezepte; unter anderem fremder Namespace `wtmi_ingredients:ham` und Schreibfehler `bitter_herba_mysica` | Originalkatalog vollständig erfassen und sämtliche Itemreferenzen validieren |
| `java/de/zeroskill/wtmi/tradeoffers/TradeOfferUtil.java` | Trades über `getResourceAsStream` geladen; Map wird vor erfolgreichem Laden geleert | Echten Resource-Manager-Reload mit atomarer Übernahme und definiertem Verhalten für bestehende Händler umsetzen |
| `java/de/zeroskill/wtmi/cobblemon/spawning/WtmiSpawning.java` | Vorhandener Spieler-Selektor wird durch WTMI-Selektor ersetzt | Öffentliche Modifier/Influences prüfen; andere Selektoren und Normalverhalten erhalten |
| `java/de/zeroskill/wtmi/event/ServerLifecycleHooks.java` | Statischer Poolcache nur bei Serverstart berechnet | Reload-/Stop-Lebenszyklus und Zustand ohne Buff absichern |
| `java/de/zeroskill/wtmi/cobblemon/event/BattlePowerEventHandler.java` | XP prüft Typen des XP-Empfängers und höchste Kraft aller Kampfspieler; Multiplikatoren hartcodiert | Original-Zieltyp und berechtigten Besitzer am Battle-Datenfluss nachweisen; keine fremden Buffs |
| `java/de/zeroskill/wtmi/cobblemon/event/ShinyPowerEventHandler.java` | Zusätzliche Rolls durch Division des Nenners angenähert | Exakte Wahrscheinlichkeit, Cobblemon-Semantik und Zusammensetzung prüfen |
| `java/de/zeroskill/wtmi/cobblemon/event/SpawnPowerEventHandler.java` | Größenmapping ausdrücklich angenommen; Mark- und Größenwerte im Code | Originalverteilung und passende Cobblemon-Mechanik erforschen |
| `java/de/zeroskill/wtmi/cobblemon/event/ItemDropPowerEventHandler.java` | Feste Chancen, vorhandene DropEntry-Referenzen erneut hinzugefügt | Originalwirkung und Auflösung der Drops prüfen; keine Referenz-/Mengenannahmen |
| `java/de/zeroskill/wtmi/blockentities/PicnicTableBlockEntity.java` | `applyRecipe` und `syncStateToAll` sind Platzhalter; Zugangs-/Slotbesitz nur teilweise persistiert | Fertige Rezeptaktion, tatsächliche Synchronisation und konsistente Rechte |
| `java/de/zeroskill/wtmi/client/screen/SandwichScreenHandler.java` | `quickMove` liefert immer EMPTY; Ergebnis-Slot erlaubt normale Entnahme zusätzlich zu eigenem Entnahme-Paket | Shift-Klick implementieren; genau einen serverseitigen Entnahmeweg sicherstellen |
| `java/de/zeroskill/wtmi/net/WtmiNetworking.java` | Receiver nur für Herstellen und Entnehmen; Client-Imports in gemeinsamer Klasse | Rezept-/Statusfluss vervollständigen und Dedicated-Server-Klassenladen prüfen |
| `java/de/zeroskill/wtmi/client/screen/SandwichScreen.java` | Bereit-Button und Partyliste, keine fertige Rezeptauswahl oder normale Ergebnisvorschau | Durchgängigen Solo-Flow und optionale Kooperation bauen |
| `java/de/zeroskill/wtmi/item/SandwichItem.java` | WTMI-Limit zählt alle Status-Effekte; Ersetzung nur gleicher Effekt-ID; aktiver Zustand nutzt Vanilla-Status-Effekte | Mahlzeiten-Ersetzung, Validierung und Persistenz explizit festlegen |
| `java/de/zeroskill/wtmi/mixin/LivingEntityMixin.java` | Ein Mixin registriert; geprüfte Encounter-Callbacks enthalten keine Aktion | Notwendigkeit prüfen und nach Verifikation entfernen |
| `resources/data/cobblemon/` | Meltan-Species-/Feature-Overrides vorhanden | Herkunft und Absicht prüfen; nicht ungefragt löschen oder als Sandwich-Kern ausbauen |

## GUI-Eindruck und Grenzen der Prüfung

Die vorhandene `resources/assets/wtmi/textures/gui/picnic_table_gui.png` wurde
angesehen: kompakte Picknickoptik mit sechs Zutaten-, vier Gewürz-, Brot- und
Ergebnisslot. Das ist eine brauchbare visuelle Ausgangsbasis. Der Screen zeichnet
Partynamen in denselben begrenzten oberen Bereich; bei mehreren Spielern und
langen Namen ist die Anordnung im Spiel zu prüfen. Aus Textur und Code lässt
sich das Bediengefühl noch nicht bestätigen.

## Build und lokale Dateien

Versucht:

```powershell
.\gradlew.bat --offline :common:compileJava :fabric:compileJava :neoforge:compileJava
```

Abbruch vor Gradle-/Java-Kompilierung: Zugriff auf die Wrapper-Lockdatei
`C:\Users\leonr\.gradle\wrapper\dists\gradle-8.12.1-bin\eumc4uhoysa37zql93vfjkxy0\gradle-8.12.1-bin.zip.lck`
verweigert. Kein Nachweis eines Compilerfehlers und kein erfolgreicher Build.
Bei wieder möglichem Cachezugriff Baseline erneut ausführen.

Bereits vor dieser Vorbereitung ungetrackt: Fabric-/NeoForge-Launchdateien und
`fabric/runClient/`. Diese lokalen Dateien wurden nicht verändert.

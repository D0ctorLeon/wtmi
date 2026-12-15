# Way Too Many Ingredients

WTMI überträgt die Sandwich-Berechnung und Sandwich-Kräfte aus Pokémon Scarlet
und Violet auf Cobblemon. Ein einfach bedienbarer Picknicktisch, überprüfbare
Originalmechaniken und zuverlässiger Multiplayerbetrieb bilden das Ziel.

Das vorhandene Projekt ist ein Prototyp. Die neue Arbeitsgrundlage ist
vorbereitet; Calculator und Effekte sind noch nicht als originalgetreu validiert.
Diese Vorbereitung ändert keine Spielmechanik.

## Projektgrundlage

Der Prototyp verwendet Java 21, Minecraft 1.21.1, Architectury, Fabric und
NeoForge und deklariert noch Cobblemon `1.7.1+1.21.1`.

Verbindliche Entwicklungsreihenfolge:

1. Zuerst auf die aktuelle stabile Cobblemon-Version bringen, zum Recherchestand
   15.12.2026 **1.8.4 auf Minecraft 1.21.1**, für Fabric und NeoForge.
2. Danach dieselbe Sandwich-Mechanik auf **Cobblemon 1.5.2 / Minecraft 1.20.1**
   für Fabric und Forge portieren.

Das sind geplante Zielplattformen, noch keine bestätigten Kompatibilitäten.
Gemeinsame Berechnungsdaten und Tests sichern gleiche Ergebnisse; die
Minecraft-/Cobblemon-Anbindungen und ausgelieferten JARs bleiben getrennt.

- [Agentenauftrag](AGENTS.md): verbindliche Entwicklungsregeln.
- [Bestandsaufnahme und Historie](docs/BASELINE.md): vorhandene Ansätze und konkrete Lücken.
- [Recherche](docs/RESEARCH.md): Quellen, Nachweisanforderungen und Hook-Kandidaten.
- [Umsetzungsplan](docs/IMPLEMENTATION_PLAN.md): Reihenfolge und Abnahmebedingungen.
- [Versionsstrategie](docs/VERSION_SUPPORT.md): moderne Linie zuerst, Legacy-Port danach.
- [Mechanikanforderungen](docs/MECHANICS_REQUIREMENTS.md): Encounter Level 3,
  Original-Größenverteilungen, alle 151 Spielrezepte und Datapack-Anpassbarkeit
  einschließlich Händlerangeboten.

## Entwicklung

Unter Windows mit Java 21 und Zugriff auf die Gradle-Abhängigkeiten:

```powershell
.\gradlew.bat :common:compileJava :fabric:compileJava :neoforge:compileJava
.\gradlew.bat build
```

Client und Dedicated Server für beide Loader zusätzlich im Spiel prüfen.
Die konkreten Run-Tasks bei Bedarf mit `.\gradlew.bat tasks --all` ermitteln.
Ein Build bestätigt weder den Calculator noch Multiplayer- oder GUI-Verhalten.

Der Baseline-Build vom 15.12.2026 kam wegen verweigerten Schreibzugriffs auf den
lokalen Gradle-Wrapper-Cache nicht bis zur Kompilierung; siehe Bestandsaufnahme.

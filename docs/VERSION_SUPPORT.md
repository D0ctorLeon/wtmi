# Versionsstrategie

Verbindliche Produktentscheidung vom 15.12.2026: zuerst WTMI für die neueste
stabile Cobblemon-Version modernisieren und fertigstellen; danach dieselbe
Mechanik für Cobblemon 1.5.2 auf Minecraft 1.20.1 bereitstellen.

## Zielmatrix

| Priorität | Linie | Cobblemon | Minecraft | Java-Ziel | Loader | Status |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Modern | 1.8.4 zum Recherchestand | 1.21.1 | 21 | Fabric, NeoForge | Geplant; Prototyp noch auf 1.7.1 |
| 2 | Legacy | 1.5.2 | 1.20.1 | 17 | Fabric, Forge | Port nach stabiler moderner Linie |

Diese Matrix beschreibt geplante Unterstützung, keine bestandenen Builds.
Java 17 ist das vorgesehene Kompatibilitätsziel der Legacy-Linie und des
geteilten Java-Kerns; das konkrete Buildsetup wird beim Port geprüft.

Die aktuelle stabile Version vor Beginn der Modernisierung erneut prüfen und
mit Releasequelle festschreiben. Keine Snapshots als Standardziel und kein
laufendes ungeprüftes Nachziehen von Abhängigkeiten während einer Aufgabe.

## Releasequellen

Am 15.12.2026 geprüft:

- [Offizieller Changelog](https://cobblemon.com/en/changelog): führt 1.8.4 vom 27.10.2026 als neuesten Eintrag.
- [1.8.4 Fabric](https://modrinth.com/mod/cobblemon/version/1.8.4F) und
  [1.8.4 NeoForge](https://modrinth.com/mod/cobblemon/version/1.8.4NF):
  Release-Artefakte für Minecraft 1.21.1, Client und Server.
- [1.5.2 Fabric](https://www.curseforge.com/minecraft/mc-mods/cobblemon/files/5375408)
  und [1.5.2 Forge](https://www.curseforge.com/minecraft/mc-mods/cobblemon/files/5375390):
  veröffentlichte Artefakte für Minecraft 1.20.1.

Mod und Modpack haben eigene Versionsnummern. Für WTMI gelten die Releases
des Cobblemon-Mods. Forge in der Legacy-Linie ist nicht NeoForge.

## Gemeinsame Mechanik, getrennte Anbindung

Originaldaten, Calculator-Regeln und unabhängige Referenzfälle gemeinsam
pflegen. Der reine Calculator benötigt keine Minecraft-/Cobblemon-Klassen.
Bei geteiltem Java-Code die Java-17-Grenze einhalten, damit Java-21-Funktionen
der modernen Linie den Legacy-Port nicht blockieren.

Registrierung, GUI, Netzwerk, Inventar, Komponenten/NBT, Ressourcenformate und
Cobblemon-Hooks gehören in versionsbezogene Anbindungen. Beispielsweise ist
die aktuelle Nutzung von DataComponentTypes keine unverändert übertragbare
Persistenzlösung für 1.20.1. Dasselbe gilt für heutige CustomPayload-/Codec-APIs
und Datapack-Verzeichnisnamen. Diese Unterschiede beim Port gezielt prüfen.

Zunächst die moderne Linie im bestehenden Projekt entwickeln. Nach deren
Stabilisierung eine getrennte Legacy-Entwicklungslinie anlegen; Branch-Namen
und konkrete Modul-/Buildorganisation beim Port festlegen. Gemeinsame Daten
und Referenzfälle aus einer nachvollziehbaren Quelle übernehmen und Änderungen
auf beide Linien übertragen. Kein umfangreiches Kompatibilitätsframework vorab.

## Was „Unterstützung“ bedeutet

Für jede Kombination aus Minecraft-Version und Loader ein eigenes gebautes
und getestetes JAR bereitstellen: modern Fabric/NeoForge, Legacy Fabric/Forge.
Keine Universal-JAR und keine automatisch zugesagte Kompatibilität mit allen
Cobblemon-Versionen dazwischen.

Der Calculator muss auf beiden Linien dieselben belegten Ergebnisse liefern.
Für Powers eine Feature-Matrix pro Linie führen: verfügbarer Hook,
implementiertes Verhalten, Einschränkungen und Testnachweis. Fehlt auf 1.5.2
ein Basissystem, eine ehrliche Einschränkung oder klar benannte optionale
Integration dokumentieren. Keine scheinbar aktive, wirkungslose Power.

Abnahme je Ziel/Loader: Build, Clientstart, Dedicated-Server-Start,
Calculator-Referenzfälle, Vorschau/Herstellung/Entnahme, Multiplayer,
Effektzuordnung und -ablauf, Reload sowie Persistenz. Fehlerkorrekturen am
gemeinsamen Verhalten anschließend auf beiden Linien prüfen.

Eine Portierung bedeutet keine Zusage, eine 1.21.1-Welt nach 1.20.1
downgraden zu können. Gespeicherte Daten innerhalb der jeweiligen Linie
kontrolliert migrieren und kompatible Versionen ausdrücklich benennen.

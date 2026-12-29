# SeedMap (Fabric, Minecraft 1.21.9 / 1.21.10)

## Jar bauen (ohne Installation)
1. Neues Repository auf github.com anlegen.
2. Den gesamten Inhalt dieses Ordners hochladen, inklusive `.github` (versteckter Ordner).
3. Tab "Actions" -> Lauf "build" -> Artefakt "seedmap-jar" herunterladen.
4. Fabric Loader + Fabric API installieren, die Jar (ohne "-sources") in `.minecraft/mods` legen.

Lokal mit JDK 21 und Gradle 8.14: `gradle build`

## Bedienung
- M öffnet die Karte (änderbar unter Optionen -> Steuerung).
- Ziehen = verschieben, Mausrad = zoomen.
- Auf Servern den Seed oder den Chunkbase-Link ins Feld einfügen.
- Links: Struktur anzeigen (✔) und Wegpunkte (WP) getrennt schalten.

## Grenzen
- Positionen werden aus dem Seed berechnet; einzelne können abweichen (Biomprüfung ist vereinfacht).
- Nicht enthalten: Festungen (Strongholds), Minenschächte, vergrabene Schätze.
- Datapacks oder geänderte Struktur-Seeds auf Servern werden nicht erkannt.

# SeedMap (Fabric, Minecraft 1.21.11)

## Building the jar (nothing to install)
1. Create a new repository on github.com.
2. Upload the entire contents of this folder, including `.github` (hidden folder).
3. Tab "Actions" -> run "build" -> download the artifact "seedmap-jar".
4. Install Fabric Loader + Fabric API and put the jar (not the "-sources" one) into `.minecraft/mods`.

Locally with JDK 21 and Gradle 9.2: `gradle build`

## Controls
- M opens the map (can be changed under Options -> Controls).
- Drag to move, mouse wheel to zoom.
- On servers, paste the seed or the Chunkbase link into the field.
- Left panel: toggle showing a structure (✔) and its waypoints (WP) separately.
- End: "End City" shows all cities; "with Ship" / "without Ship" filter them.

## Limitations
- Positions are computed from the seed; some may be off (the biome check is simplified).
- Not included: strongholds, mineshafts, buried treasure.
- Datapacks or changed structure seeds on servers are not detected.

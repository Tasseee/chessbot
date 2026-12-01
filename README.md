# Cobweb Hitbox

Client-side Fabric mod for Minecraft Java 1.21.11.

When another living entity intersects a cobweb block, the mod computes the entity hitbox minus the intersecting cobweb block volumes. The remaining outside pieces are drawn as translucent filled boxes. The percentage slider controls how much of each outside piece is filled vertically, starting at its bottom face.

## Controls

- Press U to open the settings screen.
- Markierungsanteil: vertical filled amount of each outside hitbox piece (0–100%).
- Deckkraft: overlay opacity.
- Color presets: Pink, Blau, Grün, Lila, Gold; a custom HEX field is also available.
- Spieler / Mobs: choose which living entities are shown.
- Durch Wände: optionally draw the overlay without depth testing.

The entity and cobweb scan is calculated once per client tick and cached for rendering. The search radius is limited to 32 blocks around the player to reduce per-frame work.

Settings are stored in the Minecraft config directory as cobweb-hitbox.properties.

## Build

Requires Java 21 and Gradle 9.2 or newer.

Run:

    gradle build

The remapped mod jar is written to:

    build/libs/cobweb-hitbox-1.0.0.jar

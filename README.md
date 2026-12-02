# Cobweb Hitbox

Client-side Fabric mod for Minecraft Java 1.21.11.

## Features

- Right Shift opens the settings screen.
- The outside portion of living-entity hitboxes can be highlighted when they intersect cobwebs.
- Hitbox color, percentage and opacity are configurable.
- Cobwebs themselves can be tinted separately in the world and as items in inventory, hotbar, hand and dropped-item views.
- Cobweb color presets: Blue, Cyan, Purple, Red and Gold, plus custom HEX.
- Hitbox color presets: Pink, Blue, Green, Purple and Gold.
- Active shield blocking is indicated with a small cyan marker above the entity; it can be toggled in the GUI.
- Player and mob filters, plus optional through-wall hitbox rendering.
- Entity and cobweb scanning is cached once per client tick and limited to 32 blocks around the player.

Settings are stored in the Minecraft config directory as cobweb-hitbox.properties.

## Build

Requires Java 21 and Gradle 9.2 or newer.

Run:

    gradle build

The remapped mod jar is written to:

    build/libs/cobweb-hitbox-1.2.0.jar

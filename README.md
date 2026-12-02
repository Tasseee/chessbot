# Cobweb Hitbox

Client-side Fabric mod for Minecraft Java 1.21.11.

## Features

- Right Shift opens the settings screen.
- The outside portion of living-entity hitboxes can be highlighted when they intersect cobwebs.
- Hitbox color, percentage and opacity are configurable.
- Cobwebs themselves can be tinted separately in the world and as items in inventory, hotbar, hand and dropped-item views.
- Cobweb color presets: Blue, Cyan, Purple, Red and Gold, plus custom HEX.
- Hitbox color presets: Red, Blue, Green, Purple and Gold.
- Active shield blocking is indicated with a small cyan marker above the entity; it can be toggled in the GUI.
- Player and mob filters, plus optional through-wall hitbox rendering.
- Detection range is configurable from 16 to 64 blocks (48 by default).
- Expensive entity scans and cobweb clipping run every second client tick; shield markers refresh every tick. A fast path avoids box-splitting work when targets are not inside cobwebs.
- Premium dark control-center settings UI with grouped cards, accent styling and clear section hierarchy.\n- Animated status HUD with smooth slide/fade transitions; shows the detection range, marked percentage, shield setting and FOV.
- Optional extended FOV slider from 110° to 170°, bypassing the vanilla FOV cap while keeping vanilla FOV effects proportional.

Settings are stored in the Minecraft config directory as cobweb-hitbox.properties.

## Build

Requires Java 21 and Gradle 9.2 or newer.

Run:

    gradle build

The remapped mod jar is written to:

    build/libs/cobweb-hitbox-1.5.0.jar

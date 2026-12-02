package de.tasseee.cobwebhitbox;

import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

public final class ModConfig {
    public static final ModConfig INSTANCE = new ModConfig();
    public int markPercent = 100;
    public int alpha = 88;
    public int color = 0xFF3B6B;
    public int cobwebColor = 0x389BFF;
    public int scanRange = 48;
    public int extendedFov = 145;
    public boolean extendedFovEnabled = false;
    public boolean showHud = true;
    public boolean players = true;
    public boolean mobs = false;
    public boolean throughWalls = false;
    public boolean showShieldIndicator = true;

    private ModConfig() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("cobweb-hitbox.properties");
    }

    public static void load() {
        Path path = file();
        if (!Files.exists(path)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
            INSTANCE.markPercent = clamp(parseInt(properties.getProperty("markPercent"), INSTANCE.markPercent), 0, 100);
            INSTANCE.alpha = clamp(parseInt(properties.getProperty("alpha"), INSTANCE.alpha), 5, 100);
            INSTANCE.color = parseHex(properties.getProperty("color"), INSTANCE.color);
            INSTANCE.cobwebColor = parseHex(properties.getProperty("cobwebColor"), INSTANCE.cobwebColor);
            INSTANCE.scanRange = clamp(parseInt(properties.getProperty("scanRange"), INSTANCE.scanRange), 16, 64);
            INSTANCE.extendedFov = clamp(parseInt(properties.getProperty("extendedFov"), INSTANCE.extendedFov), 110, 170);
            INSTANCE.extendedFovEnabled = Boolean.parseBoolean(properties.getProperty("extendedFovEnabled", Boolean.toString(INSTANCE.extendedFovEnabled)));
            INSTANCE.showHud = Boolean.parseBoolean(properties.getProperty("showHud", Boolean.toString(INSTANCE.showHud)));
            INSTANCE.players = Boolean.parseBoolean(properties.getProperty("players", Boolean.toString(INSTANCE.players)));
            INSTANCE.mobs = Boolean.parseBoolean(properties.getProperty("mobs", Boolean.toString(INSTANCE.mobs)));
            INSTANCE.throughWalls = Boolean.parseBoolean(properties.getProperty("throughWalls", Boolean.toString(INSTANCE.throughWalls)));
            INSTANCE.showShieldIndicator = Boolean.parseBoolean(properties.getProperty("showShieldIndicator", Boolean.toString(INSTANCE.showShieldIndicator)));
        } catch (IOException exception) {
            CobwebHitboxMod.LOGGER.error("Could not load Cobweb Hitbox config", exception);
        }
    }

    public static void save() {
        Properties properties = new Properties();
        properties.setProperty("markPercent", Integer.toString(INSTANCE.markPercent));
        properties.setProperty("alpha", Integer.toString(INSTANCE.alpha));
        properties.setProperty("color", String.format(Locale.ROOT, "%06X", INSTANCE.color & 0xFFFFFF));
        properties.setProperty("cobwebColor", String.format(Locale.ROOT, "%06X", INSTANCE.cobwebColor & 0xFFFFFF));
        properties.setProperty("scanRange", Integer.toString(INSTANCE.scanRange));
        properties.setProperty("extendedFov", Integer.toString(INSTANCE.extendedFov));
        properties.setProperty("extendedFovEnabled", Boolean.toString(INSTANCE.extendedFovEnabled));
        properties.setProperty("showHud", Boolean.toString(INSTANCE.showHud));
        properties.setProperty("players", Boolean.toString(INSTANCE.players));
        properties.setProperty("mobs", Boolean.toString(INSTANCE.mobs));
        properties.setProperty("throughWalls", Boolean.toString(INSTANCE.throughWalls));
        properties.setProperty("showShieldIndicator", Boolean.toString(INSTANCE.showShieldIndicator));
        try {
            Files.createDirectories(file().getParent());
            try (OutputStream output = Files.newOutputStream(file())) {
                properties.store(output, "Cobweb Hitbox settings");
            }
        } catch (IOException exception) {
            CobwebHitboxMod.LOGGER.error("Could not save Cobweb Hitbox config", exception);
        }
    }

    private static int parseInt(String value, int fallback) {
        try { return Integer.parseInt(value); }
        catch (RuntimeException ignored) { return fallback; }
    }

    private static int parseHex(String value, int fallback) {
        if (value == null) return fallback;
        try { return Integer.parseInt(value.replace("#", "").trim(), 16) & 0xFFFFFF; }
        catch (RuntimeException ignored) { return fallback; }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}

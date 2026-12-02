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
    public int extendedFovEnabledValue = 0;
    public boolean extendedFovEnabled = false;
    public boolean showHud = true;
    public boolean players = true;
    public boolean mobs = false;
    public boolean throughWalls = false;
    public boolean showShieldIndicator = true;

    // Visuals: 0 = solid, 1 = outline, 2 = wireframe, 3 = animated glow.
    public int hitboxStyle = 0;
    public boolean animatedGlow = true;
    public int glowSpeed = 45;
    public int glowIntensity = 75;

    // Performance controls.
    public int scanIntervalTicks = 3;
    public boolean adaptiveScanning = true;
    public boolean distanceCulling = true;
    public int cullingRange = 48;
    public boolean smoothInterpolation = true;

    // Cobweb mode: 0 = disabled, 1 = show parts outside webs, 2 = show only web intersections.
    public int cobwebMode = 1;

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

            INSTANCE.hitboxStyle = clamp(parseInt(properties.getProperty("hitboxStyle"), INSTANCE.hitboxStyle), 0, 3);
            INSTANCE.animatedGlow = Boolean.parseBoolean(properties.getProperty("animatedGlow", Boolean.toString(INSTANCE.animatedGlow)));
            INSTANCE.glowSpeed = clamp(parseInt(properties.getProperty("glowSpeed"), INSTANCE.glowSpeed), 1, 100);
            INSTANCE.glowIntensity = clamp(parseInt(properties.getProperty("glowIntensity"), INSTANCE.glowIntensity), 0, 100);
            INSTANCE.scanIntervalTicks = clamp(parseInt(properties.getProperty("scanIntervalTicks"), INSTANCE.scanIntervalTicks), 1, 10);
            INSTANCE.adaptiveScanning = Boolean.parseBoolean(properties.getProperty("adaptiveScanning", Boolean.toString(INSTANCE.adaptiveScanning)));
            INSTANCE.distanceCulling = Boolean.parseBoolean(properties.getProperty("distanceCulling", Boolean.toString(INSTANCE.distanceCulling)));
            INSTANCE.cullingRange = clamp(parseInt(properties.getProperty("cullingRange"), INSTANCE.cullingRange), 16, 64);
            INSTANCE.smoothInterpolation = Boolean.parseBoolean(properties.getProperty("smoothInterpolation", Boolean.toString(INSTANCE.smoothInterpolation)));
            INSTANCE.cobwebMode = clamp(parseInt(properties.getProperty("cobwebMode"), INSTANCE.cobwebMode), 0, 2);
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

        properties.setProperty("hitboxStyle", Integer.toString(INSTANCE.hitboxStyle));
        properties.setProperty("animatedGlow", Boolean.toString(INSTANCE.animatedGlow));
        properties.setProperty("glowSpeed", Integer.toString(INSTANCE.glowSpeed));
        properties.setProperty("glowIntensity", Integer.toString(INSTANCE.glowIntensity));
        properties.setProperty("scanIntervalTicks", Integer.toString(INSTANCE.scanIntervalTicks));
        properties.setProperty("adaptiveScanning", Boolean.toString(INSTANCE.adaptiveScanning));
        properties.setProperty("distanceCulling", Boolean.toString(INSTANCE.distanceCulling));
        properties.setProperty("cullingRange", Integer.toString(INSTANCE.cullingRange));
        properties.setProperty("smoothInterpolation", Boolean.toString(INSTANCE.smoothInterpolation));
        properties.setProperty("cobwebMode", Integer.toString(INSTANCE.cobwebMode));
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
package de.tasseee.cobwebhitbox;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class CobwebHitboxHud {
    private static float animation;
    private static long lastFrameNanos = System.nanoTime();

    private CobwebHitboxHud() {}

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        ModConfig config = ModConfig.INSTANCE;
        long now = System.nanoTime();
        float frameSeconds = (float) Math.min(0.05, Math.max(0.0, (now - lastFrameNanos) / 1_000_000_000.0));
        lastFrameNanos = now;

        boolean visible = config.showHud && client.player != null && client.level != null && client.screen == null;
        float target = visible ? 1.0f : 0.0f;
        float blend = 1.0f - (float) Math.exp(-frameSeconds * 12.0);
        animation += (target - animation) * blend;
        if (animation < 0.005f) {
            animation = 0.0f;
            return;
        }

        int x = 12 + Math.round((1.0f - animation) * -18.0f);
        int y = 12;
        int width = 216;
        int height = 66;
        graphics.fill(x + 2, y + 3, x + width + 2, y + height + 3, color(0x000000, 0.34f));
        graphics.fill(x, y, x + width, y + height, color(0x101827, 0.94f));
        graphics.fill(x, y, x + 3, y + height, color(0x43B8FF, 1.0f));
        graphics.fill(x + 12, y + 11, x + 19, y + 18, color(0x53E5F5, 1.0f));
        graphics.fill(x + 12, y + 27, x + width - 12, y + 28, color(0x33445B, 0.92f));

        graphics.drawString(client.font, "COBWEB HITBOX", x + 26, y + 10, color(0xFFFFFF, 1.0f));
        graphics.drawString(client.font, "LIVE STATUS", x + width - 67, y + 10, color(0x53E5F5, 1.0f));
        graphics.drawString(client.font, "RANGE " + config.scanRange, x + 12, y + 36, color(0xDCE8F7, 1.0f));
        graphics.drawString(client.font, "MARK " + config.markPercent + "%", x + 83, y + 36, color(0xDCE8F7, 1.0f));

        String fovText = config.extendedFovEnabled ? "FOV " + config.extendedFov + "°" : "FOV VANILLA";
        graphics.drawString(client.font, fovText, x + 12, y + 51, color(0xA9BCD3, 1.0f));
        String shieldText = config.showShieldIndicator ? "SHIELD MARKER ON" : "SHIELD MARKER OFF";
        graphics.drawString(client.font, shieldText, x + 108, y + 51,
                color(config.showShieldIndicator ? 0x53E5F5 : 0x8290A4, 1.0f));
    }

    private static int color(int rgb, float opacity) {
        int alpha = Math.max(0, Math.min(255, Math.round(255.0f * opacity * animation)));
        return (alpha << 24) | (rgb & 0xFFFFFF);
    }
}

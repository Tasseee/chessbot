package de.tasseee.cobwebhitbox;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

public final class ConfigScreen extends Screen {
    private static final String[] STYLE_NAMES = {"Solid", "Outline", "Wireframe", "Animated Glow"};
    private static final int[] HITBOX_PRESET_COLORS = {0xFF4040, 0x35B8FF, 0x45D483, 0xA56BFF, 0xFFB32C};
    private static final String[] HITBOX_PRESET_NAMES = {"Rot", "Blau", "Grün", "Lila", "Gold"};
    private static final int[] COBWEB_PRESET_COLORS = {0x389BFF, 0x25E6D3, 0xB46BFF, 0xFF4F69, 0xFFC247};
    private static final String[] COBWEB_PRESET_NAMES = {"Blau", "Cyan", "Lila", "Rot", "Gold"};

    private final Screen parent;
    private final List<ScrollItem> scrollItems = new ArrayList<>();
    private int scrollOffset;
    private EditBox hitboxHexField;
    private EditBox cobwebHexField;
    private RgbSlider redSlider;
    private RgbSlider greenSlider;
    private RgbSlider blueSlider;
    private RgbSlider cobwebRedSlider;
    private RgbSlider cobwebGreenSlider;
    private RgbSlider cobwebBlueSlider;
    private Button playersButton;
    private Button mobsButton;
    private Button wallsButton;
    private Button shieldButton;
    private Button hudButton;
    private Button fovButton;
    private Button glowButton;
    private Button styleButton;
    private Button adaptiveButton;
    private Button cullingButton;
    private Button cobwebModeButton;
    private Button interpolationButton;

    private record ScrollItem(AbstractWidget widget, int contentY) {}

    public ConfigScreen(Screen parent) {
        super(Component.literal("Cobweb Hitbox Control Center"));
        this.parent = parent;
    }

    private int panelWidth() {
        return Math.max(220, Math.min(460, this.width - 20));
    }

    private int panelHeight() {
        return Math.max(160, Math.min(650, this.height - 20));
    }

    private int left() {
        return (this.width - panelWidth()) / 2;
    }

    private int top() {
        return Math.max(10, (this.height - panelHeight()) / 2);
    }

    private int viewportTop() {
        return top() + 68;
    }

    private int viewportBottom() {
        return top() + panelHeight() - 34;
    }

    private int innerLeft() {
        return left() + 20;
    }

    private int innerWidth() {
        return panelWidth() - 40;
    }

    private int maxScroll() {
        return Math.max(0, 1160 - (viewportBottom() - viewportTop()));
    }

    private <T extends AbstractWidget> T addScrollWidget(T widget, int contentY) {
        addRenderableWidget(widget);
        scrollItems.add(new ScrollItem(widget, contentY));
        widget.setY(viewportTop() + contentY - scrollOffset);
        return widget;
    }

    private void updateWidgetPositions() {
        int viewTop = viewportTop();
        int viewBottom = viewportBottom();
        for (ScrollItem item : scrollItems) {
            AbstractWidget widget = item.widget();
            int y = viewTop + item.contentY() - scrollOffset;
            widget.setY(y);
            boolean fullyVisible = y >= viewTop && y + widget.getHeight() <= viewBottom;
            widget.visible = fullyVisible;
            widget.active = fullyVisible;
        }
    }

    @Override
    protected void init() {
        scrollItems.clear();
        scrollOffset = Math.min(scrollOffset, maxScroll());
        ModConfig config = ModConfig.INSTANCE;
        int x = innerLeft();
        int w = innerWidth();
        int half = (w - 8) / 2;

        addScrollWidget(new RangeSlider(x, 28, w, 20, config.scanRange, 16, 64,
                "Suchradius", value -> config.scanRange = value), 28);
        addScrollWidget(new RangeSlider(x, 54, w, 20, config.scanIntervalTicks, 1, 10,
                "Scan-Intervall", value -> config.scanIntervalTicks = value), 54);
        addScrollWidget(new ConfigSlider(x, 80, w, 20, "Markierungsanteil", config.markPercent,
                value -> config.markPercent = value), 80);
        addScrollWidget(new ConfigSlider(x, 106, w, 20, "Deckkraft", config.alpha,
                value -> config.alpha = value), 106);

        playersButton = addScrollWidget(toggleButton(x, 134, half, "Spieler", config.players,
                () -> config.players = !config.players, this::refreshToggleButtons), 134);
        mobsButton = addScrollWidget(toggleButton(x + half + 8, 134, half, "Mobs", config.mobs,
                () -> config.mobs = !config.mobs, this::refreshToggleButtons), 134);
        wallsButton = addScrollWidget(toggleButton(x, 160, w, "Durch Wände rendern", config.throughWalls,
                () -> config.throughWalls = !config.throughWalls, this::refreshToggleButtons), 160);
        shieldButton = addScrollWidget(toggleButton(x, 186, w, "Schild-Indikator", config.showShieldIndicator,
                () -> config.showShieldIndicator = !config.showShieldIndicator, this::refreshToggleButtons), 186);

        styleButton = addScrollWidget(Button.builder(Component.empty(), button -> {
            config.hitboxStyle = (config.hitboxStyle + 1) % STYLE_NAMES.length;
            refreshStyleButtons();
        }).bounds(x, 284, w, 22).build(), 284);
        glowButton = addScrollWidget(toggleButton(x, 310, w, "Glow-Animation", config.animatedGlow,
                () -> config.animatedGlow = !config.animatedGlow, this::refreshStyleButtons), 310);
        addScrollWidget(new RangeSlider(x, 336, w, 20, config.glowSpeed, 1, 100,
                "Glow-Geschwindigkeit", value -> config.glowSpeed = value), 336);
        addScrollWidget(new ConfigSlider(x, 362, w, 20, "Glow-Intensität", config.glowIntensity,
                value -> config.glowIntensity = value), 362);
        interpolationButton = addScrollWidget(toggleButton(x, 388, w, "Flüssige Bewegungs-Interpolation",
                config.smoothInterpolation, () -> config.smoothInterpolation = !config.smoothInterpolation,
                this::refreshStyleButtons), 388);

        hitboxHexField = new EditBox(this.font, x, 494, 112, 20, Component.literal("Hitbox HEX"));
        configureHexField(hitboxHexField, config.color);
        addScrollWidget(hitboxHexField, 494);
        addScrollWidget(Button.builder(Component.literal("Hitbox-Farbe übernehmen"), button -> applyHitboxHex())
                .bounds(x + 120, 494, w - 120, 20).build(), 494);
        redSlider = addScrollWidget(new RgbSlider(x, 522, w, "Rot", (config.color >> 16) & 255,
                value -> updateHitboxChannel(16, value)), 522);
        greenSlider = addScrollWidget(new RgbSlider(x, 546, w, "Grün", (config.color >> 8) & 255,
                value -> updateHitboxChannel(8, value)), 546);
        blueSlider = addScrollWidget(new RgbSlider(x, 570, w, "Blau", config.color & 255,
                value -> updateHitboxChannel(0, value)), 570);
        addPresetButtons(x, 598, w, HITBOX_PRESET_NAMES, HITBOX_PRESET_COLORS, true);

        cobwebHexField = new EditBox(this.font, x, 696, 112, 20, Component.literal("Cobweb HEX"));
        configureHexField(cobwebHexField, config.cobwebColor);
        addScrollWidget(cobwebHexField, 696);
        addScrollWidget(Button.builder(Component.literal("Cobweb-Farbe übernehmen"), button -> applyCobwebHex())
                .bounds(x + 120, 696, w - 120, 20).build(), 696);
        cobwebRedSlider = addScrollWidget(new RgbSlider(x, 724, w, "Rot", (config.cobwebColor >> 16) & 255,
                value -> updateCobwebChannel(16, value)), 724);
        cobwebGreenSlider = addScrollWidget(new RgbSlider(x, 748, w, "Grün", (config.cobwebColor >> 8) & 255,
                value -> updateCobwebChannel(8, value)), 748);
        cobwebBlueSlider = addScrollWidget(new RgbSlider(x, 772, w, "Blau", config.cobwebColor & 255,
                value -> updateCobwebChannel(0, value)), 772);
        addPresetButtons(x, 800, w, COBWEB_PRESET_NAMES, COBWEB_PRESET_COLORS, false);
        cobwebModeButton = addScrollWidget(Button.builder(Component.empty(), button -> {
            config.cobwebMode = (config.cobwebMode + 1) % 3;
            refreshCobwebModeButton();
        }).bounds(x, 834, w, 22).build(), 834);

        adaptiveButton = addScrollWidget(toggleButton(x, 904, w, "Adaptive Scan-Intervalle", config.adaptiveScanning,
                () -> config.adaptiveScanning = !config.adaptiveScanning, this::refreshPerformanceButtons), 904);
        addScrollWidget(new RangeSlider(x, 930, w, 20, config.scanIntervalTicks, 1, 10,
                "Basis-Scan-Intervall", value -> config.scanIntervalTicks = value), 930);
        cullingButton = addScrollWidget(toggleButton(x, 956, w, "Distanz-Culling", config.distanceCulling,
                () -> config.distanceCulling = !config.distanceCulling, this::refreshPerformanceButtons), 956);
        addScrollWidget(new RangeSlider(x, 982, w, 20, config.cullingRange, 16, 64,
                "Culling-Reichweite", value -> config.cullingRange = value), 982);

        hudButton = addScrollWidget(toggleButton(x, 1064, w, "Status-HUD anzeigen", config.showHud,
                () -> config.showHud = !config.showHud, this::refreshGeneralButtons), 1064);
        fovButton = addScrollWidget(toggleButton(x, 1090, w, "Erweitertes FOV aktivieren",
                config.extendedFovEnabled, () -> config.extendedFovEnabled = !config.extendedFovEnabled,
                this::refreshGeneralButtons), 1090);
        addScrollWidget(new RangeSlider(x, 1116, w, 20, config.extendedFov, 110, 170,
                "FOV-Limit", value -> config.extendedFov = value), 1116);

        refreshToggleButtons();
        refreshStyleButtons();
        refreshPerformanceButtons();
        refreshCobwebModeButton();
        refreshGeneralButtons();
        updateWidgetPositions();
    }

    private Button toggleButton(int x, int y, int width, String label, boolean initial,
                                Runnable action, Runnable refresh) {
        return Button.builder(Component.literal(label + ": " + state(initial)), button -> {
            action.run();
            refresh.run();
        }).bounds(x, y, width, 20).build();
    }

    private static String state(boolean enabled) {
        return enabled ? "AN" : "AUS";
    }

    private void configureHexField(EditBox field, int color) {
        field.setMaxLength(7);
        field.setFilter(value -> value.matches("#?[0-9a-fA-F]{0,6}"));
        field.setValue(String.format("#%06X", color & 0xFFFFFF));
    }

    private void addPresetButtons(int x, int y, int width, String[] names, int[] colors, boolean hitbox) {
        int gap = 5;
        int buttonWidth = (width - gap * (names.length - 1)) / names.length;
        for (int i = 0; i < names.length; i++) {
            final int color = colors[i];
            int buttonX = x + i * (buttonWidth + gap);
            addScrollWidget(Button.builder(Component.literal(names[i]), button -> {
                if (hitbox) {
                    ModConfig.INSTANCE.color = color;
                    configureHexField(hitboxHexField, color);
                    syncHitboxSliders(color);
                } else {
                    ModConfig.INSTANCE.cobwebColor = color;
                    configureHexField(cobwebHexField, color);
                    syncCobwebSliders(color);
                    CobwebHitboxMod.refreshCobwebChunkColors();
                }
            }).bounds(buttonX, y, buttonWidth, 20).build(), y);
        }
    }

    private void updateHitboxChannel(int shift, int value) {
        ModConfig config = ModConfig.INSTANCE;
        int mask = 255 << shift;
        config.color = (config.color & ~mask) | ((value & 255) << shift);
        configureHexField(hitboxHexField, config.color);
    }

    private void updateCobwebChannel(int shift, int value) {
        ModConfig config = ModConfig.INSTANCE;
        int mask = 255 << shift;
        config.cobwebColor = (config.cobwebColor & ~mask) | ((value & 255) << shift);
        configureHexField(cobwebHexField, config.cobwebColor);
    }

    private void syncHitboxSliders(int color) {
        redSlider.sync((color >> 16) & 255);
        greenSlider.sync((color >> 8) & 255);
        blueSlider.sync(color & 255);
    }

    private void syncCobwebSliders(int color) {
        cobwebRedSlider.sync((color >> 16) & 255);
        cobwebGreenSlider.sync((color >> 8) & 255);
        cobwebBlueSlider.sync(color & 255);
    }

    private void applyHitboxHex() {
        Integer color = parseHex(hitboxHexField.getValue());
        if (color == null) {
            configureHexField(hitboxHexField, ModConfig.INSTANCE.color);
            return;
        }
        ModConfig.INSTANCE.color = color;
        syncHitboxSliders(color);
    }

    private void applyCobwebHex() {
        Integer color = parseHex(cobwebHexField.getValue());
        if (color == null) {
            configureHexField(cobwebHexField, ModConfig.INSTANCE.cobwebColor);
            return;
        }
        ModConfig.INSTANCE.cobwebColor = color;
        syncCobwebSliders(color);
        CobwebHitboxMod.refreshCobwebChunkColors();
    }

    private static Integer parseHex(String input) {
        try {
            String value = input.replace("#", "").trim();
            if (value.length() != 6) return null;
            return Integer.parseInt(value, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private void refreshToggleButtons() {
        ModConfig config = ModConfig.INSTANCE;
        playersButton.setMessage(Component.literal("Spieler: " + state(config.players)));
        mobsButton.setMessage(Component.literal("Mobs: " + state(config.mobs)));
        wallsButton.setMessage(Component.literal("Durch Wände rendern: " + state(config.throughWalls)));
        shieldButton.setMessage(Component.literal("Schild-Indikator: " + state(config.showShieldIndicator)));
    }

    private void refreshStyleButtons() {
        ModConfig config = ModConfig.INSTANCE;
        styleButton.setMessage(Component.literal("Hitbox-Style: " + STYLE_NAMES[config.hitboxStyle] + "  ›"));
        glowButton.setMessage(Component.literal("Glow-Animation: " + state(config.animatedGlow)));
        interpolationButton.setMessage(Component.literal("Flüssige Interpolation: " + state(config.smoothInterpolation)));
    }

    private void refreshPerformanceButtons() {
        ModConfig config = ModConfig.INSTANCE;
        adaptiveButton.setMessage(Component.literal("Adaptive Scan-Intervalle: " + state(config.adaptiveScanning)));
        cullingButton.setMessage(Component.literal("Distanz-Culling: " + state(config.distanceCulling)));
    }

    private void refreshCobwebModeButton() {
        String mode = switch (ModConfig.INSTANCE.cobwebMode) {
            case 1 -> "Nur Hitbox außerhalb von Cobwebs";
            case 2 -> "Nur Hitbox innerhalb von Cobwebs";
            default -> "Cobweb-Erkennung: AUS";
        };
        cobwebModeButton.setMessage(Component.literal(mode + "  ›"));
    }

    private void refreshGeneralButtons() {
        ModConfig config = ModConfig.INSTANCE;
        hudButton.setMessage(Component.literal("Status-HUD: " + state(config.showHud)));
        fovButton.setMessage(Component.literal("Erweitertes FOV: " + state(config.extendedFovEnabled)));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int left = left();
        int top = top();
        int right = left + panelWidth();
        int bottom = top + panelHeight();

        graphics.fill(0, 0, this.width, this.height, 0xB8070D18);
        graphics.fill(left - 1, top - 1, right + 1, bottom + 1, 0xFF080D17);
        graphics.fill(left, top, right, bottom, 0xF0141D2D);
        graphics.fill(left, top, right, top + 4, 0xFF43B8FF);
        graphics.fill(left, top + 4, left + 4, bottom, 0xFF267FB8);

        graphics.fill(left + 18, top + 16, left + 52, top + 50, 0xFF173B59);
        graphics.fill(left + 23, top + 21, left + 47, top + 45, 0xFF43B8FF);
        graphics.drawCenteredString(this.font, "CH", left + 35, top + 28, 0xFFFFFFFF);
        graphics.drawString(this.font, "COBWEB HITBOX", left + 64, top + 17, 0xFFFFFFFF);
        graphics.drawString(this.font, "CLIENT CONTROL CENTER  /  1.21.11", left + 64, top + 33, 0xFF91A8C4);
        graphics.fill(right - 91, top + 23, right - 18, top + 42, 0xFF153D37);
        graphics.drawCenteredString(this.font, "● ACTIVE", right - 54, top + 29, 0xFF70E0B0);
        graphics.fill(left + 20, top + 59, right - 20, top + 60, 0xFF2C3B50);

        graphics.enableScissor(left + 8, viewportTop(), right - 8, viewportBottom());
        drawSection(graphics, "01  TARGETS & RANGE", 0, 235);
        drawSection(graphics, "02  APPEARANCE & ANIMATION", 250, 185);
        drawSection(graphics, "03  HITBOX COLOR PICKER", 450, 185);
        drawSection(graphics, "04  COBWEB COLOR & DETECTION", 650, 200);
        drawSection(graphics, "05  PERFORMANCE ENGINE", 870, 145);
        drawSection(graphics, "06  HUD & FOV", 1030, 130);
        graphics.disableScissor();

        graphics.fill(left + 20, bottom - 25, right - 20, bottom - 24, 0xFF2C3B50);
        graphics.drawString(this.font, "MAUSRAD ZUM SCROLLEN  ·  ESC SPEICHERT & SCHLIESST",
                left + 20, bottom - 17, 0xFF8296B1);

        int trackX = right - 10;
        int trackTop = viewportTop();
        int trackBottom = viewportBottom();
        int trackHeight = trackBottom - trackTop;
        int thumbHeight = Math.max(24, trackHeight * trackHeight / Math.max(trackHeight, 1160));
        int thumbTravel = Math.max(0, trackHeight - thumbHeight);
        int thumbY = trackTop + (maxScroll() == 0 ? 0 : thumbTravel * scrollOffset / maxScroll());
        graphics.fill(trackX, trackTop, trackX + 3, trackBottom, 0xFF26364B);
        graphics.fill(trackX, thumbY, trackX + 3, thumbY + thumbHeight, 0xFF43B8FF);

        graphics.enableScissor(left + 8, viewportTop(), right - 8, viewportBottom());
        super.render(graphics, mouseX, mouseY, delta);
        graphics.disableScissor();
    }

    private void drawSection(GuiGraphics graphics, String title, int contentY, int height) {
        int y = viewportTop() + contentY - scrollOffset;
        int x = left() + 14;
        int right = left() + panelWidth() - 14;
        graphics.fill(x, y, right, y + height, 0xC91B293C);
        graphics.fill(x, y, right, y + 1, 0xFF34445B);
        graphics.fill(x, y, x + 2, y + height, 0xFF2A4058);
        graphics.drawString(this.font, title, x + 10, y + 8, 0xFF53E5F5);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= left() && mouseX <= left() + panelWidth()
                && mouseY >= viewportTop() && mouseY <= viewportBottom()) {
            int oldOffset = scrollOffset;
            scrollOffset = Math.max(0, Math.min(maxScroll(), scrollOffset - (int) Math.round(verticalAmount * 28.0)));
            if (oldOffset != scrollOffset) updateWidgetPositions();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void onClose() {
        ModConfig.save();
        if (this.minecraft != null) this.minecraft.setScreen(this.parent);
    }

    private static final class ConfigSlider extends AbstractSliderButton {
        private final String label;
        private final IntConsumer setter;

        private ConfigSlider(int x, int y, int width, int height, String label, int initialValue, IntConsumer setter) {
            super(x, y, width, height, Component.empty(), Math.max(0, Math.min(100, initialValue)) / 100.0);
            this.label = label;
            this.setter = setter;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(this.label + ": " + Math.round(this.value * 100.0) + "%"));
        }

        @Override
        protected void applyValue() {
            this.setter.accept(Math.max(0, Math.min(100, (int) Math.round(this.value * 100.0))));
        }
    }

    private static final class RangeSlider extends AbstractSliderButton {
        private final IntConsumer setter;
        private final int minimum;
        private final int maximum;
        private final String label;

        private RangeSlider(int x, int y, int width, int height, int initialValue,
                            int minimum, int maximum, String label, IntConsumer setter) {
            super(x, y, width, height, Component.empty(),
                    (Math.max(minimum, Math.min(maximum, initialValue)) - minimum) / (double) (maximum - minimum));
            this.setter = setter;
            this.minimum = minimum;
            this.maximum = maximum;
            this.label = label;
            updateMessage();
        }

        private int currentValue() {
            return Math.max(minimum, Math.min(maximum,
                    (int) Math.round(minimum + this.value * (maximum - minimum))));
        }

        @Override
        protected void updateMessage() {
            String suffix = "FOV-Limit".equals(label) ? "°" : " Blöcke";
            if (label.contains("Intervall")) suffix = " Ticks";
            if (label.contains("Geschwindigkeit")) suffix = "";
            setMessage(Component.literal(label + ": " + currentValue() + suffix));
        }

        @Override
        protected void applyValue() {
            this.setter.accept(currentValue());
        }
    }

    private static final class RgbSlider extends AbstractSliderButton {
        private final String label;
        private final IntConsumer setter;

        private RgbSlider(int x, int y, int width, String label, int initialValue, IntConsumer setter) {
            super(x, y, width, 20, Component.empty(), Math.max(0, Math.min(255, initialValue)) / 255.0);
            this.label = label;
            this.setter = setter;
            updateMessage();
        }

        private void sync(int value) {
            this.value = Math.max(0, Math.min(255, value)) / 255.0;
            updateMessage();
        }

        private int currentValue() {
            return Math.max(0, Math.min(255, (int) Math.round(this.value * 255.0)));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(this.label + ": " + currentValue()));
        }

        @Override
        protected void applyValue() {
            setter.accept(currentValue());
        }
    }
}
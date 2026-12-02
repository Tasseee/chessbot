package de.tasseee.cobwebhitbox;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

public final class ConfigScreen extends Screen {
    private static final int PANEL_WIDTH = 380;
    private static final int PANEL_HEIGHT = 552;
    private static final String[] HITBOX_PRESET_NAMES = {"Rot", "Blau", "Grün", "Lila", "Gold"};
    private static final int[] HITBOX_PRESET_COLORS = {0xFF4040, 0x35B8FF, 0x45D483, 0xA56BFF, 0xFFB32C};
    private static final String[] COBWEB_PRESET_NAMES = {"Blau", "Cyan", "Lila", "Rot", "Gold"};
    private static final int[] COBWEB_PRESET_COLORS = {0x389BFF, 0x25E6D3, 0xB46BFF, 0xFF4F69, 0xFFC247};

    private final Screen parent;
    private final List<Button> hitboxPresetButtons = new ArrayList<>();
    private final List<Button> cobwebPresetButtons = new ArrayList<>();
    private EditBox hitboxHexField;
    private EditBox cobwebHexField;
    private Button playersButton;
    private Button mobsButton;
    private Button wallsButton;
    private Button shieldButton;
    private Button hudButton;
    private Button fovButton;

    public ConfigScreen(Screen parent) {
        super(Component.literal("Cobweb Hitbox"));
        this.parent = parent;
    }

    private int left() {
        return (this.width - PANEL_WIDTH) / 2;
    }

    private int top() {
        return Math.max(4, (this.height - PANEL_HEIGHT) / 2);
    }

    @Override
    protected void init() {
        ModConfig config = ModConfig.INSTANCE;
        int left = left();
        int top = top();

        addRenderableWidget(new RangeSlider(
                left + 20, top + 75, 340, 20, config.scanRange, 16, 64,
                "Reichweite", value -> config.scanRange = value
        ));
        addRenderableWidget(new RangeSlider(
                left + 20, top + 116, 340, 20, config.extendedFov, 110, 170,
                "FOV", value -> config.extendedFov = value
        ));

        fovButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            config.extendedFovEnabled = !config.extendedFovEnabled;
            refreshToggleButtons();
        }).bounds(left + 20, top + 141, 340, 20).build());

        addRenderableWidget(new ConfigSlider(
                left + 20, top + 181, 340, 20, "Markierungsanteil", config.markPercent,
                value -> config.markPercent = value
        ));
        addRenderableWidget(new ConfigSlider(
                left + 20, top + 206, 340, 20, "Deckkraft", config.alpha,
                value -> config.alpha = value
        ));

        hitboxPresetButtons.clear();
        for (int i = 0; i < HITBOX_PRESET_NAMES.length; i++) {
            final int color = HITBOX_PRESET_COLORS[i];
            Button button = Button.builder(Component.literal(HITBOX_PRESET_NAMES[i]), clicked -> {
                config.color = color;
                hitboxHexField.setValue(String.format("%06X", color));
                updatePresetLabels();
                ModConfig.save();
            }).bounds(left + 20 + i * 66, top + 246, 60, 20).build();
            hitboxPresetButtons.add(addRenderableWidget(button));
        }

        hitboxHexField = new EditBox(this.font, left + 20, top + 285, 100, 20, Component.literal("Hitbox HEX"));
        hitboxHexField.setMaxLength(6);
        hitboxHexField.setFilter(value -> value.matches("[0-9a-fA-F]{0,6}"));
        hitboxHexField.setValue(String.format("%06X", config.color & 0xFFFFFF));
        addRenderableWidget(hitboxHexField);
        addRenderableWidget(Button.builder(Component.literal("Übernehmen"), button -> {
            try {
                config.color = Integer.parseInt(hitboxHexField.getValue(), 16) & 0xFFFFFF;
                updatePresetLabels();
                ModConfig.save();
            } catch (NumberFormatException ignored) {
                hitboxHexField.setValue(String.format("%06X", config.color & 0xFFFFFF));
            }
        }).bounds(left + 128, top + 285, 232, 20).build());

        cobwebPresetButtons.clear();
        for (int i = 0; i < COBWEB_PRESET_NAMES.length; i++) {
            final int color = COBWEB_PRESET_COLORS[i];
            Button button = Button.builder(Component.literal(COBWEB_PRESET_NAMES[i]), clicked -> {
                applyCobwebColor(color);
                cobwebHexField.setValue(String.format("%06X", color));
                updatePresetLabels();
            }).bounds(left + 20 + i * 66, top + 329, 60, 20).build();
            cobwebPresetButtons.add(addRenderableWidget(button));
        }

        cobwebHexField = new EditBox(this.font, left + 20, top + 368, 100, 20, Component.literal("Cobweb HEX"));
        cobwebHexField.setMaxLength(6);
        cobwebHexField.setFilter(value -> value.matches("[0-9a-fA-F]{0,6}"));
        cobwebHexField.setValue(String.format("%06X", config.cobwebColor & 0xFFFFFF));
        addRenderableWidget(cobwebHexField);
        addRenderableWidget(Button.builder(Component.literal("Cobweb-Farbe übernehmen"), button -> {
            try {
                applyCobwebColor(Integer.parseInt(cobwebHexField.getValue(), 16) & 0xFFFFFF);
                updatePresetLabels();
            } catch (NumberFormatException ignored) {
                cobwebHexField.setValue(String.format("%06X", config.cobwebColor & 0xFFFFFF));
            }
        }).bounds(left + 128, top + 368, 232, 20).build());

        playersButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            config.players = !config.players;
            refreshToggleButtons();
        }).bounds(left + 20, top + 412, 166, 20).build());
        mobsButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            config.mobs = !config.mobs;
            refreshToggleButtons();
        }).bounds(left + 194, top + 412, 166, 20).build());
        wallsButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            config.throughWalls = !config.throughWalls;
            refreshToggleButtons();
        }).bounds(left + 20, top + 438, 340, 20).build());
        shieldButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            config.showShieldIndicator = !config.showShieldIndicator;
            refreshToggleButtons();
        }).bounds(left + 20, top + 466, 340, 20).build());
        hudButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            config.showHud = !config.showHud;
            refreshToggleButtons();
        }).bounds(left + 20, top + 492, 340, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Speichern & schließen"), button -> onClose())
                .bounds(left + 100, top + 522, 180, 22).build());

        refreshToggleButtons();
        updatePresetLabels();
    }

    private void applyCobwebColor(int color) {
        ModConfig.INSTANCE.cobwebColor = color & 0xFFFFFF;
        ModConfig.save();
        CobwebHitboxMod.refreshCobwebChunkColors();
    }

    private void updatePresetLabels() {
        int selectedHitbox = ModConfig.INSTANCE.color & 0xFFFFFF;
        for (int i = 0; i < hitboxPresetButtons.size(); i++) {
            String prefix = HITBOX_PRESET_COLORS[i] == selectedHitbox ? "✓ " : "";
            hitboxPresetButtons.get(i).setMessage(Component.literal(prefix + HITBOX_PRESET_NAMES[i]));
        }

        int selectedCobweb = ModConfig.INSTANCE.cobwebColor & 0xFFFFFF;
        for (int i = 0; i < cobwebPresetButtons.size(); i++) {
            String prefix = COBWEB_PRESET_COLORS[i] == selectedCobweb ? "✓ " : "";
            cobwebPresetButtons.get(i).setMessage(Component.literal(prefix + COBWEB_PRESET_NAMES[i]));
        }
    }

    private void refreshToggleButtons() {
        ModConfig config = ModConfig.INSTANCE;
        playersButton.setMessage(Component.literal("Spieler: " + (config.players ? "AN" : "AUS")));
        mobsButton.setMessage(Component.literal("Mobs: " + (config.mobs ? "AN" : "AUS")));
        wallsButton.setMessage(Component.literal("Durch Wände: " + (config.throughWalls ? "AN" : "AUS")));
        shieldButton.setMessage(Component.literal("Schild-Anzeige: " + (config.showShieldIndicator ? "AN" : "AUS")));
        hudButton.setMessage(Component.literal("Animiertes HUD: " + (config.showHud ? "AN" : "AUS")));
        fovButton.setMessage(Component.literal("FOV über Vanilla-Limit: " + (config.extendedFovEnabled ? "AN" : "AUS")));
        ModConfig.save();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int left = left();
        int top = top();
        graphics.fill(0, 0, this.width, this.height, 0xC0080D17);
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xF0182234);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 3, 0xFF43B8FF);

        graphics.drawCenteredString(this.font, "COBWEB HITBOX", this.width / 2, top + 12, 0xFFFFFFFF);
        graphics.drawCenteredString(this.font, "Visuals  •  Einstellungen", this.width / 2, top + 30, 0xFF9FB0C8);
        graphics.fill(left + 20, top + 51, left + PANEL_WIDTH - 20, top + 52, 0xFF39465C);

        graphics.drawString(this.font, "ERKENNUNGSREICHWEITE", left + 20, top + 59, 0xFF72C8FF);
        graphics.drawString(this.font, "ERWEITERTER FOV", left + 20, top + 100, 0xFF72C8FF);
        graphics.drawString(this.font, "HITBOX-MARKIERUNG", left + 20, top + 165, 0xFF72C8FF);
        graphics.drawString(this.font, "HITBOX-FARBE", left + 20, top + 230, 0xFF72C8FF);
        graphics.drawString(this.font, "HEX (#RRGGBB)", left + 20, top + 270, 0xFFD8E1F0);
        graphics.drawString(this.font, "COBWEB-FARBE · WELT + INVENTAR", left + 20, top + 312, 0xFF72C8FF);
        graphics.drawString(this.font, "HEX (#RRGGBB)", left + 20, top + 353, 0xFFD8E1F0);
        graphics.drawString(this.font, "ZIELGRUPPE", left + 20, top + 396, 0xFF72C8FF);
        graphics.drawString(this.font, "EXTRAS", left + 20, top + 452, 0xFF53E5F5);

        int hitboxColor = ModConfig.INSTANCE.color & 0xFFFFFF;
        graphics.fill(left + 314, top + 244, left + 359, top + 257, 0xFF000000);
        graphics.fill(left + 315, top + 245, left + 358, top + 256, 0xFF000000 | hitboxColor);
        int cobwebColor = ModConfig.INSTANCE.cobwebColor & 0xFFFFFF;
        graphics.fill(left + 314, top + 327, left + 359, top + 340, 0xFF000000);
        graphics.fill(left + 315, top + 328, left + 358, top + 339, 0xFF000000 | cobwebColor);

        super.render(graphics, mouseX, mouseY, delta);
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
            super(x, y, width, height, Component.empty(), initialValue / 100.0);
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
            String suffix = "FOV".equals(label) ? "°" : " Blöcke";
            setMessage(Component.literal(label + ": " + currentValue() + suffix));
        }

        @Override
        protected void applyValue() {
            this.setter.accept(currentValue());
        }
    }
}

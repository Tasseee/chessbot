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
    private static final int PANEL_WIDTH = 420;
    private static final int PANEL_HEIGHT = 570;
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

        // Dimmed world backdrop and layered, premium dashboard surface.
        graphics.fill(0, 0, this.width, this.height, 0xB8070D18);
        graphics.fill(left - 1, top - 1, left + PANEL_WIDTH + 1, top + PANEL_HEIGHT + 1, 0xFF080D17);
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xF0141D2D);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 4, 0xFF43B8FF);
        graphics.fill(left, top + 4, left + 5, top + PANEL_HEIGHT, 0xFF267FB8);

        // Header identity and live status.
        graphics.fill(left + 18, top + 16, left + 52, top + 50, 0xFF173B59);
        graphics.fill(left + 23, top + 21, left + 47, top + 45, 0xFF43B8FF);
        graphics.drawCenteredString(this.font, "CH", left + 35, top + 28, 0xFFFFFFFF);
        graphics.drawString(this.font, "COBWEB HITBOX", left + 64, top + 17, 0xFFFFFFFF);
        graphics.drawString(this.font, "CLIENT CONTROL CENTER  /  1.21.11", left + 64, top + 33, 0xFF91A8C4);
        graphics.fill(left + PANEL_WIDTH - 91, top + 23, left + PANEL_WIDTH - 18, top + 42, 0xFF153D37);
        graphics.drawCenteredString(this.font, "● ONLINE", left + PANEL_WIDTH - 54, top + 29, 0xFF70E0B0);
        graphics.fill(left + 20, top + 59, left + PANEL_WIDTH - 20, top + 60, 0xFF2C3B50);

        // Section cards create hierarchy behind the native interactive controls.
        card(graphics, left + 14, top + 68, left + PANEL_WIDTH - 14, top + 158);
        card(graphics, left + 14, top + 166, left + PANEL_WIDTH - 14, top + 225);
        card(graphics, left + 14, top + 233, left + PANEL_WIDTH - 14, top + 308);
        card(graphics, left + 14, top + 316, left + PANEL_WIDTH - 14, top + 391);
        card(graphics, left + 14, top + 398, left + PANEL_WIDTH - 14, top + 530);

        graphics.drawString(this.font, "01  PERFORMANCE & VIEW", left + 25, top + 68, 0xFF71C9FF);
        graphics.drawString(this.font, "02  HITBOX VISUALS", left + 25, top + 166, 0xFF71C9FF);
        graphics.drawString(this.font, "03  HITBOX COLOR", left + 25, top + 233, 0xFF71C9FF);
        graphics.drawString(this.font, "04  COBWEB APPEARANCE", left + 25, top + 316, 0xFF71C9FF);
        graphics.drawString(this.font, "05  TARGETING & MODULES", left + 25, top + 398, 0xFF53E5F5);

        graphics.drawString(this.font, "SCAN RANGE", left + 25, top + 85, 0xFFCAD6E5);
        graphics.drawString(this.font, "EXTENDED FOV", left + 25, top + 126, 0xFFCAD6E5);
        graphics.drawString(this.font, "FILL AMOUNT", left + 25, top + 183, 0xFFCAD6E5);
        graphics.drawString(this.font, "OPACITY", left + 25, top + 208, 0xFFCAD6E5);
        graphics.drawString(this.font, "HEX COLOR  ·  #RRGGBB", left + 25, top + 290, 0xFFCAD6E5);
        graphics.drawString(this.font, "HEX COLOR  ·  #RRGGBB", left + 25, top + 373, 0xFFCAD6E5);

        int hitboxColor = ModConfig.INSTANCE.color & 0xFFFFFF;
        graphics.fill(left + PANEL_WIDTH - 67, top + 251, left + PANEL_WIDTH - 25, top + 266, 0xFF05080E);
        graphics.fill(left + PANEL_WIDTH - 65, top + 253, left + PANEL_WIDTH - 27, top + 264, 0xFF000000 | hitboxColor);
        int cobwebColor = ModConfig.INSTANCE.cobwebColor & 0xFFFFFF;
        graphics.fill(left + PANEL_WIDTH - 67, top + 334, left + PANEL_WIDTH - 25, top + 349, 0xFF05080E);
        graphics.fill(left + PANEL_WIDTH - 65, top + 336, left + PANEL_WIDTH - 27, top + 347, 0xFF000000 | cobwebColor);

        graphics.fill(left + 20, top + PANEL_HEIGHT - 31, left + PANEL_WIDTH - 20, top + PANEL_HEIGHT - 30, 0xFF2C3B50);
        graphics.drawString(this.font, "RIGHT SHIFT  ·  OPEN SETTINGS", left + 22, top + PANEL_HEIGHT - 20, 0xFF8296B1);
        graphics.drawString(this.font, "CONFIG SAVED LOCALLY", left + PANEL_WIDTH - 151, top + PANEL_HEIGHT - 20, 0xFF8296B1);

        super.render(graphics, mouseX, mouseY, delta);
    }

    private static void card(GuiGraphics graphics, int x1, int y1, int x2, int y2) {
        graphics.fill(x1, y1, x2, y2, 0xC91B293C);
        graphics.fill(x1, y1, x2, y1 + 1, 0xFF34445B);
        graphics.fill(x1, y1, x1 + 2, y2, 0xFF2A4058);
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

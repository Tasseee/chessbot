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
    private static final int PANEL_WIDTH = 350;
    private static final int PANEL_HEIGHT = 360;
    private static final String[] PRESET_NAMES = {"Pink", "Blau", "Grün", "Lila", "Gold"};
    private static final int[] PRESET_COLORS = {0xFF3B6B, 0x35B8FF, 0x45D483, 0xA56BFF, 0xFFB32C};

    private final Screen parent;
    private final List<Button> presetButtons = new ArrayList<>();
    private EditBox hexField;
    private Button playersButton;
    private Button mobsButton;
    private Button wallsButton;

    public ConfigScreen(Screen parent) {
        super(Component.literal("Cobweb Hitbox"));
        this.parent = parent;
    }

    private int left() {
        return (this.width - PANEL_WIDTH) / 2;
    }

    private int top() {
        return Math.max(6, (this.height - PANEL_HEIGHT) / 2);
    }

    @Override
    protected void init() {
        ModConfig config = ModConfig.INSTANCE;
        int left = left();
        int top = top();

        addRenderableWidget(new ConfigSlider(
                left + 24, top + 82, 302, 20, "Markierungsanteil", config.markPercent,
                value -> config.markPercent = value
        ));
        addRenderableWidget(new ConfigSlider(
                left + 24, top + 110, 302, 20, "Deckkraft", config.alpha,
                value -> config.alpha = value
        ));

        presetButtons.clear();
        int presetWidth = 57;
        for (int i = 0; i < PRESET_NAMES.length; i++) {
            final int color = PRESET_COLORS[i];
            Button button = Button.builder(Component.literal(PRESET_NAMES[i]), clicked -> {
                config.color = color;
                hexField.setValue(String.format("%06X", color));
                updatePresetLabels();
                ModConfig.save();
            }).bounds(left + 24 + i * 61, top + 159, presetWidth, 20).build();
            presetButtons.add(addRenderableWidget(button));
        }

        hexField = new EditBox(this.font, left + 24, top + 202, 100, 20, Component.literal("HEX"));
        hexField.setMaxLength(6);
        hexField.setFilter(value -> value.matches("[0-9a-fA-F]{0,6}"));
        hexField.setValue(String.format("%06X", config.color & 0xFFFFFF));
        addRenderableWidget(hexField);

        addRenderableWidget(Button.builder(Component.literal("Farbe übernehmen"), button -> {
            try {
                config.color = Integer.parseInt(hexField.getValue(), 16) & 0xFFFFFF;
                updatePresetLabels();
                ModConfig.save();
            } catch (NumberFormatException ignored) {
                hexField.setValue(String.format("%06X", config.color & 0xFFFFFF));
            }
        }).bounds(left + 132, top + 202, 194, 20).build());

        playersButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            config.players = !config.players;
            refreshToggleButtons();
        }).bounds(left + 24, top + 249, 148, 20).build());

        mobsButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            config.mobs = !config.mobs;
            refreshToggleButtons();
        }).bounds(left + 178, top + 249, 148, 20).build());

        wallsButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            config.throughWalls = !config.throughWalls;
            refreshToggleButtons();
        }).bounds(left + 24, top + 276, 302, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Speichern & schließen"), button -> onClose())
                .bounds(left + 92, top + 315, 166, 22).build());

        refreshToggleButtons();
        updatePresetLabels();
    }

    private void updatePresetLabels() {
        int selected = ModConfig.INSTANCE.color & 0xFFFFFF;
        for (int i = 0; i < presetButtons.size(); i++) {
            String prefix = (PRESET_COLORS[i] == selected) ? "✓ " : "";
            presetButtons.get(i).setMessage(Component.literal(prefix + PRESET_NAMES[i]));
        }
    }

    private void refreshToggleButtons() {
        ModConfig config = ModConfig.INSTANCE;
        playersButton.setMessage(Component.literal("Spieler: " + (config.players ? "AN" : "AUS")));
        mobsButton.setMessage(Component.literal("Mobs: " + (config.mobs ? "AN" : "AUS")));
        wallsButton.setMessage(Component.literal("Durch Wände: " + (config.throughWalls ? "AN" : "AUS")));
        ModConfig.save();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int left = left();
        int top = top();
        graphics.fill(0, 0, this.width, this.height, 0xC0080D17);
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xF0182234);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 3, 0xFF43B8FF);

        graphics.drawCenteredString(this.font, "COBWEB HITBOX", this.width / 2, top + 17, 0xFFFFFFFF);
        graphics.drawCenteredString(this.font, "Visuals  •  Einstellungen", this.width / 2, top + 37, 0xFF9FB0C8);
        graphics.fill(left + 24, top + 59, left + PANEL_WIDTH - 24, top + 60, 0xFF39465C);

        graphics.drawString(this.font, "MARKIERUNG", left + 24, top + 68, 0xFF72C8FF);
        graphics.drawString(this.font, "FARBE", left + 24, top + 145, 0xFF72C8FF);
        graphics.drawString(this.font, "HEX-FARBE (#RRGGBB)", left + 24, top + 190, 0xFFD8E1F0);
        graphics.drawString(this.font, "ZIELGRUPPE", left + 24, top + 235, 0xFF72C8FF);

        int color = ModConfig.INSTANCE.color & 0xFFFFFF;
        graphics.fill(left + 285, top + 143, left + 326, top + 153, 0xFF000000);
        graphics.fill(left + 286, top + 144, left + 325, top + 152, 0xFF000000 | color);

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
}

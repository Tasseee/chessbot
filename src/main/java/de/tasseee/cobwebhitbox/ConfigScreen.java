package de.tasseee.cobwebhitbox;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

public final class ConfigScreen extends Screen {
    private final Screen parent;
    private EditBox hexField;
    private Button playersButton;
    private Button mobsButton;
    private Button wallsButton;

    public ConfigScreen(Screen parent) {
        super(Component.literal("Cobweb Hitbox"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ModConfig config = ModConfig.INSTANCE;
        int center = this.width / 2;

        addRenderableWidget(new ConfigSlider(
                center - 112, 67, 224, 20, "Markierungsanteil", config.markPercent,
                value -> config.markPercent = value
        ));
        addRenderableWidget(new ConfigSlider(
                center - 112, 98, 224, 20, "Deckkraft", config.alpha,
                value -> config.alpha = value
        ));

        hexField = new EditBox(this.font, center - 42, 145, 84, 20, Component.literal("HEX"));
        hexField.setMaxLength(6);
        hexField.setFilter(value -> value.matches("[0-9a-fA-F]{0,6}"));
        hexField.setValue(String.format("%06X", config.color & 0xFFFFFF));
        addRenderableWidget(hexField);

        addRenderableWidget(Button.builder(Component.literal("Farbe übernehmen"), button -> {
            try {
                config.color = Integer.parseInt(hexField.getValue(), 16) & 0xFFFFFF;
                ModConfig.save();
            } catch (NumberFormatException ignored) {
                hexField.setValue(String.format("%06X", config.color & 0xFFFFFF));
            }
        }).bounds(center - 75, 173, 150, 20).build());

        playersButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            config.players = !config.players;
            refreshToggleButtons();
        }).bounds(center - 105, 202, 210, 20).build());

        mobsButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            config.mobs = !config.mobs;
            refreshToggleButtons();
        }).bounds(center - 105, 227, 210, 20).build());

        wallsButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            config.throughWalls = !config.throughWalls;
            refreshToggleButtons();
        }).bounds(center - 105, 252, 210, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Fertig"), button -> onClose())
                .bounds(center - 50, 282, 100, 20).build());

        refreshToggleButtons();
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
        graphics.fill(0, 0, this.width, this.height, 0xC0101420);
        graphics.fill(this.width / 2 - 145, 25, this.width / 2 + 145, 315, 0xF01B2232);
        graphics.drawCenteredString(this.font, "COBWEB HITBOX", this.width / 2, 36, 0xFFFFFFFF);
        graphics.drawCenteredString(this.font, "HEX-Farbe (#RRGGBB)", this.width / 2, 132, 0xFFD8E1F0);

        int rgb = ModConfig.INSTANCE.color & 0xFFFFFF;
        int alpha = (ModConfig.INSTANCE.alpha * 255 / 100) & 0xFF;
        graphics.fill(this.width / 2 - 62, 197, this.width / 2 + 62, 200, (alpha << 24) | rgb);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        ModConfig.save();
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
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

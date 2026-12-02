package de.tasseee.cobwebhitbox;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CobwebHitboxMod implements ClientModInitializer {
    public static final String MOD_ID = "cobwebhitbox";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static KeyMapping openConfigKey;

    @Override
    public void onInitializeClient() {
        ModConfig.load();

        ColorProviderRegistry.BLOCK.register(
                (state, world, pos, tintIndex) -> tintIndex == 0 ? ARGB.opaque(ModConfig.INSTANCE.cobwebColor) : -1,
                Blocks.COBWEB
        );

        net.minecraft.client.color.item.ItemTintSources.ID_MAPPER.put(
                Identifier.fromNamespaceAndPath(MOD_ID, "config"),
                CobwebItemTintSource.MAP_CODEC
        );

        openConfigKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.cobwebhitbox.open",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyMapping.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openConfigKey.consumeClick()) {
                if (client.screen == null) client.setScreen(new ConfigScreen(null));
            }
            CobwebHitboxRenderer.update(client);
        });

        WorldRenderEvents.AFTER_ENTITIES.register(CobwebHitboxRenderer::render);
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath(MOD_ID, "status_hud"),
                CobwebHitboxHud::render
        );
        LOGGER.info("Cobweb Hitbox initialized");
    }

    public static void refreshCobwebChunkColors() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null || client.levelRenderer == null) return;

        BlockPos playerPos = client.player.blockPosition();
        // Rebuild only nearby sections; a 48-block cube caused large chunk rebuild spikes.
        int radius = 12;
        client.levelRenderer.setBlocksDirty(
                playerPos.getX() - radius, playerPos.getY() - radius, playerPos.getZ() - radius,
                playerPos.getX() + radius, playerPos.getY() + radius, playerPos.getZ() + radius
        );
    }
}

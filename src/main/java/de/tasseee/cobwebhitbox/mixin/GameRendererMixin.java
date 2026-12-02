package de.tasseee.cobwebhitbox.mixin;

import de.tasseee.cobwebhitbox.ModConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void cobwebhitbox$applyExtendedFov(Camera camera, float tickProgress, boolean changingFov,
                                                CallbackInfoReturnable<Float> cir) {
        ModConfig config = ModConfig.INSTANCE;
        if (!config.extendedFovEnabled) return;
        Minecraft client = Minecraft.getInstance();
        if (client.options == null) return;

        int vanillaFov = client.options.fov().get();
        if (vanillaFov <= 0) return;
        float vanillaResult = cir.getReturnValue();
        float effectMultiplier = vanillaResult / vanillaFov;
        float extendedResult = config.extendedFov * effectMultiplier;
        cir.setReturnValue(Math.max(30.0f, Math.min(179.0f, extendedResult)));
    }
}

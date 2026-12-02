package klodovka.daamky.api.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.impl.movement.NoPush;
import klodovka.daamky.client.feature.impl.render.Removals;

@Mixin(ScreenEffectRenderer.class)
public abstract class InGameOverlayRendererMixin {
    @Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
    private static void daamky$removeFireOverlay(PoseStack matrixStack, SubmitNodeCollector submitNodeCollector, TextureAtlasSprite sprite, CallbackInfo callbackInfo) {
        if (Removals.isRemoved("fire")) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "submitWater", at = @At("HEAD"), cancellable = true)
    private static void daamky$removeUnderwaterOverlay(PlayerRenderState.WaterOverlay waterOverlay, PoseStack matrixStack, SubmitNodeCollector submitNodeCollector, CallbackInfo callbackInfo) {
        if (Removals.isRemoved("water")) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "submitBlockSprite", at = @At("HEAD"), cancellable = true)
    private static void daamky$removeInWallOverlay(Identifier atlasLocation, float u0, float v0, float u1, float v1, PoseStack matrixStack, SubmitNodeCollector submitNodeCollector, int color, CallbackInfo callbackInfo) {
        if (NoPush.getInstance() != null && NoPush.getInstance().isEnabled() && NoPush.getInstance().pushes.has("blocks")) {
            callbackInfo.cancel();
        }
    }
}

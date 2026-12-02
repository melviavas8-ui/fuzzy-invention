package klodovka.daamky.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import klodovka.daamky.client.cosmetic.CosmeticFeatureRenderer;
import klodovka.daamky.client.render.EntityPreviewRenderer;
import klodovka.daamky.client.render.world.FoliageSwayModel;

public final class DaamkyClientEntrypoint implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        this.disableDevelopmentMode();
        this.registerSpecialGuiElements();
        this.registerFeatureRenderers();
        ModelLoadingPlugin.register(context -> context.modifyBlockModelAfterBake().register(ModelModifier.WRAP_PHASE, FoliageSwayModel::wrap));
        Daamky.getInstance().initialize();
    }

    private void disableDevelopmentMode() {
        SharedConstants.IS_RUNNING_IN_IDE = false;
    }

    private void registerFeatureRenderers() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, livingEntityRenderer, registrationHelper, context) -> {
            if (livingEntityRenderer instanceof AvatarRenderer playerEntityRenderer) {
                registrationHelper.register(new CosmeticFeatureRenderer(playerEntityRenderer));
            }
        });
    }

    private void registerSpecialGuiElements() {
        PictureInPictureRendererRegistry.register(context -> new EntityPreviewRenderer(null, context.minecraft().getEntityRenderDispatcher()));
    }
}

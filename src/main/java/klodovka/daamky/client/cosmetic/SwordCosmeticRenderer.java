package klodovka.daamky.client.cosmetic;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

public final class SwordCosmeticRenderer {
    private static Cosmetic current;
    private static boolean rendered;

    private SwordCosmeticRenderer() {
    }

    public static void prepare(Cosmetic[] cosmetics, ItemStack itemStack) {
        Cosmetic cosmetic = cosmetics == null ? null : cosmetics[CosmeticType.SWORD.ordinal()];
        if (cosmetic != null && itemStack.is(ItemTags.SWORDS)) {
            current = cosmetic;
            rendered = false;
        } else {
            current = null;
            rendered = false;
        }
    }

    public static void clear() {
        current = null;
    }

    public static boolean render(PoseStack matrixStack, SubmitNodeCollector orderedRenderCommandQueue, int i) {
        Cosmetic cosmetic = current;
        if (cosmetic == null) {
            return false;
        }

        if (rendered) {
            return true;
        }

        rendered = true;
        double d = Util.getMillis() / 1000.0;
        float f = 0.72F * cosmetic.scale();
        matrixStack.pushPose();
        matrixStack.translate(0.25F, 0.25F, 0.5F);
        matrixStack.rotate(Axis.ZP.rotationDegrees(-45.0F));
        matrixStack.rotate(Axis.YP.rotationDegrees(90.0F));
        matrixStack.scale(f, f, f);
        matrixStack.translate(cosmetic.offsetX(), cosmetic.offsetY(), cosmetic.offsetZ());
        matrixStack.rotate(Axis.ZP.rotationDegrees(180.0F));
        orderedRenderCommandQueue.submitCustomGeometry(
            matrixStack, cosmetic.layer(), (entry, vertexConsumer) -> cosmetic.model().render(entry, vertexConsumer, CosmeticModel.Pose.IDLE, d, i, OverlayTexture.NO_OVERLAY, -1)
        );
        matrixStack.popPose();
        return true;
    }
}

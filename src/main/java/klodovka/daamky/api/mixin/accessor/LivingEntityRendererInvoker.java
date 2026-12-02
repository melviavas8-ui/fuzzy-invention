package klodovka.daamky.api.mixin.accessor;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererInvoker {
    @Invoker("setupRotations")
    void daamky$setupTransforms(LivingEntityRenderState livingEntityRenderState, PoseStack matrixStack, float f, float f2);

    @Invoker("scale")
    void daamky$scale(LivingEntityRenderState livingEntityRenderState, PoseStack matrixStack);
}

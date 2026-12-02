package klodovka.daamky.api.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.Lightmap;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import klodovka.daamky.client.feature.impl.render.ambience.Ambience;
import klodovka.daamky.client.render.texture.WhiteLightmap;
import klodovka.daamky.client.util.color.ColorUtil;

@Mixin(Lightmap.class)
public abstract class LightmapTextureManagerMixin {
    @ModifyArg(
        method = "<init>",
        index = 2,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MappableRingBuffer;<init>(Ljava/util/function/Supplier;II)V")
    )
    private int daamky$enlargeLightmapUbo(int i) {
        return i + 32;
    }

    @Redirect(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putVec3(Lorg/joml/Vector3fc;)Lcom/mojang/blaze3d/buffers/Std140Builder;",
            ordinal = 3
        )
    )
    private Std140Builder daamky$appendAmbienceTints(Std140Builder std140Builder, Vector3fc vector3fc) {
        std140Builder.putVec3(vector3fc);
        Ambience ambience = Ambience.getInstance();
        int i;
        int i2;
        boolean flag;
        if (ambience == null) {
            i = -1;
            i2 = -1;
            flag = false;
        } else {
            i = ambience.getBlockLightColor();
            i2 = ambience.getWorldTintColor();
            flag = i != -1 || i2 != -1;
        }

        Ambience.setLightmapOverridden(flag);
        std140Builder.putVec3(ColorUtil.redf(i), ColorUtil.greenf(i), ColorUtil.bluef(i));
        std140Builder.putVec3(ColorUtil.redf(i2), ColorUtil.greenf(i2), ColorUtil.bluef(i2));
        return std140Builder;
    }

    @ModifyReturnValue(method = "getTextureView", at = @At("RETURN"))
    private GpuTextureView daamky$untintGuiLightmap(GpuTextureView gpuTextureView) {
        return !Ambience.isWorldPhase() && Ambience.isLightmapOverridden() ? WhiteLightmap.getTextureView() : gpuTextureView;
    }
}

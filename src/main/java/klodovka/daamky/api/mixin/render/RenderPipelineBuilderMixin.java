package klodovka.daamky.api.mixin.render;

import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.UniformType;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderPipeline.Builder.class)
public abstract class RenderPipelineBuilderMixin {
    @Shadow @Final private Map<ShaderType, Identifier> shaders;
    @Unique private static final BindGroupLayout DAAMKY_FOLIAGE = BindGroupLayout.builder()
        .withUniform("SadnesFoliage", UniformType.UNIFORM_BUFFER).build();

    @Inject(method = "build", at = @At("HEAD"))
    private void daamky$terrainWindLayout(CallbackInfoReturnable<RenderPipeline> cir) {
        if (Identifier.withDefaultNamespace("core/terrain").equals(this.shaders.get(ShaderType.VERTEX))) {
            ((RenderPipeline.Builder)(Object)this).withBindGroupLayout(DAAMKY_FOLIAGE);
        }
    }
}

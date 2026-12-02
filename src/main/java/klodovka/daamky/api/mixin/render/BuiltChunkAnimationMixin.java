package klodovka.daamky.api.mixin.render;

import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.animation.ChunkAnimations;

@Mixin(RenderSection.class)
public abstract class BuiltChunkAnimationMixin {
    @Shadow
    @Final
    public AtomicReference<SectionMesh> sectionMesh;

    @Shadow
    public abstract long getSectionNode();

    @Inject(method = "setSectionMesh", at = @At("HEAD"))
    private void daamky$registerChunkAnimation(SectionMesh abstractChunkRenderData, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<SectionMesh> callbackInfo) {
        if (abstractChunkRenderData != null && abstractChunkRenderData.hasRenderableLayers()) {
            SectionMesh abstractChunkRenderData2 = this.sectionMesh.get();
            if (abstractChunkRenderData2 == null || !abstractChunkRenderData2.hasRenderableLayers()) {
                long l = this.getSectionNode();
                ChunkAnimations.INSTANCE
                    .queueChunk(
                        SectionPos.sectionToBlockCoord(SectionPos.x(l)),
                        SectionPos.sectionToBlockCoord(SectionPos.y(l)),
                        SectionPos.sectionToBlockCoord(SectionPos.z(l))
                    );
            }
        }
    }
}

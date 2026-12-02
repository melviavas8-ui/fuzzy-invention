package klodovka.daamky.api.mixin.render;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.api.duck.GuiItemAlphaHolder;
import klodovka.daamky.client.render.shader.Pipelines;
import klodovka.daamky.client.render.shader.ShapeBlur;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @Shadow
    @Final
    private List<?> draws;
    @Unique
    private final IntArrayList daamky$blurMarkers = new IntArrayList();
    @Unique
    private final IntArrayList daamky$blurMarkerSlots = new IntArrayList();

    @Invoker("executeDrawRange")
    abstract void daamky$renderRange(Supplier<String> supplier, RenderTarget framebuffer, GpuBufferSlice gpuBufferSlice, int i, int i2);

    @Inject(method = "prepare", at = @At("HEAD"))
    private void daamky$resetMarkers(CallbackInfo callbackInfo) {
        this.daamky$blurMarkers.clear();
        this.daamky$blurMarkerSlots.clear();
    }

    @Inject(method = "addElementToMesh", at = @At("TAIL"))
    private void daamky$trackMarker(GuiElementRenderState elementState, CallbackInfo callbackInfo) {
        RenderPipeline renderPipeline = elementState.pipeline();
        if (renderPipeline == Pipelines.SHAPE_TEXTURE_GUI_2D_BLUR || renderPipeline == Pipelines.GLASS_2D_BLUR) {
            int i = this.draws.size() - 1;
            if (i < 0 || (!this.daamky$blurMarkers.isEmpty() && this.daamky$blurMarkers.getInt(this.daamky$blurMarkers.size() - 1) == i)) {
                return;
            }

            int i2 = elementState.textureSetup() == null ? -1 : ShapeBlur.INSTANCE.findRegion(elementState.textureSetup().texure0());
            this.daamky$blurMarkers.add(i);
            this.daamky$blurMarkerSlots.add(i2);
        }
    }

    @Redirect(
        method = "draw",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/render/GuiRenderer;executeDrawRange(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;II)V"
        )
    )
    private void daamky$splitInclude2DBlur(
        GuiRenderer guiRenderer, Supplier<String> supplier, RenderTarget framebuffer, GpuBufferSlice gpuBufferSlice, int i, int i2
    ) {
        if (!this.daamky$blurMarkers.isEmpty() && i < i2) {
            int i3 = i;

            for (int i4 = 0; i4 < this.daamky$blurMarkers.size(); i4++) {
                int i5 = this.daamky$blurMarkers.getInt(i4);
                if (i5 >= i && i5 < i2) {
                    int i6 = this.daamky$blurMarkerSlots.getInt(i4);
                    if (i6 >= 0 && ShapeBlur.INSTANCE.needsRegionUpdate(i6)) {
                        if (i5 > i3) {
                            this.daamky$renderRange(supplier, framebuffer, gpuBufferSlice, i3, i5);
                        }

                        ShapeBlur.INSTANCE.renderRegion(i6, Minecraft.getInstance().gameRenderer.mainRenderTarget());
                        i3 = i5;
                    }
                }
            }

            if (i3 < i2) {
                this.daamky$renderRange(supplier, framebuffer, gpuBufferSlice, i3, i2);
            }
        } else {
            this.daamky$renderRange(supplier, framebuffer, gpuBufferSlice, i, i2);
        }
    }

    @ModifyArg(
        method = "submitBlitFromItemAtlas",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/state/gui/BlitRenderState;<init>(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/client/gui/render/TextureSetup;Lorg/joml/Matrix3x2fc;IIIIFFFFILnet/minecraft/client/gui/navigation/ScreenRectangle;Lnet/minecraft/client/gui/navigation/ScreenRectangle;)V"
        ),
        index = 11
    )
    private int daamky$fadeItemTint(int i, @Local(argsOnly = true) GuiItemRenderState itemGuiElementRenderState) {
        float f = ((GuiItemAlphaHolder)(Object)itemGuiElementRenderState).daamky$guiItemAlpha();
        if (f >= 1.0F) {
            return i;
        }

        int i2 = Math.round(f * 255.0F);
        return i2 << 24 | i2 << 16 | i2 << 8 | i2;
    }
}

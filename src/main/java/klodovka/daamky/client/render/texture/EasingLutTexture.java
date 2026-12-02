package klodovka.daamky.client.render.texture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import klodovka.daamky.client.ClientInfo;
import klodovka.daamky.client.animation.Easing;
import klodovka.daamky.client.util.ResourceUtil;

public final class EasingLutTexture {
    private static final int LUT_SIZE = 256;
    private static final Map<Easing, DynamicTexture> CACHE = new IdentityHashMap<>();

    private EasingLutTexture() {
    }

    public static TextureSetup getTextureSetup(Easing easing) {
        if (easing == null) {
            return null;
        }

        DynamicTexture nativeImageBackedTexture = CACHE.computeIfAbsent(easing, EasingLutTexture::createLutTexture);
        GpuTextureView gpuTextureView = ResourceUtil.getView(nativeImageBackedTexture);
        return gpuTextureView == null ? null : TextureSetup.singleTexture(gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
    }

    private static DynamicTexture createLutTexture(Easing easing) {
        DynamicTexture nativeImageBackedTexture = new DynamicTexture(() -> ClientInfo.MOD_ID + "_easing_lut", 256, 1, false);
        NativeImage nativeImage = nativeImageBackedTexture.getPixels();

        for (int i = 0; i < 256; i++) {
            float f = i / 255.0F;
            int i2 = Mth.clamp(Math.round((float)easing.ease(f) * 255.0F), 0, 255);
            nativeImage.setPixel(i, 0, 0xFF000000 | i2 << 16 | i2 << 8 | i2);
        }

        nativeImageBackedTexture.upload();
        return nativeImageBackedTexture;
    }
}

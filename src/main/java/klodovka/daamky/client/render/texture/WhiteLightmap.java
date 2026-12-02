package klodovka.daamky.client.render.texture;

import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.GpuFormat;

public final class WhiteLightmap {
    private static GpuTexture texture;
    private static GpuTextureView textureView;

    private WhiteLightmap() {
    }

    public static GpuTextureView getTextureView() {
        if (textureView == null) {
            GpuDevice gpuDevice = RenderSystem.getDevice();
            texture = gpuDevice.createTexture("Ambience White Lightmap", 12, GpuFormat.RGBA8_UNORM, 16, 16, 1, 1);
            textureView = gpuDevice.createTextureView(texture);
            gpuDevice.createCommandEncoder().clearColorTexture(texture, new org.joml.Vector4f(1.0F, 1.0F, 1.0F, 1.0F));
        }

        return textureView;
    }
}

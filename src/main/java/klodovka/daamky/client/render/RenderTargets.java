package klodovka.daamky.client.render;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.jspecify.annotations.Nullable;

public final class RenderTargets {
    public static @Nullable GpuTextureView color;
    public static @Nullable GpuTextureView depth;

    private RenderTargets() {
    }
}

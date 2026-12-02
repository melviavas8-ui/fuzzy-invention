package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;

public final class BlurRectUniformStorage {
    private static final int CAPACITY = 16;
    private static DynamicGpuDataStorageMapped<BlurRectUniforms> storage;

    private BlurRectUniformStorage() {
    }

    public static void init() {
        if (storage == null) {
            String string = "SadnesBlurRect";
            storage = new DynamicGpuDataStorageMapped<>(string, 32, 128, 16);
        }
    }

    public static GpuBufferSlice write(BlurRectUniforms blurRectUniforms) {
        if (storage == null) {
            init();
        }

        return storage.writeData(blurRectUniforms);
    }

    public static void clear() {
        if (storage != null) {
            storage.endFrame();
        }
    }

    public static void close() {
        if (storage != null) {
            storage.close();
            storage = null;
        }
    }
}

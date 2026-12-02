package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;

public final class FogUniformStorage {
    private static final int CAPACITY = 2;
    private static DynamicGpuDataStorageMapped<FogUniforms> storage;

    private FogUniformStorage() {
    }

    public static void init() {
        if (storage == null) {
            storage = new DynamicGpuDataStorageMapped<>("SadnesFog", 128, 128, 2);
        }
    }

    public static GpuBufferSlice write(FogUniforms fogUniforms) {
        if (storage == null) {
            init();
        }

        return storage.writeData(fogUniforms);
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

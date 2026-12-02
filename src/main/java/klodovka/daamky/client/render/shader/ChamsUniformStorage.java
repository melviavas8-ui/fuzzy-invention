package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;

public final class ChamsUniformStorage {
    private static final int CAPACITY = 64;
    private static DynamicGpuDataStorageMapped<ChamsUniforms> storage;

    private ChamsUniformStorage() {
    }

    public static void init() {
        if (storage == null) {
            String string = "SadnesChams";
            storage = new DynamicGpuDataStorageMapped<>(string, 16, 128, 64);
        }
    }

    public static GpuBufferSlice write(ChamsUniforms chamsUniforms) {
        if (storage == null) {
            init();
        }

        return storage.writeData(chamsUniforms);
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

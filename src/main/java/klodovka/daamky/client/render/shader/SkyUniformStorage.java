package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;

public final class SkyUniformStorage {
    private static final int CAPACITY = 16;
    private static DynamicGpuDataStorageMapped<SkyUniforms> storage;

    private SkyUniformStorage() {
    }

    public static void init() {
        if (storage == null) {
            String string = "SadnesSky";
            storage = new DynamicGpuDataStorageMapped<>(string, 144, 128, 16);
        }
    }

    public static GpuBufferSlice write(SkyUniforms skyUniforms) {
        if (storage == null) {
            init();
        }

        return storage.writeData(skyUniforms);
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

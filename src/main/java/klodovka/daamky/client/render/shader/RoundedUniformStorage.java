package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;

public final class RoundedUniformStorage {
    private static final int CAPACITY = 256;
    private static DynamicGpuDataStorageMapped<RoundedUniforms> storage;

    private RoundedUniformStorage() {
    }

    public static void init() {
        if (storage == null) {
            String string = "DaamkyRounded";
            storage = new DynamicGpuDataStorageMapped<>(string, 64, 128, 256);
        }
    }

    public static GpuBufferSlice write(RoundedUniforms roundedUniforms) {
        if (storage == null) {
            throw new IllegalStateException("DaamkyRoundedUniforms not initialized");
        } else {
            return storage.writeData(roundedUniforms);
        }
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

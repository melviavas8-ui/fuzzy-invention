package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;

public final class FlameUniformStorage {
    private static final int CAPACITY = 64;
    private static DynamicGpuDataStorageMapped<FlameUniforms> storage;

    private FlameUniformStorage() {
    }

    public static void init() {
        if (storage == null) {
            String string = "SadnesFlame";
            storage = new DynamicGpuDataStorageMapped<>(string, 48, 128, 64);
        }
    }

    public static GpuBufferSlice write(FlameUniforms flameUniforms) {
        if (storage == null) {
            init();
        }

        return storage.writeData(flameUniforms);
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

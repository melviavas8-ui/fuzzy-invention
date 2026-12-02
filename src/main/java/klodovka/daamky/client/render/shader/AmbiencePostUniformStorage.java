package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;

public final class AmbiencePostUniformStorage {
    private static final int CAPACITY = 4;
    private static DynamicGpuDataStorageMapped<AmbiencePostUniforms> storage;

    private AmbiencePostUniformStorage() {
    }

    public static void init() {
        if (storage == null) {
            String string = "SadnesAmbiencePost";
            storage = new DynamicGpuDataStorageMapped<>(string, 272, 128, 4);
        }
    }

    public static GpuBufferSlice write(AmbiencePostUniforms ambiencePostUniforms) {
        if (storage == null) {
            init();
        }

        return storage.writeData(ambiencePostUniforms);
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

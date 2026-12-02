package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;

public final class MotionBlurUniformStorage {
    private static final int CAPACITY = 16;
    private static DynamicGpuDataStorageMapped<MotionBlurUniforms> storage;

    private MotionBlurUniformStorage() {
    }

    public static void init() {
        if (storage == null) {
            String string = "SadnesMotionBlur";
            storage = new DynamicGpuDataStorageMapped<>(string, 304, 128, 16);
        }
    }

    public static GpuBufferSlice write(MotionBlurUniforms motionBlurUniforms) {
        if (storage == null) {
            init();
        }

        return storage.writeData(motionBlurUniforms);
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

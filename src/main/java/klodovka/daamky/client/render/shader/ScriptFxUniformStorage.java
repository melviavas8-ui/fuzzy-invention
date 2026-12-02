package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;

public final class ScriptFxUniformStorage {
    private static final int CAPACITY = 64;
    private static DynamicGpuDataStorageMapped<ScriptFxUniforms> storage;

    private ScriptFxUniformStorage() {
    }

    public static void init() {
        if (storage == null) {
            storage = new DynamicGpuDataStorageMapped<>("SadnesScriptFx", 32, 128, 64);
        }
    }

    public static GpuBufferSlice write(ScriptFxUniforms scriptFxUniforms) {
        if (storage == null) {
            init();
        }

        return storage.writeData(scriptFxUniforms);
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

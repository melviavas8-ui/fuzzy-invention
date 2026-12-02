package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;

public final class GridBgUniformStorage {
    private static final int CAPACITY = 16;
    private static DynamicGpuDataStorageMapped<GridBgUniforms> storage;

    private GridBgUniformStorage() {
    }

    public static void init() {
        if (storage == null) {
            String string = "GridBg";
            storage = new DynamicGpuDataStorageMapped<>(string, 48, 128, 16);
        }
    }

    public static GpuBufferSlice write(GridBgUniforms gridBgUniforms) {
        if (storage == null) {
            init();
        }

        return storage.writeData(gridBgUniforms);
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

package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;

public final class WeatherUniformStorage {
    private static final int CAPACITY = 8;
    private static DynamicGpuDataStorageMapped<WeatherUniforms> storage;

    private WeatherUniformStorage() {
    }

    public static void init() {
        if (storage == null) {
            storage = new DynamicGpuDataStorageMapped<>("SadnesWeather", 144, 128, 8);
        }
    }

    public static GpuBufferSlice write(WeatherUniforms weatherUniforms) {
        if (storage == null) {
            init();
        }

        return storage.writeData(weatherUniforms);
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

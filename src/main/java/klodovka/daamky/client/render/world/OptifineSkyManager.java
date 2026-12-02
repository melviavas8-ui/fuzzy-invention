package klodovka.daamky.client.render.world;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import klodovka.daamky.client.feature.impl.render.ambience.Ambience;
import klodovka.daamky.client.feature.impl.render.ambience.AmbienceProfile;

public final class OptifineSkyManager {
    private static final String[] SKY_PATHS = new String[]{"optifine/sky/world", "mcpatcher/sky/world"};
    private static final int MAX_WORLDS = 10;
    private static final int MAX_MISSING = 10;
    private static final Map<Integer, List<OptifineSkyLayer>> LAYERS = new HashMap<>();
    private static boolean loaded;

    private OptifineSkyManager() {
    }

    public static void reload() {
        LAYERS.clear();
        loaded = false;
    }

    public static boolean hasLayers(Level world) {
        ensureLoaded();
        List list = LAYERS.get(getWorldIndex(world));
        return list != null && !list.isEmpty();
    }

    public static boolean shouldRender(Camera camera) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.level == null) {
            return false;
        }

        Ambience ambience = Ambience.getInstance();
        if (ambience != null && ambience.isEnabled()) {
            AmbienceProfile ambienceProfile = ambience.getActiveProfile();
            if (ambienceProfile.isSkyEnabled()) {
                if (!ambienceProfile.resourcePackSky.getValue()) {
                    return false;
                }

                if (hasLayers(minecraftClient.level) && !isVisionObstructed(camera)) {
                    return true;
                }

                return false;
            }
        }

        return false;
    }

    public static void render() {
        Minecraft minecraftClient = Minecraft.getInstance();
        ClientLevel clientWorld = minecraftClient.level;
        if (clientWorld != null) {
            List<OptifineSkyLayer> optifineSkyLayers = LAYERS.get(getWorldIndex(clientWorld));
            if (optifineSkyLayers != null && !optifineSkyLayers.isEmpty()) {
                float f = minecraftClient.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                long l = clientWorld.getDefaultClockTime();
                int i = (int)(l % 24000L);
                float f2 = clientWorld.getRainLevel(f);
                float f3 = clientWorld.getThunderLevel(f);
                if (f2 > 0.0F) {
                    f3 /= f2;
                }

                float f4 = getCelestialAngle(l, f);
                ArrayList arrayList = new ArrayList(optifineSkyLayers.size());
                float[] floats = new float[optifineSkyLayers.size()];
                int i2 = 0;

                for (OptifineSkyLayer optifineSkyLayer : optifineSkyLayers) {
                    if (optifineSkyLayer.isActive(i)) {
                        float f5 = optifineSkyLayer.getBrightness(i, f2, f3);
                        if (!(f5 < 1.0E-4F)) {
                            arrayList.add(optifineSkyLayer);
                            floats[i2++] = f5;
                        }
                    }
                }

                if (!arrayList.isEmpty()) {
                    OptifineSkyRenderer.render(arrayList, floats, f4, clientWorld);
                }
            }
        }
    }

    private static void ensureLoaded() {
        if (!loaded) {
            loaded = true;
            ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();

            for (int i = 0; i < 10; i++) {
                List list = loadLayers(resourceManager, SKY_PATHS[0] + i);
                if (list.isEmpty()) {
                    list = loadLayers(resourceManager, SKY_PATHS[1] + i);
                }

                if (!list.isEmpty()) {
                    LAYERS.put(i, list);
                }
            }
        }
    }

    private static List<OptifineSkyLayer> loadLayers(ResourceManager resourceManager, String string) {
        ArrayList arrayList = new ArrayList();
        int i = 0;

        for (int i2 = 0; i <= 10; i2++) {
            Identifier identifier = parseIdentifier(string + "/sky" + i2 + ".properties");
            Optional optional = identifier == null ? Optional.empty() : resourceManager.getResource(identifier);
            if (optional.isEmpty()) {
                i++;
            } else {
                i = 0;
                OptifineSkyLayer optifineSkyLayer = loadLayer(resourceManager, (Resource)optional.get(), string, i2);
                if (optifineSkyLayer != null) {
                    arrayList.add(optifineSkyLayer);
                }
            }
        }

        return arrayList;
    }

    private static OptifineSkyLayer loadLayer(ResourceManager resourceManager, Resource resource, String string, int i) {
        Properties properties = new Properties();

        try (InputStream inputStream = resource.open()) {
            properties.load(inputStream);
        } catch (Exception exception) {
            return null;
        }

        OptifineSkyLayer optifineSkyLayer = new OptifineSkyLayer(properties, i + ".png");
        if (!optifineSkyLayer.isValid()) {
            return null;
        } else {
            Identifier identifier = parseIdentifier(ensurePngExtension(resolvePath(optifineSkyLayer.source, string)));
            if (identifier != null && !resourceManager.getResource(identifier).isEmpty()) {
                optifineSkyLayer.texture = identifier;
                return optifineSkyLayer;
            } else {
                return null;
            }
        }
    }

    private static String resolvePath(String string, String string2) {
        if (string.startsWith("assets/minecraft/")) {
            return string.substring("assets/minecraft/".length());
        } else if (string.startsWith("./")) {
            return string2 + "/" + string.substring(2);
        } else if (string.startsWith("/")) {
            return string.substring(1);
        } else {
            return !string.contains("/") ? string2 + "/" + string : string;
        }
    }

    private static String ensurePngExtension(String string) {
        return string.endsWith(".png") ? string : string + ".png";
    }

    private static Identifier parseIdentifier(String string) {
        try {
            return Identifier.withDefaultNamespace(string);
        } catch (Exception exception) {
            return null;
        }
    }

    private static int getWorldIndex(Level world) {
        ResourceKey registryKey = world.dimension();
        if (registryKey == Level.OVERWORLD) {
            return 0;
        } else {
            return registryKey == Level.END ? 1 : -1;
        }
    }

    private static float getCelestialAngle(long l, float f) {
        double d = ((double)(l % 24000L) + f) / 24000.0 - 0.25;
        double d2 = d - Math.floor(d);
        double d3 = 0.5 - Math.cos(d2 * Math.PI) / 2.0;
        return (float)((d2 * 2.0 + d3) / 3.0);
    }

    private static boolean isVisionObstructed(Camera camera) {
        FogType cameraSubmersionType = camera.getFluidInCamera();
        return cameraSubmersionType != FogType.POWDER_SNOW && cameraSubmersionType != FogType.LAVA
            ? camera.entity() instanceof LivingEntity livingEntity
                && (livingEntity.hasEffect(MobEffects.BLINDNESS) || livingEntity.hasEffect(MobEffects.DARKNESS))
            : true;
    }
}

package klodovka.daamky.client.util;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.mojang.renderpearl.backend.opengl.GlTexture;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

public final class ResourceUtil {
    private static final Gson GSON = new Gson();

    private ResourceUtil() {
    }

    public static String readText(Identifier identifier) {
        return readLines(identifier, "\n");
    }

    public static String readLines(Identifier identifier, String string) {
        ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
        Optional optional = resourceManager.getResource(identifier);
        if (optional.isEmpty()) {
            return "";
        }

        try (
            InputStream inputStream = ((Resource)optional.get()).open();
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
        ) {
            return bufferedReader.lines().collect(Collectors.joining(string));
        } catch (IOException ioException) {
            ioException.printStackTrace();
            return "";
        }
    }

    public static <T> T readJson(Identifier identifier, Class<T> clazz) {
        try {
            String string = readText(identifier);
            return string.isEmpty() ? null : GSON.fromJson(string, clazz);
        } catch (JsonSyntaxException jsonSyntaxException) {
            jsonSyntaxException.printStackTrace();
            return null;
        }
    }

    public static NativeImage readImage(Identifier identifier) {
        ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
        Optional optional = resourceManager.getResource(identifier);
        if (optional.isEmpty()) {
            throw new RuntimeException("Unable to find texture resource: " + identifier);
        }

        try (InputStream inputStream = ((Resource)optional.get()).open()) {
            return NativeImage.read(inputStream);
        } catch (IOException ioException) {
            throw new RuntimeException("Unable to load texture resource: " + identifier, ioException);
        }
    }

    public static int getGlId(Identifier identifier) {
        if (identifier != null && !identifier.getPath().isEmpty()) {
            AbstractTexture abstractTexture = Minecraft.getInstance().getTextureManager().getTexture(identifier);
            if (abstractTexture.getTexture() instanceof GlTexture glTexture && !glTexture.isClosed()) {
                return glTexture.glId();
            } else {
                throw new RuntimeException("Unable to resolve GL texture for resource: " + identifier);
            }
        } else {
            throw new IllegalArgumentException("Invalid texture identifier: " + identifier);
        }
    }

    public static GpuTextureView getTextureView(Identifier identifier) {
        return identifier == null ? null : getView(Minecraft.getInstance().getTextureManager().getTexture(identifier));
    }

    public static GpuTextureView getView(AbstractTexture abstractTexture) {
        if (abstractTexture == null) {
            return null;
        }

        try {
            GpuTextureView gpuTextureView = abstractTexture.getTextureView();
            return gpuTextureView.isClosed() ? null : gpuTextureView;
        } catch (IllegalStateException illegalStateException) {
            return null;
        }
    }

    public static void destroyTexture(Identifier identifier) {
        Minecraft minecraftClient = Minecraft.getInstance();
        TextureManager textureManager = minecraftClient.getTextureManager();
        textureManager.release(identifier);
    }
}

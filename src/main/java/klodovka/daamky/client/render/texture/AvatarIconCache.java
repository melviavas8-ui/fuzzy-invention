package klodovka.daamky.client.render.texture;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import local.daamky.OfflineRouting;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import klodovka.daamky.client.ClientInfo;
import klodovka.daamky.client.Daamky;

public final class AvatarIconCache {
    private static final ConcurrentMap<String, Identifier> TEXTURES = new ConcurrentHashMap<>();
    private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

    private AvatarIconCache() {
    }

    public static Identifier getFromFile(Path path) {
        if (path == null) {
            return null;
        }

        String string = path.toAbsolutePath().toString();
        Identifier identifier = TEXTURES.get(string);
        if (identifier != null) {
            return identifier;
        }

        if (FAILED.contains(string)) {
            return null;
        }

        if (LOADING.add(string)) {
            loadFromFile(string, path);
        }

        return null;
    }

    public static Identifier getFromUrl(String string, String string2) {
        Identifier identifier = TEXTURES.get(string);
        if (identifier != null) {
            return identifier;
        }

        if (FAILED.contains(string)) {
            return null;
        }

        if (LOADING.add(string)) {
            loadFromUrl(string, string2);
        }

        return null;
    }

    public static Identifier getFromResource(String string, String string2) {
        Identifier identifier = TEXTURES.get(string);
        if (identifier != null) {
            return identifier;
        }

        if (FAILED.contains(string)) {
            return null;
        }

        if (LOADING.add(string)) {
            loadFromResource(string, string2);
        }

        return null;
    }

    private static void loadFromResource(String string, String string2) {
        CompletableFuture.<byte[]>supplyAsync(() -> {
            try (InputStream inputStream = AvatarIconCache.class.getResourceAsStream(string2)) {
                return inputStream == null ? null : inputStream.readAllBytes();
            } catch (Exception exception) {
                return null;
            }
        }).thenAccept(bytes -> {
            if (bytes == null) {
                FAILED.add(string);
                LOADING.remove(string);
            } else {
                Minecraft.getInstance().execute(() -> registerTexture(string, bytes));
            }
        }).exceptionally(throwable -> {
            FAILED.add(string);
            LOADING.remove(string);
            return null;
        });
    }

    private static void loadFromUrl(String string, String string2) {
        CompletableFuture.<byte[]>supplyAsync(() -> {
            try (InputStream inputStream = OfflineRouting.openStream(URI.create(string2).toURL())) {
                return inputStream.readAllBytes();
            } catch (Exception exception) {
                return null;
            }
        }).thenAccept(bytes -> {
            if (bytes == null) {
                FAILED.add(string);
                LOADING.remove(string);
            } else {
                Minecraft.getInstance().execute(() -> registerTexture(string, bytes));
            }
        }).exceptionally(throwable -> {
            FAILED.add(string);
            LOADING.remove(string);
            return null;
        });
    }

    private static void loadFromFile(String string, Path path) {
        CompletableFuture.<byte[]>supplyAsync(() -> {
            try {
                return Files.exists(path) ? Files.readAllBytes(path) : null;
            } catch (IOException ioException) {
                return null;
            }
        }).thenAccept(bytes -> {
            if (bytes == null) {
                Daamky.getLogger().warn("[AvatarIcons] файл не прочитан: {}", string);
                FAILED.add(string);
                LOADING.remove(string);
            } else {
                Minecraft.getInstance().execute(() -> registerTexture(string, bytes));
            }
        }).exceptionally(throwable -> {
            Daamky.getLogger().warn("[AvatarIcons] ошибка чтения {}: {}", string, throwable.toString());
            FAILED.add(string);
            LOADING.remove(string);
            return null;
        });
    }

    private static void registerTexture(String string, byte[] bytes) {
        try {
            NativeImage nativeImage = NativeImage.read(new ByteArrayInputStream(bytes));
            String string2 = "avatar_" + Integer.toHexString(string.hashCode());
            Identifier identifier = Identifier.fromNamespaceAndPath(ClientInfo.MOD_ID, "dynamic/" + string2);
            MipmappedTexture mipmappedTexture = new MipmappedTexture(() -> ClientInfo.MOD_ID + "_" + string2, nativeImage, 1);
            Minecraft.getInstance().getTextureManager().register(identifier, mipmappedTexture);
            nativeImage.close();
            TEXTURES.put(string, identifier);
            Daamky.getLogger().info("[AvatarIcons] загружено: {}", identifier);
        } catch (Exception exception) {
            Daamky.getLogger().warn("[AvatarIcons] не удалось загрузить {}: {}", string, exception.toString());
            FAILED.add(string);
        } finally {
            LOADING.remove(string);
        }
    }
}

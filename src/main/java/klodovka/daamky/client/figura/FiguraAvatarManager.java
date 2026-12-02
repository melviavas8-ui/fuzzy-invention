package klodovka.daamky.client.figura;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import klodovka.daamky.client.ClientInfo;
import klodovka.daamky.client.feature.impl.render.esp.EspTargetType;

/**
 * Avatar-directory helper. The Figura runtime integration is not available on 26.3,
 * so custom avatars are only resolved/listed for the cosmetics UI.
 */
public final class FiguraAvatarManager {
    private static final Map<EspTargetType, Path> CATEGORY_AVATARS = new EnumMap<>(EspTargetType.class);
    private static final UUID PREVIEW_UUID = UUID.nameUUIDFromBytes("daamky:panel-preview".getBytes(StandardCharsets.UTF_8));
    private static Path avatarsDirectory;
    private static Path previewPath;

    private FiguraAvatarManager() {
    }

    public static Path resolveAvatar(String string) {
        if (string != null && !string.isBlank()) {
            Path path = ensureAvatarsDirectory().resolve(string.trim());
            return Files.isDirectory(path) ? path : null;
        } else {
            return null;
        }
    }

    public static Path getAvatarsDirectory() {
        return ensureAvatarsDirectory();
    }

    private static Path ensureAvatarsDirectory() {
        if (avatarsDirectory == null) {
            Path path = Minecraft.getInstance().gameDirectory.toPath().resolve(ClientInfo.MOD_ID).resolve("avatars");

            try {
                Files.createDirectories(path);
            } catch (IOException ignored) {
            }

            avatarsDirectory = path;
        }

        return avatarsDirectory;
    }

    public static List<FiguraAvatarManager.AvatarEntry> listAvatars() {
        ArrayList<FiguraAvatarManager.AvatarEntry> arrayList = new ArrayList<>();

        try (Stream<Path> stream = Files.list(ensureAvatarsDirectory())) {
            stream.filter(Files::isDirectory)
                .sorted(Comparator.comparing(path -> path.getFileName().toString(), String.CASE_INSENSITIVE_ORDER))
                .forEach(path -> arrayList.add(new FiguraAvatarManager.AvatarEntry(path.getFileName().toString(), path, path.resolve("avatar.png"))));
        } catch (IOException ignored) {
        }

        return arrayList;
    }

    public static UUID getPreviewUuid() {
        return PREVIEW_UUID;
    }

    public static boolean updatePreview(Path path) {
        previewPath = path;
        return path != null;
    }

    public static void clearPreview() {
        previewPath = null;
    }

    public static Path getPreviewPath() {
        return previewPath;
    }

    public static UUID getCategoryPreviewUuid(EspTargetType espTargetType) {
        return null;
    }

    public static void clearAllPreviews() {
        clearPreview();
    }

    public static void setCategoryAvatar(EspTargetType espTargetType, Path path) {
        if (path == null) {
            CATEGORY_AVATARS.remove(espTargetType);
        } else {
            CATEGORY_AVATARS.put(espTargetType, path);
        }
    }

    public static Path getCategoryAvatar(EspTargetType espTargetType) {
        return CATEGORY_AVATARS.get(espTargetType);
    }

    public static void tick(Minecraft minecraftClient, Set<EspTargetType> espTargetTypes, Map<String, Path> map) {
        if (minecraftClient.level == null) {
            reset();
        }
    }

    public static boolean hasCustomAvatar(EntityRenderState entityRenderState) {
        return false;
    }

    public static float getHeadHeight(EntityRenderState entityRenderState) {
        return Float.NaN;
    }

    public static void reset() {
        CATEGORY_AVATARS.clear();
        previewPath = null;
    }

    public record AvatarEntry(String name, Path path, Path icon) {
    }
}

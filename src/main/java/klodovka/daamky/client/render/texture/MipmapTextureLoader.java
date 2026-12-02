package klodovka.daamky.client.render.texture;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import klodovka.daamky.client.ClientInfo;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.util.ResourceUtil;

public final class MipmapTextureLoader {
    private static final String PREFIX = "mip/";
    private static final Map<Identifier, Identifier> LOADED = new HashMap<>();

    private MipmapTextureLoader() {
    }

    public static AbstractTexture getTexture(Identifier identifier) {
        Identifier identifier2 = load(identifier);
        if (identifier2 == null) {
            return null;
        }

        AbstractTexture abstractTexture = Minecraft.getInstance().getTextureManager().getTexture(identifier2);
        if (isValid(abstractTexture)) {
            return abstractTexture;
        }

        LOADED.remove(identifier);
        Minecraft.getInstance().getTextureManager().release(identifier2);
        Identifier identifier3 = load(identifier);
        return identifier3 == null ? null : Minecraft.getInstance().getTextureManager().getTexture(identifier3);
    }

    public static void clear() {
        if (!LOADED.isEmpty()) {
            TextureManager textureManager = Minecraft.getInstance().getTextureManager();

            for (Identifier identifier : LOADED.values()) {
                textureManager.release(identifier);
            }

            LOADED.clear();
        }
    }

    private static Identifier load(Identifier identifier) {
        Identifier identifier2 = LOADED.get(identifier);
        if (identifier2 != null) {
            return identifier2;
        }

        Identifier identifier3 = Identifier.fromNamespaceAndPath(ClientInfo.MOD_ID, "mip/" + identifier.getNamespace() + "/" + identifier.getPath());
        Optional optional = Minecraft.getInstance().getResourceManager().getResource(identifier);
        if (optional.isEmpty()) {
            Daamky.getLogger().warn("Mipmap loader: resource not found {}", identifier);
            return null;
        }

        try (
            InputStream inputStream = ((Resource)optional.get()).open();
            NativeImage nativeImage = NativeImage.read(inputStream);
        ) {
            MipmappedTexture mipmappedTexture = new MipmappedTexture(() -> "mip_" + identifier, nativeImage);
            Minecraft.getInstance().getTextureManager().register(identifier3, mipmappedTexture);
            LOADED.put(identifier, identifier3);
            return identifier3;
        } catch (Exception exception) {
            Daamky.getLogger().error("Mipmap loader: failed to build {}", identifier, exception);
            Minecraft.getInstance().getTextureManager().release(identifier3);
            return null;
        }
    }

    private static boolean isValid(AbstractTexture abstractTexture) {
        return ResourceUtil.getView(abstractTexture) != null;
    }
}

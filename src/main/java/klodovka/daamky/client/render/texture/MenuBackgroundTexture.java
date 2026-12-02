package klodovka.daamky.client.render.texture;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import klodovka.daamky.client.ClientInfo;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.util.crypto.AssetCrypto;

public final class MenuBackgroundTexture {
    private static final String RESOURCE_PATH = "/assets/" + ClientInfo.MOD_ID + "/texture/other/menu_bg.png";
    private static final Identifier TEXTURE_ID = Identifier.fromNamespaceAndPath(ClientInfo.MOD_ID, "dynamic/boot_menu_bg");
    private static Identifier texture;
    private static int width;
    private static int height;

    private MenuBackgroundTexture() {
    }

    public static Identifier getTexture() {
        if (texture == null) {
            texture = load();
        }

        return texture;
    }

    public static int getWidth() {
        return width;
    }

    public static int getHeight() {
        return height;
    }

    public static void unload() {
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(texture);
            texture = null;
        }
    }

    private static Identifier load() {
        try {
            InputStream inputStream = AssetCrypto.wrap(MenuBackgroundTexture.class.getResourceAsStream(RESOURCE_PATH));

            Identifier identifier;
            try {
                if (inputStream == null) {
                    Daamky.getLogger().warn("Boot menu background resource not found: {}", RESOURCE_PATH);
                    return null;
                }

                NativeImage nativeImage = NativeImage.read(inputStream);
                width = nativeImage.getWidth();
                height = nativeImage.getHeight();
                DynamicTexture nativeImageBackedTexture = new DynamicTexture(() -> ClientInfo.MOD_ID + "_boot_menu_bg", nativeImage);
                Minecraft.getInstance().getTextureManager().register(TEXTURE_ID, nativeImageBackedTexture);
                identifier = TEXTURE_ID;
            } catch (Throwable throwable) {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Throwable throwable2) {
                        throwable.addSuppressed(throwable2);
                    }
                }

                throw throwable;
            }

            inputStream.close();
            return identifier;
        } catch (Exception exception) {
            Daamky.getLogger().error("Failed to load boot menu background", exception);
            return null;
        }
    }
}

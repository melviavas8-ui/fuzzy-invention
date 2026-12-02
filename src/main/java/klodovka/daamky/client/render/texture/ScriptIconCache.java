package klodovka.daamky.client.render.texture;

import com.github.weisj.jsvg.SVGDocument;
import com.github.weisj.jsvg.parser.LoaderContext;
import com.github.weisj.jsvg.parser.SVGLoader;
import com.github.weisj.jsvg.view.ViewBox;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import klodovka.daamky.client.ClientInfo;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.render.font.SdfGenerator;
import klodovka.daamky.client.util.ResourceUtil;

public final class ScriptIconCache {
    private static final SVGLoader LOADER = new SVGLoader();
    private static final Map<String, ScriptIconCache.Entry> CACHE = new ConcurrentHashMap<>();

    private ScriptIconCache() {
    }

    public static TextureSetup getTextureSetup(Path path) {
        Identifier identifier = loadTexture(path);
        if (identifier == null) {
            return null;
        }

        GpuTextureView gpuTextureView = ResourceUtil.getTextureView(identifier);
        return gpuTextureView == null ? null : TextureSetup.singleTexture(gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
    }

    private static Identifier loadTexture(Path path) {
        if (path != null && Files.isRegularFile(path)) {
            String string = path.toAbsolutePath().normalize().toString();
            long l = 0L;

            try {
                l = Files.getLastModifiedTime(path).toMillis();
            } catch (Exception exception) {
            }

            ScriptIconCache.Entry entry = CACHE.get(string);
            if (entry != null && entry.modified() == l) {
                return entry.texture();
            }

            try (InputStream inputStream = Files.newInputStream(path)) {
                SVGDocument svgDocument = LOADER.load(inputStream, null, LoaderContext.createDefault());
                if (svgDocument == null) {
                    return null;
                }

                NativeImage nativeImage = SdfGenerator.toNativeImage(rasterize(svgDocument));
                Identifier identifier = Identifier.fromNamespaceAndPath(ClientInfo.MOD_ID, "dynamic/script_icon/" + Integer.toHexString(string.hashCode()) + "_" + l);
                DynamicTexture nativeImageBackedTexture = new DynamicTexture(() -> identifier.toString(), nativeImage);
                Minecraft.getInstance().getTextureManager().register(identifier, nativeImageBackedTexture);
                if (entry != null) {
                    Minecraft.getInstance().getTextureManager().release(entry.texture());
                }

                CACHE.put(string, new ScriptIconCache.Entry(identifier, l));
                return identifier;
            } catch (Exception exception2) {
                Daamky.getLogger().warn("[ScriptIcon] {}: {}", path.getFileName(), exception2.getMessage());
                return null;
            }
        } else {
            return null;
        }
    }

    private static BufferedImage rasterize(SVGDocument svgDocument) {
        int i = (int)SvgIconCache.getTextureSize();
        BufferedImage bufferedImage = new BufferedImage(i, i, 2);
        Graphics2D graphics2D = bufferedImage.createGraphics();
        graphics2D.setColor(Color.WHITE);
        graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics2D.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        graphics2D.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        float f = i - 10 * 2.0F;
        svgDocument.render(null, graphics2D, new ViewBox(10, 10, f, f));
        graphics2D.dispose();
        return SdfGenerator.generateSdf(bufferedImage, SvgIconCache.getSdfSpread());
    }

    record Entry(Identifier texture, long modified) {
    }
}

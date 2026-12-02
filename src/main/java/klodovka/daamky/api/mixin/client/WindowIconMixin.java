package klodovka.daamky.api.mixin.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.List;
import net.minecraft.server.packs.resources.IoSupplier;
import org.lwjgl.sdl.SDLSurface;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDL_Surface;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class WindowIconMixin {
    @Shadow
    @Final
    private long handle;

    @Inject(method = "setIcon(Ljava/util/List;)V", at = @At("RETURN"))
    private void daamky$setClientIcon(List<IoSupplier<InputStream>> iconStreams, CallbackInfo callbackInfo) {
        NativeImage image = null;
        try {
            for (String size : new String[]{"256x256", "128x128", "48x48", "32x32", "16x16"}) {
                InputStream stream = WindowIconMixin.class.getResourceAsStream("/assets/minecraft/icons/icon_" + size + ".png");
                if (stream == null) {
                    continue;
                }
                try (InputStream inputStream = stream) {
                    image = NativeImage.read(inputStream);
                }
                break;
            }
            if (image == null) {
                return;
            }
            int width = image.getWidth();
            int height = image.getHeight();
            SDL_Surface surface = SDLSurface.SDL_CreateSurfaceFrom(width, height, 376840196, image.getPixelBytes(), width * 4);
            if (surface != null) {
                SDLVideo.SDL_SetWindowIcon(this.handle, surface);
                SDLSurface.SDL_DestroySurface(surface);
            }
        } catch (Exception ignored) {
        } finally {
            if (image != null) {
                image.close();
            }
        }
    }
}

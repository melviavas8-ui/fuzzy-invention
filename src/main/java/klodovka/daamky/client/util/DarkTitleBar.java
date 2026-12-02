package klodovka.daamky.client.util;

import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.win32.StdCallLibrary;
import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDLVideo;

public class DarkTitleBar {
    public static void enableDarkTitleBar(long l) {
        // dwmapi exists only on Windows; on Android (FCL/Zalith) and Linux/macOS this must be skipped
        if (!System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win")) {
            return;
        }

        try {
            int properties = SDLVideo.SDL_GetWindowProperties(l);
            long l2 = SDLProperties.SDL_GetPointerProperty(properties, "SDL.window.win32.hwnd", 0L);
            if (l2 == 0L) {
                return;
            }

            HWND hwnd = new HWND(new Pointer(l2));
            Memory memory = new Memory(4L);
            memory.setInt(0L, 1);
            DarkTitleBar.DwmApi.INSTANCE.DwmSetWindowAttribute(hwnd, 20, memory, 4);
        } catch (Throwable ignored) {
        }
    }

    public interface DwmApi extends StdCallLibrary {
        DarkTitleBar.DwmApi INSTANCE = Native.loadLibrary("dwmapi", DarkTitleBar.DwmApi.class);

        int DwmSetWindowAttribute(HWND hwnd, int i, Pointer pointer, int i2);
    }
}

package klodovka.daamky.client.util;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLMouse;

/**
 * GLFW-compatible input shim. 26.3 replaced GLFW with SDL, but the client (and its
 * saved binds) uses GLFW key codes. Conversion lives here so the rest of the code
 * keeps operating on GLFW codes.
 */
public final class Glfw {
    private Glfw() {
    }

    public static final int GLFW_PLATFORM_WIN32 = 0x00010001;

    public static int glfwGetKey(long window, int key) {
        int scancode = toScancode(key);
        return scancode >= 0 && InputConstants.isKeyDown(scancode) ? 1 : 0;
    }

    public static int glfwGetMouseButton(long window, int button) {
        if (button < 0 || button > 31) {
            return 0;
        }
        int mask = SDLMouse.SDL_GetMouseState(null, null);
        return (mask & (1 << (toMouseButton(button) - 1))) != 0 ? 1 : 0;
    }

    public static int glfwGetPlatform() {
        return GLFW_PLATFORM_WIN32;
    }

    public static int fromMouseButton(int button) {
        return switch (button) {
            case 1 -> 0;
            case 2 -> 2;
            case 3 -> 1;
            default -> button - 1;
        };
    }

    public static int toMouseButton(int button) {
        return switch (button) {
            case 0 -> 1;
            case 1 -> 3;
            case 2 -> 2;
            default -> button + 1;
        };
    }

    public static void glfwSetWindowIcon(long window, int count, long images) {
    }

    public static int toScancode(int key) {
        if (key >= 65 && key <= 90) {
            return key - 61;
        }
        if (key >= 48 && key <= 57) {
            return key == 48 ? 39 : key - 19;
        }
        switch (key) {
            case 32: return 44;
            case 39: return 52;
            case 44: return 54;
            case 45: return 45;
            case 46: return 55;
            case 47: return 56;
            case 59: return 51;
            case 61: return 46;
            case 91: return 47;
            case 92: return 49;
            case 93: return 48;
            case 96: return 53;
            case 256: return 41;
            case 257: return 40;
            case 258: return 43;
            case 259: return 42;
            case 260: return 73;
            case 261: return 76;
            case 262: return 79;
            case 263: return 80;
            case 264: return 81;
            case 265: return 82;
            case 266: return 75;
            case 267: return 78;
            case 268: return 74;
            case 269: return 77;
            case 280: return 57;
            case 281: return 71;
            case 282: return 83;
            case 283: return 70;
            case 284: return 72;
            case 330: return 99;
            case 331: return 84;
            case 332: return 85;
            case 333: return 86;
            case 334: return 87;
            case 335: return 88;
            case 336: return 103;
            case 340: return 225;
            case 341: return 224;
            case 342: return 226;
            case 343: return 227;
            case 344: return 229;
            case 345: return 228;
            case 346: return 230;
            case 347: return 231;
            case 348: return 118;
            default:
                break;
        }
        if (key >= 290 && key <= 301) {
            return 58 + (key - 290);
        }
        if (key >= 302 && key <= 314) {
            return 104 + (key - 302);
        }
        if (key >= 320 && key <= 329) {
            return key == 320 ? 98 : key - 232;
        }
        return -1;
    }

    public static int fromScancode(int scancode) {
        if (scancode >= 4 && scancode <= 29) {
            return scancode + 61;
        }
        if (scancode >= 30 && scancode <= 38) {
            return scancode + 19;
        }
        if (scancode >= 58 && scancode <= 69) {
            return 290 + (scancode - 58);
        }
        if (scancode >= 89 && scancode <= 97) {
            return 321 + (scancode - 89);
        }
        if (scancode >= 104 && scancode <= 116) {
            return 302 + (scancode - 104);
        }
        switch (scancode) {
            case 39: return 48;
            case 40: return 257;
            case 41: return 256;
            case 42: return 259;
            case 43: return 258;
            case 44: return 32;
            case 45: return 45;
            case 46: return 61;
            case 47: return 91;
            case 48: return 93;
            case 49: return 92;
            case 51: return 59;
            case 52: return 39;
            case 53: return 96;
            case 54: return 44;
            case 55: return 46;
            case 56: return 47;
            case 57: return 280;
            case 70: return 283;
            case 71: return 281;
            case 72: return 284;
            case 73: return 260;
            case 74: return 268;
            case 75: return 266;
            case 76: return 261;
            case 77: return 269;
            case 78: return 267;
            case 79: return 262;
            case 80: return 263;
            case 81: return 264;
            case 82: return 265;
            case 83: return 282;
            case 84: return 331;
            case 85: return 332;
            case 86: return 333;
            case 87: return 334;
            case 88: return 335;
            case 98: return 320;
            case 99: return 330;
            case 103: return 336;
            case 118: return 348;
            case 224: return 341;
            case 225: return 340;
            case 226: return 342;
            case 227: return 343;
            case 228: return 345;
            case 229: return 344;
            case 230: return 346;
            case 231: return 347;
            default:
                return -1;
        }
    }
}

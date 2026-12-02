package klodovka.daamky.client.util;

import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import klodovka.daamky.client.util.Glfw;

public final class KeyUtil {
    private KeyUtil() {
    }

    public static boolean isKeyBindingPressed(KeyMapping keyBinding) {
        return isKeyPressed(keyBinding.getDefaultKey().getType(), keyBinding.getDefaultKey().getValue());
    }

    public static boolean isKeyPressed(Type type, int i) {
        if (i == -1) {
            return false;
        } else {
            long l = Minecraft.getInstance().getWindow().handle();
            if (type == Type.KEYBOARD) {
                return Glfw.glfwGetKey(l, Glfw.fromScancode(i)) == 1;
            } else {
                return type == Type.MOUSE ? Glfw.glfwGetMouseButton(l, i - 1) == 1 : false;
            }
        }
    }
}

package klodovka.daamky.client.util;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

public interface IMinecraft {
    Minecraft mc = Minecraft.getInstance();
    Window window = mc.getWindow();
}

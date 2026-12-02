package klodovka.daamky.client.util;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;

public final class ScreenUtil {
    private ScreenUtil() {
    }

    public static boolean allowsMovement(Screen screen) {
        if (screen == null) {
            return true;
        }

        if (screen instanceof ChatScreen || screen instanceof SignEditScreen || screen instanceof BookEditScreen) {
            return false;
        }

        if (!(screen instanceof AbstractContainerScreen)) {
            return false;
        }

        GuiEventListener element = screen.getFocused();
        return !(element instanceof EditBox) || !((EditBox)element).canConsumeInput();
    }
}

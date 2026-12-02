package klodovka.daamky.client.ui.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

public interface ScreenElement {
    void init(int i, int i2);

    void resize(int i, int i2);

    void render(GuiGraphicsExtractor drawContext, int i, int i2, float f);

    void mouseMoved(double d, double d2);

    boolean mouseClicked(MouseButtonEvent click, boolean flag);

    boolean onMouseRelease(MouseButtonEvent click);

    boolean mouseDragged(MouseButtonEvent click, double d, double d2);

    boolean mouseScrolled(double d, double d2, double d3, double d4);

    boolean onKeyPress(KeyEvent keyInput);

    boolean keyReleased(KeyEvent keyInput);

    boolean onCharType(CharacterEvent charInput);

    boolean shouldPause();

    boolean shouldCloseOnEsc();

    void close();

    void removed();

    default void init(Minecraft minecraftClient, int i, int i2) {
        this.init(i, i2);
    }

    default void resizeToWindow() {
        Minecraft minecraftClient = Minecraft.getInstance();
        this.resize(minecraftClient.getWindow().getGuiScaledWidth(), minecraftClient.getWindow().getGuiScaledHeight());
    }

    default boolean mouseClicked(double d, double d2, int i) {
        return this.mouseClicked(new MouseButtonEvent(d, d2, new MouseButtonInfo(i, 0)), false);
    }

    default boolean mouseReleased(double d, double d2, int i) {
        return this.onMouseRelease(new MouseButtonEvent(d, d2, new MouseButtonInfo(i, 0)));
    }

    default boolean mouseDragged(double d, double d2, int i, double d3, double d4) {
        return this.mouseDragged(new MouseButtonEvent(d, d2, new MouseButtonInfo(i, 0)), d3, d4);
    }

    default boolean mouseScrolled(double d, double d2, double d3) {
        return this.mouseScrolled(d, d2, 0.0, d3);
    }

    default boolean keyPressed(int i, int i2, int i3) {
        return this.onKeyPress(new KeyEvent(i, i2, i3));
    }

    default boolean keyReleased(int i, int i2, int i3) {
        return this.keyReleased(new KeyEvent(i, i2, i3));
    }

    default boolean charTyped(char c, int i) {
        return this.onCharType(new CharacterEvent(c));
    }

    default boolean closesOnEscape() {
        return this.shouldCloseOnEsc();
    }

    default void onClose() {
        this.close();
    }
}

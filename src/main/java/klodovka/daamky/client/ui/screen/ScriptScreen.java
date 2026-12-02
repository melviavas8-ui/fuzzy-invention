package klodovka.daamky.client.ui.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import klodovka.daamky.client.animation.Animation;
import klodovka.daamky.client.animation.Easings;
import klodovka.daamky.client.render.GuiScale;
import klodovka.daamky.client.script.Script;
import klodovka.daamky.client.script.ScriptPanel;
import klodovka.daamky.client.util.IMinecraft;

public final class ScriptScreen extends Screen implements IMinecraft {
    private final Script script;
    private final ScriptPanel scriptUi;
    private final Animation openAnimation = new Animation();
    private Screen parentScreen;
    private boolean closing;

    public ScriptScreen(Script script2, ScriptPanel scriptPanel) {
        super(Component.literal(script2.getDisplayName()));
        this.script = script2;
        this.scriptUi = scriptPanel;
    }

    public static void closeFor(Script script2) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.gui.screen() instanceof ScriptScreen scriptScreen && scriptScreen.script == script2) {
            scriptScreen.returnToParent();
        }
    }

    public boolean isActive() {
        return mc.gui.screen() == this && !this.closing;
    }

    public void open() {
        if (mc.gui.screen() == this) {
            this.closing = false;
            this.openAnimation.animate(1.0, 0.3, Easings.QUART_OUT);
        } else {
            this.parentScreen = mc.gui.screen();
            mc.gui.setScreen(this);
        }
    }

    public void toggle() {
        if (this.isActive()) {
            this.onClose();
        } else {
            this.open();
        }
    }

    @Override
    public void onClose() {
        if (!this.closing) {
            this.closing = true;
            this.openAnimation.animate(0.0, 0.2, Easings.QUAD_IN);
        }
    }

    private void returnToParent() {
        Screen screen = this.parentScreen;
        this.parentScreen = null;
        mc.gui.setScreen(screen);
    }

    @Override
    public void added() {
        super.added();
        this.closing = false;
        this.openAnimation.forceValue(0.0);
        this.openAnimation.animate(1.0, 0.3, Easings.QUART_OUT);
        this.scriptUi.call("open");
    }

    @Override
    public void removed() {
        this.scriptUi.call("close");
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor drawContext, int i, int i2, float f) {
        this.openAnimation.update();
        if (!this.script.isActive() || this.closing && this.openAnimation.isFinished() && this.openAnimation.get() <= 0.001F) {
            this.returnToParent();
        } else {
            float f2 = Math.min(this.openAnimation.get(), 1.0F);
            this.scriptUi
                .render(
                    drawContext,
                    f2,
                    ScriptPanel.renderArgs(
                        0.0F, 0.0F, GuiScale.getScaledWidth(), GuiScale.getScaledHeight(), GuiScale.toScaled(i), GuiScale.toScaled(i2), f2, f
                    )
                );
        }
    }

    private MouseButtonEvent scaleMouseInput(MouseButtonEvent click) {
        return new MouseButtonEvent(GuiScale.toScaled(click.x()), GuiScale.toScaled(click.y()), click.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean flag) {
        MouseButtonEvent click2 = this.scaleMouseInput(click);
        return this.scriptUi.callBoolean("click", ScriptPanel.mouseArgs(click2.x(), click2.y(), click2.button(), 0.0, 0.0));
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        MouseButtonEvent click2 = this.scaleMouseInput(click);
        return this.scriptUi.callBoolean("release", ScriptPanel.mouseArgs(click2.x(), click2.y(), click2.button(), 0.0, 0.0));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double d, double d2) {
        MouseButtonEvent click2 = this.scaleMouseInput(click);
        return this.scriptUi.callBoolean("drag", ScriptPanel.mouseArgs(click2.x(), click2.y(), click2.button(), GuiScale.toScaled(d), GuiScale.toScaled(d2)));
    }

    @Override
    public boolean mouseScrolled(double d, double d2, double d3, double d4) {
        return this.scriptUi.callBoolean("scroll", ScriptPanel.scrollArgs(GuiScale.toScaled(d), GuiScale.toScaled(d2), d4, d3));
    }

    @Override
    public boolean keyPressed(KeyEvent keyInput) {
        if (this.scriptUi.callBoolean("key", ScriptPanel.keyArgs(keyInput.key(), keyInput.keycode(), keyInput.modifiers(), true))) {
            return true;
        } else if (keyInput.key() == 256 && this.scriptUi.getBoolean("escClose", true)) {
            this.onClose();
            return true;
        } else {
            return super.keyPressed(keyInput);
        }
    }

    @Override
    public boolean keyReleased(KeyEvent keyInput) {
        return this.scriptUi.callBoolean("key", ScriptPanel.keyArgs(keyInput.key(), keyInput.keycode(), keyInput.modifiers(), false));
    }

    @Override
    public boolean charTyped(CharacterEvent charInput) {
        return this.scriptUi.callBoolean("char", ScriptPanel.charArgs(charInput.codepoint(), 0));
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return this.scriptUi.getBoolean("pause", false);
    }
}

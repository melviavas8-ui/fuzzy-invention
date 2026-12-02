package klodovka.daamky.client.animation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.ServerReconfigScreen;
import net.minecraft.util.ARGB;
import org.joml.Matrix3x2fStack;
import klodovka.daamky.client.feature.impl.render.Animations;
import klodovka.daamky.client.ui.clickgui.ClickGuiScreen;
import klodovka.daamky.client.ui.menu.MainMenuScreen;
import klodovka.daamky.client.ui.screen.CrosshairEditorScreen;
import klodovka.daamky.client.ui.screen.LanguageScreen;
import klodovka.daamky.client.ui.screen.ScriptScreen;
import klodovka.daamky.client.ui.screen.settings.SettingsScreen;
import klodovka.daamky.client.util.color.ColorUtil;

public final class ContainerAnimations {
    public static final ContainerAnimations INSTANCE = new ContainerAnimations();
    private long openTime;
    private long firstOpenTime;
    private float slideOffset;
    private boolean pushed;

    private ContainerAnimations() {
    }

    public void onScreenChange(Screen screen, Screen screen2) {
        if (screen2 != null) {
            if (screen == null || screen.getClass() != screen2.getClass()) {
                this.openTime = System.currentTimeMillis();
                if (screen == null) {
                    this.firstOpenTime = this.openTime;
                }
            }
        }
    }

    public void beginRender(GuiGraphicsExtractor drawContext, Screen screen) {
        this.pushed = false;
        if (this.shouldAnimate(screen)) {
            this.slideOffset = ((float)Easings.BACK_OUT.ease(this.getProgress(this.openTime)) - 1.0F) * 9.0F;
            if (this.slideOffset != 0.0F) {
                this.pushTranslation(drawContext);
                this.pushed = true;
            }
        }
    }

    public void endRender(GuiGraphicsExtractor drawContext) {
        if (this.pushed) {
            this.pushed = false;
            drawContext.pose().popMatrix();
        }
    }

    public boolean popIfPushed(GuiGraphicsExtractor drawContext) {
        if (!this.pushed) {
            return false;
        }

        drawContext.pose().popMatrix();
        return true;
    }

    public void applyTranslation(GuiGraphicsExtractor drawContext) {
        this.pushTranslation(drawContext);
    }

    public int applyFade(int i, Screen screen) {
        float f = this.getFadeProgress(screen);
        return f >= 1.0F ? i : ColorUtil.multiplyAlpha(i, f);
    }

    public int getFadeColor() {
        return ARGB.white(this.getFadeProgress(Minecraft.getInstance().gui != null ? Minecraft.getInstance().gui.screen() : null));
    }

    private float getFadeProgress(Screen screen) {
        return !this.shouldAnimate(screen) ? 1.0F : Math.min(this.getProgress(this.firstOpenTime) * 2.6F, 1.0F);
    }

    private void pushTranslation(GuiGraphicsExtractor drawContext) {
        Matrix3x2fStack matrix3x2fStack = drawContext.pose();
        matrix3x2fStack.pushMatrix();
        matrix3x2fStack.translate(0.0F, this.slideOffset);
    }

    private boolean shouldAnimate(Screen screen) {
        Animations animations = Animations.getInstance();
        return animations == null || !animations.isEnabled() || !animations.elements.has("containers") ? false : screen != null && this.isAnimatedScreen(screen);
    }

    private boolean isAnimatedScreen(Screen screen) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.level == null && minecraftClient.player == null) {
            return false;
        }

        boolean flag;
        if (!(screen instanceof LevelLoadingScreen)
            && !(screen instanceof GenericMessageScreen)
            && !(screen instanceof ProgressScreen)
            && !(screen instanceof ServerReconfigScreen)) {
            flag = screen instanceof ConnectScreen;
        } else {
            flag = true;
        }

        boolean flag2;
        if (!(screen instanceof ClickGuiScreen)
            && !(screen instanceof MainMenuScreen)
            && !(screen instanceof SettingsScreen)
            && !(screen instanceof LanguageScreen)
            && !(screen instanceof CrosshairEditorScreen)) {
            flag2 = screen instanceof ScriptScreen;
        } else {
            flag2 = true;
        }

        return !flag && !flag2 && !(screen instanceof ChatScreen) && !(screen instanceof DeathScreen);
    }

    private float getProgress(long l) {
        return Math.min((float)(System.currentTimeMillis() - l) / 220.0F, 1.0F);
    }
}

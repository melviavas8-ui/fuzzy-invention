package klodovka.daamky.client.animation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Scoreboard;
import org.joml.Matrix3x2fStack;
import klodovka.daamky.api.mixin.accessor.ChatHudAccessor;
import klodovka.daamky.client.feature.impl.render.Animations;

public final class HudAnimations {
    public static final HudAnimations INSTANCE = new HudAnimations();
    private final Animation tabListAnimation = new Animation();
    private boolean tabListClosing;
    private long lastMessageTime;

    private HudAnimations() {
    }

    public void setTabListVisible(boolean flag) {
        boolean flag2 = this.isEnabled("tab");
        if (flag) {
            this.tabListClosing = false;
            this.tabListAnimation.forceValue(0.0);
            if (!flag2) {
                this.tabListAnimation.forceValue(1.0);
            } else {
                this.tabListAnimation.animate(1.0, 0.2, Easings.QUART_OUT);
            }
        } else if (!flag2) {
            this.tabListAnimation.forceValue(0.0);
        } else {
            this.tabListClosing = true;
            this.tabListAnimation.animate(0.0, 0.2, Easings.QUART_OUT);
        }
    }

    public boolean beginTabListTransform(GuiGraphicsExtractor drawContext, float f) {
        if (!this.isEnabled("tab")) {
            return false;
        }

        this.tabListAnimation.update();
        float f2 = this.tabListAnimation.get();
        if (f2 >= 1.0F) {
            return false;
        }

        float f3 = f / 2.0F;
        Matrix3x2fStack matrix3x2fStack = drawContext.pose();
        matrix3x2fStack.pushMatrix();
        matrix3x2fStack.translate(f3, 0.0F);
        matrix3x2fStack.scale(f2, f2);
        matrix3x2fStack.translate(-f3, 0.0F);
        return true;
    }

    public void endTabListTransform(GuiGraphicsExtractor drawContext) {
        drawContext.pose().popMatrix();
    }

    public void renderClosingTabList(GuiGraphicsExtractor drawContext) {
        if (this.tabListClosing) {
            Minecraft minecraftClient = Minecraft.getInstance();
            if (this.isEnabled("tab") && minecraftClient.level != null) {
                this.tabListAnimation.update();
                if (this.tabListAnimation.isFinished()) {
                    this.tabListClosing = false;
                } else {
                    Scoreboard scoreboard = minecraftClient.level.getScoreboard();
                    if (minecraftClient.gui != null && minecraftClient.gui.hud != null) {
                        minecraftClient.gui.hud.getTabList().extractRenderState(drawContext, minecraftClient.getWindow().getGuiScaledWidth(), scoreboard, scoreboard.getDisplayObjective(DisplaySlot.LIST));
                    }
                }
            } else {
                this.tabListClosing = false;
            }
        }
    }

    public void onChatMessage() {
        this.lastMessageTime = System.currentTimeMillis();
    }

    public int getChatMessageOffset() {
        if (!this.isEnabled("chat")) {
            return 0;
        }

        Minecraft minecraftClient = Minecraft.getInstance();
        if (((ChatHudAccessor)minecraftClient.gui.hud.getChat()).daamky$getScrolledLines() != 0) {
            return 0;
        }

        float f = Math.min((float)(System.currentTimeMillis() - this.lastMessageTime) / 170.0F, 1.0F);
        if (f >= 1.0F) {
            return 0;
        }

        int i = (int)(9.0 * (minecraftClient.options.chatLineSpacing().get() + 1.0));
        return (int)(0.8F * i * (1.0F - f));
    }

    public float getChatOpenOffset(long l) {
        if (!this.isEnabled("chat_open")) {
            return 0.0F;
        }

        float f = 1.0F - Math.min((float)(System.currentTimeMillis() - l) / 170.0F, 1.0F);
        return f <= 0.0F ? 0.0F : (2.70158F * f * f * f - 1.70158F * f * f) * 10.0F;
    }

    public float getTypingProgress(long l) {
        if (l != 0L && this.isEnabled("typing")) {
            float f = Math.min((float)(System.currentTimeMillis() - l) / 130.0F, 1.0F);
            return (float)Easings.CUBIC_OUT.ease(f);
        } else {
            return 1.0F;
        }
    }

    private boolean isEnabled(String string) {
        Animations animations = Animations.getInstance();
        return animations != null && animations.isEnabled(string);
    }
}

package klodovka.daamky.api.mixin.render;

import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ChatComponent.ChatGraphicsAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.joml.Vector2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.api.mixin.accessor.ChatHudInteractableAccessor;
import klodovka.daamky.client.animation.HudAnimations;
import klodovka.daamky.client.feature.impl.misc.ChatHelper;
import klodovka.daamky.client.util.color.ColorUtil;
import klodovka.daamky.client.util.color.Theme;

@Mixin(ChatComponent.class)
public class ChatHudMixin {
    @ModifyConstant(method = "addMessageToQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V", constant = @Constant(intValue = 100))
    private int daamky$messageLimit(int i) {
        return ChatHelper.isInfiniteEnabled() ? Integer.MAX_VALUE : i;
    }

    @ModifyConstant(method = "addMessageToDisplayQueue", constant = @Constant(intValue = 100))
    private int daamky$visibleLimit(int i) {
        return ChatHelper.isInfiniteEnabled() ? Integer.MAX_VALUE : i;
    }

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V", at = @At("TAIL"))
    private void daamky$startChatAnimation(Component text, MessageSignature messageSignatureData, GuiMessageSource source, GuiMessageTag messageIndicator, CallbackInfo callbackInfo) {
        HudAnimations.INSTANCE.onChatMessage();
    }

    @Inject(
        method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;updatePose(Ljava/util/function/Consumer;)V", shift = Shift.AFTER)
    )
    private void daamky$offsetChatLines(ChatGraphicsAccess backend, int i, int i2, ChatComponent.DisplayMode displayMode, CallbackInfo callbackInfo) {
        float f = HudAnimations.INSTANCE.getChatMessageOffset();
        if (f != 0.0F) {
            backend.updatePose(matrix3x2f -> matrix3x2f.translate(0.0F, f));
        }
    }

    @Redirect(method = "lambda$extractRenderState$1", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V"))
    private static void daamky$lineBackground(
        ChatGraphicsAccess backend,
        int i,
        int i2,
        int i3,
        int i4,
        int i5,
        int i6,
        int i7,
        ChatGraphicsAccess backend2,
        int i8,
        float f,
        Line visible,
        int i9,
        float f2
    ) {
        int i10 = i3;
        if (ChatHelper.isCompactEnabled()) {
            i10 = Math.min(i3, visible.getTagIconLeft(Minecraft.getInstance().font) + 4);
        }

        if (backend instanceof ChatHudInteractableAccessor chatHudInteractableAccessor) {
            Vector2f vector2f = chatHudInteractableAccessor.daamky$getUntransformedOffset();
            boolean flag = vector2f.x >= i && vector2f.x <= i10 && vector2f.y >= i2 && vector2f.y <= i4;
            if (flag) {
                ChatHelper.setHoveredLine(i9);
            }
        }

        if (ChatHelper.isMentionsEnabled() && ChatHelper.isMention(visible.content(), i9)) {
            int i11 = ColorUtil.setAlpha(Theme.getPrimary(), ColorUtil.alpha(i5));
            int i12 = Math.min(i10, i + 60);

            for (int i13 = i; i13 < i12; i13 += 4) {
                float f3 = (float)(i13 - i) / (i12 - i);
                backend.fill(i13, i2, Math.min(i13 + 4, i12), i4, ColorUtil.interpolate(i11, i5, f3));
            }

            if (i12 < i10) {
                backend.fill(i12, i2, i10, i4, i5);
            }
        } else {
            backend.fill(i, i2, i10, i4, i5);
        }
    }
}

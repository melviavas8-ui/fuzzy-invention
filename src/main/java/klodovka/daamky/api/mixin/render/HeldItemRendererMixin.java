package klodovka.daamky.api.mixin.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.animation.PerspectiveAnimation;
import klodovka.daamky.client.feature.component.FreeLookComponent;
import klodovka.daamky.client.cosmetic.SwordCosmeticRenderer;
import klodovka.daamky.client.feature.impl.misc.FreeCam;
import klodovka.daamky.client.feature.impl.render.Cosmetics;
import klodovka.daamky.client.feature.impl.render.Removals;
import klodovka.daamky.client.feature.impl.render.hand.HandGlow;
import klodovka.daamky.client.feature.impl.render.hand.HandOffset;
import klodovka.daamky.client.render.HandCaptureRenderer;
import klodovka.daamky.client.render.HandRenderStateHolder;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class HeldItemRendererMixin {
    private static final String SUBMIT_HANDS = "submitHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;)V";
    private static final String SUBMIT_ARM = "submitArmWithItem";

    @Inject(method = SUBMIT_HANDS, at = @At("HEAD"), cancellable = true)
    private void daamky$hideHandInFreeCam(
        float f,
        PoseStack matrixStack,
        SubmitNodeCollector submitNodeCollector,
        PlayerRenderState playerState,
        FirstPersonHandsAndItemsRenderState state,
        CallbackInfo callbackInfo
    ) {
        FreeCam freeCam = FreeCam.getInstance();
        if (freeCam != null && freeCam.isEnabled()) {
            callbackInfo.cancel();
        }

        if (PerspectiveAnimation.INSTANCE.isThirdPerson()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = SUBMIT_HANDS, at = @At("HEAD"))
    private void daamky$handGlow(
        float f,
        PoseStack matrixStack,
        SubmitNodeCollector submitNodeCollector,
        PlayerRenderState playerState,
        FirstPersonHandsAndItemsRenderState state,
        CallbackInfo callbackInfo
    ) {
        HandRenderStateHolder.capture(f, playerState, state);
        if (!HandCaptureRenderer.isCapturing()) {
            FreeCam freeCam = FreeCam.getInstance();
            if (freeCam == null || !freeCam.isEnabled()) {
                LocalPlayer clientPlayerEntity = Minecraft.getInstance().player;
                FirstPersonHandsAndItemsRenderer renderer = (FirstPersonHandsAndItemsRenderer)(Object)this;
                int i = playerState.avatarRenderState != null ? playerState.avatarRenderState.lightCoords : 15728880;
                HandGlow handGlow = HandGlow.getInstance();
                if (handGlow != null) {
                    handGlow.renderHandGlow(f, matrixStack, renderer, clientPlayerEntity, i);
                }

                HandOffset handOffset = HandOffset.getInstance();
                if (handOffset != null) {
                    handOffset.renderEditorHand(f, matrixStack, renderer, clientPlayerEntity, i);
                }
            }
        }
    }

    @ModifyVariable(method = SUBMIT_HANDS, at = @At("HEAD"), argsOnly = true)
    private FirstPersonHandsAndItemsRenderState daamky$removeHandSway(FirstPersonHandsAndItemsRenderState state) {
        if (Removals.isRemoved("hand_anim") || FreeLookComponent.isActive()) {
            state.viewXRot = state.xBob;
            state.viewYRot = state.yBob;
        }

        return state;
    }

    @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
    private void daamky$handSwing(float f, PoseStack matrixStack, int i, HumanoidArm arm, CallbackInfo callbackInfo) {
        HandOffset handOffset = HandOffset.getInstance();
        if (handOffset != null && handOffset.applySwingAnimation(matrixStack, arm, f)) {
            callbackInfo.cancel();
        }
    }

    @ModifyVariable(method = "swingArm", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float daamky$ghostSwingProgress(float f) {
        float f2 = HandCaptureRenderer.getCaptureProgress();
        return f2 >= 0.0F ? f2 : f;
    }

    @WrapOperation(method = SUBMIT_ARM, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V"))
    private void daamky$equipOrRestPose(FirstPersonHandsAndItemsRenderer renderer, PoseStack matrixStack, HumanoidArm arm, float equip,
        Operation<Void> original, @Local(argsOnly = true) PlayerRenderState playerState, @Local(argsOnly = true) InteractionHand hand) {
        HandOffset handOffset = HandOffset.getInstance();
        var avatar = playerState.avatarRenderState;
        if (handOffset != null && handOffset.isSwingActive() && avatar != null && !avatar.isUsingItem && !avatar.isAutoSpinAttack) {
            var swing = avatar.currentSwing;
            // In 26.3 swingArm is no longer invoked for idle hands. Custom swing
            // modes include their own base transform, so apply their rest pose here.
            if (swing == null || swing.hand() != hand || swing.animation().type() != SwingAnimationType.WHACK) {
                handOffset.applySwingAnimation(matrixStack, arm, 0.0F);
            }
        } else {
            original.call(renderer, matrixStack, arm, equip);
        }
    }

    @Inject(method = SUBMIT_ARM, at = @At("HEAD"), cancellable = true)
    private void daamky$captureSingleHand(
        PlayerRenderState playerState,
        FirstPersonHandsAndItemsRenderState state,
        float partialTicks,
        float xRot,
        InteractionHand hand,
        float attack,
        ItemStack itemStack,
        float inverseArmHeight,
        PoseStack matrixStack,
        SubmitNodeCollector submitNodeCollector,
        int lightCoords,
        CallbackInfo callbackInfo
    ) {
        InteractionHand hand2 = HandCaptureRenderer.getCaptureHand();
        if (hand2 != null && hand != hand2) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = SUBMIT_ARM, at = @At(value = "INVOKE", shift = Shift.AFTER, target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V"))
    private void daamky$handOffset(
        PlayerRenderState playerState,
        FirstPersonHandsAndItemsRenderState state,
        float partialTicks,
        float xRot,
        InteractionHand hand,
        float attack,
        ItemStack itemStack,
        float inverseArmHeight,
        PoseStack matrixStack,
        SubmitNodeCollector submitNodeCollector,
        int lightCoords,
        CallbackInfo callbackInfo
    ) {
        HandOffset handOffset = HandOffset.getInstance();
        if (handOffset != null) {
            handOffset.applyOffset(matrixStack, hand, itemStack);
            if (Minecraft.getInstance().player instanceof LocalPlayer clientPlayerEntity) {
                handOffset.markHandRendered(hand, itemStack, clientPlayerEntity);
            }
        }
    }

    @WrapOperation(
        method = SUBMIT_ARM,
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
        )
    )
    private void daamky$submitHandItem(
        ItemStackRenderState itemRenderState,
        PoseStack matrixStack,
        SubmitNodeCollector submitNodeCollector,
        int lightCoords,
        int overlayCoords,
        int outlineColor,
        Operation<Void> operation,
        @Local(argsOnly = true) PlayerRenderState playerState,
        @Local(argsOnly = true) InteractionHand hand,
        @Local(argsOnly = true) ItemStack itemStack
    ) {
        HandOffset handOffset = HandOffset.getInstance();
        ItemDisplayContext itemDisplayContext = null;
        if (playerState.avatarRenderState != null) {
            HumanoidArm arm = hand == InteractionHand.MAIN_HAND
                ? playerState.avatarRenderState.mainArm
                : playerState.avatarRenderState.mainArm.getOpposite();
            itemDisplayContext = arm == HumanoidArm.RIGHT ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        }

        if (handOffset != null) {
            handOffset.applyScale(matrixStack, hand, itemStack);
            if (itemDisplayContext != null) {
                handOffset.beginItemCapture(itemDisplayContext, itemStack);
            }
        }

        Player player = Minecraft.getInstance().player;
        Cosmetics cosmetics = Cosmetics.getInstance();
        boolean flag = cosmetics != null && player != null;
        SwordCosmeticRenderer.prepare(flag ? cosmetics.getCosmetics(player) : null, itemStack);

        try {
            operation.call(itemRenderState, matrixStack, submitNodeCollector, lightCoords, overlayCoords, outlineColor);
        } finally {
            SwordCosmeticRenderer.clear();
            if (handOffset != null) {
                handOffset.endItemCapture();
            }
        }
    }

    @Redirect(
        method = "applyEatTransform",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", ordinal = 0)
    )
    private void daamky$removeEatBobbing(PoseStack matrixStack, float f, float f2, float f3) {
        if (!Removals.isRemoved("eat_bob")) {
            matrixStack.translate(f, f2, f3);
        }
    }
}

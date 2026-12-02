package klodovka.daamky.api.mixin.render;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.api.duck.ChinaHatHolder;
import klodovka.daamky.api.duck.LabelHideable;
import klodovka.daamky.api.duck.TransparentAlphaHolder;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.impl.movement.Airstuck;
import klodovka.daamky.client.feature.impl.movement.Baritone;
import klodovka.daamky.client.feature.impl.render.ChinaHat;
import klodovka.daamky.client.feature.impl.render.Cosmetics;
import klodovka.daamky.client.feature.impl.render.Esp;
import klodovka.daamky.client.feature.impl.render.EspElement;
import klodovka.daamky.client.feature.impl.render.HitColor;
import klodovka.daamky.client.feature.impl.render.SeeInvisibles;
import klodovka.daamky.client.feature.impl.render.TransparentPlayers;
import klodovka.daamky.client.feature.impl.render.esp.EspTargetType;
import klodovka.daamky.client.figura.FiguraAvatarManager;
import klodovka.daamky.client.network.BackendService;
import klodovka.daamky.client.party.PartyManager;
import klodovka.daamky.client.party.PartyMemberView;
import klodovka.daamky.client.render.ChinaHatPhysics;
import klodovka.daamky.client.render.ChinaHatRenderer;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    private static final ThreadLocal<LivingEntityRenderState> daamky$state = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> daamky$hitColored = ThreadLocal.withInitial(() -> false);

    @Shadow
    protected abstract void setupRotations(LivingEntityRenderState livingEntityRenderState, PoseStack matrixStack, float f, float f2);

    @Shadow
    protected abstract void scale(LivingEntityRenderState livingEntityRenderState, PoseStack matrixStack);

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"))
    private void daamky$setState(LivingEntityRenderState livingEntityRenderState, PoseStack matrixStack, SubmitNodeCollector orderedRenderCommandQueue, CameraRenderState cameraRenderState, CallbackInfo callbackInfo) {
        daamky$state.set(livingEntityRenderState);
        TransparentPlayers transparentPlayers = TransparentPlayers.getInstance();
        if (transparentPlayers != null && transparentPlayers.isTransparent(livingEntityRenderState)) {
            TransparentPlayers.setRenderAlpha(transparentPlayers.getAlpha(livingEntityRenderState));
        } else {
            TransparentPlayers.setRenderAlpha(1.0F);
        }
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("RETURN"))
    private void daamky$clearState(LivingEntityRenderState livingEntityRenderState, PoseStack matrixStack, SubmitNodeCollector orderedRenderCommandQueue, CameraRenderState cameraRenderState, CallbackInfo callbackInfo) {
        daamky$state.remove();
        daamky$hitColored.set(false);
        TransparentPlayers.resetRenderAlpha();
    }

    @Unique
    private static boolean daamky$isParty(String string) {
        BackendService backendService = Daamky.getInstance().getBackend();
        PartyManager partyManager = backendService != null ? backendService.getPartyManager() : null;
        if (partyManager != null && partyManager.inParty()) {
            for (PartyMemberView partyMemberView : partyManager.getMemberViews()) {
                if (string.equalsIgnoreCase(partyMemberView.username())) {
                    return true;
                }
            }
        }

        return false;
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("TAIL"))
    private void daamky$chinaHat(LivingEntityRenderState livingEntityRenderState, PoseStack matrixStack, SubmitNodeCollector orderedRenderCommandQueue, CameraRenderState cameraRenderState, CallbackInfo callbackInfo) {
        ChinaHatPhysics chinaHatPhysics = ((ChinaHatHolder)livingEntityRenderState).daamky$chinaHat();
        if (chinaHatPhysics != null) {
            ChinaHat chinaHat = ChinaHat.getInstance();
            if (chinaHat != null && chinaHat.isEnabled() && ((LivingEntityRenderer)(Object)this).getModel() instanceof HeadedModel modelWithHead) {
                matrixStack.pushPose();
                if (livingEntityRenderState.hasPose(Pose.SLEEPING)) {
                    Direction direction = livingEntityRenderState.bedOrientation;
                    if (direction != null) {
                        float f = livingEntityRenderState.eyeHeight - 0.1F;
                        matrixStack.translate(-direction.getStepX() * f, 0.0F, -direction.getStepZ() * f);
                    }
                }

                float f2 = livingEntityRenderState.scale;
                matrixStack.scale(f2, f2, f2);
                this.setupRotations(livingEntityRenderState, matrixStack, livingEntityRenderState.bodyRot, f2);
                matrixStack.scale(-1.0F, -1.0F, 1.0F);
                this.scale(livingEntityRenderState, matrixStack);
                matrixStack.translate(0.0F, -1.501F, 0.0F);
                modelWithHead.getHead().translateAndRotate(matrixStack);
                float f3 = chinaHat.getHeightOffset(
                    ((ChinaHatHolder)livingEntityRenderState).daamky$chinaHatHelmet(), livingEntityRenderState.getData(Cosmetics.COSMETICS_KEY), FiguraAvatarManager.getHeadHeight(livingEntityRenderState)
                );
                matrixStack.translate(0.0F, -f3, 0.0F);
                matrixStack.rotate(Axis.ZN.rotationDegrees(180.0F));
                matrixStack.rotate(Axis.YP.rotationDegrees(90.0F));
                ChinaHatRenderer.render(matrixStack, chinaHat.getHatStyle(), chinaHat.getAlpha(), chinaHat.getColor(), chinaHat.getRadius(), chinaHatPhysics);
                matrixStack.popPose();
            }
        }
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void daamky$renderState(LivingEntity livingEntity, LivingEntityRenderState livingEntityRenderState, float f, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        Baritone baritone = Baritone.getInstance();
        if (baritone != null && baritone.isFreeLooking() && livingEntity == minecraftClient.player) {
            livingEntityRenderState.xRot = baritone.getInterpolatedPitch(f);
            livingEntityRenderState.bodyRot = baritone.getInterpolatedYaw(f);
            livingEntityRenderState.yRot = 0.0F;
        }

        Airstuck airstuck = Airstuck.getInstance();
        if (airstuck != null && airstuck.isEnabled() && airstuck.isStateSaved() && livingEntity == minecraftClient.player) {
            livingEntityRenderState.xRot = airstuck.getSavedPitch();
            livingEntityRenderState.bodyRot = airstuck.getSavedBodyYaw();
            livingEntityRenderState.yRot = Mth.wrapDegrees(airstuck.getSavedYaw() - airstuck.getSavedBodyYaw());
        }

        SeeInvisibles seeInvisibles = SeeInvisibles.getInstance();
        if (seeInvisibles != null && seeInvisibles.shouldRender(livingEntity)) {
            livingEntityRenderState.isInvisibleToPlayer = false;
        }

        TransparentPlayers transparentPlayers = TransparentPlayers.getInstance();
        ((TransparentAlphaHolder)livingEntityRenderState).daamky$setTransparentAlpha(transparentPlayers != null ? transparentPlayers.getSmoothedAlpha(livingEntity, livingEntityRenderState) : 1.0F);
        ((LabelHideable)livingEntityRenderState).daamky$setHideLabel(false);
        ((ChinaHatHolder)livingEntityRenderState).daamky$setChinaHat(null);
        if (livingEntity instanceof Player playerEntity) {
            Cosmetics cosmetics = Cosmetics.getInstance();
            livingEntityRenderState.setData(Cosmetics.COSMETICS_KEY, cosmetics != null ? cosmetics.getCosmetics(playerEntity) : null);
            ChinaHat chinaHat = ChinaHat.getInstance();
            if (chinaHat != null && chinaHat.isEnabled()) {
                boolean flag = livingEntity == minecraftClient.player;
                boolean flag2;
                if (flag) {
                    flag2 = chinaHat.shouldRender(true, false, false);
                } else {
                    String string = playerEntity.getGameProfile().name();
                    flag2 = chinaHat.shouldRender(false, Daamky.getInstance().getFriendManager().isFriend(string), daamky$isParty(string));
                }

                if (flag2) {
                    ((ChinaHatHolder)livingEntityRenderState).daamky$setChinaHat(chinaHat.updateHatState(livingEntity, livingEntityRenderState.bodyRot + livingEntityRenderState.yRot));
                    ((ChinaHatHolder)livingEntityRenderState).daamky$setChinaHatHelmet(!playerEntity.getItemBySlot(EquipmentSlot.HEAD).isEmpty());
                }
            }

            Esp esp = Esp.getInstance();
            if (esp != null && esp.isEnabled()) {
                EspTargetType espTargetType = Esp.getTargetType(playerEntity);
                if (espTargetType != null) {
                    for (EspElement espElement : esp.getElements(espTargetType)) {
                        if (espElement.usesItems() && espElement.isActive()) {
                            livingEntityRenderState.nameTag = null;
                            ((LabelHideable)livingEntityRenderState).daamky$setHideLabel(true);
                            break;
                        }
                    }
                }
            }
        }
    }

    @ModifyArg(
        method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getRenderType(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;ZZZ)Lnet/minecraft/client/renderer/rendertype/RenderType;"
        ),
        index = 2
    )
    private boolean daamky$transparentPlayersLayer(boolean flag) {
        LivingEntityRenderState livingEntityRenderState = daamky$state.get();
        TransparentPlayers transparentPlayers = TransparentPlayers.getInstance();
        return flag || livingEntityRenderState != null && transparentPlayers != null && transparentPlayers.isTransparent(livingEntityRenderState);
    }

    @ModifyArg(
        method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "submitModel"),
        index = 5
    )
    private int daamky$hitColorOverlay(int i) {
        HitColor hitColor = HitColor.getInstance();
        boolean flag = i >>> 16 == 3;
        boolean flag2;
        if (hitColor != null && hitColor.isEnabled()) {
            flag2 = flag;
        } else {
            flag2 = false;
        }

        daamky$hitColored.set(flag2);
        return flag2 ? OverlayTexture.NO_OVERLAY : i;
    }

    @ModifyArg(
        method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "submitModel"),
        index = 6
    )
    private int daamky$playerAlpha(int i) {
        if (Boolean.TRUE.equals(daamky$hitColored.get())) {
            daamky$hitColored.set(false);
            HitColor hitColor = HitColor.getInstance();
            if (hitColor != null && hitColor.isEnabled()) {
                return hitColor.getColor();
            }
        }

        LivingEntityRenderState livingEntityRenderState = daamky$state.get();
        if (livingEntityRenderState == null) {
            return i;
        }

        TransparentPlayers transparentPlayers = TransparentPlayers.getInstance();
        if (transparentPlayers != null && transparentPlayers.isTransparent(livingEntityRenderState)) {
            return transparentPlayers.applyStateAlpha(i, livingEntityRenderState);
        }

        SeeInvisibles seeInvisibles = SeeInvisibles.getInstance();
        return seeInvisibles != null && seeInvisibles.shouldRenderState(livingEntityRenderState) ? seeInvisibles.applyAlpha(i) : i;
    }
}

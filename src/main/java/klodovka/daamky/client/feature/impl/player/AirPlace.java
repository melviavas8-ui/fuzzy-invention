package klodovka.daamky.client.feature.impl.player;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import klodovka.daamky.client.deobf.ExactMath;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.RenderEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.render.world.Render3DUtil;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.color.Theme;
import net.minecraft.world.item.component.SwingAnimation;

@FeatureInfo(
    name = "AirPlace",
    description = "feature.impl.player.airplace",
    displayName = "feature.impl.player.airplace",
    category = Category.PLAYER,
    subcategory = Subcategory.INTERACT
)
public final class AirPlace extends Feature {
    private final NumberSetting range = new NumberSetting("airplace.range", 5.0F, 1.0F, 6.0F, 0.5F);
    private int placeCooldown;

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        boolean flag = ServerManager.isNullWorld();
        int i = this.placeCooldown;
        if (!flag) {
            if (i > 0) {
                i--;
            }

            this.placeCooldown = i;
            Entity entity = mc.getCameraEntity();
            double d = this.range.getValue().floatValue();
            if (entity.pick(d, 0.0F, false) instanceof BlockHitResult blockHitResult) {
                boolean flag2 = mc.player.getMainHandItem().getItem() instanceof BlockItem;
                boolean flag3 = mc.player.getOffhandItem().getItem() instanceof BlockItem;
                boolean flag4 = mc.options.keyUse.isDown();
                int i2 = this.placeCooldown;
                if (flag4 && (flag3 | flag2) && i2 <= 0) {
                    if (flag2) {
                        InteractionHand hand = InteractionHand.MAIN_HAND;
                        MultiPlayerGameMode clientPlayerInteractionManager = mc.gameMode;
                        LocalPlayer clientPlayerEntity = mc.player;
                        clientPlayerInteractionManager.useItemOn(clientPlayerEntity, hand, blockHitResult);
                        mc.player.swing(hand, SwingAnimation.DEFAULT, false);
                        this.placeCooldown = 4;
                        return;
                    }

                    InteractionHand hand2 = InteractionHand.OFF_HAND;
                    MultiPlayerGameMode clientPlayerInteractionManager2 = mc.gameMode;
                    LocalPlayer clientPlayerEntity2 = mc.player;
                    clientPlayerInteractionManager2.useItemOn(clientPlayerEntity2, hand2, blockHitResult);
                    mc.player.swing(hand2, SwingAnimation.DEFAULT, false);
                    this.placeCooldown = 4;
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onRender3D(RenderEvent renderEvent) {
        if (renderEvent.isWorld() && !ServerManager.isNullWorld()) {
            boolean flag = mc.player.getMainHandItem().getItem() instanceof BlockItem;
            if (mc.player.getOffhandItem().getItem() instanceof BlockItem | flag) {
                Entity entity = mc.getCameraEntity();
                double d = this.range.getValue().floatValue();
                if (entity.pick(d, 0.0F, false) instanceof BlockHitResult blockHitResult) {
                    int i = Theme.getPrimary();
                    PoseStack matrixStack = renderEvent.getMatrices();
                    BlockPos blockPos = blockHitResult.getBlockPos();
                    AABB box = new AABB(blockPos);
                    int i2 = Mth.clamp(Math.round(ExactMath.multiply(i >>> 24, 0.25F)), 0, 255);
                    int i3 = Mth.clamp(i >>> 16, 0, 255);
                    int i4 = Mth.clamp(i >>> 8, 0, 255);
                    int i5 = Mth.clamp(i, 0, 255);
                    int i6 = i4 << 8;
                    int i7 = i3 << 16;
                    int i8 = i2 << 24;
                    int i9 = i7 | i8;
                    int i10 = i6 | i9 | i5;
                    Render3DUtil.drawGlowBox(matrixStack, box, i, i10);
                    return;
                }
            }
        }
    }
}

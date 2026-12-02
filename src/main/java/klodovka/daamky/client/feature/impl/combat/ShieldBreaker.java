package klodovka.daamky.client.feature.impl.combat;

import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.api.mixin.accessor.ClientPlayerInteractionManagerAccessor;
import klodovka.daamky.api.mixin.accessor.PlayerInventoryAccessor;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.AttackEntityEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.ThrowComponent;
import klodovka.daamky.client.util.network.PacketSender;
import klodovka.daamky.client.util.player.InventoryUtil;
import net.minecraft.world.item.component.SwingAnimation;

@FeatureInfo(
    name = "ShieldBreaker",
    description = "feature.impl.combat.shieldbreaker",
    displayName = "feature.impl.combat.shieldbreaker",
    category = Category.COMBAT,
    subcategory = Subcategory.COMBAT_WEAPONS
)
public final class ShieldBreaker extends Feature {
    private LivingEntity pendingTarget;
    private boolean pendingWithMace;
    private boolean waitTick;
    private boolean attacking;

    public static ShieldBreaker getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager == null ? null : featureManager.getFeature(ShieldBreaker.class);
    }

    public int getAxeSlotFor(LivingEntity livingEntity) {
        if (this.isEnabled() && this.pendingTarget == null && livingEntity.isBlocking()) {
            Vec3 vec3d = mc.player.position().subtract(livingEntity.position());
            boolean flag = vec3d.dot(livingEntity.calculateViewVector(0.0F, livingEntity.getYHeadRot())) >= 0.0;
            Slot slot = flag ? this.findAxeSlot() : null;
            return slot == null ? -1 : slot.getContainerSlot();
        } else {
            return -1;
        }
    }

    @EventHandler
    public void onAttack(AttackEntityEvent attackEntityEvent) {
        if (!this.attacking && mc.player != null && attackEntityEvent.getTarget() instanceof LivingEntity livingEntity) {
            if (attackEntityEvent.getStage() == AttackEntityEvent.Stage.PRE) {
                this.handlePreAttack(attackEntityEvent, livingEntity);
            } else if (this.pendingTarget == null && livingEntity.isBlocking() && !this.isHoldingMace()) {
                if (!mc.player.getMainHandItem().is(ItemTags.AXES)) {
                    int i = this.getAxeHotbarSlot();
                    if (i == -1) {
                        this.scheduleAxeAttack(livingEntity);
                    } else {
                        if (ThrowComponent.getInstance().isIdle()) {
                            this.schedulePending(livingEntity, false);
                        }
                    }
                }
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (this.pendingTarget != null) {
            if (mc.player == null) {
                this.pendingTarget = null;
            } else if (this.waitTick) {
                this.waitTick = false;
            } else {
                LivingEntity livingEntity = this.pendingTarget;
                boolean flag = this.pendingWithMace;
                this.pendingTarget = null;
                if (livingEntity.isAlive()) {
                    if (flag) {
                        this.attacking = true;

                        try {
                            mc.gameMode.attack(mc.player, livingEntity);
                            mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                        } finally {
                            this.attacking = false;
                        }
                    } else {
                        int i = this.getAxeHotbarSlot();
                        if (i != -1) {
                            this.attackWithSlot(livingEntity, i, true);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void onEnable() {
        super.onEnable();
        this.pendingTarget = null;
        this.waitTick = false;
        this.attacking = false;
    }

    private void handlePreAttack(AttackEntityEvent attackEntityEvent, LivingEntity livingEntity) {
        if (this.pendingTarget != null) {
            attackEntityEvent.setCancelled(true);
        } else if (this.isHoldingMace() && livingEntity.isBlocking()) {
            int i = this.getAxeHotbarSlot();
            if (i != -1 && ThrowComponent.getInstance().isIdle()) {
                attackEntityEvent.setCancelled(true);
                this.attackWithSlot(livingEntity, i, false);
                this.schedulePending(livingEntity, true);
            }
        }
    }

    private void attackWithSlot(LivingEntity livingEntity, int i, boolean flag) {
        PlayerInventoryAccessor playerInventoryAccessor = (PlayerInventoryAccessor)mc.player.getInventory();
        int i2 = playerInventoryAccessor.daamky$getSelectedSlot();
        playerInventoryAccessor.daamky$setSelectedSlot(i);
        ((ClientPlayerInteractionManagerAccessor)mc.gameMode).daamky$invokeSyncSelectedSlot();
        PacketSender.sendSilent(new ServerboundAttackPacket(livingEntity.getId()));
        if (flag) {
            mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        }

        playerInventoryAccessor.daamky$setSelectedSlot(i2);
    }

    private void scheduleAxeAttack(LivingEntity livingEntity) {
        Slot slot = this.findAxeSlot();
        if (slot != null) {
            ThrowComponent.getInstance().scheduleHotbarSwapUse(slot.index, false, InteractionHand.MAIN_HAND, () -> {
                PacketSender.sendSilent(new ServerboundAttackPacket(livingEntity.getId()));
                mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            });
        }
    }

    private int getAxeHotbarSlot() {
        Slot slot = this.findAxeSlot();
        return slot == null ? -1 : InventoryUtil.toHotbarIndex(slot.index);
    }

    private Slot findAxeSlot() {
        if (!InventoryUtil.isReady()) {
            return null;
        }
        int i = mc.player.containerMenu.slots.size() - 36;
        return mc.player.containerMenu.slots.stream()
            .filter(slot -> slot.index >= i)
            .filter(slot -> !slot.getItem().isEmpty())
            .filter(slot -> slot.getItem().is(ItemTags.AXES))
            .findFirst()
            .orElse(null);
    }

    private boolean isHoldingMace() {
        return mc.player.getMainHandItem().is(Items.MACE);
    }

    private void schedulePending(LivingEntity livingEntity, boolean flag) {
        this.pendingTarget = livingEntity;
        this.pendingWithMace = flag;
        this.waitTick = true;
    }
}

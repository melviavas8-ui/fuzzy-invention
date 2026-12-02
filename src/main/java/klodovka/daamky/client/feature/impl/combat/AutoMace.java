package klodovka.daamky.client.feature.impl.combat;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import org.joml.Vector4f;
import klodovka.daamky.api.mixin.accessor.ClientPlayerInteractionManagerAccessor;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.HudPostRenderEvent;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.event.impl.PreRotationEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.feature.component.TargetComponent;
import klodovka.daamky.client.feature.impl.combat.aura.AttackTimer;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.ActionSequence;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.network.PacketSender;
import klodovka.daamky.client.util.player.CombatUtil;
import klodovka.daamky.client.util.player.FallUtil;
import klodovka.daamky.client.util.player.InventoryUtil;
import klodovka.daamky.client.util.player.MoveUtil;
import klodovka.daamky.client.util.player.RaycastUtil;
import klodovka.daamky.client.util.rotation.SensitivityUtil;

@FeatureInfo(
    name = "AutoMace",
    description = "feature.impl.combat.automace",
    displayName = "feature.impl.combat.automace",
    category = Category.COMBAT,
    subcategory = Subcategory.COMBAT_WEAPONS
)
public final class AutoMace extends Feature {
    private final NumberSetting fall = new NumberSetting("aura.autoMace.fall", 1.5F, 1.5F, 6.0F, 0.1F);
    private final BooleanSetting swap = new BooleanSetting("aura.autoMace.swap", true);
    private final BooleanSetting swapBack = new BooleanSetting("aura.autoMace.swapBack", true).setVisibleWhen(this.swap::getValue);
    private final ModeSetting swapMode = new ModeSetting("aura.autoMace.swapMode", new String[]{"default", "silent"});
    private final ModeSetting forceShootMode = new ModeSetting("aura.autoMace.forceShootMode", new String[]{"packet", "normal", "none"});
    private final BooleanSetting throughWalls = new BooleanSetting("aura.autoMace.throughWalls", true);
    private final BooleanSetting move = new BooleanSetting("aura.autoMace.move", true);
    private LivingEntity target;
    private float attackTickThreshold;
    private int previousSlot = -1;
    private boolean swapped = false;
    private boolean silentSwapped = false;
    private int silentSlot = -1;
    private Runnable pendingAction;
    private final ActionSequence actionSequence = new ActionSequence();
    private boolean unusedFlag = false;
    private boolean timerPrimed = false;

    public static AutoMace getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager == null ? null : featureManager.getFeature(AutoMace.class);
    }

    public boolean isActive() {
        return this.isEnabled() && this.target != null && (this.swapped || mc.player != null && mc.player.getMainHandItem().is(Items.MACE));
    }

    @Override
    public void onEnable() {
        this.swapBack();
        this.runPendingAction();
        this.target = null;
        super.onEnable();
    }

    @EventHandler
    public void onPreRotation(PreRotationEvent preRotationEvent) {
        if (this.silentSwapped && InventoryUtil.getSelectedSlot() != this.previousSlot) {
            if (this.silentSlot != -1 && InventoryUtil.getSelectedSlot() == this.silentSlot && mc.gameMode != null) {
                ((ClientPlayerInteractionManagerAccessor)mc.gameMode).daamky$setLastSelectedSlot(this.silentSlot);
            }

            this.silentSlot = -1;
            this.silentSwapped = false;
            this.swapped = false;
            this.previousSlot = -1;
            this.pendingAction = null;
        }

        this.runPendingAction();
    }

    private void runPendingAction() {
        Runnable runnable = this.pendingAction;
        this.pendingAction = null;
        if (runnable != null) {
            runnable.run();
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (mc.player != null && mc.level != null) {
            this.actionSequence.tick();
            if (FallUtil.isFallDamageExempt()) {
                this.swapBack();
                this.target = null;
            } else {
                boolean flag = mc.player.fallDistance >= this.fall.getValue().floatValue()
                    || FallUtil.getDistanceToGround(mc.player) >= this.fall.getValue().floatValue();
                if (flag) {
                    this.updateTarget();
                    if (this.target != null) {
                        this.swapToMace();
                        this.attackTarget();
                    } else {
                        this.swapBack();
                    }
                } else {
                    this.swapBack();
                    this.target = null;
                }
            }
        }
    }

    @EventHandler
    public void onMoveInput(MoveInputEvent moveInputEvent) {
        if (this.target != null && this.isActive() && this.move.getValue()) {
            moveInputEvent.setForward(1.0F);
            MoveUtil.moveTowardsTarget(moveInputEvent, this.target);
        }
    }

    @EventHandler
    public void onHudPostRender(HudPostRenderEvent hudPostRenderEvent) {
    }

    private void updateTarget() {
        if (this.target == null || !this.target.isAlive() || !this.isInRange(this.target)) {
            this.target = null;
            AttackAura attackAura = AttackAura.getInstance();
            if (attackAura != null) {
                if (attackAura.target != null) {
                    this.target = attackAura.target;
                } else {
                    LivingEntity livingEntity = TargetComponent.getCurrentTarget();
                    if (livingEntity != null
                        && livingEntity.isAlive()
                        && TargetComponent.isValidTarget(livingEntity, attackAura.getTargets(), this.throughWalls.getValue())
                        && this.isInRange(livingEntity)) {
                        this.target = livingEntity;
                    } else {
                        for (LivingEntity livingEntity2 : TargetComponent.LIVING_ENTITIES) {
                            if (TargetComponent.isValidTarget(livingEntity2, attackAura.getTargets(), this.throughWalls.getValue()) && this.isInRange(livingEntity2)) {
                                this.target = livingEntity2;
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean isInRange(LivingEntity livingEntity) {
        AttackAura attackAura = AttackAura.getInstance();
        double d = attackAura != null ? attackAura.getAttackRange() : 3.0;
        AABB box = livingEntity.getBoundingBox();
        double d2 = mc.player.getX() - Mth.clamp(mc.player.getX(), box.minX, box.maxX);
        double d3 = mc.player.getZ() - Mth.clamp(mc.player.getZ(), box.minZ, box.maxZ);
        double d4 = d2 * d2 + d3 * d3;
        if (d4 > d * d) {
            return false;
        }

        double d5 = mc.player.getY() - livingEntity.getY();
        return d5 >= -1.0;
    }

    private void swapToMace() {
        if (this.swap.getValue()) {
            if (mc.player.getMainHandItem().is(Items.MACE)) {
                if (!this.swapped && !this.timerPrimed) {
                    AttackTimer.getTimer().setElapsed(2000L);
                    this.timerPrimed = true;
                }

                this.swapped = true;
            } else {
                Slot slot = InventoryUtil.findSlotReverse(Items.MACE);
                if (slot != null && !this.swapped) {
                    int i = InventoryUtil.toHotbarIndex(slot.index);
                    if (i != -1) {
                        this.previousSlot = InventoryUtil.getSelectedSlot();
                        if (this.swapMode.is("default")) {
                            InventoryUtil.setSelectedSlot(i);
                        } else {
                            this.pendingAction = () -> {
                                if (mc.player != null) {
                                    if (InventoryUtil.getSelectedSlot() != i) {
                                        mc.player.connection.send(new ServerboundSetCarriedItemPacket(i));
                                        this.silentSlot = i;
                                    }

                                    this.silentSwapped = true;
                                }
                            };
                        }

                        this.swapped = true;
                        AttackTimer.getTimer().setElapsed(2000L);
                        this.timerPrimed = true;
                    } else {
                        this.previousSlot = slot.index;
                        InventoryUtil.swapToHand(slot, InteractionHand.MAIN_HAND);
                        this.swapped = true;
                        AttackTimer.getTimer().setElapsed(2000L);
                        this.timerPrimed = true;
                    }
                }
            }
        }
    }

    private void swapBack() {
        if (this.actionSequence.isFinished()) {
            if (this.swapped) {
                if (this.silentSwapped || this.silentSlot != -1 || this.pendingAction != null) {
                    this.pendingAction = this.silentSlot != -1 ? () -> {
                        if (mc.player != null && this.silentSlot != -1) {
                            int i = InventoryUtil.getSelectedSlot();
                            if (i != this.silentSlot) {
                                mc.player.connection.send(new ServerboundSetCarriedItemPacket(i));
                            }

                            if (mc.gameMode != null) {
                                ((ClientPlayerInteractionManagerAccessor)mc.gameMode).daamky$setLastSelectedSlot(i);
                            }

                            this.silentSlot = -1;
                        }
                    } : null;
                    this.silentSwapped = false;
                    this.previousSlot = -1;
                    this.swapped = false;
                    return;
                }

                if (this.swapBack.getValue() && this.previousSlot != -1) {
                    if (this.previousSlot >= 9) {
                        InventoryUtil.swapToHand(this.previousSlot, InteractionHand.MAIN_HAND);
                        this.previousSlot = -1;
                        this.swapped = false;
                        return;
                    }

                    InventoryUtil.setSelectedSlot(this.previousSlot);
                }

                this.previousSlot = -1;
                this.swapped = false;
            }
        }
    }

    private void attackTarget() {
        if (this.swapMode.is("default")) {
            if (!mc.player.getMainHandItem().is(Items.MACE)) {
                return;
            }
        } else if (!this.silentSwapped && !mc.player.getMainHandItem().is(Items.MACE)) {
            return;
        }

        if (this.target != null && this.target.isAlive() && this.isInRange(this.target)) {
            if (AttackTimer.isReady()) {
                AttackAura attackAura = AttackAura.getInstance();
                int i = FallUtil.getTicksToGround(mc.player);
                boolean flag = mc.player.fallDistance >= this.fall.getValue().floatValue();
                double d = Mth.clamp(mc.player.getEyePosition().y, this.target.getBoundingBox().minY, this.target.getBoundingBox().maxY);
                double d2 = mc.player.getEyePosition().y - d;
                boolean flag2 = d2 < 1.0 && d2 >= 0.0;
                if (flag2 && flag) {
                    this.attackTickThreshold = i + 1;
                } else {
                    this.attackTickThreshold = 3.0F;
                }

                if (mc.player.fallDistance > 0.0) {
                    boolean flag3 = RaycastUtil.rayIntersectsEntity(Mth.wrapDegrees(mc.player.getYRot()), mc.player.getXRot(), 1000.0, this.target);
                    boolean flag4 = this.forceShootMode.is("normal");
                    if (flag4 && i <= this.attackTickThreshold && !flag3) {
                        Vector4f vector4f = CombatUtil.getRotationsTo(this.target, (float)attackAura.getAttackRange(), false);
                        RotationComponent.rotateTo(
                            new Rotation(vector4f.x, vector4f.y).randomize(2.0F),
                            CombatUtil.randomFloat(170.0F, 180.0F),
                            CombatUtil.randomFloat(170.0F, 180.0F),
                            1,
                            1001
                        );
                    }

                    if (i <= this.attackTickThreshold - 1.0F) {
                        if (mc.player.getCooldowns().isOnCooldown(Items.MACE.getDefaultInstance())) {
                            return;
                        }

                        Runnable runnable = this.createRotationPacketAction(this.forceShootMode.is("packet") && !flag3);
                        CombatUtil.attack(
                            this.target,
                            () -> {},
                            () -> {},
                            runnable,
                            () -> {},
                            InteractionHand.MAIN_HAND,
                            this.forceShootMode.is("packet"),
                            attackAura.getAttackRange(),
                            attackAura.getThroughWallsSetting().getValue()
                        );
                        this.timerPrimed = false;
                    }
                }
            }
        }
    }

    private Runnable createRotationPacketAction(boolean flag) {
        return !flag ? () -> {} : () -> {
            Vector4f vector4f = CombatUtil.getRotationsTo(this.target);
            float f = SensitivityUtil.snapDelta(mc.player.getYRot() + vector4f.z + CombatUtil.randomFloat(-0.02F, 0.02F));
            float f2 = SensitivityUtil.snapDelta(mc.player.getXRot() + vector4f.w + CombatUtil.randomFloat(-0.02F, 0.02F));
            PacketSender.sendSilent(new PosRot(mc.player.position(), f, f2, mc.player.onGround(), mc.player.horizontalCollision));
        };
    }

    public LivingEntity getTarget() {
        return this.target;
    }
}

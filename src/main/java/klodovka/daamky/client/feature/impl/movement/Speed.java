package klodovka.daamky.client.feature.impl.movement;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import klodovka.daamky.api.mixin.accessor.ClientPlayerInteractionManagerAccessor;
import klodovka.daamky.api.mixin.accessor.LivingEntityAccessor;
import klodovka.daamky.api.mixin.client.MinecraftClientAccessor;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.MoveEvent;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.SendMovementPacketsEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.Unit;
import klodovka.daamky.client.ui.notification.NotificationType;
import klodovka.daamky.client.util.chat.ChatUtil;
import klodovka.daamky.client.util.chat.NotificationUtil;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.math.TimerUtil;
import klodovka.daamky.client.util.network.PacketSender;
import klodovka.daamky.client.util.player.MoveUtil;

@FeatureInfo(
    name = "Speed",
    description = "feature.impl.movement.speed",
    displayName = "feature.impl.movement.speed",
    category = Category.MOVEMENT,
    subcategory = Subcategory.SPEED
)
public final class Speed extends Feature {
    private final ModeSetting mode = new ModeSetting("speed.mode", new String[]{"ncp", "matrix_jb", "grim_entity", "grim_entity2", "FunTime Elytra", "spear_boost"});
    private final BooleanSetting useTimer = new BooleanSetting("speed.useTimer", false)
        .setVisibleWhen(() -> !this.mode.is("ncp") && !this.mode.is("matrix_jb") ? false : true);
    private final NumberSetting timerSpeed = new NumberSetting("speed.timerSpeed", 1.088F, 1.0F, 2.0F, 0.001F, Unit.EMPTY)
        .setVisibleWhen(() -> this.mode.is("matrix_jb") && this.useTimer.getValue() ? true : false);
    private final BooleanSetting armorStands = new BooleanSetting("speed.armorStands", false).setVisibleWhen(() -> this.mode.is("grim_entity2"));
    private final MultiSetting pause = new MultiSetting("speed.pause", BooleanSetting.of("liquids", false), BooleanSetting.of("sneaking", false))
        .setVisibleWhen(() -> !this.mode.is("FunTime Elytra") ? true : false);
    private final BooleanSetting speedboost = (BooleanSetting)new BooleanSetting("speed.speedboost", false)
        .setVisibleWhen(() -> !this.mode.is("FunTime Elytra") && !this.mode.is("spear_boost") ? false : true)
        .setDisplayName("Ускорение");
    private double moveSpeed;
    private int ncpStage;
    private int ncpTickCounter;
    private float lastForwardInput;
    private long lastLagbackTime;
    boolean elytraSneakTriggered = false;
    TimerUtil elytraTimer = new TimerUtil();

    @Override
    public void onDisable() {
        super.onDisable();
        this.ncpStage = 1;
        this.ncpTickCounter = 0;
        this.moveSpeed = 0.2873;
        this.lastForwardInput = 0.0F;
    }

    @Override
    public void onEnable() {
        super.onEnable();
        Daamky.guiScale = 1.0F;
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive() && packetEvent.getPacket() instanceof ClientboundPlayerPositionPacket) {
            this.lastLagbackTime = System.currentTimeMillis();
        }
    }

    private void applyBoostRotation() {
        if (mc.player.input.hasForwardImpulse() && mc.player.input.keyPresses.jump()) {
            RotationComponent.rotate(new Rotation(Mth.wrapDegrees(Rotation.getCameraYaw()), 60.0F), 999.0F, 999.0F, 999.0F, 999.0F, 2, 7, false);
        }
    }

    public static void stopFallFlyingIfNeeded() {
        if (mc.player != null && mc.player.isFallFlying()) {
            if (!mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
                Speed speed = Daamky.getInstance().getFeatureManager().getFeature(Speed.class);
                WaterSpeed waterSpeed = WaterSpeed.getInstance();
                if (speed != null && speed.isEnabled() && speed.mode.is("FunTime Elytra")) {
                    mc.player.stopFallFlying();
                } else if (waterSpeed != null && waterSpeed.isEnabled()) {
                    mc.player.stopFallFlying();
                }
            }
        }
    }

    public static boolean shouldPauseElytra() {
        if (mc.player == null) {
            return false;
        }

        boolean flag;
        if (!mc.player.isUsingItem() && (mc.player.getMainHandItem().getUseAnimation() == ItemUseAnimation.NONE || !mc.options.keyUse.isDown())) {
            if (mc.player.getOffhandItem().getUseAnimation() != ItemUseAnimation.NONE) {
                boolean flag2 = mc.options.keyUse.isDown();
                return findElytraSlot() == -1
                    || flag2
                    || mc.player.onGround() && !mc.player.input.keyPresses.jump()
                    || !ElytraRecast.getInstance().canFitPose(Pose.STANDING, mc.player.position());
            }

            flag = false;
        } else {
            flag = true;
        }

        boolean flag3 = flag;
        return findElytraSlot() == -1
            || flag3
            || mc.player.onGround() && !mc.player.input.keyPresses.jump()
            || !ElytraRecast.getInstance().canFitPose(Pose.STANDING, mc.player.position());
    }

    public static int findElytraSlot() {
        if (mc.player == null) {
            return -1;
        }

        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getItem(i).is(Items.ELYTRA)) {
                return i;
            }
        }

        return -1;
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (this.mode.is("FunTime Elytra")) {
            if (mc.player.isUsingItem()) {
                return;
            }

            if (shouldPauseElytra()) {
                if (this.elytraSneakTriggered) {
                    this.elytraTimer.setDelay(100L);
                }
            } else {
                int i = findElytraSlot();
                if (i == -1) {
                    if (mc.player.tickCount % 40 == 0) {
                        ChatUtil.print("Для этого режима " + this.getName() + " нужны элитры в хотбаре!");
                        return;
                    }
                } else {
                    if (this.speedboost.getValue()) {
                        this.applyBoostRotation();
                    }

                    if (mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
                        return;
                    }

                    if (!shouldPauseElytra() && mc.player.isShiftKeyDown()) {
                        this.elytraSneakTriggered = true;
                    }

                    if (!mc.level.getBlockState(mc.player.blockPosition().below(3)).isAir() && mc.player.input.keyPresses.shift()) {
                        this.elytraTimer.setDelay(200L);
                    }

                    int i2 = mc.player.getInventory().getSelectedSlot();
                    if (mc.player.getInventory().getSelectedSlot() != i) {
                        mc.player.connection.send(new ServerboundSetCarriedItemPacket(i));
                    }

                    mc.getConnection().send(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
                    PacketSender.sendSequenced(i3 -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, i3, mc.player.getYRot(), mc.player.getXRot()));
                    mc.player.setSprinting(true);
                    mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
                    mc.player.startFallFlying();
                    mc.getConnection().send(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
                    if (mc.player.getInventory().getSelectedSlot() != i) {
                        mc.player.connection.send(new ServerboundSetCarriedItemPacket(i2));
                        return;
                    }
                }
            }
        } else if (this.mode.is("spear_boost")) {
            if (!ServerManager.isNullWorld() && mc.level != null) {
                if (mc.gameMode == null) {
                    return;
                }

                if (!mc.player.onGround()) {
                    if (mc.player.isInWater()) {
                        return;
                    }

                    Optional optional = mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.LUNGE);
                    if (optional.isEmpty()) {
                        return;
                    }

                    Holder registryEntry = (Holder)optional.get();
                    Inventory playerInventory = mc.player.getInventory();
                    int i4 = -1;

                    for (int i5 = 0; i5 < 9; i5++) {
                        ItemStack itemStack = playerInventory.getItem(i5);
                        if (!itemStack.isEmpty() && itemStack.is(ItemTags.SPEARS) && EnchantmentHelper.getItemEnchantmentLevel(registryEntry, itemStack) > 0) {
                            i4 = i5;
                            break;
                        }
                    }

                    if (i4 == -1) {
                        if (mc.player.tickCount % 30 == 0) {
                            NotificationUtil.notify(
                                NotificationType.WARNING,
                                this.getDisplayName(),
                                Items.IRON_SPEAR.getDefaultInstance(),
                                Language.translate("speed.nospear", "Копья с рывком нет в хотбаре!")
                            );
                            return;
                        }
                    } else {
                        int i6 = playerInventory.getSelectedSlot();
                        if (i6 != i4) {
                            playerInventory.setSelectedSlot(i4);
                        }

                        if (this.speedboost.getValue()) {
                            RotationComponent.rotate(
                                new Rotation(Mth.wrapDegrees(Rotation.getCameraYaw()), 0.0F), 999.0F, 999.0F, 999.0F, 999.0F, 2, 7, false
                            );
                        }

                        ((MinecraftClientAccessor)mc).daamky$invokeDoAttack();
                        if (i6 != i4) {
                            playerInventory.setSelectedSlot(i6);
                            ((ClientPlayerInteractionManagerAccessor)mc.gameMode).daamky$invokeSyncSelectedSlot();
                            return;
                        }
                    }
                }
            }
        } else if (!ServerManager.isNullWorld() && this.mode.is("matrix_jb")) {
            if (this.isPaused()) {
                return;
            }

            boolean flag = false;

            for (VoxelShape voxelShape : mc.level.getBlockCollisions(mc.player, mc.player.getBoundingBox().inflate(0.5, 0.0, 0.5).move(0.0, -1.0, 0.0))) {
                if (voxelShape != Shapes.empty()) {
                    flag = true;
                    break;
                }
            }

            if (MoveUtil.isMoving() && flag && mc.player.fallDistance <= 0.0) {
                Daamky.guiScale = 1.0F;
                mc.player.setOnGround(true);
                mc.player.jumpFromGround();
                return;
            }

            if (mc.player.fallDistance > 0.0 && this.useTimer.getValue()) {
                Daamky.guiScale = this.timerSpeed.getValue();
                mc.player.push(0.0, -0.003, 0.0);
                return;
            }
        }
    }

    @EventHandler
    public void onElytraCheck(MoveInputEvent moveInputEvent) {
        if (!this.elytraTimer.isReached()) {
            moveInputEvent.setSneak(false);
        }
    }

    @EventHandler
    public void onMove(MoveEvent moveEvent) {
        if (mc.player != null && this.mode.is("ncp") && !this.isPaused() && !moveEvent.isCancelled()) {
            if (!mc.player.getAbilities().flying && !mc.player.isFallFlying()) {
                if (mc.player.getFoodData().getFoodLevel() > 6) {
                    moveEvent.setCancelled(true);
                    if (!MoveUtil.isMoving()) {
                        Daamky.guiScale = 1.0F;
                        moveEvent.setX(0.0);
                        moveEvent.setZ(0.0);
                    } else {
                        Daamky.guiScale = this.useTimer.getValue() ? 1.088F : 1.0F;
                        float f = mc.player.input.getMoveVector().y;
                        double d = MoveUtil.getDeltaSpeed();
                        double d2 = f <= 0.0F && this.lastForwardInput > 0.0F ? d * 0.66 : d;
                        if (this.ncpStage == 1 && mc.player.onGround() && !mc.player.horizontalCollision) {
                            double d3 = ((LivingEntityAccessor)mc.player).daamky$invokeGetJumpVelocity();
                            mc.player.setDeltaMovement(mc.player.getDeltaMovement().x, d3, mc.player.getDeltaMovement().z);
                            moveEvent.setY(d3);
                            this.moveSpeed *= 2.149;
                            this.ncpStage = 2;
                        } else if (this.ncpStage == 2) {
                            this.moveSpeed = d2 - 0.66 * (d2 - this.getBaseSpeed());
                            this.ncpStage = 3;
                        } else {
                            boolean flag = mc.level
                                .getBlockCollisions(mc.player, mc.player.getBoundingBox().move(0.0, mc.player.getDeltaMovement().y, 0.0))
                                .iterator()
                                .hasNext();
                            if (flag || mc.player.verticalCollision) {
                                this.ncpStage = 1;
                            }

                            this.moveSpeed = d2 - d2 / 159.0;
                        }

                        this.moveSpeed = Math.max(this.moveSpeed, this.getBaseSpeed());
                        double d4 = f < 1.0F ? 0.465 : 0.576;
                        double d5 = f < 1.0F ? 0.44 : 0.57;
                        if (mc.player.hasEffect(MobEffects.SPEED)) {
                            double d6 = 1.0 + 0.2 * (mc.player.getEffect(MobEffects.SPEED).getAmplifier() + 1);
                            d4 *= d6;
                            d5 *= d6;
                        }

                        if (mc.player.hasEffect(MobEffects.SLOWNESS)) {
                            double d7 = 1.0 + 0.2 * (mc.player.getEffect(MobEffects.SLOWNESS).getAmplifier() + 1);
                            d4 /= d7;
                            d5 /= d7;
                        }

                        this.moveSpeed = Math.min(this.moveSpeed, this.ncpTickCounter > 25 ? d4 : d5);
                        if (this.ncpTickCounter++ > 50) {
                            this.ncpTickCounter = 0;
                        }

                        double[] doubles = MoveUtil.getMotionForInput(this.moveSpeed);
                        moveEvent.setX(doubles[0]);
                        moveEvent.setZ(doubles[1]);
                        this.lastForwardInput = f;
                    }
                }
            }
        }
    }

    @EventHandler
    public void onPlayerTravel(SendMovementPacketsEvent sendMovementPacketsEvent) {
        if (mc.player != null && !this.isPaused() && System.currentTimeMillis() - this.lastLagbackTime >= 1000L) {
            if (this.mode.is("grim_entity")) {
                for (Player playerEntity : mc.level.players()) {
                    if (playerEntity != mc.player && !(mc.player.distanceToSqr(playerEntity) > 2.25)) {
                        float f = mc.level.getBlockState(this.getBlockBelow()).getBlock().getFriction();
                        float f2 = mc.player.onGround() ? f * 0.91F : 0.91F;
                        float f3 = mc.player.onGround() ? f : 0.99F;
                        Vec3 vec3d = mc.player.getDeltaMovement();
                        mc.player.setDeltaMovement(vec3d.x / f2 * f3, vec3d.y, vec3d.z / f2 * f3);
                        break;
                    }
                }
            }

            if (this.mode.is("grim_entity2") && MoveUtil.isMoving()) {
                int i = 0;

                for (Entity entity : mc.level.entitiesForRendering()) {
                    if (entity != mc.player
                        && (!(entity instanceof ArmorStand) || this.armorStands.getValue())
                        && (entity instanceof LivingEntity || entity instanceof AbstractBoat)
                        && mc.player.getBoundingBox().inflate(1.0).intersects(entity.getBoundingBox())) {
                        i++;
                    }
                }

                if (i == 0) {
                    return;
                }

                double[] doubles = MoveUtil.getMotionForInput(0.08 * i);
                mc.player.push(doubles[0], 0.0, doubles[1]);
                return;
            }
        }
    }

    private boolean isPaused() {
        return this.pause.has("liquids") && (mc.player.isInWater() || mc.player.isInLava()) || this.pause.has("sneaking") && mc.player.isShiftKeyDown();
    }

    private double getBaseSpeed() {
        double d = 0.2873;
        if (mc.player.hasEffect(MobEffects.SPEED)) {
            d = 0.2873 * (1.0 + 0.2 * (mc.player.getEffect(MobEffects.SPEED).getAmplifier() + 1));
        }

        return d;
    }

    private BlockPos getBlockBelow() {
        return BlockPos.containing(mc.player.getX(), mc.player.getBoundingBox().minY - 0.500001, mc.player.getZ());
    }
}

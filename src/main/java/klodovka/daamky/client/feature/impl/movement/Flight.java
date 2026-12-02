package klodovka.daamky.client.feature.impl.movement;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.GameJoinEvent;
import klodovka.daamky.client.event.impl.HudPostRenderEvent;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.PlayerTickEvent;
import klodovka.daamky.client.event.impl.PreRotationEvent;
import klodovka.daamky.client.event.impl.ScreenMouseScrollEvent;
import klodovka.daamky.client.event.impl.SendMovementPacketsEvent;
import klodovka.daamky.client.event.impl.SetScreenEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.event.impl.WorldTickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.chat.ChatUtil;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.math.StopWatch;
import klodovka.daamky.client.util.network.PacketSender;
import klodovka.daamky.client.util.player.InventoryUtil;
import klodovka.daamky.client.util.player.MoveUtil;
import klodovka.daamky.client.util.rotation.RotationUtil;
import net.minecraft.world.item.component.SwingAnimation;

@FeatureInfo(
    name = "Flight",
    description = "feature.impl.movement.flight",
    displayName = "feature.impl.movement.flight",
    category = Category.MOVEMENT,
    subcategory = Subcategory.MOVEMENT_AIR
)
public final class Flight extends Feature {
    private final ModeSetting flightMode = new ModeSetting("flight.flightMode", new String[]{"motion", "funtime", "Grim", "damager"}).setValue("motion");
    private final NumberSetting x = new NumberSetting("flight.x", 0.5F, 0.1F, 7.0F, 0.01F).setVisibleWhen(() -> this.flightMode.is("motion"));
    private final NumberSetting y = new NumberSetting("flight.y", 0.5F, 0.1F, 7.0F, 0.01F).setVisibleWhen(() -> this.flightMode.is("motion"));
    private final BooleanSetting airStop = new BooleanSetting("flight.airStop", true).setVisibleWhen(() -> this.flightMode.is("motion"));
    private final BooleanSetting damagerNotify = new BooleanSetting("flight.damagerNotify", true).setVisibleWhen(() -> this.flightMode.is("damager"));
    private final DamagerFlightHelper damagerHelper = new DamagerFlightHelper(this.getDisplayName(), this.damagerNotify);
    boolean boosting = false;
    private final StopWatch useTimer = new StopWatch();
    private final Queue<Flight.DelayedPacket> delayedPackets = new ConcurrentLinkedQueue<>();
    private BlockPos placePos;
    private BlockPos pendingPlacePos;
    private float placeYaw;
    private float placePitch;
    private Vec3 savedPosition;
    private float savedYaw;
    private float savedPitch;
    private double baseY;
    int bucketSlot = -1;
    int signSlot = -1;

    public Flight() {
        this.flightMode.setOnChange(() -> {
            if (!this.flightMode.is("Grim")) {
                this.releasePackets(0L);
            }
        });
    }

    public static Flight getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(Flight.class);
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (this.flightMode.is("motion")) {
            boolean flag = mc.player.input.keyPresses.jump();
            boolean flag2 = mc.player.input.keyPresses.shift();
            boolean flag3 = MoveUtil.isMoving();
            if (this.airStop.getValue() && !flag3 && !flag && !flag2) {
                mc.player.setDeltaMovement(0.0, 0.0, 0.0);
            } else {
                double d = flag
                    ? this.y.getValue().floatValue()
                    : (flag2 ? -this.y.getValue() : (this.airStop.getValue() ? 0.0 : mc.player.getDeltaMovement().y()));
                mc.player.setDeltaMovement(mc.player.getDeltaMovement().x(), d, mc.player.getDeltaMovement().z());
                if (flag3) {
                    MoveUtil.setMotion(this.x.getValue().floatValue());
                }
            }
        } else {
            if (this.flightMode.is("funtime")) {
                if (InventoryUtil.countInContainer(Items.WATER_BUCKET) < 1) {
                    ChatUtil.print(Language.translate("flight.noWaterOrSigns", "Закончились таблички или нет ведра воды!"));
                    this.setEnabled(false);
                }

                this.boosting = mc.player.input.keyPresses.jump()
                    && mc.level.getBlockState(mc.player.blockPosition().above()).getBlock() instanceof StandingSignBlock
                    && this.flightMode.is("funtime")
                    && mc.player.fallDistance == 0.0;
                RotationComponent.rotate(new Rotation(mc.player.getYRot(), 90.0F), 999.0F, 999.0F, 999.0F, 999.0F, 2, 10, false);
                Slot signSlotFound = findSignSlot(false);
                if (!isSign(mc.player.getOffhandItem()) && signSlotFound != null) {
                    mc.gameMode.handleContainerInput(0, signSlotFound.index, 40, ContainerInput.SWAP, mc.player);
                }


                if (this.useTimer.isStarted() && mc.player.input.keyPresses.jump()) {
                    BlockHitResult blockHitResult = mc.level
                        .clip(
                            new ClipContext(
                                mc.player.getEyePosition(1.0F),
                                mc.player.getEyePosition(1.0F).add(Vec3.directionFromRotation(mc.player.getXRot(), mc.player.getYRot()).scale(3.0)),
                                Block.OUTLINE,
                                Fluid.SOURCE_ONLY,
                                mc.player
                            )
                        );
                    if (isSign(mc.player.getOffhandItem())) {
                        mc.gameMode
                            .useItemOn(mc.player, InteractionHand.OFF_HAND, new BlockHitResult(blockHitResult.getLocation(), blockHitResult.getDirection(), blockHitResult.getBlockPos(), true));
                    }

                    if (mc.player.getMainHandItem().getItem() == Items.WATER_BUCKET) {
                        mc.gameMode
                            .useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(blockHitResult.getLocation(), blockHitResult.getDirection(), blockHitResult.getBlockPos(), true));
                        mc.player.connection.send(new ServerboundPunchPacket());
                    }

                    if (this.boosting) {
                        mc.player.setDeltaMovement(mc.player.getDeltaMovement().x, 0.42F, mc.player.getDeltaMovement().z);
                    }

                    this.useTimer.delay(67L);
                    return;
                }
            } else {
                if (this.flightMode.is("Grim")) {
                    int i = this.findBlockSlot();
                    if (i != -1 && this.savedPosition != null) {
                        if (mc.options.keyJump.isDown()) {
                            if (mc.player.fallDistance == 0.0) {
                                return;
                            }

                            Vec3 vec3d = this.getSavedEyePos();
                            BlockHitResult blockHitResult2 = mc.level
                                .clip(
                                    new ClipContext(
                                        vec3d,
                                        vec3d.add(Vec3.directionFromRotation(90.0F, this.savedYaw).scale(4.0)),
                                        Block.OUTLINE,
                                        Fluid.SOURCE_ONLY,
                                        mc.player
                                    )
                                );
                            if (blockHitResult2.getType() != Type.BLOCK) {
                                return;
                            }

                            this.placeBlock(i, new BlockHitResult(blockHitResult2.getLocation(), blockHitResult2.getDirection(), blockHitResult2.getBlockPos(), blockHitResult2.isInside()));
                            mc.player.fallDistance = 0.0;
                            return;
                        }

                        if (this.pendingPlacePos != null && mc.level.getBlockState(this.pendingPlacePos).isAir()) {
                            BlockHitResult blockHitResult3 = this.raycastFrom(this.getSavedEyePos(), this.savedYaw, this.savedPitch, this.pendingPlacePos);
                            if (blockHitResult3 == null) {
                                return;
                            }

                            this.placeBlock(i, blockHitResult3);
                            if (this.pendingPlacePos.equals(this.placePos)) {
                                this.placePos = null;
                            }

                            this.pendingPlacePos = null;
                            return;
                        }

                        return;
                    }

                    return;
                }

                if (this.flightMode.is("Funtime Elytra")) {
                    boolean flag4 = InputConstants.isKeyDown(mc.options.keyShift.getDefaultKey().getValue());
                    int i2 = InventoryUtil.findHotbarIndex(Items.ELYTRA);
                    if (mc.player.getInventory().getSelectedSlot() != i2) {
                        mc.player.connection.send(new ServerboundSetCarriedItemPacket(i2));
                    }

                    PacketSender.sendSequenced(i3 -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, i3, mc.player.getYRot(), mc.player.getXRot()));
                    mc.player.startFallFlying();
                    mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
                    PacketSender.sendSequenced(i4 -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, i4, mc.player.getYRot(), mc.player.getXRot()));
                    if (mc.player.getInventory().getSelectedSlot() != i2) {
                        mc.player.connection.send(new ServerboundSetCarriedItemPacket(mc.player.getInventory().getSelectedSlot()));
                    }
                }
            }
        }
    }

    @EventHandler
    public void onPreUpdate(WorldTickEvent worldTickEvent) {
        if (this.flightMode.is("damager")) {
            this.damagerHelper.tick();
        }
    }

    @EventHandler
    public void onPostUpdate(PlayerTickEvent playerTickEvent) {
        this.damagerHelper.processQueue();
    }

    @EventHandler
    public void onDamagerPacket(PacketEvent packetEvent) {
        this.damagerHelper.onPacket(packetEvent);
    }

    @EventHandler
    public void onCancellableEvent(ScreenMouseScrollEvent screenMouseScrollEvent) {
        if (mc.player != null) {
            if (this.flightMode.is("funtime")) {
                screenMouseScrollEvent.cancel();
            }
        }
    }

    @EventHandler
    public void onUpdate(HudPostRenderEvent hudPostRenderEvent) {
        if (mc.gui.screen() instanceof SignEditScreen && this.flightMode.is("funtime")) {
            mc.player.closeContainer();
        }
    }

    @EventHandler
    public void onScreenOpen(SetScreenEvent setScreenEvent) {
        if (setScreenEvent.getScreen() instanceof SignEditScreen && this.flightMode.is("funtime")) {
            setScreenEvent.cancel();
        }
    }

    @EventHandler
    public void onInput(MoveInputEvent moveInputEvent) {
        if (this.flightMode.is("funtime")) {
            if (this.boosting) {
                moveInputEvent.setSneak(true);
                return;
            }
        } else if (this.flightMode.is("Grim")) {
            if (moveInputEvent.isMoving()) {
                moveInputEvent.setJump(false);
                moveInputEvent.setSneak(false);
            }

            if (!mc.player.onGround()) {
                moveInputEvent.setForward(0.0F);
                moveInputEvent.setStrafe(0.0F);
                return;
            }
        } else if (this.flightMode.is("Funtime Elytra")) {
            mc.player.isFallFlying();
        }
    }

    @EventHandler
    public void onGrimPacket(PacketEvent packetEvent) {
        if (this.flightMode.is("Grim") && packetEvent.isSend()) {
            if (mc.player != null && mc.level != null) {
                this.delayedPackets.add(new Flight.DelayedPacket(packetEvent.getPacket(), System.currentTimeMillis()));
                packetEvent.cancel();
            }
        }
    }

    @EventHandler
    public void onWorldChange(GameJoinEvent gameJoinEvent) {
        this.delayedPackets.clear();
        this.placePos = null;
        this.pendingPlacePos = null;
        this.savedPosition = null;
    }

    @EventHandler
    public void onPostMotion(SendMovementPacketsEvent sendMovementPacketsEvent) {
        if (this.flightMode.is("Grim")) {
            this.releasePackets(1000L);
            if (this.placePos != null && !mc.options.keyJump.isDown()) {
                Float floatValue = this.findPitchForYaw(this.placePos, mc.player.getYRot());
                if (floatValue != null) {
                    mc.player.setXRot(floatValue);
                    this.placePitch = floatValue;
                }
            }

            this.savedPosition = new Vec3(mc.player.getX(), mc.player.getY(), mc.player.getZ());
            this.savedYaw = mc.player.getYRot();
            this.savedPitch = mc.player.getXRot();
            this.pendingPlacePos = this.placePos;
        }
    }

    private Vec3 getSavedEyePos() {
        return this.savedPosition.add(0.0, mc.player.getEyePosition().y - mc.player.getY(), 0.0);
    }

    @EventHandler
    public void onPreMotion(PreRotationEvent preRotationEvent) {
        if (this.flightMode.is("Grim") && mc.player != null) {
            if (this.findBlockSlot() != -1) {
                if (mc.options.keyJump.isDown()) {
                    this.placePos = null;
                    RotationComponent.rotate(new Rotation(mc.player.getYRot(), 90.0F), 999.0F, 999.0F, 999.0F, 999.0F, 2, 10, false);
                } else {
                    if (mc.player.onGround()) {
                        this.baseY = Math.floor(mc.player.getY() - 1.0);
                    }

                    this.placePos = this.findPlacePos();
                    this.computePlaceRotation(this.placePos);
                    RotationComponent.rotate(new Rotation(this.placeYaw, this.placePitch), 999.0F, 999.0F, 999.0F, 999.0F, 3, 10, false);
                }
            }
        }
    }

    private void releasePackets(long l) {
        long l2 = System.currentTimeMillis();
        if (mc.getConnection() == null) {
            this.delayedPackets.clear();
        } else {
            for (Flight.DelayedPacket delayedPacket : this.delayedPackets) {
                if (l2 - delayedPacket.time() < l) {
                    return;
                }

                PacketSender.sendSilent(delayedPacket.packet());
                this.delayedPackets.remove(delayedPacket);
            }
        }
    }

    private BlockPos findPlacePos() {
        BlockPos blockPos = this.getPlacePosAt(mc.player.getX(), mc.player.getZ());
        if (blockPos != null) {
            return blockPos;
        }

        Vec3 vec3d = mc.player.getDeltaMovement();
        return this.getPlacePosAt(mc.player.getX() + vec3d.x * 3.0, mc.player.getZ() + vec3d.z * 3.0);
    }

    private BlockPos getPlacePosAt(double d, double d2) {
        double d3 = mc.player.getY() - this.baseY;
        double d4 = d3 >= 0.0 && d3 <= 3.0 ? this.baseY : Math.floor(mc.player.getY()) - 1.0;
        BlockPos blockPos = BlockPos.containing(d, d4, d2);
        if (!mc.level.getBlockState(blockPos).isAir()) {
            return null;
        } else if (mc.player.getBoundingBox().intersects(new AABB(blockPos))) {
            return null;
        } else {
            return this.findPlaceTarget(blockPos) == null ? null : blockPos;
        }
    }

    private Flight.PlaceTarget findPlaceTarget(BlockPos blockPos) {
        for (Direction direction : Direction.values()) {
            BlockPos blockPos2 = blockPos.relative(direction);
            BlockState blockState = mc.level.getBlockState(blockPos2);
            if (blockState.isRedstoneConductor(mc.level, blockPos2) && blockState.getFluidState().isEmpty()) {
                return new Flight.PlaceTarget(blockPos2, direction.getOpposite());
            }
        }

        return null;
    }

    private void computePlaceRotation(BlockPos blockPos) {
        float f = Mth.wrapDegrees(Rotation.getCameraYaw() + 180.0F);
        this.placeYaw = f;
        if (blockPos != null) {
            for (float f2 = 0.0F; f2 <= 30.0F; f2 += 10.0F) {
                for (byte b = 1; b >= -1; b -= 2) {
                    float f3 = Mth.wrapDegrees(f + f2 * b);
                    Float floatValue = this.findPitchForYaw(blockPos, f3);
                    if (floatValue != null) {
                        this.placeYaw = f3;
                        this.placePitch = floatValue;
                        return;
                    }

                    if (f2 == 0.0F) {
                        break;
                    }
                }
            }
        }
    }

    private Float findPitchForYaw(BlockPos blockPos, float f) {
        Vec3 vec3d = mc.player.getEyePosition();
        Float floatValue = null;
        float f2 = Float.MAX_VALUE;

        for (Direction direction : Direction.values()) {
            BlockPos blockPos2 = blockPos.relative(direction);
            BlockState blockState = mc.level.getBlockState(blockPos2);
            if (blockState.isRedstoneConductor(mc.level, blockPos2) && blockState.getFluidState().isEmpty()) {
                Direction direction2 = direction.getOpposite();

                for (float f3 = 0.2F; f3 <= 0.8F; f3 += 0.2F) {
                    Vec3 vec3d2 = this.getFacePoint(blockPos2, direction2, 0.5F, f3);
                    if (!(vec3d.distanceToSqr(vec3d2) > 20.25)) {
                        float f4 = RotationUtil.getRotationsTo(vec3d2).y;
                        float f5 = Math.abs(f4 - this.placePitch);
                        if (!(f5 >= f2) && this.raycastBlock(blockPos, f, f4) != null) {
                            f2 = f5;
                            floatValue = f4;
                        }
                    }
                }
            }
        }

        return floatValue;
    }

    private Vec3 getFacePoint(BlockPos blockPos, Direction direction, float f, float f2) {
        double d = blockPos.getX() + (direction.getStepX() == 0 ? f : (direction.getStepX() > 0 ? 1.0 : 0.0));
        double d2 = blockPos.getY() + (direction.getStepY() == 0 ? f2 : (direction.getStepY() > 0 ? 1.0 : 0.0));
        double d3 = blockPos.getZ() + (direction.getStepZ() == 0 ? (direction.getStepX() == 0 ? f2 : f) : (direction.getStepZ() > 0 ? 1.0 : 0.0));
        return new Vec3(d, d2, d3);
    }

    private BlockHitResult raycastBlock(BlockPos blockPos, float f, float f2) {
        return this.raycastFrom(mc.player.getEyePosition(), f, f2, blockPos);
    }

    private BlockHitResult raycastFrom(Vec3 vec3d, float f, float f2, BlockPos blockPos) {
        Vec3 vec3d2 = vec3d.add(Vec3.directionFromRotation(f2, f).scale(4.0));
        BlockHitResult blockHitResult = mc.level.clip(new ClipContext(vec3d, vec3d2, Block.OUTLINE, Fluid.NONE, mc.player));
        if (!(blockHitResult instanceof BlockHitResult) || blockHitResult.getType() != Type.BLOCK) {
            return null;
        } else {
            return !blockHitResult.getBlockPos().relative(blockHitResult.getDirection()).equals(blockPos) ? null : blockHitResult;
        }
    }

    private int findBlockSlot() {
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getItem(i).getItem() instanceof BlockItem) {
                return i;
            }
        }

        ChatUtil.print(Language.translate("flight.needBlocks", "Для работы этого режима нужны блоки в хотбаре!"));
        this.setEnabled(false);
        return -1;
    }

    private void placeBlock(int i, BlockHitResult blockHitResult) {
        int i2 = mc.player.getInventory().getSelectedSlot();
        mc.player.getInventory().setSelectedSlot(i);
        if (mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, blockHitResult).consumesAction()) {
            mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        }

        mc.player.getInventory().setSelectedSlot(i2);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        this.damagerHelper.reset();
        if (mc.player != null) {
            this.placeYaw = mc.player.getYRot();
            this.placePitch = 70.0F;
            this.baseY = Math.floor(mc.player.getY() - 1.0);
        }

        this.placePos = null;
        if (this.flightMode.is("funtime")) {
            if (InventoryUtil.findPlayerSlotFromInventory(Items.WATER_BUCKET) == null) {
                ChatUtil.print(Language.translate("flight.noWater", "У тебя нет ведра воды"));
                this.setEnabled(false);
            } else {
                this.bucketSlot = Objects.requireNonNull(InventoryUtil.findPlayerSlotFromInventory(Items.WATER_BUCKET)).index;
                InventoryUtil.swapToHand(this.bucketSlot, InteractionHand.MAIN_HAND);
            }

            Slot signSlotInInv = findSignSlot(true);
            if (signSlotInInv == null) {
                ChatUtil.print(Language.translate("flight.noSigns", "У тебя нет табличек, для работы флая возьми табличек"));
                return;
            }

            this.signSlot = signSlotInInv.index;
            InventoryUtil.swapToHand(this.signSlot, InteractionHand.OFF_HAND);
        }
    }

    @Override
    public void onEnable() {
        super.onEnable();
        this.damagerHelper.cancel();
        this.releasePackets(0L);
        this.placePos = null;
        this.pendingPlacePos = null;
        this.savedPosition = null;
        if (this.flightMode.is("funtime")) {
            if (this.bucketSlot != -1) {
                InventoryUtil.swapToHand(this.bucketSlot, InteractionHand.MAIN_HAND);
                this.bucketSlot = -1;
            }

            if (this.signSlot != -1) {
                InventoryUtil.swapToHand(this.signSlot, InteractionHand.OFF_HAND);
                this.signSlot = -1;
            }

            if (mc.gui.screen() instanceof SignEditScreen) {
                mc.player.closeContainer();
            }
        }
    }

    public ModeSetting getFlightMode() {
        return this.flightMode;
    }

    record DelayedPacket(Packet<?> packet, long time) {
    }

    private static boolean isSign(net.minecraft.world.item.ItemStack stack) {
        return stack.getItem() instanceof StandingAndWallBlockItem saw && saw.getBlock() instanceof SignBlock;
    }

    private static Slot findSignSlot(boolean fullInventory) {
        if (!InventoryUtil.isReady()) {
            return null;
        }
        int i = mc.player.containerMenu.slots.size() - (fullInventory ? 36 : 37);
        return mc.player.containerMenu.slots.stream()
            .filter(slot -> slot.index >= i)
            .filter(slot -> !slot.getItem().isEmpty())
            .filter(slot -> isSign(slot.getItem()))
            .findFirst()
            .orElse(null);
    }

    record PlaceTarget(BlockPos pos, Direction face) {
    }
}

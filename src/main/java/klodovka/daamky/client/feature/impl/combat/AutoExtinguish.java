package klodovka.daamky.client.feature.impl.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.client.deobf.ExactMath;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.Unit;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.math.StopWatch;
import klodovka.daamky.client.util.network.PacketSender;
import klodovka.daamky.client.util.player.AimPointUtil;
import klodovka.daamky.client.util.player.CombatUtil;
import klodovka.daamky.client.util.player.RaycastUtil;
import klodovka.daamky.client.util.rotation.RotationUtil;
import net.minecraft.world.item.component.SwingAnimation;

@FeatureInfo(
    name = "AutoExtinguish",
    description = "feature.impl.combat.autoextinguish",
    displayName = "feature.impl.combat.autoextinguish",
    category = Category.COMBAT,
    subcategory = Subcategory.COMBAT_TWEAKS
)
public final class AutoExtinguish extends Feature {
    private final NumberSetting duration = new NumberSetting("autoextinguish.duration", 3.0F, 1.0F, 10.0F, 0.5F, Unit.SECOND);
    private final BooleanSetting aim = new BooleanSetting("autoextinguish.aim", false);
    private final NumberSetting batch = new NumberSetting("autoextinguish.batch", 3.0F, 1.0F, 10.0F, 1.0F).setVisibleWhen(() -> !this.aim.getValue() ? true : false);
    private final BooleanSetting throughWalls = new BooleanSetting("autoextinguish.throughWalls", false);
    private final StopWatch timer = new StopWatch();
    private Vec3 deathPos;

    @Override
    public void onEnable() {
        this.deathPos = null;
        super.onEnable();
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive() && packetEvent.getPacket() instanceof ClientboundEntityEventPacket entityStatusS2CPacket && entityStatusS2CPacket.getEventId() == 3) {
            mc.execute(() -> this.handleEntityStatus(entityStatusS2CPacket));
        }
    }

    private void handleEntityStatus(ClientboundEntityEventPacket entityStatusS2CPacket) {
        if (!ServerManager.isNullWorld()) {
            if (entityStatusS2CPacket.getEntity(mc.level) instanceof Player playerEntity && playerEntity != mc.player) {
                double d = mc.player.blockInteractionRange() + 6.0;
                if (!(playerEntity.distanceToSqr(mc.player) > d * d)) {
                    this.deathPos = playerEntity.position();
                    this.timer.reset();
                }
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (this.deathPos != null) {
            if (ServerManager.isNullWorld()) {
                return;
            }

            MultiPlayerGameMode clientPlayerInteractionManager = mc.gameMode;
            StopWatch stopWatch = this.timer;
            NumberSetting numberSetting = this.duration;
            if (clientPlayerInteractionManager == null) {
                return;
            }

            double d = ExactMath.multiply(numberSetting.getValue().floatValue(), 1000.0);
            if (stopWatch.hasPassed(d)) {
                this.deathPos = null;
                return;
            }

            if (mc.player.isAlive() && !mc.player.isSpectator()) {
                float f = (float)mc.player.blockInteractionRange();
                List list = this.findFireBlocks(f);
                if (this.aim.getValue()) {
                    this.extinguishAimed(list, f);
                    return;
                }

                this.extinguishBatch(list, f);
                return;
            }
        }
    }

    private List<BlockPos> findFireBlocks(float f) {
        Vec3 vec3d = mc.player.getEyePosition();
        int i = Mth.ceil(f);
        ArrayList<BlockPos> blockPoses = new ArrayList<>();

        for (BlockPos blockPos : BlockPos.withinManhattan(BlockPos.containing(vec3d), i)) {
            if (mc.level.getBlockState(blockPos).is(BlockTags.FIRE) && !(vec3d.distanceToSqr(CombatUtil.clampToBox(vec3d, new AABB(blockPos))) > f * f)) {
                blockPoses.add(blockPos.immutable());
            }
        }

        blockPoses.sort(Comparator.comparingDouble(blockPos2 -> Vec3.atBottomCenterOf(blockPos2).distanceToSqr(this.deathPos)));
        return blockPoses;
    }

    private void extinguishBatch(List<BlockPos> blockPoses, float f) {
        int i = this.batch.getValue().intValue();

        for (BlockPos blockPos : blockPoses) {
            if (i == 0) {
                return;
            }

            BlockHitResult blockHitResult = AimPointUtil.getBlockHit(blockPos, f, this.throughWalls.getValue());
            if (blockHitResult != null) {
                this.breakFire(blockPos, blockHitResult.getDirection());
                i--;
            }
        }
    }

    private void extinguishAimed(List<BlockPos> blockPoses, float f) {
        if (!mc.player.isUsingItem()) {
            for (BlockPos blockPos : blockPoses) {
                Vec2 vec2f = this.getRotationTo(blockPos, f);
                if (vec2f != null) {
                    RotationComponent.rotateTo(new Rotation(vec2f.x, vec2f.y), 180.0F, 90.0F, 2, 10);
                    BlockHitResult blockHitResult = this.raycastFire(blockPos, mc.player.getYRot(), mc.player.getXRot(), f);
                    if (blockHitResult != null) {
                        this.breakFire(blockHitResult.getBlockPos(), blockHitResult.getDirection());
                    }
                    break;
                }
            }
        }
    }

    private Vec2 getRotationTo(BlockPos blockPos, float f) {
        BlockHitResult blockHitResult = AimPointUtil.getBlockHit(blockPos, f, this.throughWalls.getValue());
        if (blockHitResult == null) {
            return null;
        }

        Axis axis = blockHitResult.getDirection().getAxis();
        Vec3 vec3d = mc.level.getBlockState(blockPos).getShape(mc.level, blockPos).bounds().move(blockPos).getCenter();
        Vec3 vec3d2 = blockHitResult.getLocation().lerp(vec3d.with(axis, blockHitResult.getLocation().get(axis)), 0.5);

        for (Vec3 vec3d3 : List.of(vec3d2, blockHitResult.getLocation())) {
            Vec2 vec2f = RotationUtil.getRotations(mc.player.getEyePosition(), vec3d3);
            if (this.raycastFire(blockPos, vec2f.x, vec2f.y, f) != null) {
                return vec2f;
            }
        }

        return null;
    }

    private BlockHitResult raycastFire(BlockPos blockPos, float f, float f2, float f3) {
        if (this.throughWalls.getValue()) {
            return AimPointUtil.raycastBlock(blockPos, f, f2, f3);
        } else {
            return RaycastUtil.raycastBlocks(f, f2, f3, false) instanceof BlockHitResult blockHitResult
                    && blockHitResult.getType() == Type.BLOCK
                    && mc.level.getBlockState(blockHitResult.getBlockPos()).is(BlockTags.FIRE)
                ? blockHitResult
                : null;
        }
    }

    private void breakFire(BlockPos blockPos, Direction direction) {
        PacketSender.sendSequenced(i -> {
            mc.gameMode.destroyBlock(blockPos);
            return new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, blockPos, direction, i);
        });
        mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
    }
}

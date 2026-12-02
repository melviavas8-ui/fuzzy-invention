package klodovka.daamky.client.script.api;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.api.mixin.accessor.ClientPlayerInteractionManagerAccessor;
import klodovka.daamky.api.mixin.client.MinecraftClientAccessor;
import klodovka.daamky.client.script.ScriptValues;
import klodovka.daamky.client.util.network.PacketQueue;
import klodovka.daamky.client.util.player.MovementSimulator;
import klodovka.daamky.client.util.player.RaycastUtil;
import tech.sadnes.libs.rhino.Context;
import tech.sadnes.libs.rhino.NativeObject;
import net.minecraft.world.item.component.SwingAnimation;

public final class ScriptInteractionApi {
    private ScriptInteractionApi() {
    }

    public static void install(NativeObject nativeObject, NativeObject nativeObject2) {
        installBlocks(nativeObject);
        installEntities(nativeObject);
        installItems(nativeObject);
        installRaycast(nativeObject2);
        ScriptValues.putFunction(nativeObject, "predict", objects -> {
            if (mc().player == null) {
                return null;
            }

            MovementSimulator movementSimulator = MovementSimulator.simulate(Mth.clamp(ScriptValues.argInt(objects, 0, 1), 1, 40));
            NativeObject nativeObject3 = ScriptConvertUtil.wrapVec(movementSimulator.getPosition());
            ScriptValues.putValue(nativeObject3, "onGround", movementSimulator.isOnGround());
            ScriptValues.putValue(nativeObject3, "box", ScriptConvertUtil.wrapBox(movementSimulator.getBoundingBox()));
            return nativeObject3;
        });
    }

    private static void installBlocks(NativeObject nativeObject) {
        ScriptValues.putFunction(nativeObject, "place", objects -> {
            LocalPlayer clientPlayerEntity = mc().player;
            if (clientPlayerEntity != null && mc().gameMode != null && ScriptValues.hasArg(objects, 0)) {
                BlockHitResult blockHitResult = parseHitResult(objects[0]);
                if (blockHitResult != null) {
                    if (!clientPlayerEntity.isWithinBlockInteractionRange(blockHitResult.getBlockPos(), 0.0)) {
                        return false;
                    }

                    InteractionHand hand = ScriptValues.hasArg(objects, 1) ? ScriptConvertUtil.parseHand(ScriptValues.argString(objects, 1)) : getPlaceHand(clientPlayerEntity);
                    PacketQueue.queue(() -> {
                        InteractionResult actionResult = mc().gameMode.useItemOn(mc().player, hand, blockHitResult);
                        if (actionResult instanceof Success success && success.swingSource() == SwingSource.PREDICTED) {
                            mc().player.swing(hand, SwingAnimation.DEFAULT, false);
                        }
                    });
                    return true;
                }
            }

            return false;
        });
        ScriptValues.putFunction(
            nativeObject,
            "breakBlock",
            objects2 -> {
                LocalPlayer clientPlayerEntity2 = mc().player;
                if (clientPlayerEntity2 != null && mc().level != null && mc().gameMode != null) {
                    BlockPos blockPos = BlockPos.containing(
                        ScriptValues.argDouble(objects2, 0, 0.0), ScriptValues.argDouble(objects2, 1, 0.0), ScriptValues.argDouble(objects2, 2, 0.0)
                    );
                    if (!mc().level.getBlockState(blockPos).isAir()) {
                        if (!clientPlayerEntity2.isWithinBlockInteractionRange(blockPos, 0.0)) {
                            return false;
                        }

                        Direction direction = ScriptValues.hasArg(objects2, 3)
                            ? parseDirection(ScriptValues.argString(objects2, 3))
                            : getFacingDirection(blockPos, clientPlayerEntity2.getEyePosition());
                        PacketQueue.queue(() -> {
                            if (mc().gameMode.continueDestroyBlock(blockPos, direction)) {
                                mc().level.addBreakingBlockEffects(blockPos, direction, true);
                                mc().player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                            }
                        });
                        return true;
                    }
                }

                return false;
            }
        );
        ScriptValues.putFunction(nativeObject, "stopBreaking", objects3 -> {
            if (mc().gameMode != null) {
                PacketQueue.queue(() -> mc().gameMode.stopDestroyBlock());
            }

            return null;
        });
        ScriptValues.putFunction(nativeObject, "breaking", objects4 -> mc().gameMode != null && mc().gameMode.isDestroying() ? true : false);
        ScriptValues.putFunction(
            nativeObject,
            "breakProgress",
            objects5 -> mc().gameMode == null
                ? 0.0F
                : ((ClientPlayerInteractionManagerAccessor)mc().gameMode).daamky$getCurrentBreakingProgress()
        );
    }

    private static void installEntities(NativeObject nativeObject) {
        ScriptValues.putFunction(nativeObject, "attack", objects -> {
            Entity entity = ScriptPlayerApi.unwrapEntity(ScriptValues.hasArg(objects, 0) ? objects[0] : null);
            LocalPlayer clientPlayerEntity = mc().player;
            if (entity != null && clientPlayerEntity != null && clientPlayerEntity.isWithinEntityInteractionRange(entity, 0.0)) {
                PacketQueue.queue(() -> {
                    mc().gameMode.attack(mc().player, entity);
                    mc().player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                });
                return true;
            } else {
                return false;
            }
        });
        ScriptValues.putFunction(nativeObject, "interact", objects2 -> {
            Entity entity2 = ScriptPlayerApi.unwrapEntity(ScriptValues.hasArg(objects2, 0) ? objects2[0] : null);
            LocalPlayer clientPlayerEntity2 = mc().player;
            if (entity2 != null && clientPlayerEntity2 != null && clientPlayerEntity2.isWithinEntityInteractionRange(entity2, 0.0)) {
                InteractionHand hand = ScriptConvertUtil.parseHand(ScriptValues.argString(objects2, 1, "main"));
                PacketQueue.queue(() -> {
                    EntityHitResult entityHitResult = new EntityHitResult(entity2, getHitPos(mc().player, entity2.getBoundingBox()));
                    InteractionResult actionResult = mc().gameMode.interact(mc().player, entity2, entityHitResult, hand);
                    if (actionResult instanceof Success success && success.swingSource() == SwingSource.PREDICTED) {
                        mc().player.swing(hand, SwingAnimation.DEFAULT, false);
                    }
                });
                return true;
            } else {
                return false;
            }
        });
    }
    private static void installItems(NativeObject nativeObject) {
        ScriptValues.putFunction(nativeObject, "interactItem", objects -> {
            if (mc().player != null && mc().gameMode != null) {
                InteractionHand hand = ScriptConvertUtil.parseHand(ScriptValues.argString(objects, 0, "main"));
                PacketQueue.queue(() -> mc().gameMode.useItem(mc().player, hand));
                return true;
            } else {
                return false;
            }
        });
        ScriptValues.putFunction(nativeObject, "rightClick", objects2 -> {
            if (mc().player != null && mc().gameMode != null) {
                PacketQueue.queue(() -> ((MinecraftClientAccessor)mc()).daamky$invokeDoItemUse());
                return true;
            } else {
                return false;
            }
        });
    }

    private static void installRaycast(NativeObject nativeObject) {
        ScriptValues.putFunction(
            nativeObject,
            "raycast",
            objects -> {
                LocalPlayer clientPlayerEntity = mc().player;
                if (clientPlayerEntity == null) {
                    return null;
                }

                float f = ScriptValues.argFloat(objects, 0, clientPlayerEntity.getYRot());
                float f2 = ScriptValues.argFloat(objects, 1, clientPlayerEntity.getXRot());
                double d = ScriptValues.argDouble(objects, 2, clientPlayerEntity.blockInteractionRange());
                return ScriptValues.hasArg(objects, 3)
                    ? ScriptConvertUtil.wrapHitResult(RaycastUtil.raycastBlocks(f, f2, d, parseFluidHandling(objects[3])))
                    : ScriptConvertUtil.wrapHitResult(RaycastUtil.raycastBlocks(f, f2, d, parseFluidHandling(null)));
            }
        );
        ScriptValues.putFunction(
            nativeObject,
            "placeTarget",
            objects2 -> findPlaceTarget(
                BlockPos.containing(ScriptValues.argDouble(objects2, 0, 0.0), ScriptValues.argDouble(objects2, 1, 0.0), ScriptValues.argDouble(objects2, 2, 0.0))
            )
        );
    }

    private static NativeObject findPlaceTarget(BlockPos blockPos) {
        LocalPlayer clientPlayerEntity = mc().player;
        if (clientPlayerEntity != null && mc().level != null && mc().level.getBlockState(blockPos).canBeReplaced()) {
            if (clientPlayerEntity.getBoundingBox().intersects(new AABB(blockPos))) {
                return null;
            }

            Vec3 vec3d = clientPlayerEntity.getEyePosition();
            double d = clientPlayerEntity.blockInteractionRange();
            BlockPos blockPos2 = null;
            Direction direction = null;
            Vec3 vec3d2 = null;
            double d2 = Double.MAX_VALUE;

            for (Direction direction2 : Direction.values()) {
                BlockPos blockPos3 = blockPos.relative(direction2);
                if (!mc().level.getBlockState(blockPos3).canBeReplaced()) {
                    Direction direction3 = direction2.getOpposite();
                    Vec3 vec3d3 = Vec3.atCenterOf(blockPos3).add(Vec3.atLowerCornerOf(direction3.getUnitVec3i()).scale(0.5));
                    double d3 = vec3d.distanceTo(vec3d3);
                    if (!(d3 > d)) {
                        double d4 = Vec3.atLowerCornerOf(direction3.getUnitVec3i()).dot(vec3d.subtract(vec3d3)) > 0.0 ? d3 : d3 + 100.0;
                        if (!(d4 >= d2)) {
                            d2 = d4;
                            blockPos2 = blockPos3;
                            direction = direction3;
                            vec3d2 = vec3d3;
                        }
                    }
                }
            }

            if (blockPos2 == null) {
                return null;
            }

            NativeObject nativeObject = ScriptValues.newObject();
            ScriptValues.putValue(nativeObject, "type", "block");
            ScriptValues.putValue(nativeObject, "side", direction.name().toLowerCase(Locale.ROOT));
            ScriptValues.putValue(nativeObject, "pos", ScriptConvertUtil.wrapVec(vec3d2));
            BlockState blockState = mc().level.getBlockState(blockPos2);
            ScriptValues.putValue(nativeObject, "block", ScriptConvertUtil.wrapBlock(blockPos2, blockState));
            ScriptValues.putValue(nativeObject, "target", ScriptConvertUtil.vec(blockPos.getX(), blockPos.getY(), blockPos.getZ()));
            return nativeObject;
        } else {
            return null;
        }
    }

    private static BlockHitResult parseHitResult(Object object) {
        Object object2 = ScriptValues.getProperty(object, "side");
        Object object3 = ScriptValues.getProperty(object, "pos");
        Object object4 = ScriptValues.getProperty(object, "block");
        if (object2 != null && object3 != null && object4 != null) {
            Vec3 vec3d = new Vec3(ScriptValues.getNumber(object3, "x", 0.0), ScriptValues.getNumber(object3, "y", 0.0), ScriptValues.getNumber(object3, "z", 0.0));
            BlockPos blockPos = new BlockPos(
                (int)ScriptValues.getNumber(object4, "x", 0.0), (int)ScriptValues.getNumber(object4, "y", 0.0), (int)ScriptValues.getNumber(object4, "z", 0.0)
            );
            return new BlockHitResult(vec3d, parseDirection(Context.toString(object2)), blockPos, false);
        } else {
            return null;
        }
    }

    private static InteractionHand getPlaceHand(LocalPlayer clientPlayerEntity) {
        boolean flag;
        if (!(clientPlayerEntity.getMainHandItem().getItem() instanceof BlockItem)) {
            flag = clientPlayerEntity.getOffhandItem().getItem() instanceof BlockItem;
        } else {
            flag = false;
        }

        return flag ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    private static Direction parseDirection(String string) {
        Direction direction = Direction.byName(string.toLowerCase(Locale.ROOT));
        return direction == null ? Direction.UP : direction;
    }

    private static Direction getFacingDirection(BlockPos blockPos, Vec3 vec3d) {
        Vec3 vec3d2 = vec3d.subtract(Vec3.atCenterOf(blockPos));
        return Direction.getApproximateNearest(vec3d2.x, vec3d2.y, vec3d2.z);
    }

    private static Vec3 getHitPos(LocalPlayer clientPlayerEntity, AABB box) {
        Vec3 vec3d = clientPlayerEntity.getEyePosition();
        Vec3 vec3d2 = RaycastUtil.getRotationVector(clientPlayerEntity.getXRot(), clientPlayerEntity.getYRot());
        Vec3 vec3d3 = vec3d.add(vec3d2.scale(clientPlayerEntity.entityInteractionRange()));
        return box.clip(vec3d, vec3d3).orElse(box.getCenter());
    }

    private static Fluid parseFluidHandling(Object object) {
        if (object instanceof CharSequence charSequence && "source".equalsIgnoreCase(charSequence.toString())) {
            return Fluid.SOURCE_ONLY;
        } else {
            return object != null && Context.toBoolean(object) ? Fluid.ANY : Fluid.NONE;
        }
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }
}

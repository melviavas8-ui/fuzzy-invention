package klodovka.daamky.client.util.player;

import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BubbleColumnUtil {
    private static final MutableBlockPos MUTABLE_POS = new MutableBlockPos();
    private static int lastAge = -1;

    private BubbleColumnUtil() {
    }

    public static void applyBubbleColumns(Entity entity) {
        if (entity.tickCount != lastAge) {
            lastAge = entity.tickCount;
            Level world = entity.level();
            AABB box = entity.getBoundingBox().deflate(1.0E-5);
            int i = Mth.floor(box.minX);
            int i2 = Mth.floor(box.minY);
            int i3 = Mth.floor(box.minZ);
            int i4 = Mth.floor(box.maxX);
            int i5 = Mth.floor(box.maxY);
            int i6 = Mth.floor(box.maxZ);

            for (int i7 = i; i7 <= i4; i7++) {
                for (int i8 = i2; i8 <= i5; i8++) {
                    for (int i9 = i3; i9 <= i6; i9++) {
                        BlockState blockState = world.getBlockState(MUTABLE_POS.set(i7, i8, i9));
                        if (blockState.is(Blocks.BUBBLE_COLUMN)) {
                            boolean flag = blockState.getValue(BubbleColumnBlock.DRAG_DOWN);
                            boolean flag2 = world.getBlockState(MUTABLE_POS.set(i7, i8 + 1, i9)).isAir();
                            Vec3 vec3d = entity.getDeltaMovement();
                            double d = flag2
                                ? (flag ? Math.max(-0.9, vec3d.y - 0.03) : Math.min(1.8, vec3d.y + 0.1))
                                : (flag ? Math.max(-0.3, vec3d.y - 0.03) : Math.min(0.7, vec3d.y + 0.06));
                            entity.setDeltaMovement(vec3d.x, d, vec3d.z);
                            entity.fallDistance = 0.0;
                        }
                    }
                }
            }
        }
    }
}

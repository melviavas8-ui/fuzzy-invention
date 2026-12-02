package klodovka.daamky.client.feature.impl.misc.farmbase;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

final class DamagerBlock {
    private final BlockPos pos;
    private final AABB box;
    private long lastKillTime;

    DamagerBlock(BlockPos blockPos, long l) {
        this.pos = blockPos;
        this.box = new AABB(blockPos);
        this.lastKillTime = l;
    }

    void setLastKillTime(long l) {
        this.lastKillTime = l;
    }

    boolean isActive(long l) {
        return l - this.lastKillTime < 1000L;
    }

    public BlockPos getPos() {
        return this.pos;
    }

    public AABB getBox() {
        return this.box;
    }

    public long getLastKillTime() {
        return this.lastKillTime;
    }
}

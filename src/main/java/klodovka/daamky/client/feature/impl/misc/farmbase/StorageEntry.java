package klodovka.daamky.client.feature.impl.misc.farmbase;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

final class StorageEntry {
    private final BlockPos pos;
    private final AABB box;
    private final StorageType type;
    private final boolean packetOnly;

    private StorageEntry(BlockPos blockPos, AABB box2, StorageType storageType, boolean flag) {
        this.pos = blockPos;
        this.box = box2;
        this.type = storageType;
        this.packetOnly = flag;
    }

    static StorageEntry of(BlockPos blockPos, AABB box2, StorageType storageType) {
        return new StorageEntry(blockPos, box2, storageType, false);
    }

    static StorageEntry fromPacket(BlockPos blockPos, StorageType storageType) {
        return new StorageEntry(blockPos, new AABB(blockPos), storageType, true);
    }

    public BlockPos getPos() {
        return this.pos;
    }

    public AABB getBox() {
        return this.box;
    }

    public StorageType getType() {
        return this.type;
    }

    public boolean isPacketOnly() {
        return this.packetOnly;
    }
}

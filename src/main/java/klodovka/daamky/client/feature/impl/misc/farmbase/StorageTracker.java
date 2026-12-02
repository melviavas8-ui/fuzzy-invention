package klodovka.daamky.client.feature.impl.misc.farmbase;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class StorageTracker {
    private final List<StorageEntry> entries = new ArrayList<>();
    private final List<StorageEntry> entriesView = Collections.unmodifiableList(this.entries);
    private final Set<BlockPos> openedPositions = new HashSet<>();
    private final Map<BlockPos, StorageType> rememberedStorages = new HashMap<>();
    private final Map<BlockPos, StorageType> pendingVerifications = new HashMap<>();
    private final LongOpenHashSet processedDoubleChests = new LongOpenHashSet();
    private int verifiedCount;
    private int missingCount;
    @Nullable
    private BlockPos pendingOpenPos;
    @Nullable
    private BlockPos pendingOpenNeighborPos;
    private int pendingOpenTick;

    List<StorageEntry> getEntries() {
        return this.entriesView;
    }

    boolean isOpened(BlockPos blockPos) {
        return this.openedPositions.contains(blockPos);
    }

    int getMissingCount() {
        return this.missingCount;
    }

    int getVerifiedCount() {
        return this.verifiedCount;
    }

    void reset() {
        this.clearEntries();
        this.openedPositions.clear();
        this.rememberedStorages.clear();
        this.pendingVerifications.clear();
        this.verifiedCount = 0;
        this.missingCount = 0;
        this.pendingOpenPos = null;
        this.pendingOpenNeighborPos = null;
    }

    void clearEntries() {
        this.entries.clear();
        this.processedDoubleChests.clear();
        this.pendingVerifications.clear();
    }

    void addPendingVerification(BlockPos blockPos, StorageType storageType) {
        this.pendingVerifications.put(blockPos, storageType);
    }

    void remember(BlockPos blockPos, StorageType storageType) {
        this.rememberedStorages.put(blockPos.immutable(), storageType);
    }

    void onInteract(ClientLevel clientWorld, BlockPos blockPos, int i) {
        this.pendingOpenPos = blockPos.immutable();
        this.pendingOpenNeighborPos = getDoubleChestNeighbor(clientWorld.getBlockState(blockPos), blockPos);
        this.pendingOpenTick = i;
    }

    void onScreenOpened(@Nullable StorageType storageType, int i) {
        if (this.pendingOpenPos != null && i - this.pendingOpenTick <= 20) {
            this.openedPositions.add(this.pendingOpenPos);
            if (this.pendingOpenNeighborPos != null) {
                this.openedPositions.add(this.pendingOpenNeighborPos);
            }

            if (storageType != null) {
                this.remember(this.pendingOpenPos, storageType);
            }
        }

        this.pendingOpenPos = null;
        this.pendingOpenNeighborPos = null;
    }

    void update(ClientLevel clientWorld, ChunkPos chunkPos, int i, Vec3 vec3d, double d, Predicate<StorageType> predicate) {
        this.entries.clear();
        this.processedDoubleChests.clear();
        this.verifyPending(clientWorld);
        double d2 = d * d;
        ClientChunkCache clientChunkManager = clientWorld.getChunkSource();

        for (int i2 = chunkPos.x() - i; i2 <= chunkPos.x() + i; i2++) {
            for (int i3 = chunkPos.z() - i; i3 <= chunkPos.z() + i; i3++) {
                LevelChunk worldChunk = clientChunkManager.getChunk(i2, i3, ChunkStatus.FULL, false);
                if (worldChunk != null) {
                    for (BlockEntity blockEntity : worldChunk.getBlockEntities().values()) {
                        StorageType storageType = StorageType.fromBlockEntity(blockEntity);
                        if (storageType != null && predicate.test(storageType)) {
                            BlockPos blockPos = blockEntity.getBlockPos();
                            if (!(vec3d.distanceToSqr(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5) > d2)) {
                                AABB box = this.computeBox(clientWorld, blockPos);
                                if (box != null) {
                                    this.entries.add(StorageEntry.of(blockPos, box, storageType));
                                }
                            }
                        }
                    }
                }
            }
        }

        this.addRememberedEntries(clientWorld, vec3d, d2, predicate);
        this.entries.sort(Comparator.comparingDouble(storageEntry -> vec3d.distanceToSqr(storageEntry.getBox().getCenter())));
        double d3 = d2 * 4.0;
        this.openedPositions.removeIf(blockPos2 -> vec3d.distanceToSqr(blockPos2.getX() + 0.5, blockPos2.getY() + 0.5, blockPos2.getZ() + 0.5) > d3);
    }

    private void verifyPending(ClientLevel clientWorld) {
        if (!this.pendingVerifications.isEmpty()) {
            ClientChunkCache clientChunkManager = clientWorld.getChunkSource();

            for (Entry entry : this.pendingVerifications.entrySet()) {
                BlockPos blockPos = (BlockPos)entry.getKey();
                int i = SectionPos.blockToSectionCoord(blockPos.getX());
                int i2 = SectionPos.blockToSectionCoord(blockPos.getZ());
                if (clientChunkManager.hasChunk(i, i2)) {
                    BlockEntity blockEntity = clientWorld.getBlockEntity(blockPos);
                    if (blockEntity != null && StorageType.fromBlockEntity(blockEntity) == entry.getValue()) {
                        this.verifiedCount++;
                    } else {
                        this.missingCount++;
                        this.rememberedStorages.put(blockPos, (StorageType)entry.getValue());
                    }
                }
            }

            this.pendingVerifications.clear();
        }
    }

    private void addRememberedEntries(ClientLevel clientWorld, Vec3 vec3d, double d, Predicate<StorageType> predicate) {
        double d2 = d * 4.0;
        this.rememberedStorages.entrySet().removeIf(entry -> {
            BlockPos blockPos = entry.getKey();
            return vec3d.distanceToSqr(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5) > d2;
        });

        for (Entry entry2 : this.rememberedStorages.entrySet()) {
            BlockPos blockPos2 = (BlockPos)entry2.getKey();
            StorageType storageType = (StorageType)entry2.getValue();
            if (predicate.test(storageType) && !(vec3d.distanceToSqr(blockPos2.getX() + 0.5, blockPos2.getY() + 0.5, blockPos2.getZ() + 0.5) > d)) {
                BlockEntity blockEntity = clientWorld.getBlockEntity(blockPos2);
                if (blockEntity == null || StorageType.fromBlockEntity(blockEntity) == null) {
                    this.entries.add(StorageEntry.fromPacket(blockPos2, storageType));
                }
            }
        }
    }

    @Nullable
    private AABB computeBox(ClientLevel clientWorld, BlockPos blockPos) {
        BlockState blockState = clientWorld.getBlockState(blockPos);
        if (!(blockState.getBlock() instanceof AbstractChestBlock)) {
            return new AABB(blockPos);
        }

        AABB box = new AABB(blockPos);
        BlockPos blockPos2 = getDoubleChestNeighbor(blockState, blockPos);
        if (blockPos2 != null) {
            if (!this.processedDoubleChests.add(blockPos.asLong())) {
                return null;
            }

            this.processedDoubleChests.add(blockPos2.asLong());
            box = box.minmax(new AABB(blockPos2));
        }

        return new AABB(box.minX + 0.0625, box.minY, box.minZ + 0.0625, box.maxX - 0.0625, box.maxY - 0.0625 * 2.0, box.maxZ - 0.0625);
    }

    @Nullable
    private static BlockPos getDoubleChestNeighbor(BlockState blockState, BlockPos blockPos) {
        if (!blockState.hasProperty(ChestBlock.TYPE)) {
            return null;
        } else {
            return blockState.getValue(ChestBlock.TYPE) == ChestType.SINGLE ? null : blockPos.relative(ChestBlock.getConnectedDirection(blockState));
        }
    }
}

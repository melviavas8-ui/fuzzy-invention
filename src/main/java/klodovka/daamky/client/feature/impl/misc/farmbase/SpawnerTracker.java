package klodovka.daamky.client.feature.impl.misc.farmbase;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.jetbrains.annotations.Nullable;
import klodovka.daamky.api.mixin.accessor.MobSpawnerLogicAccessor;

final class SpawnerTracker {
    private final Map<BlockPos, TrackedSpawner> spawners = new HashMap<>();
    private final Set<BlockPos> seenSpawnerPositions = new HashSet<>();

    Collection<TrackedSpawner> getSpawners() {
        return Collections.unmodifiableCollection(this.spawners.values());
    }

    @Nullable
    TrackedSpawner getSpawner(BlockPos blockPos) {
        return this.spawners.get(blockPos);
    }

    void clear() {
        this.spawners.clear();
    }

    void scanChunks(ClientLevel clientWorld, ChunkPos chunkPos, int i) {
        ClientChunkCache clientChunkManager = clientWorld.getChunkSource();
        this.seenSpawnerPositions.clear();

        for (int i2 = chunkPos.x() - i; i2 <= chunkPos.x() + i; i2++) {
            for (int i3 = chunkPos.z() - i; i3 <= chunkPos.z() + i; i3++) {
                LevelChunk worldChunk = clientChunkManager.getChunk(i2, i3, ChunkStatus.FULL, false);
                if (worldChunk != null) {
                    for (BlockEntity blockEntity : worldChunk.getBlockEntities().values()) {
                        if (blockEntity instanceof SpawnerBlockEntity mobSpawnerBlockEntity) {
                            TrackedSpawner trackedSpawner = this.readSpawner(clientWorld, mobSpawnerBlockEntity);
                            if (trackedSpawner != null) {
                                this.seenSpawnerPositions.add(trackedSpawner.getPos());
                            }
                        }
                    }
                }
            }
        }

        this.spawners.values().removeIf(trackedSpawner2 -> {
            int i4 = SectionPos.blockToSectionCoord(trackedSpawner2.getPos().getX());
            int i5 = SectionPos.blockToSectionCoord(trackedSpawner2.getPos().getZ());
            boolean flag;
            if (Math.abs(i4 - chunkPos.x()) <= i && Math.abs(i5 - chunkPos.z()) <= i) {
                flag = clientChunkManager.hasChunk(i4, i5);
            } else {
                flag = false;
            }

            if (trackedSpawner2.isHidden()) {
                return !trackedSpawner2.isConfirmed() && !flag;
            } else {
                return flag ? !this.seenSpawnerPositions.contains(trackedSpawner2.getPos()) : trackedSpawner2.isIgnored();
            }
        });
    }

    @Nullable
    TrackedSpawner refreshSpawnerAt(ClientLevel clientWorld, BlockPos blockPos) {
        return clientWorld.getBlockEntity(blockPos) instanceof SpawnerBlockEntity mobSpawnerBlockEntity ? this.readSpawner(clientWorld, mobSpawnerBlockEntity) : null;
    }

    void updateSpawnerRanges(BlockPos blockPos, @Nullable EntityType<?> entityType, int i, int i2) {
        TrackedSpawner trackedSpawner = this.getOrCreateSpawner(blockPos, entityType);
        trackedSpawner.setRanges(i, i2);
    }

    TrackedSpawner getOrCreateWithDefaults(BlockPos blockPos, @Nullable EntityType<?> entityType) {
        TrackedSpawner trackedSpawner = this.getOrCreateSpawner(blockPos, entityType);
        if (trackedSpawner.getSpawnRange() == 0) {
            trackedSpawner.setRanges(4, 16);
        }

        return trackedSpawner;
    }

    private TrackedSpawner getOrCreateSpawner(BlockPos blockPos, @Nullable EntityType<?> entityType) {
        TrackedSpawner trackedSpawner = this.spawners.get(blockPos);
        boolean flag = trackedSpawner != null && (!trackedSpawner.isHidden() || entityType == null || trackedSpawner.getEntityType() == entityType);
        if (flag) {
            return trackedSpawner;
        }

        TrackedSpawner trackedSpawner2 = TrackedSpawner.hidden(blockPos, entityType);
        if (trackedSpawner != null) {
            trackedSpawner2.setLastNotifyTime(trackedSpawner.getLastNotifyTime());
        }

        this.spawners.put(blockPos, trackedSpawner2);
        return trackedSpawner2;
    }

    @Nullable
    TrackedSpawner findSpawnerForEntity(EntityType<?> entityType, double d, double d2, double d3) {
        TrackedSpawner trackedSpawner = null;
        double d4 = Double.MAX_VALUE;
        boolean flag = false;

        for (TrackedSpawner trackedSpawner2 : this.spawners.values()) {
            if (trackedSpawner2.canSpawnAt(d, d2, d3)) {
                boolean flag2 = trackedSpawner2.getEntityType() == entityType;
                double d5 = trackedSpawner2.getBox().getCenter().distanceToSqr(d, d2, d3);
                boolean flag3 = flag2 != flag ? flag2 : d5 < d4;
                if (flag3) {
                    trackedSpawner = trackedSpawner2;
                    d4 = d5;
                    flag = flag2;
                }
            }
        }

        return trackedSpawner;
    }

    @Nullable
    private TrackedSpawner readSpawner(ClientLevel clientWorld, SpawnerBlockEntity mobSpawnerBlockEntity) {
        BlockPos blockPos = mobSpawnerBlockEntity.getBlockPos();
        MobSpawnerLogicAccessor mobSpawnerLogicAccessor = (MobSpawnerLogicAccessor)mobSpawnerBlockEntity.getSpawner();
        SpawnData mobSpawnerEntry = mobSpawnerLogicAccessor.daamky$getSpawnEntry();
        EntityType<?> entityType = mobSpawnerEntry == null ? null : mobSpawnerEntry.getEntityToSpawn().getString("id").flatMap(id -> BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.tryParse(id))).orElse(null);
        TrackedSpawner trackedSpawner = this.spawners.get(blockPos);
        if (trackedSpawner == null || trackedSpawner.isHidden() || trackedSpawner.getEntityType() != entityType) {
            int i = entityType == EntityTypes.SILVERFISH ? 7 : 2;
            if (!isAreaLoaded(clientWorld, blockPos, i)) {
                return trackedSpawner;
            }

            long l = trackedSpawner == null ? 0L : trackedSpawner.getLastNotifyTime();
            trackedSpawner = TrackedSpawner.of(blockPos, entityType, hasFarmStructure(clientWorld, blockPos, entityType));
            trackedSpawner.setLastNotifyTime(l);
            this.spawners.put(blockPos, trackedSpawner);
        }

        trackedSpawner.setRanges(mobSpawnerLogicAccessor.daamky$getSpawnRange(), mobSpawnerLogicAccessor.daamky$getRequiredPlayerRange());
        return trackedSpawner;
    }

    private static boolean isAreaLoaded(ClientLevel clientWorld, BlockPos blockPos, int i) {
        ClientChunkCache clientChunkManager = clientWorld.getChunkSource();
        int i2 = SectionPos.blockToSectionCoord(blockPos.getX() - i);
        int i3 = SectionPos.blockToSectionCoord(blockPos.getX() + i);
        int i4 = SectionPos.blockToSectionCoord(blockPos.getZ() - i);
        int i5 = SectionPos.blockToSectionCoord(blockPos.getZ() + i);
        return clientChunkManager.hasChunk(i2, i4) && clientChunkManager.hasChunk(i2, i5) && clientChunkManager.hasChunk(i3, i4) && clientChunkManager.hasChunk(i3, i5);
    }

    private static boolean hasFarmStructure(ClientLevel clientWorld, BlockPos blockPos, @Nullable EntityType<?> entityType) {
        if (entityType == null) {
            return false;
        }

        if (entityType != EntityTypes.ZOMBIE && entityType != EntityTypes.SKELETON && entityType != EntityTypes.SPIDER) {
            if (entityType == EntityTypes.CAVE_SPIDER) {
                if (countMatchingBlocks(clientWorld, blockPos, 2, 1, blockState -> blockState.is(Blocks.COBWEB)) > 0) {
                    return true;
                }
            } else if (entityType == EntityTypes.BLAZE) {
                if (countMatchingBlocks(
                        clientWorld,
                        blockPos,
                        1,
                        1,
                        blockState2 -> blockState2.is(Blocks.NETHER_BRICKS) || blockState2.is(Blocks.NETHER_BRICK_FENCE) || blockState2.is(Blocks.NETHER_BRICK_STAIRS)
                    )
                    > 0) {
                    return true;
                }
            } else if (entityType == EntityTypes.SILVERFISH) {
                if (countMatchingBlocks(clientWorld, blockPos, 7, 2, blockState3 -> blockState3.is(Blocks.END_PORTAL_FRAME)) > 0) {
                    return true;
                }

                if (countMatchingBlocks(
                        clientWorld,
                        blockPos,
                        2,
                        1,
                        blockState4 -> blockState4.is(BlockTags.STONE_BRICKS) || blockState4.is(Blocks.STONE_BRICK_STAIRS) || blockState4.is(Blocks.STONE_BRICK_SLAB)
                    )
                    > 0) {
                    return true;
                }
            } else {
                if (entityType != EntityTypes.MAGMA_CUBE) {
                    return false;
                }

                boolean flag = clientWorld.getBlockState(blockPos.above()).is(Blocks.IRON_CHAIN);
                if (flag
                    && countMatchingBlocks(
                            clientWorld,
                            blockPos.above(2),
                            1,
                            0,
                            blockState5 -> blockState5.is(Blocks.POLISHED_BLACKSTONE_BRICKS)
                                || blockState5.is(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS)
                                || blockState5.is(Blocks.GILDED_BLACKSTONE)
                                || blockState5.is(Blocks.BLACKSTONE)
                        )
                        >= 3) {
                    return true;
                }
            }

            return false;
        } else {
            int i = countMatchingBlocks(clientWorld, blockPos.below(), 1, 0, blockState6 -> blockState6.is(Blocks.MOSSY_COBBLESTONE));
            int i2 = countMatchingBlocks(clientWorld, blockPos.below(), 1, 0, blockState7 -> blockState7.is(Blocks.COBBLESTONE));
            return i > 0 && i + i2 >= 5;
        }
    }

    private static int countMatchingBlocks(ClientLevel clientWorld, BlockPos blockPos, int i, int i2, Predicate<BlockState> predicate) {
        int i3 = 0;

        for (BlockPos blockPos2 : BlockPos.betweenClosed(blockPos.offset(-i, -i2, -i), blockPos.offset(i, i2, i))) {
            if (predicate.test(clientWorld.getBlockState(blockPos2))) {
                i3++;
            }
        }

        return i3;
    }
}

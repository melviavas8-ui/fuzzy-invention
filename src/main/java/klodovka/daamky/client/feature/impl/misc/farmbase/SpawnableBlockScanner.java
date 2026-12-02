package klodovka.daamky.client.feature.impl.misc.farmbase;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SpawnableBlockScanner {
    private final List<SpawnableBlockScanner.SpawnQuad> quads = new ArrayList<>();
    private final List<SpawnableBlockScanner.SpawnQuad> quadsView = Collections.unmodifiableList(this.quads);
    private final LongOpenHashSet scanned = new LongOpenHashSet();

    List<SpawnableBlockScanner.SpawnQuad> getQuads() {
        return this.quadsView;
    }

    void clear() {
        this.quads.clear();
        this.scanned.clear();
    }

    void reset() {
        this.clear();
    }

    void scanGeneric(ClientLevel clientWorld, BlockPos blockPos, BlockPos blockPos2, int i) {
        this.scan(clientWorld, blockPos, blockPos2, i, null, true);
    }

    void scanForEntity(ClientLevel clientWorld, BlockPos blockPos, BlockPos blockPos2, int i, @Nullable EntityType<?> entityType) {
        this.scan(clientWorld, blockPos, blockPos2, i, entityType, false);
    }

    private void scan(ClientLevel clientWorld, BlockPos blockPos, BlockPos blockPos2, int i, @Nullable EntityType<?> entityType, boolean flag) {
        MutableBlockPos mutable = new MutableBlockPos();
        MutableBlockPos mutable2 = new MutableBlockPos();
        int i2 = blockPos.getY();
        int i3 = blockPos2.getY();
        int i4 = blockPos.getX();
        int i5 = blockPos2.getX();
        int i6 = blockPos.getZ();
        int i7 = blockPos2.getZ();

        for (int i8 = i2; i8 <= i3; i8++) {
            for (int i9 = i4; i9 <= i5; i9++) {
                for (int i10 = i6; i10 <= i7; i10++) {
                    if (this.scanned.add(BlockPos.asLong(i9, i8, i10))) {
                        mutable.set(i9, i8, i10);
                        mutable2.set(i9, i8 - 1, i10);
                        SpawnableBlockScanner.SpawnState spawnState = getSpawnState(clientWorld, mutable, mutable2, i, entityType, flag);
                        if (spawnState != SpawnableBlockScanner.SpawnState.NEVER) {
                            this.quads.add(createQuad(i9, i8, i10, spawnState == SpawnableBlockScanner.SpawnState.POTENTIAL));
                        }
                    }
                }
            }
        }
    }

    private static SpawnableBlockScanner.SpawnQuad createQuad(int i, int i2, int i3, boolean flag) {
        double d = i2 + 0.0075;
        return new SpawnableBlockScanner.SpawnQuad(
            new Vec3(i, d, i3), new Vec3(i + 1.0, d, i3 + 1.0), new Vec3(i + 1.0, d, i3), new Vec3(i, d, i3 + 1.0), flag
        );
    }

    private static SpawnableBlockScanner.SpawnState getSpawnState(
        ClientLevel clientWorld, BlockPos blockPos, BlockPos blockPos2, int i, @Nullable EntityType<?> entityType, boolean flag
    ) {
        BlockState blockState = clientWorld.getBlockState(blockPos);
        boolean flag2 = blockState.getBlock() instanceof SnowLayerBlock && blockState.getValue(SnowLayerBlock.LAYERS) == 1;
        if (!blockState.isAir() && !flag2) {
            return SpawnableBlockScanner.SpawnState.NEVER;
        } else if (flag && !isSpawnableFloor(clientWorld.getBlockState(blockPos2))) {
            return SpawnableBlockScanner.SpawnState.NEVER;
        } else if (!flag && !canFit(clientWorld, blockPos, entityType)) {
            return SpawnableBlockScanner.SpawnState.NEVER;
        } else if (clientWorld.getBrightness(LightLayer.BLOCK, blockPos) > i) {
            return SpawnableBlockScanner.SpawnState.NEVER;
        } else {
            return clientWorld.getBrightness(LightLayer.SKY, blockPos) > i ? SpawnableBlockScanner.SpawnState.POTENTIAL : SpawnableBlockScanner.SpawnState.ALWAYS;
        }
    }

    private static boolean canFit(ClientLevel clientWorld, BlockPos blockPos, @Nullable EntityType<?> entityType) {
        double d = blockPos.getX() + 0.5;
        double d2 = blockPos.getZ() + 0.5;
        return entityType != null ? clientWorld.noCollision(entityType.getSpawnAABB(d, blockPos.getY(), d2)) : clientWorld.getBlockState(blockPos.above()).isAir();
    }

    private static boolean isSpawnableFloor(BlockState blockState) {
        Block block = blockState.getBlock();
        if (block == Blocks.BEDROCK || block == Blocks.BARRIER || block instanceof TransparentBlock || block instanceof ScaffoldingBlock) {
            return false;
        }

        if (block != Blocks.SOUL_SAND && block != Blocks.MUD) {
            if (block instanceof SlabBlock && blockState.getValue(SlabBlock.TYPE) == SlabType.TOP) {
                return true;
            } else {
                return block instanceof StairBlock && blockState.getValue(StairBlock.HALF) == Half.TOP ? true : blockState.isSolidRender();
            }
        } else {
            return true;
        }
    }

    record SpawnQuad(Vec3 northWest, Vec3 southEast, Vec3 northEast, Vec3 southWest, boolean potential) {
    }

    enum SpawnState {
        NEVER,
        POTENTIAL,
        ALWAYS;
    }
}

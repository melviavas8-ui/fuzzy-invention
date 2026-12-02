package klodovka.daamky.client.feature.impl.misc.farmbase;

import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.TrappedChestBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity;
import org.jetbrains.annotations.Nullable;
import klodovka.daamky.client.render.texture.Icon;

enum StorageType {
    CHEST("chest", Icon.BOXES),
    TRAPPED("trapped", Icon.WARNING),
    SHULKER("shulker", Icon.CUBE),
    ENDER("ender", Icon.WAND_SPARKLES),
    OTHER("other", Icon.FLAME);

    private final String key;
    private final Icon icon;

    @Nullable
    static StorageType fromBlock(Block block) {
        if (block instanceof TrappedChestBlock) {
            return TRAPPED;
        } else if (block instanceof ChestBlock) {
            return CHEST;
        } else if (block instanceof EnderChestBlock) {
            return ENDER;
        } else {
            return block instanceof ShulkerBoxBlock ? SHULKER : null;
        }
    }

    @Nullable
    static StorageType fromScreenHandler(MenuType<?> screenHandlerType) {
        if (screenHandlerType == MenuType.SHULKER_BOX) {
            return SHULKER;
        } else if (screenHandlerType == MenuType.GENERIC_9x1
            || screenHandlerType == MenuType.GENERIC_9x2
            || screenHandlerType == MenuType.GENERIC_9x3
            || screenHandlerType == MenuType.GENERIC_9x4
            || screenHandlerType == MenuType.GENERIC_9x5
            || screenHandlerType == MenuType.GENERIC_9x6) {
            return CHEST;
        } else {
            return screenHandlerType != MenuType.GENERIC_3x3
                    && screenHandlerType != MenuType.CRAFTER_3x3
                    && screenHandlerType != MenuType.FURNACE
                    && screenHandlerType != MenuType.BLAST_FURNACE
                    && screenHandlerType != MenuType.SMOKER
                    && screenHandlerType != MenuType.HOPPER
                    && screenHandlerType != MenuType.BREWING_STAND
                ? null
                : OTHER;
        }
    }

    @Nullable
    static StorageType fromBlockEntityType(BlockEntityType<?> blockEntityType) {
        if (blockEntityType == BlockEntityTypes.TRAPPED_CHEST) {
            return TRAPPED;
        }

        if (blockEntityType == BlockEntityTypes.CHEST || blockEntityType == BlockEntityTypes.BARREL) {
            return CHEST;
        }

        if (blockEntityType == BlockEntityTypes.SHULKER_BOX) {
            return SHULKER;
        }

        if (blockEntityType == BlockEntityTypes.ENDER_CHEST) {
            return ENDER;
        }

        boolean flag = blockEntityType == BlockEntityTypes.FURNACE
            || blockEntityType == BlockEntityTypes.BLAST_FURNACE
            || blockEntityType == BlockEntityTypes.SMOKER
            || blockEntityType == BlockEntityTypes.BREWING_STAND
            || blockEntityType == BlockEntityTypes.CHISELED_BOOKSHELF
            || blockEntityType == BlockEntityTypes.CRAFTER
            || blockEntityType == BlockEntityTypes.DISPENSER
            || blockEntityType == BlockEntityTypes.DROPPER
            || blockEntityType == BlockEntityTypes.DECORATED_POT
            || blockEntityType == BlockEntityTypes.HOPPER;
        return flag ? OTHER : null;
    }

    @Nullable
    static StorageType fromBlockEntity(BlockEntity blockEntity) {
        if (blockEntity instanceof TrappedChestBlockEntity) {
            return TRAPPED;
        }

        if (blockEntity instanceof ChestBlockEntity || blockEntity instanceof BarrelBlockEntity) {
            return CHEST;
        }

        if (blockEntity instanceof ShulkerBoxBlockEntity) {
            return SHULKER;
        }

        if (blockEntity instanceof EnderChestBlockEntity) {
            return ENDER;
        }

        boolean flag;
        if (!(blockEntity instanceof AbstractFurnaceBlockEntity)
            && !(blockEntity instanceof BrewingStandBlockEntity)
            && !(blockEntity instanceof ChiseledBookShelfBlockEntity)
            && !(blockEntity instanceof CrafterBlockEntity)
            && !(blockEntity instanceof DispenserBlockEntity)
            && !(blockEntity instanceof DecoratedPotBlockEntity)) {
            flag = blockEntity instanceof HopperBlockEntity;
        } else {
            flag = true;
        }

        return flag ? OTHER : null;
    }

    public String getKey() {
        return this.key;
    }

    public Icon getIcon() {
        return this.icon;
    }

    StorageType(String string, Icon icon2) {
        this.key = string;
        this.icon = icon2;
    }
}

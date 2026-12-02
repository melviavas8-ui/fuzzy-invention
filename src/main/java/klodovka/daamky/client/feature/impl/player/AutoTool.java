package klodovka.daamky.client.feature.impl.player;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import klodovka.daamky.api.mixin.accessor.ClientPlayerInteractionManagerAccessor;
import klodovka.daamky.api.mixin.accessor.PlayerInventoryAccessor;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.util.player.InventoryUtil;

@FeatureInfo(
    name = "AutoTool",
    description = "feature.impl.player.autotool",
    displayName = "feature.impl.player.autotool",
    category = Category.PLAYER,
    subcategory = Subcategory.INTERACT
)
public final class AutoTool extends Feature {
    private int previousSlot = -1;
    private int swappedInventorySlot = -1;

    public static AutoTool getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager == null ? null : featureManager.getFeature(AutoTool.class);
    }

    @Override
    public void onEnable() {
        if (mc.player != null && mc.gameMode != null) {
            LocalPlayer clientPlayerEntity = mc.player;
            this.restoreSlot(clientPlayerEntity);
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (this.isEnabled()) {
            LocalPlayer clientPlayerEntity = mc.player;
            if (clientPlayerEntity != null) {
                if (mc.level != null) {
                    if (mc.gameMode != null) {
                        AbstractContainerMenu screenHandler = clientPlayerEntity.containerMenu;
                        InventoryMenu playerScreenHandler2 = clientPlayerEntity.inventoryMenu;
                        label125:
                        if (screenHandler == playerScreenHandler2) {
                            BlockPos blockPos;
                            label142: {
                                Nuker nuker = Nuker.getInstance();
                                if (nuker != null) {
                                    blockPos = nuker.getBreakingPos();
                                    if (blockPos != null) {
                                        break label142;
                                    }
                                }

                                if (!mc.options.keyAttack.isDown()) {
                                    break label125;
                                }

                                if (mc.hitResult == null) {
                                    return;
                                }

                                Type type = mc.hitResult.getType();
                                Type type2 = Type.BLOCK;
                                if (type != type2) {
                                    return;
                                }

                                blockPos = ((BlockHitResult)mc.hitResult).getBlockPos();
                            }

                            BlockState blockState = mc.level.getBlockState(blockPos);
                            int i = this.swappedInventorySlot;
                            int i2 = this.previousSlot;
                            long l = 0L;
                            int i3 = 1065353216;
                            int i4 = i2;
                            int i5 = -1;

                            int i6;
                            int i7;
                            int i8;
                            while (true) {
                                int i9;
                                label151: {
                                    this.swappedInventorySlot = i;
                                    this.previousSlot = i4;
                                    Inventory playerInventory = clientPlayerEntity.getInventory();
                                    int i10 = (int)l;
                                    ItemStack itemStack = playerInventory.getItem(i10);
                                    float f = this.getBreakSpeed(itemStack, blockState);
                                    i6 = this.swappedInventorySlot;
                                    i7 = this.previousSlot;
                                    float f2 = Float.intBitsToFloat(i3);
                                    boolean flag = !(f2 >= f);
                                    if (!Float.isNaN(f) && !Float.isNaN(f2) && f <= f2) {
                                        i9 = i3;
                                        if (flag) {
                                            i8 = i10;
                                            if (++l == 36L) {
                                                break;
                                            }
                                            break label151;
                                        }
                                    } else {
                                        i9 = Float.floatToRawIntBits(f);
                                        if (flag) {
                                            i8 = i10;
                                            if (++l == 36L) {
                                                break;
                                            }
                                            break label151;
                                        }
                                    }

                                    i8 = i5;
                                    if (++l == 36L) {
                                        break;
                                    }
                                }

                                i4 = i7;
                                i3 = i9;
                                i = i6;
                                i5 = i8;
                            }

                            if (i8 != -1) {
                                this.swappedInventorySlot = i6;
                                this.previousSlot = i7;
                                int i11 = ((PlayerInventoryAccessor)clientPlayerEntity.getInventory()).daamky$getSelectedSlot();
                                int i12 = this.swappedInventorySlot;
                                int i13 = this.previousSlot;
                                if (i8 == i11) {
                                    return;
                                }

                                if (i8 > 8) {
                                    if (i12 == i8) {
                                        return;
                                    }

                                    label89: {
                                        if (i13 != -1) {
                                            PlayerInventoryAccessor playerInventoryAccessor = (PlayerInventoryAccessor)clientPlayerEntity.getInventory();
                                            int i14 = this.previousSlot;
                                            playerInventoryAccessor.daamky$setSelectedSlot(i14);
                                            ((ClientPlayerInteractionManagerAccessor)mc.gameMode).daamky$invokeSyncSelectedSlot();
                                            int i15 = this.swappedInventorySlot;
                                            i13 = -1;
                                            if (i15 == -1) {
                                                i13 = -1;
                                                break label89;
                                            }
                                        } else if (i12 == -1) {
                                            break label89;
                                        }

                                        this.previousSlot = i13;
                                        this.swapBackInventorySlot(clientPlayerEntity);
                                        i13 = this.previousSlot;
                                    }

                                    this.previousSlot = i13;
                                    Slot slot = clientPlayerEntity.containerMenu.getSlot(i8);
                                    InteractionHand hand = InteractionHand.MAIN_HAND;
                                    InventoryUtil.swapToHand(slot, hand);
                                    this.swappedInventorySlot = i8;
                                    return;
                                }

                                label98: {
                                    int i16;
                                    if (i12 != -1) {
                                        this.swapBackInventorySlot(clientPlayerEntity);
                                        int i17 = this.previousSlot;
                                        i16 = i17;
                                        if (i17 == -1) {
                                            break label98;
                                        }
                                    } else {
                                        i16 = i13;
                                        if (i13 == -1) {
                                            break label98;
                                        }
                                    }

                                    i11 = i16;
                                }

                                this.previousSlot = i11;
                                ((PlayerInventoryAccessor)clientPlayerEntity.getInventory()).daamky$setSelectedSlot(i8);
                                ((ClientPlayerInteractionManagerAccessor)mc.gameMode).daamky$invokeSyncSelectedSlot();
                                return;
                            }

                            this.swappedInventorySlot = i6;
                            this.previousSlot = i7;
                            return;
                        }

                        this.restoreSlot(clientPlayerEntity);
                    }
                }
            }
        }
    }

    public float getBestBreakSpeed(BlockState blockState) {
        if (mc.player == null) {
            return 1.0F;
        }

        long l = 0L;
        float f = 1.0F;

        while (true) {
            Inventory playerInventory = mc.player.getInventory();
            int i = (int)l;
            ItemStack itemStack = playerInventory.getItem(i);
            float f2 = this.getBreakSpeed(itemStack, blockState);
            float f3 = Math.max(f, f2);
            if (++l == 36L) {
                return f3;
            }

            f = f3;
        }
    }

    private float getBreakSpeed(ItemStack itemStack, BlockState blockState) {
        float f;
        if (!itemStack.isEmpty()) {
            f = itemStack.getDestroySpeed(blockState);
            boolean flag;
            if (blockState.getBlock() instanceof LeavesBlock) {
                flag = false;
            } else {
                TagKey tagKey = BlockTags.LEAVES;
                flag = !blockState.is(tagKey);
            }

            Item item = Items.NETHERITE_SWORD;
            if (itemStack.is(item)) {
                if (flag) {
                    return f;
                }

                return Math.max(f, 15.0F);
            }

            Item item2 = Items.DIAMOND_SWORD;
            if (itemStack.is(item2)) {
                if (flag) {
                    return f;
                }

                return Math.max(f, 15.0F);
            }

            Item item3 = Items.GOLDEN_SWORD;
            if (itemStack.is(item3)) {
                if (flag) {
                    return f;
                }

                return Math.max(f, 15.0F);
            }

            Item item4 = Items.IRON_SWORD;
            if (itemStack.is(item4)) {
                if (flag) {
                    return f;
                }

                return Math.max(f, 15.0F);
            }

            Item item5 = Items.STONE_SWORD;
            if (itemStack.is(item5)) {
                if (flag) {
                    return f;
                }

                return Math.max(f, 15.0F);
            }

            Item item6 = Items.WOODEN_SWORD;
            if (itemStack.is(item6) && !flag) {
                return Math.max(f, 15.0F);
            }
        } else {
            f = 0.0F;
        }

        return f;
    }

    private void restoreSlot(LocalPlayer clientPlayerEntity) {
        int i;
        label16: {
            int i2 = this.previousSlot;
            int i3 = this.swappedInventorySlot;
            if (i2 != -1) {
                PlayerInventoryAccessor playerInventoryAccessor = (PlayerInventoryAccessor)clientPlayerEntity.getInventory();
                int i4 = this.previousSlot;
                playerInventoryAccessor.daamky$setSelectedSlot(i4);
                ((ClientPlayerInteractionManagerAccessor)mc.gameMode).daamky$invokeSyncSelectedSlot();
                int i5 = this.swappedInventorySlot;
                i = -1;
                if (i5 != -1) {
                    break label16;
                }

                i = -1;
            } else {
                i = i2;
                if (i3 != -1) {
                    break label16;
                }
            }

            this.previousSlot = i;
            return;
        }

        this.previousSlot = i;
        this.swapBackInventorySlot(clientPlayerEntity);
    }

    private void swapBackInventorySlot(LocalPlayer clientPlayerEntity) {
        AbstractContainerMenu screenHandler = clientPlayerEntity.containerMenu;
        int i = this.swappedInventorySlot;
        Slot slot = screenHandler.getSlot(i);
        InteractionHand hand = InteractionHand.MAIN_HAND;
        InventoryUtil.swapToHand(slot, hand);
        this.swappedInventorySlot = -1;
    }
}

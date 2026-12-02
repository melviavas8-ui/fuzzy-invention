package klodovka.daamky.client.feature.impl.combat;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.ScreenKeyEvent;
import klodovka.daamky.client.event.impl.ScreenMouseClickEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.GuiMoveComponent;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.KeybindSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.chat.ChatUtil;
import klodovka.daamky.client.util.combat.CrystalPlacementUtil;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.player.AimPointUtil;
import klodovka.daamky.client.util.player.InventoryUtil;
import klodovka.daamky.client.util.rotation.RotationUtil;
import net.minecraft.world.item.component.SwingAnimation;

@FeatureInfo(
    name = "AutoEC",
    description = "feature.impl.combat.autoec",
    displayName = "feature.impl.combat.autoec",
    category = Category.COMBAT,
    subcategory = Subcategory.COMBAT_INVENTORY
)
public final class AutoEC extends Feature {
    private final MultiSetting triggers = new MultiSetting("autoec.triggers", BooleanSetting.of("bind", true), BooleanSetting.of("totems", false))
        .requireAtLeastOne();
    private final KeybindSetting key = new KeybindSetting("autoec.key").setVisibleWhen(() -> this.triggers.has("bind"));
    private final NumberSetting totems = new NumberSetting("autoec.totems", 1.0F, 0.0F, 4.0F, 1.0F).setVisibleWhen(() -> this.triggers.has("totems"));
    private AutoEC.Stage stage = AutoEC.Stage.IDLE;
    private int stageTicks;
    private BlockHitResult placeHit;
    private BlockPos chestPos;
    private int chestSourceSlot = -1;
    private int hotbarSlot;
    private boolean totemTriggered;
    private boolean armorStripped;
    private int armorToStrip;
    private boolean awaitingPlacement;

    @Override
    public void onEnable() {
        super.onEnable();
        this.reset();
        this.totemTriggered = false;
    }

    @EventHandler
    public void onKey(ScreenMouseClickEvent screenMouseClickEvent) {
        if (screenMouseClickEvent.isPress() && screenMouseClickEvent.getScreen() == null && this.triggers.has("bind")) {
            if (this.key.matchesKey(screenMouseClickEvent.getButton())) {
                this.start();
            }
        }
    }

    @EventHandler
    public void onMouse(ScreenKeyEvent screenKeyEvent) {
        if (screenKeyEvent.isPress() && screenKeyEvent.getScreen() == null && this.triggers.has("bind")) {
            if (this.key.matchesKey(screenKeyEvent.getKey())) {
                this.start();
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (!ServerManager.isNullWorld() && mc.gameMode != null) {
            if (this.triggers.has("totems") && InventoryUtil.countItem(Items.TOTEM_OF_UNDYING) <= this.totems.getValue()) {
                if (!this.totemTriggered && this.stage == AutoEC.Stage.IDLE && InventoryUtil.isInventoryOpen()) {
                    this.totemTriggered = true;
                    this.start();
                    return;
                }
            } else {
                this.totemTriggered = false;
            }

            if (this.stage != AutoEC.Stage.IDLE) {
                this.stageTicks++;
                switch (this.stage) {
                    case EQUIP:
                        this.tickEquip();
                        return;
                    case STRIP:
                        this.tickStrip();
                        return;
                    case OPEN:
                        this.tickOpen();
                        return;
                    default:
                        this.tickDeposit();
                }
            }
        } else {
            this.reset();
        }
    }

    private void start() {
        if (!ServerManager.isNullWorld() && this.stage == AutoEC.Stage.IDLE && InventoryUtil.isInventoryOpen() && this.hasItemsToStore()) {
            this.chestPos = this.findNearbyEnderChest();
            if (this.chestPos != null) {
                this.setStage(AutoEC.Stage.OPEN);
                this.tickOpen();
            } else {
                boolean flag = mc.player.getMainHandItem().is(Items.ENDER_CHEST);
                Slot slot = flag ? null : InventoryUtil.findPlayerSlot(Items.ENDER_CHEST);
                if (!flag && slot == null) {
                    ChatUtil.print(Language.translate("autoec.noChest", "AutoEC: нет эндер-сундука в инвентаре"));
                } else {
                    CrystalPlacementUtil.PlacePosition placePosition = CrystalPlacementUtil.findNearestPlacePos(Items.ENDER_CHEST, this::hasFreeSpaceAbove);
                    if (placePosition == null) {
                        ChatUtil.print(Language.translate("autoec.noSpot", "AutoEC: рядом некуда поставить эндер-сундук"));
                    } else {
                        this.chestPos = placePosition.pos();
                        this.placeHit = placePosition.hit();
                        this.chestSourceSlot = flag ? -1 : slot.index;
                        this.hotbarSlot = InventoryUtil.getSelectedSlot();
                        InventoryUtil.swapToHand(this.chestSourceSlot, InteractionHand.MAIN_HAND);
                        this.setStage(AutoEC.Stage.EQUIP);
                        this.tickEquip();
                    }
                }
            }
        }
    }

    private BlockPos findNearbyEnderChest() {
        Vec3 vec3d = mc.player.getEyePosition();
        BlockPos blockPos = BlockPos.containing(vec3d);
        float f = (float)mc.player.blockInteractionRange();
        BlockPos blockPos2 = null;
        double d = 16.0;

        for (BlockPos blockPos3 : BlockPos.betweenClosed(blockPos.offset(-4, -4, -4), blockPos.offset(4, 4, 4))) {
            double d2 = vec3d.distanceToSqr(Vec3.atCenterOf(blockPos3));
            boolean flag;
            if (d2 < d && mc.level.getBlockState(blockPos3).is(Blocks.ENDER_CHEST)) {
                flag = this.hasFreeSpaceAbove(blockPos3);
            } else {
                flag = false;
            }

            if (flag && AimPointUtil.getBlockHit(blockPos3, f, false) != null) {
                d = d2;
                blockPos2 = blockPos3.immutable();
            }
        }

        return blockPos2;
    }

    private boolean hasFreeSpaceAbove(BlockPos blockPos) {
        BlockPos blockPos2 = blockPos.above();
        return !mc.level.getBlockState(blockPos2).isRedstoneConductor(mc.level, blockPos2);
    }

    private void tickEquip() {
        boolean flag = mc.player.getMainHandItem().is(Items.ENDER_CHEST) && InventoryUtil.getSelectedSlot() == this.hotbarSlot;
        if (flag && !GuiMoveComponent.isActive()) {
            CrystalPlacementUtil.PlacePosition placePosition = this.stageTicks == 0
                ? null
                : CrystalPlacementUtil.findNearestPlacePos(Items.ENDER_CHEST, this::hasFreeSpaceAbove);
            if (this.stageTicks > 0 && placePosition == null) {
                this.abortAndRestoreSlot();
            } else {
                if (placePosition != null) {
                    this.chestPos = placePosition.pos();
                    this.placeHit = placePosition.hit();
                }

                this.rotateTo(this.placeHit.getLocation());
                boolean flag2 = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, this.placeHit).consumesAction();
                if (flag2) {
                    mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                }

                InventoryUtil.clickSwap(this.chestSourceSlot, this.hotbarSlot);
                this.chestSourceSlot = -1;
                if (!flag2) {
                    this.reset();
                } else {
                    this.awaitingPlacement = true;
                    this.setStage(AutoEC.Stage.OPEN);
                }
            }
        } else {
            if (this.stageTicks > 40) {
                this.abortAndRestoreSlot();
            }
        }
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive() && packetEvent.getPacket() instanceof ClientboundBlockUpdatePacket blockUpdateS2CPacket) {
            BlockPos blockPos = blockUpdateS2CPacket.getPos().immutable();
            boolean flag = blockUpdateS2CPacket.getBlockState().is(Blocks.ENDER_CHEST);
            mc.execute(() -> {
                if (this.awaitingPlacement && blockPos.equals(this.chestPos)) {
                    if (flag) {
                        this.awaitingPlacement = false;
                    } else {
                        this.reset();
                    }
                }
            });
        }
    }

    private void tickStrip() {
        if (!GuiMoveComponent.isActive() && InventoryUtil.isInventoryOpen()) {
            Inventory playerInventory = mc.player.getInventory();
            int i = 0;

            for (int i2 = 5; i2 <= 8 && this.armorToStrip > 0; i2++) {
                if (!mc.player.inventoryMenu.getSlot(i2).getItem().isEmpty()) {
                    while (i < 9 && !playerInventory.getItem(i).isEmpty()) {
                        i++;
                    }

                    if (i == 9) {
                        this.setStage(AutoEC.Stage.OPEN);
                        this.tickOpen();
                        return;
                    }

                    InventoryUtil.clickSwap(i2, i++);
                    this.armorToStrip--;
                }
            }

            this.setStage(AutoEC.Stage.OPEN);
            this.tickOpen();
        } else {
            if (this.stageTicks > 40) {
                this.reset();
            }
        }
    }

    private void tickOpen() {
        boolean flag;
        if (!this.awaitingPlacement
            && mc.level.getBlockState(this.chestPos).is(Blocks.ENDER_CHEST)
            && !GuiMoveComponent.isActive()
            && !mc.player.isSecondaryUseActive()) {
            flag = InventoryUtil.isInventoryOpen();
        } else {
            flag = false;
        }

        BlockHitResult blockHitResult = flag ? AimPointUtil.getBlockHit(this.chestPos, (float)mc.player.blockInteractionRange(), false) : null;
        if (blockHitResult == null) {
            if (this.stageTicks > 100) {
                this.reset();
            }
        } else {
            this.rotateTo(blockHitResult.getLocation());
            if (mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, blockHitResult).consumesAction()) {
                mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            }

            this.setStage(AutoEC.Stage.AWAIT_WINDOW);
        }
    }

    private void tickDeposit() {
        if (mc.player.containerMenu instanceof ChestMenu genericContainerScreenHandler) {
            int i = genericContainerScreenHandler.getRowCount() * 9;
            int i2 = genericContainerScreenHandler.slots.size();
            this.quickMoveMatching(genericContainerScreenHandler, i, itemStack -> itemStack.is(Items.RESPAWN_ANCHOR));
            this.quickMoveMatching(genericContainerScreenHandler, i, itemStack2 -> !itemStack2.is(Items.TOTEM_OF_UNDYING));
            this.quickMoveMatching(genericContainerScreenHandler, i, itemStack3 -> true);
            int i3 = mc.player.getOffhandItem().isEmpty() ? -1 : this.findEmptyChestSlot(genericContainerScreenHandler, i);
            if (i3 != -1) {
                mc.gameMode.handleContainerInput(genericContainerScreenHandler.containerId, i3, 40, ContainerInput.SWAP, mc.player);
            }

            int i4 = 0;

            for (int i5 = i2 - 9; i5 < i2; i5++) {
                if (genericContainerScreenHandler.getSlot(i5).getItem().isEmpty()) {
                    i4++;
                }
            }

            this.armorToStrip = this.armorStripped ? 0 : Math.min(this.countWornArmor(), Math.min(this.countEmptyChestSlots(genericContainerScreenHandler, i), i4));
            mc.player.closeContainer();
            if (this.armorToStrip == 0) {
                this.reset();
            } else {
                this.armorStripped = true;
                this.setStage(AutoEC.Stage.STRIP);
                this.tickStrip();
            }
        } else {
            if (this.stageTicks > 40) {
                this.reset();
            }
        }
    }

    private void quickMoveMatching(ChestMenu genericContainerScreenHandler, int i, Predicate<ItemStack> predicate) {
        int i2 = genericContainerScreenHandler.slots.size();

        for (int i3 = i; i3 < i2; i3++) {
            ItemStack itemStack = genericContainerScreenHandler.getSlot(i3).getItem();
            if (!itemStack.isEmpty() && predicate.test(itemStack) && this.chestCanAccept(genericContainerScreenHandler, i, itemStack)) {
                mc.gameMode.handleContainerInput(genericContainerScreenHandler.containerId, i3, 0, ContainerInput.QUICK_MOVE, mc.player);
            }
        }
    }

    private int findEmptyChestSlot(ChestMenu genericContainerScreenHandler, int i) {
        for (int i2 = 0; i2 < i; i2++) {
            if (genericContainerScreenHandler.getSlot(i2).getItem().isEmpty()) {
                return i2;
            }
        }

        return -1;
    }

    private int countEmptyChestSlots(ChestMenu genericContainerScreenHandler, int i) {
        int i2 = 0;

        for (int i3 = 0; i3 < i; i3++) {
            if (genericContainerScreenHandler.getSlot(i3).getItem().isEmpty()) {
                i2++;
            }
        }

        return i2;
    }

    private boolean hasItemsToStore() {
        if (this.countWornArmor() <= 0 && mc.player.getOffhandItem().isEmpty()) {
            Inventory playerInventory = mc.player.getInventory();

            for (int i = 0; i < 36; i++) {
                ItemStack itemStack = playerInventory.getItem(i);
                if (!itemStack.isEmpty() && !itemStack.is(Items.ENDER_CHEST)) {
                    return true;
                }
            }

            return false;
        } else {
            return true;
        }
    }

    private int countWornArmor() {
        int i = 0;

        for (int i2 = 5; i2 <= 8; i2++) {
            if (!mc.player.inventoryMenu.getSlot(i2).getItem().isEmpty()) {
                i++;
            }
        }

        return i;
    }

    private boolean chestCanAccept(ChestMenu genericContainerScreenHandler, int i, ItemStack itemStack) {
        for (int i2 = 0; i2 < i; i2++) {
            ItemStack itemStack2 = genericContainerScreenHandler.getSlot(i2).getItem();
            boolean flag = itemStack2.isEmpty() || ItemStack.isSameItemSameComponents(itemStack2, itemStack) && itemStack2.getCount() < itemStack2.getMaxStackSize();
            if (flag) {
                return true;
            }
        }

        return false;
    }

    private void rotateTo(Vec3 vec3d) {
        Vec2 vec2f = RotationUtil.getRotations(mc.player.getEyePosition(), vec3d);
        RotationComponent.rotate(new Rotation(vec2f.x, Mth.clamp(vec2f.y, -90.0F, 90.0F)), 360.0F, 360.0F, 360.0F, 360.0F, 2, 990, false);
    }

    private void abortAndRestoreSlot() {
        if (!ServerManager.isNullWorld() && InventoryUtil.isInventoryOpen() && mc.player.getInventory().getItem(this.hotbarSlot).is(Items.ENDER_CHEST)) {
            InventoryUtil.clickSwap(this.chestSourceSlot, this.hotbarSlot);
            this.reset();
        } else {
            this.reset();
        }
    }

    private void setStage(AutoEC.Stage stage2) {
        this.stage = stage2;
        this.stageTicks = 0;
    }

    private void reset() {
        this.setStage(AutoEC.Stage.IDLE);
        this.placeHit = null;
        this.chestPos = null;
        this.chestSourceSlot = -1;
        this.armorStripped = false;
        this.awaitingPlacement = false;
    }

    enum Stage {
        IDLE,
        EQUIP,
        STRIP,
        OPEN,
        AWAIT_WINDOW;
    }
}

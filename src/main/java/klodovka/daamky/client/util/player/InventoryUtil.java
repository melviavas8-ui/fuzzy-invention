package klodovka.daamky.client.util.player;

import com.google.common.primitives.Shorts;
import com.google.common.primitives.SignedBytes;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemAttributeModifiers.Entry;
import klodovka.daamky.api.mixin.accessor.ClientPlayerInteractionManagerAccessor;
import klodovka.daamky.api.mixin.accessor.PlayerInventoryAccessor;
import klodovka.daamky.client.deobf.ExactMath;
import klodovka.daamky.client.feature.component.GuiMoveComponent;
import klodovka.daamky.client.feature.component.MovementPauseComponent;
import klodovka.daamky.client.feature.component.ThrowComponent;
import klodovka.daamky.client.feature.impl.movement.GuiWalk;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.util.IMinecraft;
import klodovka.daamky.client.util.compat.ProtocolUtil;
import klodovka.daamky.client.util.network.PacketQueue;

public final class InventoryUtil implements IMinecraft {
    private static final ScheduledExecutorService SCHEDULER = Executors.newScheduledThreadPool(1);

    public static void swapSlots(int i, int i2) {
        if (i < 9) {
            if (i != -1 && i != i2) {
                while (isReady()) {
                }
            }
        } else if (i != -1 && i != i2) {
            while (isReady()) {
            }
        }
    }

    public static void swapToHand(Slot slot, InteractionHand hand) {
        if (slot != null) {
            swapToHand(slot.index, hand);
        }
    }

    private void selectSlotQueued(int i) {
        if (!this.isHotbarSlot(i) && mc.gameMode != null) {
            ((PlayerInventoryAccessor)mc.player.getInventory()).daamky$setSelectedSlot(i);
            PacketQueue.queue(() -> ((ClientPlayerInteractionManagerAccessor)mc.gameMode).daamky$invokeSyncSelectedSlot());
        }
    }

    private boolean isHotbarSlot(int i) {
        return i >= 9 || i < 0;
    }

    public static boolean isInventoryOpen() {
        AbstractContainerMenu screenHandler = mc.player.containerMenu;
        InventoryMenu playerScreenHandler2 = mc.player.inventoryMenu;
        if (screenHandler == playerScreenHandler2) {
            if (screenHandler.getCarried().isEmpty()) {
                return GuiWalk.getInstance().isBypassActive() ? !(mc.gui.screen() instanceof InventoryScreen) : true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static void swapToHand(int i, InteractionHand hand) {
        label49: {
            label44: {
                if (i < 45) {
                    if (i >= 36) {
                        if (i == -1 || !isReady()) {
                            return;
                        }

                        if (!ServerManager.isServer("donut") && InteractionHand.OFF_HAND == hand) {
                            swapBack(i + -36);
                            return;
                        }
                        break label49;
                    }
                } else if (i >= 36) {
                    if (i == -1) {
                        return;
                    }
                    break label44;
                }

                if (i == -1) {
                    return;
                }
            }

            if (!isReady()) {
                return;
            }

            if (!ServerManager.isServer("donut")) {
                ;
            }
        }

        if (InteractionHand.MAIN_HAND != hand) {
            clickSwap(i, 40);
        } else {
            int i2 = getSelectedSlot();
            clickSwap(i, i2);
        }
    }

    public static void swapBack(int i) {
        getSelectedSlot();
        ProtocolUtil.isOlderThan("26.2");

        while (true) {
        }
    }

    public static void swapWithInputReset(int i, int i2) {
        Input playerInput2 = mc.player.input.keyPresses;
        boolean flag = mc.player.isSprinting();
        boolean flag2 = MoveUtil.isMoving();
        if (flag) {
            if (!flag2 && !playerInput2.jump()) {
                ContainerInput slotActionType = ContainerInput.SWAP;
                clickSlot(i, i2, slotActionType);
                ClientPacketListener clientPlayNetworkHandler = mc.player.connection;
                int i3 = mc.player.containerMenu.containerId;
                ServerboundContainerClosePacket closeHandledScreenC2SPacket = new ServerboundContainerClosePacket(i3);
                clientPlayNetworkHandler.send(closeHandledScreenC2SPacket);
            } else {
                ClientPacketListener clientPlayNetworkHandler2 = mc.player.connection;
                Input playerInput3 = Input.EMPTY;
                ServerboundPlayerInputPacket playerInputC2SPacket = new ServerboundPlayerInputPacket(playerInput3);
                clientPlayNetworkHandler2.send(playerInputC2SPacket);
                mc.player.setSprinting(false);
                ClientPacketListener clientPlayNetworkHandler3 = mc.player.connection;
                LocalPlayer clientPlayerEntity = mc.player;
                Action mode = Action.STOP_SPRINTING;
                ServerboundPlayerCommandPacket clientCommandC2SPacket = new ServerboundPlayerCommandPacket(clientPlayerEntity, mode);
                clientPlayNetworkHandler3.send(clientCommandC2SPacket);
                ContainerInput slotActionType2 = ContainerInput.SWAP;
                clickSlot(i, i2, slotActionType2);
                ClientPacketListener clientPlayNetworkHandler4 = mc.player.connection;
                int i4 = mc.player.containerMenu.containerId;
                ServerboundContainerClosePacket closeHandledScreenC2SPacket2 = new ServerboundContainerClosePacket(i4);
                clientPlayNetworkHandler4.send(closeHandledScreenC2SPacket2);
                ClientPacketListener clientPlayNetworkHandler5 = mc.player.connection;
                ServerboundPlayerInputPacket playerInputC2SPacket2 = new ServerboundPlayerInputPacket(playerInput2);
                clientPlayNetworkHandler5.send(playerInputC2SPacket2);
                mc.player.setSprinting(true);
                ClientPacketListener clientPlayNetworkHandler6 = mc.player.connection;
                LocalPlayer clientPlayerEntity2 = mc.player;
                Action mode2 = Action.START_SPRINTING;
                ServerboundPlayerCommandPacket clientCommandC2SPacket2 = new ServerboundPlayerCommandPacket(clientPlayerEntity2, mode2);
                clientPlayNetworkHandler6.send(clientCommandC2SPacket2);
            }
        } else if (!flag2) {
            if (playerInput2.jump()) {
                ClientPacketListener clientPlayNetworkHandler7 = mc.player.connection;
                Input playerInput4 = Input.EMPTY;
                ServerboundPlayerInputPacket playerInputC2SPacket3 = new ServerboundPlayerInputPacket(playerInput4);
                clientPlayNetworkHandler7.send(playerInputC2SPacket3);
                ContainerInput slotActionType3 = ContainerInput.SWAP;
                clickSlot(i, i2, slotActionType3);
                ClientPacketListener clientPlayNetworkHandler8 = mc.player.connection;
                int i5 = mc.player.containerMenu.containerId;
                ServerboundContainerClosePacket closeHandledScreenC2SPacket3 = new ServerboundContainerClosePacket(i5);
                clientPlayNetworkHandler8.send(closeHandledScreenC2SPacket3);
                ClientPacketListener clientPlayNetworkHandler9 = mc.player.connection;
                ServerboundPlayerInputPacket playerInputC2SPacket4 = new ServerboundPlayerInputPacket(playerInput2);
                clientPlayNetworkHandler9.send(playerInputC2SPacket4);
            } else {
                ContainerInput slotActionType4 = ContainerInput.SWAP;
                clickSlot(i, i2, slotActionType4);
                ClientPacketListener clientPlayNetworkHandler10 = mc.player.connection;
                int i6 = mc.player.containerMenu.containerId;
                ServerboundContainerClosePacket closeHandledScreenC2SPacket4 = new ServerboundContainerClosePacket(i6);
                clientPlayNetworkHandler10.send(closeHandledScreenC2SPacket4);
            }
        } else {
            ClientPacketListener clientPlayNetworkHandler11 = mc.player.connection;
            Input playerInput5 = Input.EMPTY;
            ServerboundPlayerInputPacket playerInputC2SPacket5 = new ServerboundPlayerInputPacket(playerInput5);
            clientPlayNetworkHandler11.send(playerInputC2SPacket5);
            ContainerInput slotActionType5 = ContainerInput.SWAP;
            clickSlot(i, i2, slotActionType5);
            ClientPacketListener clientPlayNetworkHandler12 = mc.player.connection;
            int i7 = mc.player.containerMenu.containerId;
            ServerboundContainerClosePacket closeHandledScreenC2SPacket5 = new ServerboundContainerClosePacket(i7);
            clientPlayNetworkHandler12.send(closeHandledScreenC2SPacket5);
            ClientPacketListener clientPlayNetworkHandler13 = mc.player.connection;
            ServerboundPlayerInputPacket playerInputC2SPacket6 = new ServerboundPlayerInputPacket(playerInput2);
            clientPlayNetworkHandler13.send(playerInputC2SPacket6);
        }
    }

    public static void clickSwap(int i, int i2) {
        if (i != -1 && isReady()) {
            GuiWalk guiWalk = GuiWalk.getInstance();
            ThrowComponent throwComponent = ThrowComponent.getInstance();
            float f = getClickDelay();
            Runnable runnable = () -> {
                if (ServerManager.isServer("funsky") && !ProtocolUtil.isOlderThan("1.21.5") && ProtocolUtil.isOlderThan("26.2")) {
                    mc.player
                        .connection
                        .send(
                            new ServerboundContainerClickPacket(
                                mc.player.containerMenu.containerId,
                                mc.player.containerMenu.getStateId(),
                                (short)i,
                                (byte)i2,
                                ContainerInput.SWAP,
                                Int2ObjectMaps.emptyMap(),
                                HashedStack.EMPTY
                            )
                        );
                } else {
                    mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, i, i2, ContainerInput.SWAP, mc.player);
                }

                if (ServerManager.isServer("lony") || ServerManager.isDonut()) {
                    GuiMoveComponent.sendFakeClick();
                }
            };
            if (!guiWalk.isBypassActive() || !throwComponent.queueSwap(i, i2)) {
                if (!guiWalk.getBypass().getValue() && !isMovementActive()) {
                    runnable.run();
                    mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.containerMenu.containerId));
                } else {
                    GuiMoveComponent.scheduleAction(runnable, f, f);
                }
            }
        }
    }

    public static void clickQuickMove(int i) {
        if (i != -1 && isReady()) {
            float f = getClickDelay();
            Runnable runnable = () -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, i, 1, ContainerInput.THROW, mc.player);
            if (!GuiWalk.getInstance().getBypass().getValue() && !isMovementActive()) {
                runnable.run();
                mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.containerMenu.containerId));
            } else {
                GuiMoveComponent.scheduleAction(runnable, f, f);
            }
        }
    }

    private static float getClickDelay() {
        if (!ServerManager.isServer("funtime")) {
            if (ServerManager.isLocalProxy()) {
                return 0.9F;
            } else {
                return ServerManager.isServer("funsky") ? 1.0F : 2.0F;
            }
        } else {
            return 0.9F;
        }
    }

    public static boolean isMovementActive() {
        if (!mc.player.isSprinting()) {
            if (!MoveUtil.isMoving()) {
                return mc.player.input != null ? mc.player.input.keyPresses.jump() : false;
            } else {
                return true;
            }
        } else {
            return true;
        }
    }

    public static int toHotbarIndex(int i) {
        if (i < 45) {
            if (i >= 36) {
                int i2 = i & -2;
                int i3 = i2 ^ 391882119;
                int i4 = i3 * i3;
                int i5 = (2 - i4) * i4;
                int i6 = (2 - i5) * i5;
                int i7 = (2 - i6) * i6;
                int i8 = (2 - i7) * i7;
                int i9 = 2 - i8;
                int i10 = i8 * i9;
                if (i != -1 && isReady()) {
                    if (mc.player.containerMenu == null || mc.player.containerMenu.containerId == 0) {
                        int i11 = i + -36;
                        int i12 = i2 ^ 1773036241;
                        int i13 = i12 * i12;
                        int i14 = (2 - i13) * i13;
                        int i15 = (2 - i14) * i14;
                        int i16 = (2 - i15) * i15;
                        int i17 = (2 - i16) * i16;
                        int i18 = 2 - i17;
                        return i17 * i11 * i18;
                    }

                    int i19 = mc.player.containerMenu.slots.size();
                    int i20 = i19 + -36;
                    int i21 = i19 & -2 ^ 495700111;
                    int i22 = i21 * i21;
                    int i23 = (2 - i22) * i22;
                    int i24 = (2 - i23) * i23;
                    int i25 = (2 - i24) * i24;
                    int i26 = (2 - i25) * i25;
                    int i27 = 2 - i26;
                    int i28 = i26 * i20 * i27;
                    if (i >= i28) {
                        int i29 = (i - i28) * i10;
                        if (i29 >= 0 && i29 < 9) {
                            return i29;
                        }
                    }
                }
            } else {
                int i30 = i & -2 ^ 391882119;
                int i31 = i30 * i30;
                int i32 = (2 - i31) * i31;
                int i33 = (2 - i32) * i32;
                int i34 = (2 - i33) * i33;
                int i35 = (2 - i34) * i34;
                int i36 = 2 - i35;
                int i37 = i35 * i36;
                if (i != -1 && isReady() && mc.player.containerMenu != null && mc.player.containerMenu.containerId != 0) {
                    int i38 = mc.player.containerMenu.slots.size();
                    int i39 = i38 + -36;
                    int i40 = i38 & -2 ^ 495700111;
                    int i41 = i40 * i40;
                    int i42 = (2 - i41) * i41;
                    int i43 = (2 - i42) * i42;
                    int i44 = (2 - i43) * i43;
                    int i45 = (2 - i44) * i44;
                    int i46 = 2 - i45;
                    int i47 = i45 * i39 * i46;
                    if (i >= i47) {
                        int i48 = (i - i47) * i37;
                        if (i48 >= 0 && i48 < 9) {
                            return i48;
                        }
                    }
                }
            }
        } else {
            int i49;
            if (i >= 36) {
                int i50 = i & -2 ^ 391882119;
                int i51 = i50 * i50;
                int i52 = (2 - i51) * i51;
                int i53 = (2 - i52) * i52;
                int i54 = (2 - i53) * i53;
                int i55 = (2 - i54) * i54;
                int i56 = 2 - i55;
                int i57 = i55 * i56;
                if (i == -1 || !isReady() || mc.player.containerMenu == null || mc.player.containerMenu.containerId == 0) {
                    return -1;
                }

                int i58 = mc.player.containerMenu.slots.size();
                int i59 = i58 + -36;
                int i60 = i58 & -2 ^ 495700111;
                int i61 = i60 * i60;
                int i62 = (2 - i61) * i61;
                int i63 = (2 - i62) * i62;
                int i64 = (2 - i63) * i63;
                int i65 = (2 - i64) * i64;
                int i66 = 2 - i65;
                int i67 = i65 * i59 * i66;
                if (i < i67) {
                    return -1;
                }

                i49 = (i - i67) * i57;
                if (i49 < 0) {
                    return -1;
                }
            } else {
                int i68 = i & -2 ^ 391882119;
                int i69 = i68 * i68;
                int i70 = (2 - i69) * i69;
                int i71 = (2 - i70) * i70;
                int i72 = (2 - i71) * i71;
                int i73 = (2 - i72) * i72;
                int i74 = 2 - i73;
                int i75 = i73 * i74;
                if (i == -1 || !isReady() || mc.player.containerMenu == null || mc.player.containerMenu.containerId == 0) {
                    return -1;
                }

                int i76 = mc.player.containerMenu.slots.size();
                int i77 = i76 + -36;
                int i78 = i76 & -2 ^ 495700111;
                int i79 = i78 * i78;
                int i80 = (2 - i79) * i79;
                int i81 = (2 - i80) * i80;
                int i82 = (2 - i81) * i81;
                int i83 = (2 - i82) * i82;
                int i84 = 2 - i83;
                int i85 = i83 * i77 * i84;
                if (i < i85) {
                    return -1;
                }

                i49 = (i - i85) * i75;
                if (i49 < 0) {
                    return -1;
                }
            }

            if (i49 < 9) {
                return i49;
            }
        }

        return -1;
    }

    public static Slot findSlotReverse(Item item) {
        if (isReady() && item != null) {
            NonNullList defaultedList = mc.player.containerMenu.slots;

            for (int i = defaultedList.size() - 1; i >= 0; i--) {
                Slot slot = (Slot)defaultedList.get(i);
                ItemStack itemStack = slot.getItem();
                if (!itemStack.isEmpty() && itemStack.is(item)) {
                    return slot;
                }
            }
        }

        return null;
    }

    public static Slot findHotbarSlot(Item item) {
        if (isReady() && item != null) {
            Inventory playerInventory = mc.player.getInventory();
            return mc.player
                .containerMenu
                .slots
                .stream()
                .filter(slot2 -> slot2.container == playerInventory)
                .filter(slot3 -> Inventory.isHotbarSlot(slot3.getContainerSlot()))
                .filter(Slot::hasItem)
                .filter(slot4 -> slot4.getItem().is(item))
                .max(Comparator.comparingInt(Slot::getContainerSlot))
                .orElse(null);
        } else {
            return null;
        }
    }

    public static Slot findHotbarSlotWithComponent(Item item, String string) {
        if (isReady() && item != null && string != null) {
            Inventory playerInventory = mc.player.getInventory();
            return mc.player
                .containerMenu
                .slots
                .stream()
                .filter(slot2 -> slot2.container == playerInventory)
                .filter(slot3 -> Inventory.isHotbarSlot(slot3.getContainerSlot()))
                .filter(Slot::hasItem)
                .filter(slot4 -> slot4.getItem().is(item))
                .filter(slot5 -> slot5.getItem().getComponents().toString().contains(string))
                .max(Comparator.comparingInt(Slot::getContainerSlot))
                .orElse(null);
        } else {
            return null;
        }
    }

    public static Slot findSwordInHotbar() {
        return Stream.of(
                Items.NETHERITE_CHESTPLATE,
                Items.DIAMOND_CHESTPLATE,
                Items.IRON_CHESTPLATE,
                Items.CHAINMAIL_CHESTPLATE,
                Items.GOLDEN_CHESTPLATE,
                Items.LEATHER_CHESTPLATE
            )
            .map(InventoryUtil::findHotbarSlot)
            .filter(Objects::nonNull)
            .findFirst()
            .orElse(null);
    }

    public static Slot findUsableElytra() {
        return Stream.of(Items.ELYTRA)
            .map(InventoryUtil::findHotbarSlot)
            .filter(slot2 -> slot2 != null && slot2.getItem().getDamageValue() < slot2.getItem().getMaxDamage())
            .findFirst()
            .orElse(null);
    }

    public static Slot findMainInventorySlot(Item item) {
        if (isReady() && item != null) {
            ArrayList<Slot> slots2 = new ArrayList<>();

            for (Slot slot2 : mc.player.containerMenu.slots) {
                int i = slot2.index;
                if (i >= 9 && i <= 44) {
                    slots2.add(slot2);
                }
            }

            Collections.reverse(slots2);
            return slots2.stream().filter(slot3 -> !slot3.getItem().isEmpty() && slot3.getItem().is(item)).findFirst().orElse(null);
        } else {
            return null;
        }
    }

    public static Slot findSlotByStack(ItemStack itemStack) {
        if (isReady() && itemStack != null) {
            ArrayList<Slot> slots2 = new ArrayList<>(mc.player.containerMenu.slots);
            Collections.reverse(slots2);
            return slots2.stream().filter(slot2 -> ItemStack.isSameItemSameComponents(slot2.getItem(), itemStack)).findFirst().orElse(null);
        } else {
            return null;
        }
    }

    public static Slot findSlotByCustomData(String string, String string2) {
        if (isReady() && string != null && string2 != null) {
            ArrayList<Slot> slots2 = new ArrayList<>(mc.player.containerMenu.slots);
            Collections.reverse(slots2);
            return slots2.stream().filter(slot2 -> !slot2.getItem().isEmpty()).filter(slot3 -> {
                CustomData nbtComponent = slot3.getItem().get(DataComponents.CUSTOM_DATA);
                if (nbtComponent == null) {
                    return false;
                }

                CompoundTag nbtCompound = nbtComponent.copyTag();
                return nbtCompound.contains(string) && nbtCompound.toString().contains(string2);
            }).findFirst().orElse(null);
        } else {
            return null;
        }
    }

    public static CompoundTag getCustomData(ItemStack itemStack) {
        if (itemStack != null && !itemStack.isEmpty()) {
            CustomData nbtComponent = itemStack.get(DataComponents.CUSTOM_DATA);
            return nbtComponent == null ? null : nbtComponent.copyTag();
        } else {
            return null;
        }
    }

    public static Slot findSlotByName(String string) {
        return isReady() && string != null
            ? mc.player
                .containerMenu
                .slots
                .stream()
                .filter(slot2 -> !slot2.getItem().isEmpty())
                .filter(slot3 -> slot3.getItem().getHoverName().getString().toLowerCase().contains(string.toLowerCase()))
                .findFirst()
                .orElse(null)
            : null;
    }

    public static Slot findSlot(Item item) {
        return isReady() && item != null
            ? mc.player
                .containerMenu
                .slots
                .stream()
                .filter(slot2 -> !slot2.getItem().isEmpty())
                .filter(slot3 -> slot3.getItem().is(item))
                .findFirst()
                .orElse(null)
            : null;
    }

    public static Slot findSlotMatching(Predicate<ItemStack> predicate) {
        if (isReady() && predicate != null) {
            NonNullList defaultedList = mc.player.containerMenu.slots;

            for (int i = defaultedList.size() - 1; i >= 0; i--) {
                Slot slot = (Slot)defaultedList.get(i);
                ItemStack itemStack = slot.getItem();
                if (!itemStack.isEmpty() && predicate.test(itemStack)) {
                    return slot;
                }
            }
        }

        return null;
    }

    public static int countMatching(Predicate<ItemStack> predicate) {
        if (isReady() && predicate != null) {
            Inventory playerInventory = mc.player.getInventory();
            int i = playerInventory.getContainerSize();
            int i2 = 0;

            for (int i3 = 0; i3 < i; i3++) {
                ItemStack itemStack = playerInventory.getItem(i3);
                if (!itemStack.isEmpty() && predicate.test(itemStack)) {
                    i2 += itemStack.getCount();
                }
            }

            return i2;
        } else {
            return 0;
        }
    }

    public static InventoryUtil.BundleSlot findInBundle(Predicate<ItemStack> predicate) {
        if (isReady() && predicate != null) {
            for (int i = 0; i < 36; i++) {
                ItemStack itemStack = mc.player.getInventory().getItem(i);
                if (!itemStack.isEmpty() && itemStack.getItem() instanceof BundleItem) {
                    BundleContents bundleContentsComponent = itemStack.get(DataComponents.BUNDLE_CONTENTS);
                    if (bundleContentsComponent != null) {
                        int i2 = 0;

                        for (ItemStackTemplate template : bundleContentsComponent.items()) {
                            ItemStack itemStack2 = template.create();
                            if (!itemStack2.isEmpty() && predicate.test(itemStack2)) {
                                return new InventoryUtil.BundleSlot(mc.player.containerMenu.getSlot(i < 9 ? i + 36 : i), i2);
                            }

                            i2++;
                        }
                    }
                }
            }
        }

        return null;
    }

    public static Slot findPotionSlot(MobEffect statusEffect) {
        return isReady() && statusEffect != null ? mc.player.containerMenu.slots.stream().filter(slot2 -> {
            ItemStack itemStack = slot2.getItem();
            if (!itemStack.isEmpty() && itemStack.is(Items.POTION)) {
                PotionContents potionContentsComponent = itemStack.get(DataComponents.POTION_CONTENTS);
                if (potionContentsComponent == null) {
                    return false;
                }

                for (MobEffectInstance statusEffectInstance : potionContentsComponent.getAllEffects()) {
                    if (statusEffectInstance.getEffect().value() == statusEffect) {
                        return true;
                    }
                }
            }

            return false;
        }).findFirst().orElse(null) : null;
    }

    public static Slot findPotionSlotByEntry(Holder<MobEffect> registryEntry) {
        return isReady() && registryEntry != null ? mc.player.containerMenu.slots.stream().filter(slot2 -> {
            ItemStack itemStack = slot2.getItem();
            if (!itemStack.isEmpty() && itemStack.is(Items.POTION)) {
                PotionContents potionContentsComponent = itemStack.get(DataComponents.POTION_CONTENTS);
                if (potionContentsComponent == null) {
                    return false;
                }

                for (MobEffectInstance statusEffectInstance : potionContentsComponent.getAllEffects()) {
                    if (statusEffectInstance.getEffect().equals(registryEntry)) {
                        return true;
                    }
                }
            }

            return false;
        }).findFirst().orElse(null) : null;
    }

    public static Slot findPlayerSlot(Item item) {
        if (isReady() && item != null) {
            int i = mc.player.containerMenu.slots.size() - 37;
            return mc.player
                .containerMenu
                .slots
                .stream()
                .filter(slot2 -> slot2.index >= i)
                .filter(slot3 -> !slot3.getItem().isEmpty() && slot3.getItem().is(item))
                .findFirst()
                .orElse(null);
        } else {
            return null;
        }
    }

    public static Slot findPlayerSlotByItemOrClass(Object object) {
        if (isReady() && object != null) {
            int i = mc.player.containerMenu.slots.size() - 37;
            return mc.player
                .containerMenu
                .slots
                .stream()
                .filter(slot2 -> slot2.index >= i)
                .filter(slot3 -> !slot3.getItem().isEmpty())
                .filter(slot4 -> {
                    if (object instanceof Class) {
                        return ((Class)object).isInstance(slot4.getItem().getItem());
                    } else {
                        return object instanceof Item ? slot4.getItem().is((Item)object) : false;
                    }
                })
                .findFirst()
                .orElse(null);
        } else {
            return null;
        }
    }

    public static Slot findPlayerSlotByClass(Class<? extends Item> clazz) {
        if (isReady() && clazz != null) {
            int i = mc.player.containerMenu.slots.size() - 37;
            return mc.player
                .containerMenu
                .slots
                .stream()
                .filter(slot2 -> slot2.index >= i)
                .filter(slot3 -> !slot3.getItem().isEmpty() && clazz.isInstance(slot3.getItem().getItem()))
                .findFirst()
                .orElse(null);
        } else {
            return null;
        }
    }

    public static Slot findPlayerSlotFromInventory(Object object) {
        if (isReady() && object != null) {
            int i = mc.player.containerMenu.slots.size() - 36;
            return mc.player
                .containerMenu
                .slots
                .stream()
                .filter(slot2 -> slot2.index >= i)
                .filter(slot3 -> !slot3.getItem().isEmpty())
                .filter(slot4 -> {
                    if (object instanceof Class) {
                        return ((Class)object).isInstance(slot4.getItem().getItem());
                    } else {
                        return object instanceof Item ? slot4.getItem().is((Item)object) : false;
                    }
                })
                .findFirst()
                .orElse(null);
        } else {
            return null;
        }
    }

    public static Slot findPlayerSlotByString(String string) {
        if (isReady() && string != null) {
            int i = mc.player.containerMenu.slots.size() - 37;
            return mc.player
                .containerMenu
                .slots
                .stream()
                .filter(slot2 -> slot2.index >= i)
                .filter(slot3 -> slot3.getItem().toString().contains(string))
                .findFirst()
                .orElse(null);
        } else {
            return null;
        }
    }

    public static Slot findPlayerSlotAny(List<Item> items) {
        if (isReady() && items != null) {
            int i = mc.player.containerMenu.slots.size() - 37;
            return mc.player
                .containerMenu
                .slots
                .stream()
                .filter(slot2 -> slot2.index >= i)
                .filter(slot3 -> items.contains(slot3.getItem().getItem()))
                .findFirst()
                .orElse(null);
        } else {
            return null;
        }
    }

    public static int countItem(Item item) {
        return isReady() && item != null
            ? IntStream.range(0, mc.player.getInventory().getContainerSize())
                .filter(i -> mc.player.getInventory().getItem(i).is(item))
                .map(i2 -> mc.player.getInventory().getItem(i2).getCount())
                .sum()
            : 0;
    }

    public static int countByCustomData(String string, String string2) {
        if (isReady() && string != null && string2 != null) {
            Inventory playerInventory = mc.player.getInventory();
            int i = playerInventory.getContainerSize();
            int i2 = 0;

            for (int i3 = 0; i3 < i; i3++) {
                ItemStack itemStack = playerInventory.getItem(i3);
                if (!itemStack.isEmpty()) {
                    CustomData nbtComponent = itemStack.get(DataComponents.CUSTOM_DATA);
                    if (nbtComponent != null) {
                        CompoundTag nbtCompound = nbtComponent.copyTag();
                        if (nbtCompound.contains(string) && nbtCompound.toString().contains(string2)) {
                            i2 += itemStack.getCount();
                        }
                    }
                }
            }

            return i2;
        } else {
            return 0;
        }
    }

    public static Slot findBestFood() {
        return !isReady() ? null : mc.player.containerMenu.slots.stream().filter(slot2 -> !slot2.getItem().isEmpty()).filter(slot3 -> {
            FoodProperties foodComponent = slot3.getItem().get(DataComponents.FOOD);
            return foodComponent != null && !foodComponent.canAlwaysEat();
        }).max(Comparator.comparingDouble(slot4 -> {
            FoodProperties foodComponent2 = slot4.getItem().get(DataComponents.FOOD);
            return foodComponent2 != null ? foodComponent2.saturation() : 0.0;
        })).orElse(null);
    }

    public static Slot findSlotAny(List<Item> items) {
        return isReady() && items != null
            ? mc.player.containerMenu.slots.stream().filter(slot2 -> items.contains(slot2.getItem().getItem())).findFirst().orElse(null)
            : null;
    }

    public static Slot findPotion(MobEffect statusEffect) {
        return findPotionSlot(statusEffect);
    }

    public static int countInContainer(Item item) {
        return isReady() && item != null
            ? mc.player
                .containerMenu
                .slots
                .stream()
                .filter(slot2 -> !slot2.getItem().isEmpty() && slot2.getItem().is(item))
                .mapToInt(slot3 -> slot3.getItem().getCount())
                .sum()
            : 0;
    }

    public static int countByClass(Class<? extends Item> clazz) {
        return isReady() && clazz != null
            ? mc.player
                .containerMenu
                .slots
                .stream()
                .filter(slot2 -> !slot2.getItem().isEmpty() && clazz.isInstance(slot2.getItem().getItem()))
                .mapToInt(slot3 -> slot3.getItem().getCount())
                .sum()
            : 0;
    }

    public static int findHotbarIndex(Item item) {
        return isReady() && item != null ? IntStream.range(0, 9).filter(i -> mc.player.getInventory().getItem(i).is(item)).findFirst().orElse(-1) : -1;
    }

    public static Slot findAxe() {
        return !isReady()
            ? null
            : mc.player.containerMenu.slots.stream().filter(slot2 -> slot2.getItem().is(ItemTags.AXES)).findFirst().orElse(null);
    }

    public static double getAttributeValue(ItemStack itemStack, Holder<Attribute> registryEntry) {
        long l;
        if (itemStack != null) {
            if (itemStack.isEmpty()) {
                return 0.0;
            }

            DataComponentType<ItemAttributeModifiers> componentType = DataComponents.ATTRIBUTE_MODIFIERS;
            ItemAttributeModifiers attributeModifiersComponent = itemStack.get(componentType);
            if (attributeModifiersComponent == null) {
                return 0.0;
            }

            Iterator iterator2 = attributeModifiersComponent.modifiers().iterator();
            if (!iterator2.hasNext()) {
                return 0.0;
            }

            l = 0L;

            do {
                Entry entry = (Entry)iterator2.next();
                EquipmentSlotGroup attributeModifierSlot = entry.slot();
                EquipmentSlot equipmentSlot = EquipmentSlot.OFFHAND;
                if (attributeModifierSlot.test(equipmentSlot) && entry.attribute().is(registryEntry)) {
                    double d = entry.modifier().amount();
                    l = Double.doubleToRawLongBits(ExactMath.add(Double.longBitsToDouble(l), d));
                }
            } while (iterator2.hasNext());
        } else {
            l = 0L;
        }

        return Double.longBitsToDouble(l);
    }

    public static double getAttackDamage(ItemStack itemStack) {
        Holder registryEntry = Attributes.ATTACK_DAMAGE;
        return getAttributeValue(itemStack, registryEntry);
    }

    public static Slot findBestDamageWeapon() {
        if (isReady()) {
            Stream<Slot> stream2 = getPlayerSlots().stream();
            Predicate<Slot> predicate = slot2 -> slot2.getItem().is(Items.PLAYER_HEAD) || slot2.getItem().is(Items.TOTEM_OF_UNDYING);
            Stream<Slot> stream3 = stream2.filter(predicate);
            Predicate<Slot> predicate2 = slot3 -> getAttackDamage(slot3.getItem()) > 0.0;
            Stream<Slot> stream4 = stream3.filter(predicate2);
            Comparator<Slot> comparator = Comparator.comparingDouble(slot4 -> getAttackDamage(slot4.getItem()));
            return stream4.max(comparator).orElse(null);
        } else {
            return null;
        }
    }

    public static int findItemIndex(Item item, boolean flag) {
        if (isReady() && item != null) {
            int i = flag ? 0 : 9;
            int i2 = flag ? 9 : 36;
            int i3 = -1;

            for (int i4 = i; i4 < i2 && i4 < mc.player.getInventory().getContainerSize(); i4++) {
                if (mc.player.getInventory().getItem(i4).is(item)) {
                    i3 = i4;
                }
            }

            return i3;
        } else {
            return -1;
        }
    }

    public static int findItemSlotId(Item item, boolean flag, boolean flag2) {
        if (isReady() && item != null) {
            Inventory playerInventory = mc.player.getInventory();
            int i = -1;

            for (int i2 = 0; i2 < 36; i2++) {
                ItemStack itemStack = playerInventory.getItem(i2);
                if (!itemStack.isEmpty() && itemStack.is(item)) {
                    if (!flag) {
                        return toContainerSlot(i2);
                    }

                    if (!itemStack.hasFoil()) {
                        return toContainerSlot(i2);
                    }

                    if (i == -1) {
                        i = toContainerSlot(i2);
                    }
                }
            }

            return flag2 ? i : -1;
        } else {
            return -1;
        }
    }

    public static void clickSlot(Slot slot, int i, ContainerInput slotActionType) {
        if (slot != null) {
            clickSlot(slot.index, i, slotActionType);
        }
    }

    public static void clickSlot(int i, int i2, ContainerInput slotActionType) {
        if (isReady()) {
            clickSlot(mc.player.containerMenu.containerId, i, i2, slotActionType);
        }
    }

    public static void clickSlot(int i, int i2, int i3, ContainerInput slotActionType) {
        if (isReady() && mc.gameMode != null) {
            mc.gameMode.handleContainerInput(i, i2, i3, slotActionType, mc.player);
        }
    }

    public static long countEmptyHotbarSlots() {
        return getHotbarSlots().stream().filter(slot2 -> slot2.getItem().isEmpty()).count();
    }

    public static List<Slot> getHotbarSlots() {
        if (!isReady()) {
            return List.of();
        }

        NonNullList<Slot> defaultedList = mc.player.containerMenu.slots;
        ArrayList<Slot> slots2 = new ArrayList<>();

        for (Slot slot : defaultedList) {
            if (slot.index > defaultedList.size() - 10) {
                slots2.add(slot);
            }
        }

        return slots2;
    }

    public static List<Slot> getContainerSlots() {
        if (!isReady()) {
            return List.of();
        }

        ArrayList arrayList = new ArrayList();

        for (int i = 0; i < mc.player.containerMenu.slots.size() - 36; i++) {
            arrayList.add(mc.player.containerMenu.getSlot(i));
        }

        return arrayList;
    }

    public static List<Slot> getPlayerSlots() {
        if (!isReady()) {
            return List.of();
        }

        ArrayList arrayList = new ArrayList();
        int i = mc.player.containerMenu.slots.size();

        for (int i2 = i - 37; i2 < i; i2++) {
            arrayList.add(mc.player.containerMenu.getSlot(i2));
        }

        return arrayList;
    }

    public static void clickSlotLocal(int i, int i2, ContainerInput slotActionType) {
        AbstractContainerMenu screenHandler = mc.player.containerMenu;
        LocalPlayer clientPlayerEntity = mc.player;
        screenHandler.clicked(i, i2, slotActionType, clientPlayerEntity);
        int i3 = screenHandler.containerId;
        ItemStack itemStack = screenHandler.getCarried().copy();
        sendClickPacketInternal(i3, i, i2, slotActionType, itemStack);
    }

    public static void sendRandomClick() {
        AbstractContainerMenu screenHandler = mc.player.containerMenu;
        DefaultedRegistry<Item> defaultedRegistry = BuiltInRegistries.ITEM;
        float f = (float)ThreadLocalRandom.current().nextDouble(0.0, 101.0);
        boolean flag;
        if (!Float.isNaN(f)) {
            flag = Float.isNaN(f);
        } else {
            flag = true;
        }

        boolean flag2 = !(f > 2.1474835E9F);
        int i = !Float.isNaN(f) && !(f >= 2.1474836E9F) && f >= -2.1474836E9F ? (int)f : Integer.MIN_VALUE;
        int i2 = flag2 ? i : Integer.MAX_VALUE;
        int i3 = flag ? 0 : i2;
        ItemStack itemStack = defaultedRegistry.byId(i3).getDefaultInstance();
        Stream<Slot> stream2 = screenHandler.slots.stream();
        Predicate<Slot> predicate = slot2 -> !slot2.getItem().isEmpty();
        Stream<Slot> stream3 = stream2.filter(predicate);
        Function<Slot, Integer> function = slot3 -> slot3.index;
        Optional<Integer> optionalInteger = stream3.map(function).findFirst();
        Integer integer = 0;
        int i4 = optionalInteger.orElse(integer);
        int i5 = screenHandler.containerId;
        ContainerInput slotActionType = ContainerInput.PICKUP_ALL;
        sendClickPacketInternal(i5, i4, 0, slotActionType, itemStack);
    }

    public static void moveToHotbar(Slot slot, int i, boolean flag) {
        if (slot != null && slot.index != i && slot.index != -1) {
            int i2 = slot.index;
            int i3 = mc.player.containerMenu.slots.size() - 10;
            boolean flag2 = i2 >= i3 && i3 == 36;
            Runnable runnable = flag2 ? () -> clickSlotLocal(i, i2 - i3, ContainerInput.SWAP) : () -> {
                clickSlotLocal(i2, 8, ContainerInput.SWAP);
                clickSlotLocal(i, 8, ContainerInput.SWAP);
                clickSlotLocal(i2, 8, ContainerInput.SWAP);
            };
            if (flag) {
                MovementPauseComponent.queue(runnable);
            } else {
                runnable.run();
            }
        }
    }

    public static void sendClickPacket(int i, int i2, int i3, ContainerInput slotActionType, ItemStack itemStack) {
        sendClickPacketInternal(i, i2, i3, slotActionType, itemStack);
    }

    private static void sendClickPacketInternal(int i, int i2, int i3, ContainerInput slotActionType, ItemStack itemStack) {
        HashedStack itemStackHash = HashedStack.create(itemStack, mc.getConnection().decoratedHashOpsGenenerator());
        mc.getConnection()
            .send(new ServerboundContainerClickPacket(i, 0, Shorts.checkedCast(i2), SignedBytes.checkedCast(i3), slotActionType, Int2ObjectMaps.emptyMap(), itemStackHash));
    }

    public static boolean isReady() {
        return mc.player != null && mc.player.containerMenu != null && mc.player.getInventory() != null;
    }

    public static int getSelectedSlot() {
        return ((PlayerInventoryAccessor)mc.player.getInventory()).daamky$getSelectedSlot();
    }

    public static boolean withHotbarSlot(int i, BooleanSupplier booleanSupplier) {
        if (i >= 0 && i <= 8 && booleanSupplier != null && isReady()) {
            int i2 = getSelectedSlot();
            if (i2 == i) {
                return booleanSupplier.getAsBoolean();
            }

            mc.player.connection.send(new ServerboundSetCarriedItemPacket(i));

            try {
                return booleanSupplier.getAsBoolean();
            } finally {
                mc.player.connection.send(new ServerboundSetCarriedItemPacket(i2));
            }
        } else {
            return false;
        }
    }

    public static void setSelectedSlot(int i) {
        if (i >= 0 && i <= 8 && mc.gameMode != null) {
            ((PlayerInventoryAccessor)mc.player.getInventory()).daamky$setSelectedSlot(i);
            ((ClientPlayerInteractionManagerAccessor)mc.gameMode).daamky$invokeSyncSelectedSlot();
        }
    }

    private static int toContainerSlot(int i) {
        return i >= 0 && i < 9 ? i + 36 : i;
    }

    private static boolean isOnCooldown(Item item) {
        if (isReady() && item != null) {
            for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
                ItemStack itemStack = mc.player.getInventory().getItem(i);
                if (!itemStack.isEmpty() && itemStack.is(item) && mc.player.getCooldowns().isOnCooldown(itemStack)) {
                    return true;
                }
            }
        }

        return false;
    }

    public record BundleSlot(Slot bundleSlot, int indexInBundle) {
    }
}

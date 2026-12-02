package klodovka.daamky.client.feature.impl.player;

import java.lang.reflect.Array;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import klodovka.daamky.api.mixin.accessor.LivingEntityAccessor;
import klodovka.daamky.api.mixin.client.MinecraftClientAccessor;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.GroupSetting;
import klodovka.daamky.client.setting.MultiSetting;

@FeatureInfo(
    name = "NoDelay",
    description = "feature.impl.player.nodelay",
    displayName = "feature.impl.player.nodelay",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_TWEAKS
)
public final class NoDelay extends Feature {
    private final MultiSetting delayRemovals = new MultiSetting(
        "nodelay.delayremovals", BooleanSetting.of("jumps", false), BooleanSetting.of("right_click", false), BooleanSetting.of("fast_exp", false)
    );
    private final GroupSetting onlyWithGlass = new GroupSetting("nodelay.onlywithglass", false)
        .setVisibleWhen(() -> this.delayRemovals.getOption("right_click").getValue());
    private final BooleanSetting jumpBypass = new BooleanSetting("nodelay.jumpBypass", false).setVisibleWhen(() -> this.delayRemovals.getOption("jumps").getValue());
    private final MultiSetting stopper = new MultiSetting(
            "nodelay.stopper", BooleanSetting.of("inPvP", false), BooleanSetting.of("checkCooldown", false), BooleanSetting.of("gearRepaired", false)
        )
        .setVisibleWhen(() -> this.delayRemovals.getOption("fast_exp").getValue());

    public static NoDelay getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(NoDelay.class);
    }

    public boolean isJumpDelayRemoved() {
        return this.isEnabled() && this.delayRemovals.getOption("jumps").getValue();
    }

    @EventHandler
    public void onInput(MoveInputEvent moveInputEvent) {
        boolean flag = ServerManager.isServer("donut");
        MultiSetting multiSetting = this.delayRemovals;
        if (flag) {
            boolean flag2 = multiSetting.getOption("jumps").getValue();
            BooleanSetting booleanSetting = this.jumpBypass;
            if (flag2 && booleanSetting.getValue() && mc.player.input.keyPresses.jump()) {
                LocalPlayer clientPlayerEntity = mc.player;
                EquipmentSlot equipmentSlot = EquipmentSlot.CHEST;
                Item item = clientPlayerEntity.getItemBySlot(equipmentSlot).getItem();
                Item item2 = Items.ELYTRA;
                if (item != item2 && !mc.player.getAbilities().mayfly && !mc.player.isInWater() && !mc.player.isInLava() && !mc.player.onClimbable()) {
                    int i = ~mc.player.tickCount & 1;
                    if (i == 0) {
                        moveInputEvent.setJump(false);
                        return;
                    }

                    moveInputEvent.setJump(true);
                    return;
                }
            }
        } else if (this.shouldRemoveJumpDelay() && moveInputEvent.isJump() && !mc.player.onGround()) {
            moveInputEvent.setJump(false);
            return;
        }
    }

    private boolean shouldRemoveJumpDelay() {
        boolean flag = this.delayRemovals.getOption("jumps").getValue();
        BooleanSetting booleanSetting = this.jumpBypass;
        if (flag) {
            if (booleanSetting.getValue()) {
                LocalPlayer clientPlayerEntity = mc.player;
                EquipmentSlot equipmentSlot = EquipmentSlot.CHEST;
                Item item = clientPlayerEntity.getItemBySlot(equipmentSlot).getItem();
                Item item2 = Items.ELYTRA;
                if (item != item2) {
                    if (!mc.player.getAbilities().mayfly) {
                        if (!mc.player.isInWater()) {
                            if (!mc.player.isInLava()) {
                                if (!mc.player.onClimbable()) {
                                    return !mc.player.isInPowderSnow ? !mc.player.isPassenger() : false;
                                } else {
                                    return false;
                                }
                            } else {
                                return false;
                            }
                        } else {
                            return false;
                        }
                    } else {
                        return false;
                    }
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        MultiSetting multiSetting = this.delayRemovals;
        if (multiSetting.getOption("jumps").getValue() && (ServerManager.isServer("donut") || !this.shouldRemoveJumpDelay())) {
            ((LivingEntityAccessor)mc.player).daamky$setJumpingCooldown(0);
        }

        ItemStack itemStack = mc.player.getMainHandItem();
        ItemStack itemStack2 = mc.player.getOffhandItem();
        Item item = Items.EXPERIENCE_BOTTLE;
        byte b;
        if (itemStack.is(item)) {
            if (InteractionHand.MAIN_HAND == null) {
                b = 0;
            } else {
                b = 1;
            }
        } else {
            Item item2 = Items.EXPERIENCE_BOTTLE;
            if (itemStack2.is(item2)) {
                if (InteractionHand.OFF_HAND == null) {
                    b = 0;
                } else {
                    b = 1;
                }
            } else {
                b = 0;
            }
        }

        boolean flag;
        if (mc.hitResult instanceof BlockHitResult blockHitResult) {
            ClientLevel clientWorld = mc.level;
            BlockPos blockPos = blockHitResult.getBlockPos();
            FluidState fluidState = clientWorld.getFluidState(blockPos);
            FlowingFluid flowableFluid = Fluids.WATER;
            flag = fluidState.is(flowableFluid);
        } else {
            flag = false;
        }

        ItemStack itemStack3 = mc.player.getMainHandItem();
        Item item3 = Items.GLASS_BOTTLE;
        boolean flag2;
        if (!itemStack3.is(item3)) {
            ItemStack itemStack4 = mc.player.getOffhandItem();
            Item item4 = Items.GLASS_BOTTLE;
            flag2 = itemStack4.is(item4);
        } else {
            flag2 = true;
        }

        boolean flag3 = multiSetting.getOption("right_click").getValue();
        GroupSetting groupSetting = this.onlyWithGlass;
        if (flag3 && (0 | b) == 0) {
            if (groupSetting.getValue() && !(flag & flag2)) {
                return;
            }

            ((MinecraftClientAccessor)mc).daamky$setItemUseCooldown(0);
        }

        InteractionHand hand = this.getUsingHand();
        if (hand != null) {
            MultiPlayerGameMode clientPlayerInteractionManager = mc.gameMode;
            LocalPlayer clientPlayerEntity = mc.player;
            clientPlayerInteractionManager.useItem(clientPlayerEntity, hand);
        }
    }

    private InteractionHand getUsingHand() {
        if (mc.player != null) {
            if (mc.options.keyUse.isDown()) {
                Boolean flag = Boolean.TRUE;
                Object object = this.delayRemovals.getOption("fast_exp").getValue();
                if (flag.equals(object)) {
                    ItemStack itemStack = mc.player.getMainHandItem();
                    ItemStack itemStack2 = mc.player.getOffhandItem();
                    Item item = Items.EXPERIENCE_BOTTLE;
                    InteractionHand hand;
                    MultiSetting multiSetting;
                    if (itemStack.is(item)) {
                        InteractionHand hand2 = InteractionHand.MAIN_HAND;
                        MultiSetting multiSetting2 = this.stopper;
                        if (hand2 == null) {
                            return null;
                        }

                        hand = hand2;
                        multiSetting = multiSetting2;
                    } else {
                        Item item2 = Items.EXPERIENCE_BOTTLE;
                        if (!itemStack2.is(item2)) {
                            return null;
                        }

                        InteractionHand hand3 = InteractionHand.OFF_HAND;
                        MultiSetting multiSetting3 = this.stopper;
                        if (hand3 == null) {
                            return null;
                        }

                        hand = hand3;
                        multiSetting = multiSetting3;
                    }

                    if (multiSetting.isSelected("inPvP") && ServerManager.isInPvp()) {
                        return null;
                    }

                    InteractionHand hand4 = InteractionHand.MAIN_HAND;
                    boolean flag2 = this.stopper.isSelected("checkCooldown");
                    MultiSetting multiSetting4 = this.stopper;
                    MultiSetting multiSetting5;
                    if (flag2) {
                        ItemCooldowns itemCooldownManager = mc.player.getCooldowns();
                        ItemStack itemStack3 = hand4 != hand ? itemStack2 : itemStack;
                        boolean flag3 = itemCooldownManager.isOnCooldown(itemStack3);
                        multiSetting5 = this.stopper;
                        if (flag3) {
                            return null;
                        }
                    } else {
                        multiSetting5 = multiSetting4;
                    }

                    if (multiSetting5.isSelected("gearRepaired")) {
                        return this.canFastUse(hand) ? hand : null;
                    } else {
                        return hand;
                    }
                } else {
                    return null;
                }
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    private boolean canFastUse(InteractionHand hand) {
        boolean flag;
        label76: {
            InteractionHand hand2 = InteractionHand.MAIN_HAND;
            if (hand2 != hand) {
                if (hand2 == hand && hand2 == hand) {
                    ItemStack itemStack = mc.player.getMainHandItem();
                    flag = this.isGearDamaged(itemStack);
                    break label76;
                }

                ItemStack itemStack2 = mc.player.getMainHandItem();
                if (!this.isGearDamaged(itemStack2)) {
                    flag = false;
                    break label76;
                }
            } else {
                ItemStack itemStack3 = mc.player.getOffhandItem();
                if (!this.isGearDamaged(itemStack3)) {
                    flag = false;
                    break label76;
                }
            }

            flag = true;
        }

        boolean flag2;
        if (flag) {
            flag2 = true;
        } else {
            EquipmentSlot[] equipmentSlots = new EquipmentSlot[4];
            EquipmentSlot equipmentSlot = EquipmentSlot.HEAD;
            Array.set(equipmentSlots, 0, equipmentSlot);
            EquipmentSlot equipmentSlot2 = EquipmentSlot.CHEST;
            Array.set(equipmentSlots, 1, equipmentSlot2);
            EquipmentSlot equipmentSlot3 = EquipmentSlot.LEGS;
            Array.set(equipmentSlots, 2, equipmentSlot3);
            EquipmentSlot equipmentSlot4 = EquipmentSlot.FEET;
            Array.set(equipmentSlots, 3, equipmentSlot4);
            int i = Array.getLength(equipmentSlots);
            if (i <= 0) {
                flag2 = false;
            } else {
                int i2 = i & 2147483647;
                long l = 0L;

                while (true) {
                    int i3 = (int)l;
                    Object object = Array.get(equipmentSlots, i3);
                    ItemStack itemStack4 = mc.player.getItemBySlot((EquipmentSlot)object);
                    if (this.isGearDamaged(itemStack4)) {
                        flag2 = true;
                        break;
                    }

                    if (Integer.toUnsignedLong(i2) == ++l) {
                        flag2 = false;
                        break;
                    }
                }
            }
        }

        return flag2;
    }

    private boolean isGearDamaged(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return false;
        } else {
            return itemStack.isDamageableItem() ? itemStack.getDamageValue() > 0 : false;
        }
    }

    public boolean shouldFastExp() {
        if (this.isEnabled()) {
            InteractionHand hand = this.getUsingHand();
            InteractionHand hand2 = InteractionHand.OFF_HAND;
            return hand == hand2;
        } else {
            return false;
        }
    }
}

package klodovka.daamky.client.feature.impl.movement;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.SlowdownEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.event.impl.UseItemEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.GuiMoveComponent;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.util.ActionSequence;
import klodovka.daamky.client.util.chat.ChatUtil;
import klodovka.daamky.client.util.compat.ProtocolUtil;
import klodovka.daamky.client.util.network.PacketQueue;
import klodovka.daamky.client.util.network.PacketSender;
import klodovka.daamky.client.util.player.InventoryUtil;

@FeatureInfo(
    name = "NoSlow",
    description = "feature.impl.movement.noslow",
    displayName = "feature.impl.movement.noslow",
    category = Category.MOVEMENT,
    subcategory = Subcategory.SPEED
)
public class NoSlow extends Feature {
    public final MultiSetting modes = new MultiSetting(
        "noslow.modes", BooleanSetting.of("food", true), BooleanSetting.of("sneak", false), BooleanSetting.of("crawl", false)
    );
    private final ModeSetting eatMode = new ModeSetting(
            "noslow.eatMode", new String[]{"none", "Grim v3", "Grim Swap", "Grim Metadata", "HolyWorld", "FunTime Арбалет", "FT Арбалет"}
        )
        .setVisibleWhen(() -> this.modes.has("food"));
    private final ModeSetting sneakMode = new ModeSetting("noslow.sneakin", new String[]{"none", "Polar 1.16"}).setVisibleWhen(() -> this.modes.has("sneak"));
    protected final BooleanSetting allowFall = new BooleanSetting("noslow.allowFall", false).setVisibleWhen(() -> this.modes.has("sneak"));
    ActionSequence unusedScheduler = new ActionSequence();
    private int grimTickCounter = 0;
    private final Queue<ServerboundPongPacket> swapDelayedPongs = new ConcurrentLinkedQueue<>();
    private volatile int swapStage;
    private int swapStageTicks;
    private int swapOriginalSlot = -1;
    private boolean swapSentSwapHands;
    private boolean swapInternalUse;
    private final Queue<ServerboundPongPacket> metadataDelayedPongs = new ConcurrentLinkedQueue<>();
    private volatile int metadataStage;
    private int metadataStageTicks;
    private boolean metadataMovementSent;
    private boolean metadataInternalAction;
    private volatile int metadataPingId = Integer.MIN_VALUE;
    boolean crossbowSwapped = false;
    boolean crossbowSwapping = false;
    int crossbowSlot = -1;
    ActionSequence crossbowScheduler = new ActionSequence();

    public static NoSlow getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(NoSlow.class);
    }

    public boolean shouldAllowFall() {
        return this.isEnabled() && this.allowFall.getValue() && this.modes.has("sneak");
    }

    @EventHandler
    public void onItemUseSlowdown(UseItemEvent useItemEvent) {
        if (this.modes.has("food")) {
            if (!this.eatMode.is("Grim Metadata")
                || mc.player.getUseItem().getUseAnimation() != ItemUseAnimation.BOW && mc.player.getUseItem().getUseAnimation() != ItemUseAnimation.CROSSBOW) {
                if (useItemEvent.getStage() == UseItemEvent.Stage.ON) {
                    if (this.eatMode.is("none")) {
                        useItemEvent.cancel();
                    }

                    if (this.eatMode.is("Grim v3")) {
                        if (mc.player.input.keyPresses.forward()) {
                            mc.player.setSprinting(true);
                        }

                        this.grimTickCounter++;
                        if (this.grimTickCounter >= 2) {
                            useItemEvent.cancel();
                            this.grimTickCounter = 0;
                        }
                    } else if (this.eatMode.is("Grim Swap") && this.swapStage == 4) {
                        this.applySprint();
                        useItemEvent.cancel();
                    } else if (this.eatMode.is("Grim Metadata") && this.metadataStage == 7) {
                        this.applySprint();
                        useItemEvent.cancel();
                    } else if (this.eatMode.is("HolyWorld")) {
                        if (mc.player.getUsedItemHand() != InteractionHand.MAIN_HAND) {
                            return;
                        }

                        mc.player.setSprinting(true);
                        if (mc.player.getTicksUsingItem() <= 1) {
                            mc.player.connection.send(new ServerboundPlayerActionPacket(Action.DROP_ALL_ITEMS, new BlockPos(0, 0, 0), Direction.WEST));
                        }

                        useItemEvent.cancel();
                    } else if (this.eatMode.is("FunTime Арбалет")) {
                        if (mc.player.getItemInHand(mc.player.getUsedItemHand()).getItem() == Items.CROSSBOW) {
                            if (mc.player.input.keyPresses.forward()) {
                                mc.player.setSprinting(true);
                            }

                            this.grimTickCounter++;
                            if (this.grimTickCounter >= 2) {
                                useItemEvent.cancel();
                                this.grimTickCounter = 0;
                            }
                        }
                    } else if (this.eatMode.is("FT Арбалет")) {
                        if (mc.player.getTicksUsingItem() <= 4 && mc.player.getOffhandItem().getItem() == Items.CROSSBOW) {
                            PacketSender.sendSequenced(i -> new ServerboundUseItemPacket(InteractionHand.OFF_HAND, i, mc.player.getYRot(), mc.player.getXRot()));
                        }

                        mc.player.setSprinting(true);
                        useItemEvent.cancel();
                    }
                }

                if (useItemEvent.getStage() == UseItemEvent.Stage.START) {
                    if (this.eatMode.is("Grim Metadata")) {
                        if (this.metadataInternalAction) {
                            return;
                        }

                        if (this.metadataStage != 0) {
                            useItemEvent.cancel();
                            return;
                        }

                        if (useItemEvent.getHand() != InteractionHand.MAIN_HAND) {
                            return;
                        }

                        ItemUseAnimation useAction = mc.player.getMainHandItem().getUseAnimation();
                        if (useAction != ItemUseAnimation.EAT && useAction != ItemUseAnimation.DRINK) {
                            return;
                        }

                        this.metadataStage = 1;
                        this.metadataStageTicks = 0;
                        this.metadataMovementSent = false;
                        return;
                    }

                    if (this.eatMode.is("Grim Swap")) {
                        if (this.swapInternalUse) {
                            return;
                        }

                        if (this.swapStage != 0) {
                            useItemEvent.cancel();
                            return;
                        }

                        if (useItemEvent.getHand() == InteractionHand.MAIN_HAND
                            && (
                                mc.player.getOffhandItem().isEmpty()
                                    || mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
                                    || mc.player.getOffhandItem().is(Items.PLAYER_HEAD)
                            )) {
                            ItemUseAnimation useAction2 = mc.player.getMainHandItem().getUseAnimation();
                            if (useAction2 != ItemUseAnimation.EAT && useAction2 != ItemUseAnimation.DRINK) {
                                return;
                            }

                            this.swapOriginalSlot = mc.player.getInventory().getSelectedSlot();
                            this.swapStageTicks = 0;
                            this.swapStage = 1;
                            useItemEvent.cancel();
                            return;
                        }

                        return;
                    }

                    if (!this.eatMode.is("FT Арбалет")) {
                        return;
                    }

                    if (this.crossbowSwapping) {
                        useItemEvent.cancel();
                        return;
                    }

                    if (useItemEvent.getHand() != InteractionHand.MAIN_HAND || this.crossbowSwapped) {
                        return;
                    }

                    ItemUseAnimation useAction3 = mc.player.getItemInHand(InteractionHand.MAIN_HAND).getUseAnimation();
                    if (useAction3 != ItemUseAnimation.EAT && useAction3 != ItemUseAnimation.DRINK) {
                        return;
                    }

                    if (mc.player.getOffhandItem().getItem() == Items.CROSSBOW) {
                        return;
                    }

                    Slot slot = InventoryUtil.findMainInventorySlot(Items.CROSSBOW);
                    if (slot == null) {
                        ChatUtil.print(Language.translate("noslow.ft.nocrossbow", "Нет арбалета у тебя брат"));
                        return;
                    }

                    this.crossbowSlot = slot.index;
                    useItemEvent.cancel();
                }
            }
        }
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive() && packetEvent.getPacket() instanceof ClientboundSetEntityDataPacket entityTrackerUpdateS2CPacket && mc.player != null && entityTrackerUpdateS2CPacket.id() == mc.player.getId()) {
            for (DataValue serializedEntry : entityTrackerUpdateS2CPacket.packedItems()) {
                if (serializedEntry.id() == 8 && serializedEntry.value() instanceof Byte byteValue) {
                    boolean flag = (byteValue & 1) != 0;
                    if (this.metadataStage == 2 && !flag) {
                        this.metadataStage = 3;
                        this.metadataStageTicks = 0;
                    } else if (this.metadataStage == 5 && flag) {
                        this.metadataStage = 6;
                        this.metadataStageTicks = 0;
                        this.metadataPingId = Integer.MIN_VALUE;
                    }
                    break;
                }
            }
        }

        if (packetEvent.isReceive() && this.metadataStage == 6 && this.metadataPingId == Integer.MIN_VALUE && packetEvent.getPacket() instanceof ClientboundPingPacket commonPingS2CPacket) {
            this.metadataPingId = commonPingS2CPacket.getId();
        }

        if (packetEvent.isSend() && packetEvent.getPacket() instanceof ServerboundMovePlayerPacket && this.metadataStage >= 1 && this.metadataStage <= 4) {
            this.metadataMovementSent = true;
        }

        if (packetEvent.isSend() && packetEvent.getPacket() instanceof ServerboundPongPacket commonPongC2SPacket) {
            if (this.metadataStage == 3) {
                this.metadataStage = 4;
                this.metadataStageTicks = 0;
            } else {
                if (this.metadataStage == 6) {
                    if (commonPongC2SPacket.getId() != this.metadataPingId) {
                        return;
                    }

                    this.metadataStage = 7;
                    this.metadataStageTicks = 0;
                    packetEvent.cancel();
                    this.metadataDelayedPongs.add(commonPongC2SPacket);
                    return;
                }

                if (this.metadataStage == 7) {
                    packetEvent.cancel();
                    this.metadataDelayedPongs.add(commonPongC2SPacket);
                    return;
                }
            }
        }

        if (packetEvent.isSend()) {
            Packet packet = packetEvent.getPacket();
            if (packet instanceof ServerboundPlayerActionPacket
                && ((ServerboundPlayerActionPacket)packet).getAction() == Action.RELEASE_USE_ITEM
                && this.metadataStage != 0
                && !this.metadataInternalAction) {
                this.resetGrimMetadata();
            }
        }

        if (packetEvent.isSend() && packetEvent.getPacket() instanceof ServerboundPongPacket commonPongC2SPacket2 && this.swapStage != 0) {
            packetEvent.cancel();
            this.swapDelayedPongs.add(commonPongC2SPacket2);
            if (this.swapStage == 1) {
                this.swapStage = 2;
                this.swapStageTicks = 0;
                PacketQueue.queue(() -> {
                    if (this.swapStage == 2 && mc.player != null) {
                        this.swapSentSwapHands = true;
                        mc.player.connection.send(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
                    }
                });
            }

            ServerboundPongPacket commonPongC2SPacket3;
            if (this.swapStage == 0) {
                while ((commonPongC2SPacket3 = this.swapDelayedPongs.poll()) != null) {
                    PacketSender.sendSilent(commonPongC2SPacket3);
                }
            }
        } else if (packetEvent.isReceive() && this.swapStage == 2 && packetEvent.getPacket() instanceof ClientboundContainerSetSlotPacket screenHandlerSlotUpdateS2CPacket && screenHandlerSlotUpdateS2CPacket.getSlot() == 45) {
            ItemUseAnimation useAction = screenHandlerSlotUpdateS2CPacket.getItem().getUseAnimation();
            if (useAction == ItemUseAnimation.EAT || useAction == ItemUseAnimation.DRINK) {
                this.swapStage = 3;
                this.swapStageTicks = 0;
                return;
            }
        } else if (packetEvent.isSend()) {
            if (this.swapStage != 4) {
                return;
            }

            Packet packet2 = packetEvent.getPacket();
            if (packet2 instanceof ServerboundPlayerActionPacket && ((ServerboundPlayerActionPacket)packet2).getAction() == Action.RELEASE_USE_ITEM) {
                this.resetGrimSwap();
                return;
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (this.metadataStage != 0) {
            if (!this.eatMode.is("Grim Metadata") || mc.player == null || mc.gameMode == null) {
                this.resetGrimMetadata();
                return;
            }

            this.metadataStageTicks++;
            if (this.metadataStage < 7 && !mc.options.keyUse.isDown()) {
                this.resetGrimMetadata();
                return;
            }

            if (this.metadataStage == 1 && this.metadataMovementSent) {
                this.metadataStage = 2;
                this.metadataStageTicks = 0;
                this.metadataMovementSent = false;
                PacketQueue.queue(() -> {
                    if (this.metadataStage == 2 && mc.player != null) {
                        this.metadataInternalAction = true;

                        try {
                            mc.player.connection.send(new ServerboundPlayerActionPacket(Action.RELEASE_USE_ITEM, BlockPos.ZERO, Direction.DOWN));
                        } finally {
                            this.metadataInternalAction = false;
                        }
                    }
                });
            } else if (this.metadataStage == 4 && this.metadataMovementSent) {
                this.metadataInternalAction = true;

                try {
                    this.metadataPingId = Integer.MIN_VALUE;
                    mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                } finally {
                    this.metadataInternalAction = false;
                }

                if (mc.player.isUsingItem()) {
                    this.metadataStage = 5;
                    this.metadataStageTicks = 0;
                }
            } else if (this.metadataStage >= 7 && !mc.player.isUsingItem()) {
                this.resetGrimMetadata();
                return;
            }

            if (this.metadataStageTicks > (this.metadataStage == 7 ? 80 : 40)) {
                this.resetGrimMetadata();
                return;
            }
        }

        if (this.swapStage != 0) {
            if (!this.eatMode.is("Grim Swap") || mc.player == null || mc.gameMode == null) {
                this.resetGrimSwap();
                return;
            }

            this.swapStageTicks++;
            if (this.swapStage < 4 && !mc.options.keyUse.isDown()) {
                this.resetGrimSwap();
                return;
            }

            if (this.swapStage == 3) {
                ItemUseAnimation useAction = mc.player.getOffhandItem().getUseAnimation();
                if (useAction == ItemUseAnimation.EAT || useAction == ItemUseAnimation.DRINK) {
                    this.swapInternalUse = true;

                    try {
                        mc.gameMode.useItem(mc.player, InteractionHand.OFF_HAND);
                    } finally {
                        this.swapInternalUse = false;
                    }

                    if (mc.player.isUsingItem()) {
                        this.swapStage = 4;
                        this.swapStageTicks = 0;
                    }
                }
            } else if (this.swapStage == 4 && !mc.player.isUsingItem()) {
                this.resetGrimSwap();
                return;
            }

            if (this.swapStageTicks > (this.swapStage == 4 ? 80 : 40)) {
                this.resetGrimSwap();
                return;
            }
        }

        this.crossbowScheduler.tick();
        if (!this.crossbowSwapping) {
            if (this.crossbowSwapped && !mc.player.isUsingItem()) {
                this.swapCrossbowToOffhand(this.crossbowSlot, () -> {
                    this.crossbowSwapped = false;
                    this.crossbowSlot = -1;
                });
            } else {
                if (!this.crossbowSwapped && this.crossbowSlot != -1) {
                    this.crossbowSwapped = true;
                    this.swapCrossbowToOffhand(this.crossbowSlot, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
                }
            }
        }
    }

    private void swapCrossbowToOffhand(int i, Runnable runnable) {
        this.crossbowSwapping = true;
        GuiMoveComponent.forceActive = true;
        this.crossbowScheduler
            .clear()
            .addTicked(0, () -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, i, 40, ContainerInput.SWAP, mc.player))
            .addTicked(0, () -> {
                GuiMoveComponent.forceActive = false;
                this.crossbowSwapping = false;
                runnable.run();
            });
    }

    private void resetGrimSwap() {
        this.swapStage = 0;
        this.swapStageTicks = 0;
        if (mc.getConnection() == null) {
            this.swapDelayedPongs.clear();
        } else {
            ServerboundPongPacket commonPongC2SPacket;
            while ((commonPongC2SPacket = this.swapDelayedPongs.poll()) != null) {
                PacketSender.sendSilent(commonPongC2SPacket);
            }

            if (this.swapSentSwapHands && this.swapOriginalSlot >= 0) {
                InventoryUtil.swapBack(this.swapOriginalSlot);
            }
        }

        this.swapSentSwapHands = false;
        this.swapOriginalSlot = -1;
        this.swapInternalUse = false;
    }

    private void resetGrimMetadata() {
        this.metadataStage = 0;
        this.metadataStageTicks = 0;
        this.metadataMovementSent = false;
        this.metadataInternalAction = false;
        this.metadataPingId = Integer.MIN_VALUE;
        ServerboundPongPacket commonPongC2SPacket;
        if (mc.getConnection() != null) {
            while ((commonPongC2SPacket = this.metadataDelayedPongs.poll()) != null) {
                PacketSender.sendSilent(commonPongC2SPacket);
            }
        } else {
            this.metadataDelayedPongs.clear();
        }
    }

    @Override
    public void onEnable() {
        this.resetGrimSwap();
        this.resetGrimMetadata();
        super.onEnable();
        this.crossbowScheduler.clear();
        GuiMoveComponent.forceActive = false;
        this.crossbowSwapped = false;
        this.crossbowSwapping = false;
        this.crossbowSlot = -1;
    }

    @EventHandler
    public void onSneakSlowdown(SlowdownEvent slowdownEvent) {
        if (this.modes.has("sneak") && mc.player.isShiftKeyDown()) {
            this.applySprint();
            if (this.sneakMode.is("none")) {
                slowdownEvent.setSneakSlowdown(false);
            }

            if (this.sneakMode.is("Polar 1.16") && ProtocolUtil.isOlderThan("1.17")) {
                mc.player
                    .connection
                    .send(
                        new ServerboundPlayerInputPacket(
                            new Input(
                                mc.options.keyUp.isDown(),
                                mc.options.keyDown.isDown(),
                                mc.options.keyLeft.isDown(),
                                mc.options.keyRight.isDown(),
                                mc.options.keyJump.isDown(),
                                true,
                                mc.player.isSprinting()
                            )
                        )
                    );
                mc.player
                    .connection
                    .send(
                        new ServerboundPlayerInputPacket(
                            new Input(
                                mc.options.keyUp.isDown(),
                                mc.options.keyDown.isDown(),
                                mc.options.keyLeft.isDown(),
                                mc.options.keyRight.isDown(),
                                mc.options.keyJump.isDown(),
                                false,
                                mc.player.isSprinting()
                            )
                        )
                    );
                slowdownEvent.setSneakSlowdown(false);
            }
        }

        if (this.modes.has("crawl") && mc.player.isVisuallyCrawling()) {
            slowdownEvent.setCrawlSlowdown(false);
        }
    }

    public void applySprint() {
        if (!mc.player.isShiftKeyDown()
            && !mc.player.horizontalCollision
            && mc.player.getFoodData().getFoodLevel() > 6
            && !mc.player.hasEffect(MobEffects.BLINDNESS)) {
            mc.player.setSprinting(true);
        }
    }
}

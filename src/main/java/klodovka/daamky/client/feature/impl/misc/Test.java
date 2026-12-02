package klodovka.daamky.client.feature.impl.misc;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.EntityRemoveEvent;
import klodovka.daamky.client.event.impl.MoveEvent;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.PlayerInputPacketEvent;
import klodovka.daamky.client.event.impl.ScreenMouseClickEvent;
import klodovka.daamky.client.event.impl.SendMovementPacketsEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.event.impl.UseItemEvent;
import klodovka.daamky.client.event.impl.WorldTickEvent;
import klodovka.daamky.client.feature.Beta;
import klodovka.daamky.client.feature.BetaScope;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Danger;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.server.AuctionUtil;
import klodovka.daamky.client.server.MarkerLevel;
import klodovka.daamky.client.server.MarkerServer;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.server.auction.AuctionDumper;
import klodovka.daamky.client.server.auction.AuctionMarketLog;
import klodovka.daamky.client.server.autobuy.AutoBuyController;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.KeybindSetting;
import klodovka.daamky.client.util.chat.ChatUtil;
import klodovka.daamky.client.util.network.PacketSender;

@Beta(scope = BetaScope.ONLY_ADMIN)
@Danger(reasons = {MarkerServer.FUNTIME, MarkerServer.HOLY_WORLD}, level = MarkerLevel.CRITICAL)
@FeatureInfo(
    name = "Test",
    description = "feature.impl.misc.test",
    displayName = "feature.impl.misc.test",
    category = Category.MISC,
    subcategory = Subcategory.MISC_CLIENT
)
public class Test extends Feature {
    private final KeybindSetting spoofEntityClickBind = new KeybindSetting("Спуффать клик по энтити");
    private final KeybindSetting printComponentsBind = new KeybindSetting("Вывести компоненты предмета");
    private final BooleanSetting collectFirstAuctionLot = new BooleanSetting("Собирать первый лот аукциона", false);
    private final BooleanSetting logAuctionAssortment = new BooleanSetting("Писать ассортимент аукциона", false);
    private double unusedValue;
    private int recordedEntityId = -1;
    private volatile boolean screenOpened;
    private boolean debugFlag = false;

    public static Test getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(Test.class);
    }

    @EventHandler
    public void onKey(ScreenMouseClickEvent screenMouseClickEvent) {
        if (this.spoofEntityClickBind.matchesKey(screenMouseClickEvent.getButton()) && screenMouseClickEvent.isPress() && mc.player != null) {
            ServerboundInteractPacket playerInteractEntityC2SPacket = new ServerboundInteractPacket(this.recordedEntityId, InteractionHand.MAIN_HAND, Vec3.ZERO, false);



            PacketSender.sendSilent(playerInteractEntityC2SPacket);

            ChatUtil.print("Произвёл клик по сущности: " + this.recordedEntityId);
        }

        if (this.printComponentsBind.matchesKey(screenMouseClickEvent.getButton()) && screenMouseClickEvent.isPress() && mc.player.getMainHandItem().getItem() != Items.AIR) {
            DataComponentMap componentMap = mc.player.getMainHandItem().getComponents();
            if (componentMap == null) {
                return;
            }

            ChatUtil.print(componentMap);
        }
    }

    @EventHandler
    public void onPacketBundle(SendMovementPacketsEvent sendMovementPacketsEvent) {
    }

    private int findHotbarItemSlot() {
        for (int i = 0; i < 9; i++) {
            ItemStack itemStack = mc.player.getInventory().getItem(i);
            if (itemStack.getItem() == Items.CROSSBOW) {
                return i;
            }
        }

        return -1;
    }

    @EventHandler
    public void onMove(MoveEvent moveEvent) {
        ServerManager.isNullWorld();
    }

    @EventHandler
    public void onScreenPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive() && (this.collectFirstAuctionLot.getValue() || this.logAuctionAssortment.getValue())) {
            Packet packet = packetEvent.getPacket();
            if (packet instanceof ClientboundContainerSetContentPacket && ((ClientboundContainerSetContentPacket)packet).containerId() != 0 || packetEvent.getPacket() instanceof ClientboundOpenScreenPacket) {
                this.screenOpened = true;
                return;
            }
        }
    }

    @EventHandler
    public void onScreenUpdate(WorldTickEvent worldTickEvent) {
        if (this.screenOpened) {
            this.screenOpened = false;
            AutoBuyController autoBuyController = AutoBuyController.getInstance();
            if (autoBuyController == null || !autoBuyController.isRunning()) {
                if (mc.player != null && AuctionUtil.isAuctionOpen()) {
                    if (this.collectFirstAuctionLot.getValue()) {
                        ItemStack itemStack = mc.player.containerMenu.getSlot(0).getItem();
                        String string = AuctionDumper.dumpLot(itemStack, mc.gui.screen().getTitle().getString());
                        if (string != null) {
                            ChatUtil.print("Лот записан: " + string);
                        }
                    }

                    if (this.logAuctionAssortment.getValue()) {
                        int i = AuctionMarketLog.scanContainer(mc.player.containerMenu);
                        if (i > 0) {
                            ChatUtil.print("Аукцион: +" + i + " / " + AuctionMarketLog.getItemCount());
                        }
                    }
                }
            }
        }
    }

    @EventHandler
    public void onInteractPacket(PacketEvent packetEvent) {
        if (packetEvent.getPacket() instanceof ServerboundInteractPacket playerInteractEntityC2SPacket) {
            this.recordedEntityId = playerInteractEntityC2SPacket.entityId();
            ChatUtil.print("Записал айди сущности: " + this.recordedEntityId);
        }

        if (packetEvent.getPacket() instanceof ClientboundSystemChatPacket gameMessageS2CPacket) {
            gameMessageS2CPacket.content().getSiblings().forEach(text2 -> {
                if (text2.getStyle().getClickEvent() != null) {
                    ClickEvent clickEvent = text2.getStyle().getClickEvent();
                    clickEvent.action();
                }
            });
        }
    }

    @EventHandler
    public void onRotation(MoveInputEvent moveInputEvent) {
    }

    @EventHandler
    public void onEntityStatus(EntityRemoveEvent entityRemoveEvent) {
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
    }

    @EventHandler
    public void onInputPacket(PlayerInputPacketEvent playerInputPacketEvent) {
    }

    @EventHandler
    public void onSwing(UseItemEvent useItemEvent) {
    }

    @Override
    public void onDisable() {
        super.onDisable();
    }

    @Override
    public void onEnable() {
        super.onEnable();
        Daamky.guiScale = 1.0F;
        AuctionMarketLog.flush();
    }

    public KeybindSetting getSpoofEntityClickBind() {
        return this.spoofEntityClickBind;
    }

    public KeybindSetting getPrintComponentsBind() {
        return this.printComponentsBind;
    }

    public BooleanSetting getCollectFirstAuctionLot() {
        return this.collectFirstAuctionLot;
    }

    public BooleanSetting getLogAuctionAssortment() {
        return this.logAuctionAssortment;
    }

    public double getUnusedValue() {
        return this.unusedValue;
    }

    public int getRecordedEntityId() {
        return this.recordedEntityId;
    }

    public boolean isScreenOpened() {
        return this.screenOpened;
    }

    public boolean isDebugFlag() {
        return this.debugFlag;
    }
}

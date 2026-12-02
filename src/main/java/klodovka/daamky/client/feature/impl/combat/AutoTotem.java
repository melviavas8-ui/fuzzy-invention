package klodovka.daamky.client.feature.impl.combat;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import klodovka.daamky.api.mixin.accessor.ClientPlayerInteractionManagerAccessor;
import klodovka.daamky.api.mixin.client.MinecraftClientAccessor;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.PlayerTickEvent;
import klodovka.daamky.client.event.impl.WorldTickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.GuiMoveComponent;
import klodovka.daamky.client.server.AutoBuyItem;
import klodovka.daamky.client.server.AutoBuyManager;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.GroupSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.network.TickPacketOrderTracker;
import klodovka.daamky.client.util.player.InventoryUtil;

@FeatureInfo(
    name = "AutoTotem",
    description = "feature.impl.combat.autototem",
    displayName = "feature.impl.combat.autototem",
    category = Category.COMBAT,
    subcategory = Subcategory.COMBAT_INVENTORY
)
public class AutoTotem extends Feature {
    private final NumberSetting health = new NumberSetting("autototem.health", 4.0F, 2.0F, 20.0F, 1.0F);
    private final NumberSetting healthElytra = new NumberSetting("autototem.healthElytra", 4.0F, 4.0F, 20.0F, 1.0F);
    private final MultiSetting checks = new MultiSetting(
        "autototem.checks",
        BooleanSetting.of("golden_hearts", true),
        BooleanSetting.of("crystals", false),
        BooleanSetting.of("anchor", false),
        BooleanSetting.of("fall", true)
    );
    private final MultiSetting options = new MultiSetting(
        "autototem.options",
        BooleanSetting.of("swap_back", true),
        BooleanSetting.of("no_ball_switch", false),
        BooleanSetting.of("save_enchanted", true),
        BooleanSetting.of("check_cooldown", true),
        BooleanSetting.of("no_eat_switch", false)
    );
    private final BooleanSetting talisman = new BooleanSetting("autototem.talisman", false);
    private final ModeSetting talismanType = new ModeSetting("autototem.talismanType", new String[]{"Талисман Крушителя", "Талисман Карателя", "Талисман Ярости", "Талисман Раздора", "Талисман Демона", "Талисман Вихря", "Талисман Тирана", "Талисман Мрака"})
        .setVisibleWhen(this.talisman::getValue);
    private final GroupSetting mace = new GroupSetting("autototem.mace", true);
    private final NumberSetting distMace = new NumberSetting(this.mace, "autototem.distMace", 6.0F, 4.0F, 16.0F, 1.0F);
    private final NumberSetting distMaceY = new NumberSetting(this.mace, "autototem.distMaceY", 12.0F, 4.0F, 32.0F, 1.0F);
    private final NumberSetting hpMace = new NumberSetting(this.mace, "autototem.hpMace", 12.0F, 5.0F, 20.0F, 1.0F);
    private final BooleanSetting maceWalls = new BooleanSetting(this.mace, "autototem.maceWalls", true);
    private final BooleanSetting macePvp = new BooleanSetting(this.mace, "autototem.macePvp", false);
    private final GroupSetting tnt = new GroupSetting("autototem.tnt", false);
    private final NumberSetting distTNT = new NumberSetting(this.tnt, "autototem.distTNT", 10.0F, 4.0F, 128.0F, 1.0F);
    private final GroupSetting trident = new GroupSetting("autototem.trident", false);
    private final NumberSetting distTrident = new NumberSetting(this.trident, "autototem.distTrident", 10.0F, 4.0F, 128.0F, 1.0F);
    private final Map<UUID, Double> peakYByPlayer = new HashMap<>();
    private final Set<UUID> airbornePlayers = new HashSet<>();
    private int lastSourceSlot;
    private int swapBackSlot = -1;
    private int cancelMoveTicks;
    private long lastTotemPopTime;
    private long lastSwapTime;
    private boolean swapInProgress;

    public static AutoTotem getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(AutoTotem.class);
    }

    @EventHandler(priority = -500)
    public void onMoveInput(MoveInputEvent moveInputEvent) {
        if (this.cancelMoveTicks > 0) {
            moveInputEvent.cancel();
            this.cancelMoveTicks--;
        }
    }

    @EventHandler(priority = 500)
    public void onPlayerUpdate(WorldTickEvent worldTickEvent) {
        this.swapInProgress = false;
        if (!ServerManager.isNullWorld()) {
            this.updatePeakHeights();
            this.update();
        }
    }

    public boolean isSwapping() {
        if (!this.isEnabled() || !ServerManager.isDonut() || ServerManager.isNullWorld()) {
            return false;
        } else {
            return this.swapInProgress ? true : this.isInDanger() && !this.isValidTotem(mc.player.getOffhandItem()) && this.findTotemSlot() != -1;
        }
    }

    @EventHandler(priority = 500)
    public void onInventoryUpdate(PlayerTickEvent playerTickEvent) {
        if (ServerManager.isDonut() && !ServerManager.isNullWorld()) {
            this.update();
        }
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive()) {
            Packet packet = packetEvent.getPacket();
            ClientboundEntityEventPacket entityStatusS2CPacket = packet instanceof ClientboundEntityEventPacket entityStatusS2CPacket2 && entityStatusS2CPacket2.getEventId() == 35 ? entityStatusS2CPacket2 : null;
            if (entityStatusS2CPacket != null || packet instanceof ClientboundSetHealthPacket || packet instanceof ClientboundContainerSetSlotPacket || packet instanceof ClientboundContainerSetContentPacket
                )
             {
                mc.execute(() -> {
                    if (this.isEnabled() && !ServerManager.isNullWorld()) {
                        if (entityStatusS2CPacket != null && entityStatusS2CPacket.getEntity(mc.level) == mc.player) {
                            this.lastTotemPopTime = System.currentTimeMillis();
                        }

                        this.update();
                    }
                });
            }
        }
    }

    private void update() {
        if (ServerManager.isDonut() || System.currentTimeMillis() - this.lastSwapTime >= 300L) {
            boolean flag = this.isInDanger();
            boolean flag2;
            if (ServerManager.isDonut() && flag && !this.isValidTotem(mc.player.getOffhandItem())) {
                flag2 = this.isValidTotem(mc.player.getMainHandItem());
            } else {
                flag2 = false;
            }

            if (flag2 && this.swapHands()) {
                this.lastSwapTime = System.currentTimeMillis();
            } else if (flag && !this.isHoldingTotem() && this.equipTotem()) {
                this.lastSwapTime = System.currentTimeMillis();
            } else {
                if (!flag && this.swapBackSlot != -1) {
                    if (FunTimeHitSwapHandler.isActive()) {
                        return;
                    }

                    ItemStack itemStack = mc.player.getOffhandItem();
                    boolean flag3;
                    if (!itemStack.isEmpty()) {
                        flag3 = itemStack.is(Items.TOTEM_OF_UNDYING);
                    } else {
                        flag3 = true;
                    }

                    if (this.options.has("swap_back") && flag3) {
                        if (!mc.player.isUsingItem() && this.swapSlotToOffhand(this.swapBackSlot)) {
                            this.swapBackSlot = -1;
                            return;
                        }
                    } else {
                        this.swapBackSlot = -1;
                    }
                }

                if (ServerManager.isDonut()) {
                    this.refillHotbarTotem();
                }
            }
        }
    }

    private void refillHotbarTotem() {
        if (!mc.player.getInventory().getItem(8).is(Items.TOTEM_OF_UNDYING)) {
            int i = this.findInventoryTotem();
            if (i != -1 && !mc.player.isUsingItem() && !GuiMoveComponent.isActive()) {
                int i2 = InventoryUtil.findHotbarIndex(Items.TOTEM_OF_UNDYING);
                if (i2 == -1 || !InventoryUtil.isMovementActive()) {
                    if (this.moveToHotbarSlot(i)) {
                        if (this.lastSourceSlot == 8) {
                            this.lastSourceSlot = i;
                        }
                    }
                }
            }
        }
    }

    private boolean moveToHotbarSlot(int i) {
        if (!InventoryUtil.isInventoryOpen()) {
            return false;
        }

        this.swapInProgress = true;
        if (InventoryUtil.isMovementActive()) {
            this.cancelMoveTicks = 1;
            return false;
        }

        InventoryUtil.clickSlot(i, 8, ContainerInput.SWAP);
        GuiMoveComponent.sendFakeClick();
        mc.player.connection.send(new ServerboundContainerClosePacket(0));
        if (this.swapBackSlot == 44) {
            this.swapBackSlot = i;
        }

        return true;
    }

    private int findInventoryTotem() {
        Inventory playerInventory = mc.player.getInventory();
        boolean flag = this.options.has("save_enchanted");
        int i = -1;

        for (int i2 = 9; i2 < 36; i2++) {
            ItemStack itemStack = playerInventory.getItem(i2);
            if (itemStack.is(Items.TOTEM_OF_UNDYING)) {
                if (!flag || !itemStack.hasFoil()) {
                    return i2;
                }

                if (i == -1) {
                    i = i2;
                }
            }
        }

        return i;
    }

    private boolean equipTotem() {
        if (this.options.has("check_cooldown") && this.isTotemOnCooldown()) {
            return false;
        }

        int i = this.findTotemSlot();
        if (i == -1) {
            return false;
        }

        boolean flag;
        if (this.options.has("no_eat_switch")) {
            flag = mc.player.isUsingItem();
        } else {
            flag = false;
        }

        if (flag) {
            return false;
        }

        boolean flag2 = !mc.player.getOffhandItem().isEmpty();
        if (!this.swapSlotToOffhand(i)) {
            return false;
        }

        if (mc.player.isUsingItem()) {
            mc.gameMode.releaseUsingItem(mc.player);
            ((MinecraftClientAccessor)mc).daamky$setItemUseCooldown(2);
        }

        boolean flag3;
        if (this.options.has("swap_back") && this.swapBackSlot == -1) {
            flag3 = flag2;
        } else {
            flag3 = false;
        }

        if (flag3) {
            this.swapBackSlot = this.lastSourceSlot < 9 ? this.lastSourceSlot + 36 : this.lastSourceSlot;
        }

        if (ServerManager.isDonut() && this.lastSourceSlot == 8) {
            this.refillHotbarTotem();
        }

        return true;
    }

    private boolean swapHands() {
        this.swapInProgress = true;
        if (!TickPacketOrderTracker.isTickClean()) {
            return false;
        }

        mc.player.connection.send(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
        ItemStack itemStack = mc.player.getMainHandItem();
        mc.player.setItemInHand(InteractionHand.MAIN_HAND, mc.player.getOffhandItem());
        mc.player.setItemInHand(InteractionHand.OFF_HAND, itemStack);
        return true;
    }

    private boolean swapSlotToOffhand(int i) {
        boolean flag = ServerManager.isDonut();
        if (flag) {
            this.swapInProgress = true;
        }

        if (flag && !TickPacketOrderTracker.isTickClean()) {
            return false;
        }

        int i2 = i >= 36 ? i - 36 : i;
        int i3 = -1;
        if (!flag) {
            InventoryUtil.swapToHand(i, InteractionHand.OFF_HAND);
            if (i >= 36 && i <= 44) {
                i3 = i2;
            }
        } else if (i2 < 9) {
            this.sendOffhandSwap(i2);
            i3 = i2;
        } else {
            if (!this.moveToHotbarSlot(i)) {
                return false;
            }

            this.sendOffhandSwap(8);
            i3 = 8;
        }

        if (i3 != -1) {
            Inventory playerInventory = mc.player.getInventory();
            ItemStack itemStack = playerInventory.getItem(i3);
            playerInventory.setItem(i3, mc.player.getOffhandItem());
            playerInventory.setItem(40, itemStack);
        }

        if (flag && i2 >= 9) {
            this.lastSourceSlot = 8;
            return true;
        } else {
            this.lastSourceSlot = i2;
            return true;
        }
    }

    private void sendOffhandSwap(int i) {
        ((ClientPlayerInteractionManagerAccessor)mc.gameMode).daamky$invokeSyncSelectedSlot();
        int i2 = InventoryUtil.getSelectedSlot();
        if (i != i2) {
            mc.player.connection.send(new ServerboundSetCarriedItemPacket(i));
        }

        mc.player.connection.send(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
        if (i != i2) {
            mc.player.connection.send(new ServerboundSetCarriedItemPacket(i2));
        }
    }

    private int findTotemSlot() {
        int i = this.talisman.getValue() ? this.findTalismanSlot() : -1;
        return i != -1 ? i : InventoryUtil.findItemSlotId(Items.TOTEM_OF_UNDYING, this.options.has("save_enchanted"), true);
    }

    public boolean isInDanger() {
        if (ServerManager.isNullWorld()) {
            return false;
        }

        boolean flag = mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
        boolean flag2 = this.checks.has("golden_hearts") && System.currentTimeMillis() - this.lastTotemPopTime > 5000L;
        float f = mc.player.getHealth() + (flag2 ? mc.player.getAbsorptionAmount() : 0.0F);
        if (f <= (flag ? this.healthElytra.getValue() : this.health.getValue())) {
            return true;
        }

        boolean flag3 = this.checks.has("fall") && mc.player.fallDistance > 5.0;
        boolean flag4;
        if (this.options.has("no_ball_switch") && !flag3) {
            flag4 = mc.player.getOffhandItem().is(Items.PLAYER_HEAD);
        } else {
            flag4 = false;
        }

        return flag4 ? false : this.isFallDangerous() || this.isMaceThreat() || this.isEntityThreat() || this.isAnchorNearby();
    }

    private boolean isFallDangerous() {
        if (!this.checks.has("fall")) {
            return false;
        } else if (mc.player.fallDistance <= 10.0) {
            return false;
        } else {
            return mc.player.isFallFlying() || mc.player.isInWater() || mc.player.hasEffect(MobEffects.SLOW_FALLING)
                ? false
                : !this.hasSafeLanding();
        }
    }

    private boolean hasSafeLanding() {
        MutableBlockPos mutable = mc.player.blockPosition().mutable();
        int i = mc.level.getMinY();

        while (mutable.getY() > i) {
            mutable.move(Direction.DOWN);
            BlockState blockState = mc.level.getBlockState(mutable);
            if (!blockState.getFluidState().isEmpty()) {
                return true;
            }

            if (blockState.is(Blocks.SLIME_BLOCK)) {
                if (!mc.player.isShiftKeyDown()) {
                    return true;
                }

                return false;
            }

            if (blockState.is(Blocks.POWDER_SNOW) || blockState.is(Blocks.COBWEB) || blockState.is(Blocks.SWEET_BERRY_BUSH) || blockState.is(Blocks.SCAFFOLDING)) {
                return true;
            }

            if (!blockState.getCollisionShape(mc.level, mutable).isEmpty()) {
                return false;
            }
        }

        return false;
    }

    private boolean isMaceThreat() {
        if (!this.mace.isEnabled()) {
            return false;
        }

        if (this.macePvp.getValue() && !ServerManager.isInPvp()) {
            return false;
        }

        if (mc.player.getHealth() + mc.player.getAbsorptionAmount() > this.hpMace.getValue()) {
            return false;
        }

        float f = this.distMace.getValue();
        float f2 = this.distMaceY.getValue();

        for (Player playerEntity : mc.level.players()) {
            if (playerEntity != mc.player
                && !Daamky.getInstance().getFriendManager().isFriend(playerEntity.getGameProfile().name())
                && playerEntity.getMainHandItem().is(Items.MACE)
                && !(this.getFallDistance(playerEntity) <= 0.5)) {
                double d = playerEntity.getX() - mc.player.getX();
                double d2 = playerEntity.getZ() - mc.player.getZ();
                if (!(d * d + d2 * d2 > f * f)
                    && !(Math.abs(playerEntity.getY() - mc.player.getY()) > f2)
                    && (this.maceWalls.getValue() || this.canSee(playerEntity))) {
                    return true;
                }
            }
        }

        return false;
    }

    private void updatePeakHeights() {
        if (!this.mace.isEnabled()) {
            if (!this.peakYByPlayer.isEmpty()) {
                this.peakYByPlayer.clear();
            }
        } else {
            this.airbornePlayers.clear();

            for (Player playerEntity : mc.level.players()) {
                if (playerEntity != mc.player && !playerEntity.onGround() && !playerEntity.isInWater() && !playerEntity.onClimbable()) {
                    UUID uuid = playerEntity.getUUID();
                    this.airbornePlayers.add(uuid);
                    this.peakYByPlayer.merge(uuid, playerEntity.getY(), Math::max);
                }
            }

            this.peakYByPlayer.keySet().retainAll(this.airbornePlayers);
        }
    }

    private double getFallDistance(Player playerEntity) {
        return this.peakYByPlayer.getOrDefault(playerEntity.getUUID(), playerEntity.getY()) - playerEntity.getY();
    }

    private boolean canSee(Player playerEntity) {
        BlockHitResult blockHitResult = mc.level.clip(new ClipContext(mc.player.getEyePosition(), playerEntity.getEyePosition(), Block.COLLIDER, Fluid.NONE, mc.player));
        return blockHitResult.getType() == Type.MISS;
    }

    private boolean isEntityThreat() {
        boolean flag = this.checks.has("crystals");
        boolean flag2 = this.tnt.isEnabled();
        boolean flag3 = this.trident.isEnabled();
        if (!flag && !flag2 && !flag3) {
            return false;
        }

        float f = this.distTNT.getValue();
        float f2 = this.distTrident.getValue();

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (flag && entity instanceof EndCrystal && mc.player.distanceTo(entity) <= 6.0F) {
                return true;
            }

            if (flag2 && this.isPrimedExplosive(entity) && mc.player.distanceTo(entity) <= f) {
                return true;
            }

            if (flag3 && entity instanceof ThrownTrident tridentEntity && !tridentEntity.noPhysics && !this.isFriendlyTrident(tridentEntity) && mc.player.distanceTo(tridentEntity) <= f2) {
                return true;
            }
        }

        return false;
    }

    private boolean isPrimedExplosive(Entity entity) {
        return entity instanceof PrimedTnt ? ((PrimedTnt)entity).getFuse() > 0 : entity instanceof MinecartTNT && ((MinecartTNT)entity).isPrimed();
    }

    private boolean isFriendlyTrident(ThrownTrident tridentEntity) {
        Entity entity = tridentEntity.getOwner();
        if (entity == null) {
            return false;
        } else {
            return entity == mc.player
                ? true
                : entity instanceof Player playerEntity && Daamky.getInstance().getFriendManager().isFriend(playerEntity.getGameProfile().name());
        }
    }

    private boolean isAnchorNearby() {
        if (!this.checks.has("anchor")) {
            return false;
        }

        BlockPos blockPos = mc.player.blockPosition();

        for (BlockPos blockPos2 : BlockPos.betweenClosed(blockPos.offset(-6, -6, -6), blockPos.offset(6, 6, 6))) {
            if (mc.level.getBlockState(blockPos2).is(Blocks.RESPAWN_ANCHOR)) {
                return true;
            }
        }

        return false;
    }

    private boolean isHoldingTotem() {
        return this.isValidTotem(mc.player.getOffhandItem()) || this.isValidTotem(mc.player.getMainHandItem());
    }

    private boolean isValidTotem(ItemStack itemStack) {
        if (!itemStack.is(Items.TOTEM_OF_UNDYING)) {
            return false;
        }

        if (this.talisman.getValue()) {
            if (this.isTalisman(itemStack)) {
                return true;
            }

            if (this.findTalismanSlot() != -1) {
                return false;
            }
        }

        boolean flag;
        if (this.options.has("save_enchanted")) {
            flag = itemStack.hasFoil();
        } else {
            flag = false;
        }

        return !flag || InventoryUtil.findItemSlotId(Items.TOTEM_OF_UNDYING, true, false) == -1;
    }

    private int findTalismanSlot() {
        Inventory playerInventory = mc.player.getInventory();

        for (int i = 0; i < 36; i++) {
            ItemStack itemStack = playerInventory.getItem(i);
            if (itemStack.is(Items.TOTEM_OF_UNDYING) && this.isTalisman(itemStack)) {
                if (i < 9) {
                    return i + 36;
                }

                return i;
            }
        }

        return -1;
    }

    private boolean isTalisman(ItemStack itemStack) {
        AutoBuyManager autoBuyManager = Daamky.getInstance().getAutoBuyManager();
        if (autoBuyManager == null) {
            return false;
        }

        AutoBuyItem autoBuyItem = autoBuyManager.findMatch(itemStack);
        return autoBuyItem != null && autoBuyItem.getId().equals(this.talismanType.getValue());
    }

    private boolean isTotemOnCooldown() {
        int i = mc.player.getInventory().getContainerSize();

        for (int i2 = 0; i2 < i; i2++) {
            ItemStack itemStack = mc.player.getInventory().getItem(i2);
            if (itemStack.is(Items.TOTEM_OF_UNDYING) && mc.player.getCooldowns().isOnCooldown(itemStack)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public void toggle() {
        super.toggle();
        this.swapBackSlot = -1;
        this.cancelMoveTicks = 0;
        this.lastTotemPopTime = 0L;
        this.lastSwapTime = 0L;
        this.swapInProgress = false;
        this.peakYByPlayer.clear();
    }

    public NumberSetting getHealth() {
        return this.health;
    }

    public NumberSetting getHealthElytra() {
        return this.healthElytra;
    }

    public MultiSetting getChecks() {
        return this.checks;
    }

    public MultiSetting getOptions() {
        return this.options;
    }

    public BooleanSetting getTalisman() {
        return this.talisman;
    }

    public ModeSetting getTalismanType() {
        return this.talismanType;
    }

    public GroupSetting getMace() {
        return this.mace;
    }

    public NumberSetting getDistMace() {
        return this.distMace;
    }

    public NumberSetting getDistMaceY() {
        return this.distMaceY;
    }

    public NumberSetting getHpMace() {
        return this.hpMace;
    }

    public BooleanSetting getMaceWalls() {
        return this.maceWalls;
    }

    public BooleanSetting getMacePvp() {
        return this.macePvp;
    }

    public GroupSetting getTnt() {
        return this.tnt;
    }

    public NumberSetting getDistTNT() {
        return this.distTNT;
    }

    public GroupSetting getTrident() {
        return this.trident;
    }

    public NumberSetting getDistTrident() {
        return this.distTrident;
    }

    public Map<UUID, Double> getPeakYByPlayer() {
        return this.peakYByPlayer;
    }

    public Set<UUID> getAirbornePlayers() {
        return this.airbornePlayers;
    }

    public int getLastSourceSlot() {
        return this.lastSourceSlot;
    }

    public int getSwapBackSlot() {
        return this.swapBackSlot;
    }

    public int getCancelMoveTicks() {
        return this.cancelMoveTicks;
    }

    public long getLastTotemPopTime() {
        return this.lastTotemPopTime;
    }

    public long getLastSwapTime() {
        return this.lastSwapTime;
    }

    public boolean isSwapInProgress() {
        return this.swapInProgress;
    }
}

package klodovka.daamky.client.feature.impl.combat;

import com.mojang.authlib.GameProfile;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.GameJoinEvent;
import klodovka.daamky.client.event.impl.HudPostRenderEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.ModeSetting;

@FeatureInfo(
    name = "AntiBot",
    description = "feature.impl.combat.antibot",
    displayName = "feature.impl.combat.antibot",
    category = Category.COMBAT,
    subcategory = Subcategory.COMBAT_TWEAKS
)
public final class AntiBot extends Feature {
    private final ModeSetting mode = new ModeSetting("antibot.mode", new String[]{"matrix", "normal"});
    private final Set<UUID> pendingProfiles = new HashSet<>();
    private final Set<UUID> botIds = new HashSet<>();
    private final Set<UUID> suspiciousArmorIds = new HashSet<>();

    public static AntiBot getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager == null ? null : featureManager.getFeature(AntiBot.class);
    }

    public static boolean isBotStatic(Player playerEntity) {
        AntiBot antiBot = getInstance();
        if (antiBot != null) {
            return antiBot.isEnabled() ? antiBot.isBot(playerEntity) : false;
        } else {
            return false;
        }
    }

    public boolean isBot(Player playerEntity) {
        ModeSetting modeSetting = this.mode;
        if (playerEntity != null) {
            boolean flag = modeSetting.is("normal");
            Set set = this.suspiciousArmorIds;
            if (flag) {
                boolean flag2 = ServerManager.isInvalidName(playerEntity.getGameProfile().name());
                Set set2 = this.botIds;
                if (!flag2) {
                    UUID uuid = playerEntity.getUUID();
                    return set2.contains(uuid);
                } else {
                    return true;
                }
            } else {
                UUID uuid2 = playerEntity.getUUID();
                return set.contains(uuid2);
            }
        } else {
            return false;
        }
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (this.mode.is("normal") && packetEvent.isReceive()) {
            if (packetEvent.getPacket() instanceof ClientboundPlayerInfoUpdatePacket playerListS2CPacket) {
                EnumSet enumSet = playerListS2CPacket.actions();
                Action action = Action.ADD_PLAYER;
                if (enumSet.contains(action)) {
                    this.handlePlayerListAdd(playerListS2CPacket);
                    return;
                }
            }

            Packet packet = packetEvent.getPacket();
            if (packet instanceof ClientboundPlayerInfoRemovePacket) {
                Iterator iterator2 = ((ClientboundPlayerInfoRemovePacket)packet).profileIds().iterator();
                if (iterator2.hasNext()) {
                    do {
                        UUID uuid = (UUID)iterator2.next();
                        this.pendingProfiles.remove(uuid);
                        this.botIds.remove(uuid);
                    } while (iterator2.hasNext());

                    return;
                }
            }
        }
    }

    @EventHandler
    public void onUpdate(HudPostRenderEvent hudPostRenderEvent) {
        ClientLevel clientWorld = mc.level;
        ModeSetting modeSetting = this.mode;
        if (clientWorld != null) {
            boolean flag = modeSetting.is("normal");
            Set set = this.pendingProfiles;
            if (flag) {
                if (!set.isEmpty()) {
                    Iterator iterator2 = mc.level.players().iterator();
                    if (iterator2.hasNext()) {
                        do {
                            Player playerEntity = (Player)iterator2.next();
                            UUID uuid = playerEntity.getUUID();
                            if (set.contains(uuid)) {
                                boolean flag2 = this.hasFullUnenchantedArmor(playerEntity);
                                Set set2 = this.botIds;
                                if (flag2) {
                                    UUID uuid2 = playerEntity.getUUID();
                                    set2.add(uuid2);
                                }

                                UUID uuid3 = playerEntity.getUUID();
                                set.remove(uuid3);
                            }
                        } while (iterator2.hasNext());
                    }
                }
            } else {
                Iterator iterator3 = mc.level.players().iterator();
                if (iterator3.hasNext()) {
                    do {
                        Player playerEntity2 = (Player)iterator3.next();
                        if (playerEntity2 != null) {
                            LocalPlayer clientPlayerEntity = mc.player;
                            if (playerEntity2 != clientPlayerEntity) {
                                boolean flag3 = this.hasSuspiciousArmor(playerEntity2);
                                Set set3 = this.suspiciousArmorIds;
                                if (!flag3) {
                                    UUID uuid4 = playerEntity2.getUUID();
                                    set3.remove(uuid4);
                                } else {
                                    UUID uuid5 = playerEntity2.getUUID();
                                    set3.add(uuid5);
                                }
                            }
                        }
                    } while (iterator3.hasNext());
                }
            }
        }
    }

    @EventHandler
    public void onWorldChange(GameJoinEvent gameJoinEvent) {
        this.reset();
    }

    private void handlePlayerListAdd(ClientboundPlayerInfoUpdatePacket playerListS2CPacket) {
        if (mc.getConnection() != null) {
            Iterator iterator2 = playerListS2CPacket.newEntries().iterator();
            if (iterator2.hasNext()) {
                do {
                    Entry entry = (Entry)iterator2.next();
                    GameProfile gameProfile = entry.profile();
                    if (gameProfile != null && entry.latency() >= 5 && gameProfile.properties().isEmpty()) {
                        boolean flag = this.hasDuplicateName(gameProfile);
                        Set set = this.botIds;
                        Set set2 = this.pendingProfiles;
                        if (!flag) {
                            UUID uuid = gameProfile.id();
                            set2.add(uuid);
                        } else {
                            UUID uuid2 = gameProfile.id();
                            set.add(uuid2);
                        }
                    }
                } while (iterator2.hasNext());
            }
        }
    }

    private boolean hasDuplicateName(GameProfile gameProfile) {
        Stream<PlayerInfo> stream2 = mc.getConnection().getOnlinePlayers().stream();
        Predicate<PlayerInfo> predicate = playerListEntry -> playerListEntry.getProfile().name().equals(gameProfile.name()) && !playerListEntry.getProfile().id().equals(gameProfile.id());
        return stream2.filter(predicate).count() == 1L;
    }

    private boolean hasFullUnenchantedArmor(Player playerEntity) {
        EquipmentSlot equipmentSlot = EquipmentSlot.HEAD;
        ItemStack itemStack = playerEntity.getItemBySlot(equipmentSlot);
        if (this.isUnenchantedArmor(itemStack)) {
            EquipmentSlot equipmentSlot2 = EquipmentSlot.CHEST;
            ItemStack itemStack2 = playerEntity.getItemBySlot(equipmentSlot2);
            if (this.isUnenchantedArmor(itemStack2)) {
                EquipmentSlot equipmentSlot3 = EquipmentSlot.LEGS;
                ItemStack itemStack3 = playerEntity.getItemBySlot(equipmentSlot3);
                if (this.isUnenchantedArmor(itemStack3)) {
                    EquipmentSlot equipmentSlot4 = EquipmentSlot.FEET;
                    ItemStack itemStack4 = playerEntity.getItemBySlot(equipmentSlot4);
                    return this.isUnenchantedArmor(itemStack4);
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

    private boolean isUnenchantedArmor(ItemStack itemStack) {
        DataComponentType<Equippable> componentType = DataComponents.EQUIPPABLE;
        Equippable equippableComponent = itemStack.get(componentType);
        if (equippableComponent != null) {
            return equippableComponent.slot().isArmor() ? !itemStack.isEnchanted() : false;
        } else {
            return false;
        }
    }

    private boolean hasSuspiciousArmor(Player playerEntity) {
        EquipmentSlot equipmentSlot = EquipmentSlot.HEAD;
        ItemStack itemStack = playerEntity.getItemBySlot(equipmentSlot);
        EquipmentSlot equipmentSlot2 = EquipmentSlot.CHEST;
        ItemStack itemStack2 = playerEntity.getItemBySlot(equipmentSlot2);
        EquipmentSlot equipmentSlot3 = EquipmentSlot.LEGS;
        ItemStack itemStack3 = playerEntity.getItemBySlot(equipmentSlot3);
        EquipmentSlot equipmentSlot4 = EquipmentSlot.FEET;
        ItemStack itemStack4 = playerEntity.getItemBySlot(equipmentSlot4);
        byte b;
        if (!itemStack.isEmpty()) {
            if (!itemStack2.isEmpty()) {
                if (!itemStack3.isEmpty()) {
                    b = (byte)(itemStack4.isEmpty() ? 1 : 0);
                } else {
                    b = 1;
                }
            } else {
                b = 1;
            }
        } else {
            b = 1;
        }

        byte b2;
        if (itemStack.isEnchantable()) {
            if (itemStack2.isEnchantable()) {
                if (itemStack3.isEnchantable()) {
                    b2 = (byte)(itemStack4.isEnchantable() ? 0 : 1);
                } else {
                    b2 = 1;
                }
            } else {
                b2 = 1;
            }
        } else {
            b2 = 1;
        }

        if (!itemStack.isDamaged() && !itemStack2.isDamaged() && !itemStack3.isDamaged() && !itemStack4.isDamaged()) {
            Item item = Items.LEATHER_BOOTS;
            if (!itemStack4.is(item)) {
                Item item2 = Items.LEATHER_LEGGINGS;
                if (!itemStack3.is(item2)) {
                    Item item3 = Items.LEATHER_CHESTPLATE;
                    if (!itemStack2.is(item3)) {
                        Item item4 = Items.LEATHER_HELMET;
                        if (!itemStack.is(item4)) {
                            Item item5 = Items.IRON_BOOTS;
                            if (!itemStack4.is(item5)) {
                                Item item6 = Items.IRON_LEGGINGS;
                                if (!itemStack3.is(item6)) {
                                    Item item7 = Items.IRON_CHESTPLATE;
                                    if (!itemStack2.is(item7)) {
                                        Item item8 = Items.IRON_HELMET;
                                        int i = itemStack.is(item8) ? 0 : 1;
                                        if (!playerEntity.getOffhandItem().isEmpty() || playerEntity.getMainHandItem().isEmpty()) {
                                            return false;
                                        }

                                        int i2 = b | b2;
                                        if ((i | i2) != 0) {
                                            return false;
                                        }

                                        return playerEntity.getFoodData().getFoodLevel() == 20;
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!playerEntity.getOffhandItem().isEmpty() || playerEntity.getMainHandItem().isEmpty()) {
                return false;
            }

            int i3 = b | b2;
            return (0 | i3) != 0 ? false : playerEntity.getFoodData().getFoodLevel() == 20;
        } else {
            Item item9 = Items.LEATHER_BOOTS;
            if (!itemStack4.is(item9)) {
                Item item10 = Items.LEATHER_LEGGINGS;
                if (!itemStack3.is(item10)) {
                    Item item11 = Items.LEATHER_CHESTPLATE;
                    if (!itemStack2.is(item11)) {
                        Item item12 = Items.LEATHER_HELMET;
                        if (!itemStack.is(item12)) {
                            Item item13 = Items.IRON_BOOTS;
                            if (!itemStack4.is(item13)) {
                                Item item14 = Items.IRON_LEGGINGS;
                                if (!itemStack3.is(item14)) {
                                    Item item15 = Items.IRON_CHESTPLATE;
                                    if (!itemStack2.is(item15)) {
                                        Item item16 = Items.IRON_HELMET;
                                        itemStack.is(item16);
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (playerEntity.getOffhandItem().isEmpty()) {
                playerEntity.getMainHandItem().isEmpty();
                return false;
            } else {
                return false;
            }
        }
    }

    private void reset() {
        this.pendingProfiles.clear();
        this.botIds.clear();
        this.suspiciousArmorIds.clear();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        this.reset();
    }

    @Override
    public void onEnable() {
        super.onEnable();
        this.reset();
    }
}

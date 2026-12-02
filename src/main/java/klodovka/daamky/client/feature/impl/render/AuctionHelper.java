package klodovka.daamky.client.feature.impl.render;

import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Holder;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.CloseScreenEvent;
import klodovka.daamky.client.event.impl.GameJoinEvent;
import klodovka.daamky.client.event.impl.HandledScreenRenderEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.ScreenKeyEvent;
import klodovka.daamky.client.event.impl.ScreenMouseClickEvent;
import klodovka.daamky.client.event.impl.SlotClickEvent;
import klodovka.daamky.client.event.impl.WorldTickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.server.auction.AuctionLoreUtil;
import klodovka.daamky.client.server.auction.AuctionPriceParser;
import klodovka.daamky.client.server.auction.SafeBuyLimitTracker;
import klodovka.daamky.client.server.auction.SafeBuyLimitWidget;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ColorSetting;
import klodovka.daamky.client.setting.KeybindSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.Unit;
import klodovka.daamky.client.ui.notification.NotificationType;
import klodovka.daamky.client.util.chat.NotificationUtil;
import klodovka.daamky.client.util.color.ColorUtil;

@FeatureInfo(
    name = "AuctionHelper",
    description = "feature.impl.render.auctionhelper",
    displayName = "feature.impl.render.auctionhelper",
    category = Category.VISUALS,
    subcategory = Subcategory.HUD_HELPERS
)
public class AuctionHelper extends Feature {
    private static final Pattern AH_SEARCH_PATTERN = Pattern.compile("^(?:ah|auction)\\s+search\\s+(.+)$", 2);
    private static final Pattern AH_QUERY_PATTERN = Pattern.compile("^(?:ah|auction)\\s+(?!sell(?:\\s|$))(.+)$", 2);
    private static final Pattern AH_COMMAND_PATTERN = Pattern.compile("^(?:ah|auction)(?:\\s|$)", 2);
    private final AuctionPriceParser priceParser = new AuctionPriceParser();
    private Slot cheapestSlot;
    private Slot costEffectiveSlot;
    private final ColorSetting cheapestColor = new ColorSetting("auctionhelper.cheapestColor", -11796661);
    private final ColorSetting costEffectiveColor = new ColorSetting("auctionhelper.costEffectiveColor", -46261);
    private final KeybindSetting ahSearchBind = new KeybindSetting("auctionhelper.ahSearchBind");
    private final BooleanSetting safeBuy = new BooleanSetting("auctionhelper.safeBuy", false);
    private final NumberSetting safeBuyTolerance = new NumberSetting("auctionhelper.safeBuyTolerance", 4.0F, 0.0F, 15.0F, 1.0F, Unit.PERCENT)
        .setVisibleWhen(this.safeBuy::getValue);
    private final SafeBuyLimitTracker safeBuyTracker = new SafeBuyLimitTracker(() -> this.safeBuyTolerance.getValue().intValue());
    private final SafeBuyLimitWidget safeBuyOverlay = new SafeBuyLimitWidget(this.safeBuyTracker);
    private final BooleanSetting checkDurability = new BooleanSetting("auctionhelper.checkDurability", false);
    private final BooleanSetting checkEnchants = new BooleanSetting("auctionhelper.checkEnchants", false);
    private final BooleanSetting checkBalance = new BooleanSetting("auctionhelper.checkBalance", false);
    private final BooleanSetting checkFilters = new BooleanSetting("auctionhelper.checkFilters", false);
    private final MultiSetting armorChecks = new MultiSetting(
            "auctionhelper.armorChecks",
            BooleanSetting.of("protection", false),
            BooleanSetting.of("unbreaking", false),
            BooleanSetting.of("mending", false),
            BooleanSetting.of("noThorns", false)
        )
        .setVisibleWhen(this.checkFilters::getValue);
    private final NumberSetting protectionLevel = new NumberSetting("auctionhelper.protectionLevel", 4.0F, 1.0F, 5.0F, 1.0F)
        .setVisibleWhen(() -> this.checkFilters.getValue() && this.armorChecks.has("protection") ? true : false);
    private final NumberSetting armorUnbreakingLevel = new NumberSetting("auctionhelper.armorUnbreakingLevel", 3.0F, 1.0F, 3.0F, 1.0F)
        .setVisibleWhen(() -> this.checkFilters.getValue() && this.armorChecks.has("unbreaking") ? true : false);
    private final MultiSetting swordChecks = new MultiSetting(
            "auctionhelper.swordChecks", BooleanSetting.of("sharpness", false), BooleanSetting.of("unbreaking", false), BooleanSetting.of("mending", false)
        )
        .setVisibleWhen(this.checkFilters::getValue);
    private final NumberSetting sharpnessLevel = new NumberSetting("auctionhelper.sharpnessLevel", 5.0F, 1.0F, 7.0F, 1.0F)
        .setVisibleWhen(() -> this.checkFilters.getValue() && this.swordChecks.has("sharpness") ? true : false);
    private final NumberSetting swordUnbreakingLevel = new NumberSetting("auctionhelper.swordUnbreakingLevel", 3.0F, 1.0F, 3.0F, 1.0F)
        .setVisibleWhen(() -> this.checkFilters.getValue() && this.swordChecks.has("unbreaking") ? true : false);
    private final MultiSetting potionsChecks = new MultiSetting(
            "auctionhelper.potionsChecks",
            BooleanSetting.of("strength", false),
            BooleanSetting.of("speed", false),
            BooleanSetting.of("healthBoost", false),
            BooleanSetting.of("instantHealth", false),
            BooleanSetting.of("regeneration", false),
            BooleanSetting.of("poison", false),
            BooleanSetting.of("slowness", false),
            BooleanSetting.of("weakness", false),
            BooleanSetting.of("wither", false)
        )
        .setVisibleWhen(this.checkFilters::getValue);
    private final NumberSetting strengthLevel = new NumberSetting("auctionhelper.strengthLevel", 3.0F, 1.0F, 4.0F, 1.0F)
        .setVisibleWhen(() -> this.checkFilters.getValue() && this.potionsChecks.has("strength") ? true : false);
    private final NumberSetting speedLevel = new NumberSetting("auctionhelper.speedLevel", 2.0F, 1.0F, 3.0F, 1.0F)
        .setVisibleWhen(() -> this.checkFilters.getValue() && this.potionsChecks.has("speed") ? true : false);
    private final NumberSetting healthBoostLevel = new NumberSetting("auctionhelper.healthBoostLevel", 3.0F, 1.0F, 3.0F, 1.0F)
        .setVisibleWhen(() -> this.checkFilters.getValue() && this.potionsChecks.has("healthBoost") ? true : false);
    private final NumberSetting instantHealthLevel = new NumberSetting("auctionhelper.instantHealthLevel", 2.0F, 1.0F, 2.0F, 1.0F)
        .setVisibleWhen(() -> this.checkFilters.getValue() && this.potionsChecks.has("instantHealth") ? true : false);
    private final NumberSetting regenerationLevel = new NumberSetting("auctionhelper.regenerationLevel", 2.0F, 1.0F, 3.0F, 1.0F)
        .setVisibleWhen(() -> this.checkFilters.getValue() && this.potionsChecks.has("regeneration") ? true : false);
    private final NumberSetting poisonLevel = new NumberSetting("auctionhelper.poisonLevel", 2.0F, 1.0F, 2.0F, 1.0F)
        .setVisibleWhen(() -> this.checkFilters.getValue() && this.potionsChecks.has("poison") ? true : false);
    private final NumberSetting slownessLevel = new NumberSetting("auctionhelper.slownessLevel", 4.0F, 1.0F, 4.0F, 1.0F)
        .setVisibleWhen(() -> this.checkFilters.getValue() && this.potionsChecks.has("slowness") ? true : false);
    private final NumberSetting weaknessLevel = new NumberSetting("auctionhelper.weaknessLevel", 3.0F, 1.0F, 3.0F, 1.0F)
        .setVisibleWhen(() -> this.checkFilters.getValue() && this.potionsChecks.has("weakness") ? true : false);
    private final NumberSetting witherLevel = new NumberSetting("auctionhelper.witherLevel", 5.0F, 1.0F, 5.0F, 1.0F)
        .setVisibleWhen(() -> this.checkFilters.getValue() && this.potionsChecks.has("wither") ? true : false);
    private int cachedBalance = -1;

    public static AuctionHelper getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(AuctionHelper.class);
    }

    @EventHandler
    public void onKeyPress(ScreenMouseClickEvent screenMouseClickEvent) {
        if (screenMouseClickEvent.isPress() && screenMouseClickEvent.getScreen() == null) {
            if (this.ahSearchBind.matchesKey(screenMouseClickEvent.getButton())) {
                this.searchHeldItem();
            }
        }
    }

    @EventHandler
    public void onMousePress(ScreenKeyEvent screenKeyEvent) {
        if (screenKeyEvent.isPress() && screenKeyEvent.getScreen() == null) {
            if (this.ahSearchBind.matchesKey(screenKeyEvent.getKey())) {
                this.searchHeldItem();
            }
        }
    }

    private void searchHeldItem() {
        if (mc.player != null && mc.getConnection() != null) {
            ItemStack itemStack = mc.player.getMainHandItem();
            if (!itemStack.isEmpty()) {
                String string = itemStack.getHoverName().getString();
                String string2 = ChatFormatting.stripFormatting(string);
                if (string2 != null) {
                    String string3 = string2.replaceAll("[^a-zA-ZР°-СЏРђ-РЇС‘РЃ ]", "").trim();
                    if (!string3.isEmpty()) {
                        ClientPacketListener clientPlayNetworkHandler = mc.getConnection();
                        if (ServerManager.isDonut()) {
                            clientPlayNetworkHandler.sendCommand("ah " + string3);
                        } else {
                            clientPlayNetworkHandler.sendCommand("ah search " + string3);
                        }
                    }
                }
            }
        }
    }

    @EventHandler
    public void onScreenTick(WorldTickEvent worldTickEvent) {
        if (mc.gui.screen() instanceof ContainerScreen genericContainerScreen && isAuctionScreen(genericContainerScreen)) {
            this.updateHighlights(genericContainerScreen);
        } else {
            this.cheapestSlot = null;
            this.costEffectiveSlot = null;
            if (mc.gui.screen() instanceof AbstractContainerScreen && !(mc.gui.screen() instanceof InventoryScreen)) {
                this.safeBuyTracker.touch();
            }
        }
    }

    @EventHandler
    public void onContainerRender(HandledScreenRenderEvent handledScreenRenderEvent) {
        if (mc.gui.screen() instanceof ContainerScreen genericContainerScreen && isAuctionScreen(genericContainerScreen)) {
            NonNullList defaultedList = genericContainerScreen.getMenu().slots;
            Slot slot = defaultedList.contains(this.cheapestSlot) ? this.cheapestSlot : null;
            Slot slot2 = defaultedList.contains(this.costEffectiveSlot) ? this.costEffectiveSlot : null;
            if (slot != null && slot.equals(slot2)) {
                this.highlightSlot(handledScreenRenderEvent, slot, this.pulseColor(-14774017));
            } else {
                if (slot != null) {
                    this.highlightSlot(handledScreenRenderEvent, slot, this.pulseColor(this.cheapestColor.getValue()));
                }

                if (slot2 != null) {
                    this.highlightSlot(handledScreenRenderEvent, slot2, this.pulseColor(this.costEffectiveColor.getValue()));
                }
            }
        }
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isSend()) {
            Packet packet = packetEvent.getPacket();
            String string = packet instanceof ServerboundChatCommandPacket
                ? ((ServerboundChatCommandPacket)packet).command()
                : (packet instanceof ServerboundChatCommandSignedPacket ? ((ServerboundChatCommandSignedPacket)packet).command() : null);
            if (string != null) {
                int i = mc.player == null ? -1 : mc.player.containerMenu.containerId;
                Matcher matcher2 = AH_SEARCH_PATTERN.matcher(string.trim());
                Matcher matcher3 = AH_QUERY_PATTERN.matcher(string.trim());
                if (matcher2.matches()) {
                    this.safeBuyTracker.setPendingSearch(matcher2.group(1), i);
                } else if (ServerManager.isDonut() && matcher3.matches()) {
                    this.safeBuyTracker.setPendingSearch(matcher3.group(1), i);
                } else {
                    if (AH_COMMAND_PATTERN.matcher(string.trim()).lookingAt()) {
                        this.safeBuyTracker.setPendingSearch("", i);
                    }
                }
            }
        }
    }

    @EventHandler
    public void onScreenClose(CloseScreenEvent closeScreenEvent) {
        if (closeScreenEvent.getScreen() instanceof AbstractContainerScreen && !(closeScreenEvent.getScreen() instanceof InventoryScreen)) {
            this.safeBuyTracker.clear();
        }
    }

    @EventHandler
    public void onWorldChange(GameJoinEvent gameJoinEvent) {
        this.safeBuyTracker.clear();
    }

    @EventHandler
    public void onSlotClick(SlotClickEvent slotClickEvent) {
        if (this.safeBuy.getValue() && mc.gui.screen() instanceof ContainerScreen genericContainerScreen && isAuctionScreen(genericContainerScreen)) {
            AbstractContainerMenu screenHandler = genericContainerScreen.getMenu();
            int i = slotClickEvent.getSlotId();
            if (slotClickEvent.getSyncId() == screenHandler.containerId && i >= 0 && i < Math.min(45, screenHandler.slots.size() - 36)) {
                ItemStack itemStack = screenHandler.getSlot(i).getItem();
                if (this.safeBuyTracker.isOverLimit(itemStack)) {
                    slotClickEvent.cancel();
                    String string = AuctionLoreUtil.formatNumber(this.priceParser.getPrice(itemStack) / itemStack.getCount());
                    String string2 = AuctionLoreUtil.formatNumber(this.safeBuyTracker.getEffectiveLimit());
                    NotificationUtil.notifyKeyed(
                        NotificationType.WARNING,
                        this.getDisplayName(),
                        String.format(Language.translate("auctionhelper.safeBuy.blocked", "РџРѕРєСѓРїРєР° РѕС‚РјРµРЅРµРЅР°: %s Р·Р° С€С‚. РґРѕСЂРѕР¶Рµ РІР°С€РµРіРѕ Р»РёРјРёС‚Р° %s"), string, string2)
                    );
                }
            }
        }
    }

    public SafeBuyLimitWidget getSafeBuyOverlay(AbstractContainerScreen<?> handledScreen) {
        boolean flag;
        if (this.isEnabled() && this.safeBuy.getValue() && handledScreen instanceof ContainerScreen && isAuctionScreen((ContainerScreen)handledScreen)) {
            flag = this.safeBuyTracker.hasData();
        } else {
            flag = false;
        }

        return flag ? this.safeBuyOverlay : null;
    }

    private int pulseColor(int i) {
        float f = 0.4F + 0.6F * (float)Math.abs(Math.sin(System.currentTimeMillis() / 10.0 * Math.PI / 180.0));
        return ColorUtil.multiplyAlpha(i, f);
    }

    private Slot findCheapestSlot(List<Slot> slots) {
        return slots.stream()
            .filter(this::isEligibleSlot)
            .min(Comparator.comparingInt(slot2 -> this.priceParser.getPrice(slot2.getItem())))
            .orElse(null);
    }

    private Slot findCostEffectiveSlot(List<Slot> slots) {
        return slots.stream()
            .filter(this::isEligibleStackSlot)
            .min(Comparator.comparingInt(slot2 -> this.priceParser.getPrice(slot2.getItem()) / slot2.getItem().getCount()))
            .orElse(null);
    }

    private boolean isEligibleSlot(Slot slot) {
        if (slot == null || !slot.hasItem()) {
            return false;
        } else if (this.isUnavailableLot(slot.getItem())) {
            return false;
        } else {
            return !this.passesChecks(slot.getItem()) ? false : this.priceParser.getPrice(slot.getItem()) >= 0;
        }
    }

    private boolean isEligibleStackSlot(Slot slot) {
        return this.isEligibleSlot(slot) && slot.getItem().getCount() > 1;
    }

    private void updateHighlights(ContainerScreen genericContainerScreen) {
        NonNullList defaultedList = genericContainerScreen.getMenu().slots;
        this.safeBuyTracker.onContainerUpdate(genericContainerScreen.getMenu().containerId, defaultedList);
        this.cachedBalance = this.checkBalance.getValue() ? this.getBalance() : -1;
        List list = defaultedList.subList(0, Math.max(0, Math.min(45, defaultedList.size() - 36)));
        this.cheapestSlot = this.findCheapestSlot(list);
        this.costEffectiveSlot = this.findCostEffectiveSlot(list);
    }

    private boolean passesChecks(ItemStack itemStack) {
        boolean flag;
        if (!this.checkDurability.getValue() && !this.checkEnchants.getValue() && !this.checkBalance.getValue() && !this.checkFilters.getValue()) {
            if (!this.safeBuy.getValue()) {
                return true;
            }

            flag = true;
        } else {
            flag = true;
        }

        if (this.checkDurability.getValue()) {
            flag = true & (!itemStack.isDamageableItem() || itemStack.getDamageValue() == 0);
        }

        if (this.checkEnchants.getValue()) {
            flag &= itemStack.isEnchanted();
        }

        if (this.checkBalance.getValue()) {
            int i = this.priceParser.getPrice(itemStack);
            flag &= this.cachedBalance != -1 && i != -1 && i < this.cachedBalance;
        }

        if (this.checkFilters.getValue()) {
            flag &= this.passesFilters(itemStack);
        }

        if (this.safeBuy.getValue()) {
            if (!this.safeBuyTracker.isOverLimit(itemStack)) {
                return flag;
            }

            flag = false;
        }

        return flag;
    }

    private boolean passesFilters(ItemStack itemStack) {
        boolean flag;
        if (this.isArmor(itemStack) && this.armorChecks.hasAnySelected()) {
            flag = true;
            if (this.armorChecks.has("protection")) {
                flag = true & this.getEnchantLevel(itemStack, Enchantments.PROTECTION) >= this.protectionLevel.getValue().intValue();
            }

            if (this.armorChecks.has("unbreaking")) {
                flag &= this.getEnchantLevel(itemStack, Enchantments.UNBREAKING) >= this.armorUnbreakingLevel.getValue().intValue();
            }

            if (this.armorChecks.has("mending")) {
                flag &= this.getEnchantLevel(itemStack, Enchantments.MENDING) >= 1;
            }

            if (this.armorChecks.has("noThorns")) {
                if (this.getEnchantLevel(itemStack, Enchantments.THORNS) == 0) {
                    return flag;
                }

                flag = false;
            }
        } else if (this.isSword(itemStack) && this.swordChecks.hasAnySelected()) {
            flag = true;
            if (this.swordChecks.has("sharpness")) {
                flag = true & this.getEnchantLevel(itemStack, Enchantments.SHARPNESS) >= this.sharpnessLevel.getValue().intValue();
            }

            if (this.swordChecks.has("unbreaking")) {
                flag &= this.getEnchantLevel(itemStack, Enchantments.UNBREAKING) >= this.swordUnbreakingLevel.getValue().intValue();
            }

            if (this.swordChecks.has("mending")) {
                if (this.getEnchantLevel(itemStack, Enchantments.MENDING) >= 1) {
                    return flag;
                }

                return false;
            }
        } else {
            if (!this.isPotion(itemStack) || !this.potionsChecks.hasAnySelected()) {
                return true;
            }

            flag = true;
            if (this.potionsChecks.has("strength")) {
                flag = true & this.hasEffectLevel(itemStack, MobEffects.STRENGTH, this.strengthLevel);
            }

            if (this.potionsChecks.has("speed")) {
                flag &= this.hasEffectLevel(itemStack, MobEffects.SPEED, this.speedLevel);
            }

            if (this.potionsChecks.has("healthBoost")) {
                flag &= this.hasEffectLevel(itemStack, MobEffects.HEALTH_BOOST, this.healthBoostLevel);
            }

            if (this.potionsChecks.has("instantHealth")) {
                flag &= this.hasEffectLevel(itemStack, MobEffects.INSTANT_HEALTH, this.instantHealthLevel);
            }

            if (this.potionsChecks.has("regeneration")) {
                flag &= this.hasEffectLevel(itemStack, MobEffects.REGENERATION, this.regenerationLevel);
            }

            if (this.potionsChecks.has("poison")) {
                flag &= this.hasEffectLevel(itemStack, MobEffects.POISON, this.poisonLevel);
            }

            if (this.potionsChecks.has("slowness")) {
                flag &= this.hasEffectLevel(itemStack, MobEffects.SLOWNESS, this.slownessLevel);
            }

            if (this.potionsChecks.has("weakness")) {
                flag &= this.hasEffectLevel(itemStack, MobEffects.WEAKNESS, this.weaknessLevel);
            }

            if (this.potionsChecks.has("wither")) {
                return flag & this.hasEffectLevel(itemStack, MobEffects.WITHER, this.witherLevel);
            }
        }

        return flag;
    }

    private boolean hasEffectLevel(ItemStack itemStack, Holder<MobEffect> registryEntry, NumberSetting numberSetting) {
        int i = this.getEffectLevel(itemStack, registryEntry);
        return i == 0 || i >= numberSetting.getValue().intValue();
    }

    private boolean isArmor(ItemStack itemStack) {
        return itemStack.is(ItemTags.ARMOR_ENCHANTABLE);
    }

    private boolean isSword(ItemStack itemStack) {
        return itemStack.is(ItemTags.SWORDS);
    }

    private boolean isPotion(ItemStack itemStack) {
        return itemStack.is(Items.POTION) || itemStack.is(Items.SPLASH_POTION) || itemStack.is(Items.LINGERING_POTION);
    }

    private int getEnchantLevel(ItemStack itemStack, ResourceKey<Enchantment> registryKey) {
        if (mc.level == null) {
            return 0;
        }

        Reference reference = mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(registryKey);
        return EnchantmentHelper.getItemEnchantmentLevel(reference, itemStack);
    }

    private int getEffectLevel(ItemStack itemStack, Holder<MobEffect> registryEntry) {
        PotionContents potionContentsComponent = itemStack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);

        for (MobEffectInstance statusEffectInstance : potionContentsComponent.getAllEffects()) {
            if (statusEffectInstance.getEffect().equals(registryEntry)) {
                return statusEffectInstance.getAmplifier() + 1;
            }
        }

        return 0;
    }

    public int getBalance() {
        long l = ServerManager.getCoins();
        return l < 0L ? -1 : (int)Math.min(l, 2147483647L);
    }

    public static boolean isAuctionScreen(ContainerScreen genericContainerScreen) {
        String string = genericContainerScreen.getTitle().getString().toLowerCase(Locale.ROOT);
        return string.contains("Р°СѓРєС†РёРѕРЅ") || string.contains("auction") || string.contains("РїРѕРёСЃРє") || string.contains("вѓ") || string.contains("жјў");
    }

    private boolean isUnavailableLot(ItemStack itemStack) {
        if (itemStack != null && !itemStack.isEmpty()) {
            if (itemStack.is(Items.DYE.gray())) {
                return true;
            }

            String string = itemStack.getHoverName().getString().toLowerCase(Locale.ROOT);
            if (!string.contains("РЅРµ Р°РєС‚СѓР°Р»РµРЅ")) {
                if (string.contains("СѓР±СЂР°РЅРѕ СЃ РїСЂРѕРґР°Р¶Рё")) {
                    return true;
                }

                ItemLore loreComponent = itemStack.getComponents().get(DataComponents.LORE);
                if (loreComponent == null) {
                    return false;
                }

                Iterator iterator2 = loreComponent.lines().iterator();

                while (true) {
                    if (!iterator2.hasNext()) {
                        return false;
                    }

                    Component text = (Component)iterator2.next();
                    String string2 = text.getString().toLowerCase(Locale.ROOT);
                    if (string2.contains("РЅРµ Р°РєС‚СѓР°Р»РµРЅ")) {
                        break;
                    }

                    if (string2.contains("СѓР±СЂР°РЅРѕ СЃ РїСЂРѕРґР°Р¶Рё")) {
                        return true;
                    }
                }
            }
        }

        return true;
    }

    private void highlightSlot(HandledScreenRenderEvent handledScreenRenderEvent, Slot slot, int i) {
        handledScreenRenderEvent.getContext().fill(slot.x, slot.y, slot.x + 16, slot.y + 16, i);
    }

    public AuctionPriceParser getPriceParser() {
        return this.priceParser;
    }

    public Slot getCheapestSlot() {
        return this.cheapestSlot;
    }

    public Slot getCostEffectiveSlot() {
        return this.costEffectiveSlot;
    }

    public ColorSetting getCheapestColor() {
        return this.cheapestColor;
    }

    public ColorSetting getCostEffectiveColor() {
        return this.costEffectiveColor;
    }

    public KeybindSetting getAhSearchBind() {
        return this.ahSearchBind;
    }

    public BooleanSetting getSafeBuy() {
        return this.safeBuy;
    }

    public NumberSetting getSafeBuyTolerance() {
        return this.safeBuyTolerance;
    }

    public BooleanSetting getCheckDurability() {
        return this.checkDurability;
    }

    public BooleanSetting getCheckEnchants() {
        return this.checkEnchants;
    }

    public BooleanSetting getCheckBalance() {
        return this.checkBalance;
    }

    public BooleanSetting getCheckFilters() {
        return this.checkFilters;
    }

    public MultiSetting getArmorChecks() {
        return this.armorChecks;
    }

    public NumberSetting getProtectionLevel() {
        return this.protectionLevel;
    }

    public NumberSetting getArmorUnbreakingLevel() {
        return this.armorUnbreakingLevel;
    }

    public MultiSetting getSwordChecks() {
        return this.swordChecks;
    }

    public NumberSetting getSharpnessLevel() {
        return this.sharpnessLevel;
    }

    public NumberSetting getSwordUnbreakingLevel() {
        return this.swordUnbreakingLevel;
    }

    public MultiSetting getPotionsChecks() {
        return this.potionsChecks;
    }

    public NumberSetting getStrengthLevel() {
        return this.strengthLevel;
    }

    public NumberSetting getSpeedLevel() {
        return this.speedLevel;
    }

    public NumberSetting getHealthBoostLevel() {
        return this.healthBoostLevel;
    }

    public NumberSetting getInstantHealthLevel() {
        return this.instantHealthLevel;
    }

    public NumberSetting getRegenerationLevel() {
        return this.regenerationLevel;
    }

    public NumberSetting getPoisonLevel() {
        return this.poisonLevel;
    }

    public NumberSetting getSlownessLevel() {
        return this.slownessLevel;
    }

    public NumberSetting getWeaknessLevel() {
        return this.weaknessLevel;
    }

    public NumberSetting getWitherLevel() {
        return this.witherLevel;
    }

    public int getCachedBalance() {
        return this.cachedBalance;
    }
}

package klodovka.daamky.client.feature.impl.misc;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.HandledScreenRenderEvent;
import klodovka.daamky.client.event.impl.ScreenKeyEvent;
import klodovka.daamky.client.event.impl.ScreenMouseClickEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.render.PixelRenderUtil;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.KeybindSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.util.color.ColorUtil;
import klodovka.daamky.client.util.network.PacketQueue;
import klodovka.daamky.client.util.player.InventoryUtil;

@FeatureInfo(
    name = "ItemHelper",
    description = "feature.impl.misc.itemhelper",
    displayName = "feature.impl.misc.itemhelper",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_INVENTORY
)
public final class ItemHelper extends Feature {
    private final MultiSetting checks = new MultiSetting("itemhelper.checks", BooleanSetting.of("highlight", false), BooleanSetting.of("keybind", false));
    private final MultiSetting itemType = new MultiSetting(
            "itemhelper.itemType",
            BooleanSetting.of("enchanted_apple", false),
            BooleanSetting.of("golden_apple", false),
            BooleanSetting.of("healing_potion", false),
            BooleanSetting.of("pearls", false),
            BooleanSetting.of("chorus", true)
        )
        .setVisibleWhen(() -> this.checks.isSelected("highlight"));
    private final Map<ItemHelper.BindableItem, KeybindSetting> binds = new LinkedHashMap<>();
    private boolean using;
    private Slot swappedSlot;
    private boolean holdingUse;
    private int useDelayTicks;
    private ItemHelper.BindableItem currentItem;
    private boolean pendingRestore;
    private int restoreDelayTicks;
    private int previousHotbarSlot = -1;

    public static ItemHelper getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(ItemHelper.class);
    }

    public ItemHelper() {
        this.binds.put(ItemHelper.BindableItem.CHORUS, this.createBind("itemhelper.bind.chorus"));
        this.binds.put(ItemHelper.BindableItem.INSTHEAL, this.createBind("itemhelper.bind.instheal"));
        this.binds.put(ItemHelper.BindableItem.SPEED, this.createBind("itemhelper.bind.speed"));
        this.binds.put(ItemHelper.BindableItem.STRENGTH, this.createBind("itemhelper.bind.strength"));
        this.binds.put(ItemHelper.BindableItem.GOLD, this.createBind("itemhelper.bind.gold"));
        this.binds.put(ItemHelper.BindableItem.ENCHGOLD, this.createBind("itemhelper.bind.enchgold"));
        this.binds.put(ItemHelper.BindableItem.GOLDENCARROT, this.createBind("itemhelper.bind.carrot"));
        this.binds.put(ItemHelper.BindableItem.MILK, this.createBind("itemhelper.bind.milk"));
        this.binds.put(ItemHelper.BindableItem.RIPTIDE, this.createBind("itemhelper.bind.riptide"));
    }

    private KeybindSetting createBind(String string) {
        return new KeybindSetting(string).setVisibleWhen(() -> this.checks.isSelected("keybind"));
    }

    @EventHandler
    public void onContainerRender(HandledScreenRenderEvent handledScreenRenderEvent) {
        if (this.checks.isSelected("highlight") && mc.player != null && mc.player.containerMenu != null) {
            String string = mc.gui.screen() != null ? mc.gui.screen().getTitle().getString().toLowerCase() : "";
            if (!string.contains("аукцион")) {
                if (string.contains("поиск")) {
                    return;
                }

                GuiGraphicsExtractor drawContext = handledScreenRenderEvent.getContext();
                float f = (float)((Math.sin(System.currentTimeMillis() / 100.0) + 1.0) / 2.0);
                int i = ColorUtil.rgbWithAlphaf(255, 0, 0, f * 0.5F);

                for (Slot slot : mc.player.containerMenu.slots) {
                    if (this.shouldHighlight(slot.getItem())) {
                        PixelRenderUtil.drawRect(drawContext, slot.x, slot.y, 16.0F, 16.0F, i);
                    }
                }
            }
        }
    }

    private boolean shouldHighlight(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return false;
        }

        if (itemStack.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            return this.itemType.isSelected("enchanted_apple");
        }

        if (itemStack.is(Items.GOLDEN_APPLE)) {
            return this.itemType.isSelected("golden_apple");
        }

        if (itemStack.is(Items.ENDER_PEARL)) {
            return this.itemType.isSelected("pearls");
        }

        if (itemStack.is(Items.CHORUS_FRUIT)) {
            return this.itemType.isSelected("chorus");
        }

        if (itemStack.is(Items.POTION) && this.itemType.isSelected("healing_potion")) {
            PotionContents potionContentsComponent = itemStack.get(DataComponents.POTION_CONTENTS);
            if (potionContentsComponent == null) {
                return false;
            }

            for (MobEffectInstance statusEffectInstance : potionContentsComponent.getAllEffects()) {
                if (statusEffectInstance.getEffect().equals(MobEffects.INSTANT_HEALTH)) {
                    return true;
                }
            }
        }

        return false;
    }

    @EventHandler
    public void onKey(ScreenMouseClickEvent screenMouseClickEvent) {
        if (screenMouseClickEvent.getScreen() == null && this.checks.isSelected("keybind")) {
            this.handleBindInput(screenMouseClickEvent.getButton(), screenMouseClickEvent.isPress(), screenMouseClickEvent.isRelease());
        }
    }

    @EventHandler
    public void onMouseButton(ScreenKeyEvent screenKeyEvent) {
        if (screenKeyEvent.getScreen() == null && this.checks.isSelected("keybind")) {
            this.handleBindInput(screenKeyEvent.getKey(), screenKeyEvent.isPress(), screenKeyEvent.isRelease());
        }
    }

    private void handleBindInput(int i, boolean flag, boolean flag2) {
        this.binds.forEach((bindableItem, keybindSetting) -> {
            if (keybindSetting.matchesKey(i)) {
                if (flag) {
                    this.startUsing(bindableItem);
                } else {
                    if (flag2) {
                        this.stopUsing();
                    }
                }
            }
        });
    }

    private void startUsing(ItemHelper.BindableItem bindableItem) {
        if (!this.using && mc.player != null) {
            Slot slot = bindableItem.potion ? InventoryUtil.findPotionSlotByEntry(bindableItem.effect) : InventoryUtil.findSlotMatching(itemStack -> this.matchesItem(bindableItem, itemStack));
            if (slot != null) {
                this.using = true;
                int i = InventoryUtil.toHotbarIndex(slot.index);
                if (i != -1) {
                    if (!this.pendingRestore) {
                        this.previousHotbarSlot = InventoryUtil.getSelectedSlot();
                    }

                    this.pendingRestore = false;
                    PacketQueue.queue(() -> InventoryUtil.setSelectedSlot(i));
                } else {
                    this.swappedSlot = slot;
                    PacketQueue.queue(() -> InventoryUtil.swapToHand(slot, InteractionHand.MAIN_HAND));
                }

                this.currentItem = bindableItem;
                this.holdingUse = true;
                this.useDelayTicks = 1;
            }
        }
    }

    private void stopUsing() {
        if (this.using) {
            this.using = false;
            this.holdingUse = false;
            this.currentItem = null;
            mc.options.keyUse.setDown(false);
            if (this.swappedSlot != null) {
                Slot slot = this.swappedSlot;
                this.swappedSlot = null;
                PacketQueue.queue(() -> InventoryUtil.swapToHand(slot, InteractionHand.MAIN_HAND));
            } else {
                if (this.previousHotbarSlot != -1) {
                    this.pendingRestore = true;
                    this.restoreDelayTicks = 1;
                }
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (this.holdingUse && this.using) {
            if (this.useDelayTicks > 0) {
                this.useDelayTicks--;
            } else if (this.isHoldingItem(this.currentItem)) {
                mc.options.keyUse.setDown(true);
            }
        }

        if (this.pendingRestore) {
            if (this.restoreDelayTicks > 0) {
                this.restoreDelayTicks--;
                return;
            }

            int i = this.previousHotbarSlot;
            this.previousHotbarSlot = -1;
            this.pendingRestore = false;
            PacketQueue.queue(() -> InventoryUtil.setSelectedSlot(i));
        }
    }

    private boolean isHoldingItem(ItemHelper.BindableItem bindableItem) {
        return bindableItem != null && mc.player != null && this.matchesItem(bindableItem, mc.player.getMainHandItem());
    }

    private boolean matchesItem(ItemHelper.BindableItem bindableItem, ItemStack itemStack) {
        if (!itemStack.is(bindableItem.item)) {
            return false;
        }

        if (bindableItem.enchantment != null) {
            for (Holder registryEntry : itemStack.getEnchantments().keySet()) {
                if (registryEntry.is(bindableItem.enchantment)) {
                    return true;
                }
            }
        } else {
            if (!bindableItem.potion) {
                return true;
            }

            PotionContents potionContentsComponent = itemStack.get(DataComponents.POTION_CONTENTS);
            if (potionContentsComponent == null) {
                return false;
            }

            for (MobEffectInstance statusEffectInstance : potionContentsComponent.getAllEffects()) {
                if (statusEffectInstance.getEffect().equals(bindableItem.effect)) {
                    return true;
                }
            }
        }

        return false;
    }

    public List<ItemHelper.ItemBindInfo> getBindInfos() {
        ArrayList arrayList = new ArrayList(this.binds.size());
        this.binds.forEach((bindableItem, keybindSetting) -> arrayList.add(new ItemHelper.ItemBindInfo(keybindSetting, bindableItem.item, bindableItem.potion, bindableItem.effect)));
        return arrayList;
    }

    enum BindableItem {
        INSTHEAL(Items.POTION, true, MobEffects.INSTANT_HEALTH, null),
        SPEED(Items.POTION, true, MobEffects.SPEED, null),
        STRENGTH(Items.POTION, true, MobEffects.STRENGTH, null),
        CHORUS(Items.CHORUS_FRUIT, false, null, null),
        GOLD(Items.GOLDEN_APPLE, false, null, null),
        ENCHGOLD(Items.ENCHANTED_GOLDEN_APPLE, false, null, null),
        GOLDENCARROT(Items.GOLDEN_CARROT, false, null, null),
        MILK(Items.MILK_BUCKET, false, null, null),
        RIPTIDE(Items.TRIDENT, false, null, Enchantments.RIPTIDE);

        final Item item;
        final boolean potion;
        final Holder<MobEffect> effect;
        final ResourceKey<Enchantment> enchantment;

        public Item getItem() {
            return this.item;
        }

        public boolean isPotion() {
            return this.potion;
        }

        public Holder<MobEffect> getEffect() {
            return this.effect;
        }

        public ResourceKey<Enchantment> getEnchantment() {
            return this.enchantment;
        }

        BindableItem(Item item2, boolean flag, Holder<MobEffect> registryEntry, ResourceKey<Enchantment> registryKey) {
            this.item = item2;
            this.potion = flag;
            this.effect = registryEntry;
            this.enchantment = registryKey;
        }
    }

    public record ItemBindInfo(KeybindSetting bind, Item item, boolean potion, Holder<MobEffect> effect) {
    }
}

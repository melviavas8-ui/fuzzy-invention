package klodovka.daamky.client.feature.impl.misc.autowarden;

import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.equipment.Equippable;

public final class WardenItems {
    private static final Set<Item> VALUABLE_ITEMS = Set.of(
        Items.BLAZE_ROD,
        Items.ENCHANTED_BOOK,
        Items.TRIDENT,
        Items.NAME_TAG,
        Items.SCULK,
        Items.SCULK_SENSOR,
        Items.ENDER_CHEST,
        Items.REINFORCED_DEEPSLATE,
        Items.PUFFERFISH,
        Items.HONEY_BOTTLE,
        Items.FERMENTED_SPIDER_EYE,
        Items.ANVIL,
        Items.COOKED_PORKCHOP
    );
    private static final Set<Item> MEDIUM_ITEMS = Set.of(
        Items.CHORUS_FRUIT,
        Items.DISC_FRAGMENT_5,
        Items.NAUTILUS_SHELL,
        Items.BOOKSHELF,
        Items.COOKED_MUTTON,
        Items.SKELETON_SPAWN_EGG,
        Items.CREEPER_SPAWN_EGG,
        Items.ZOMBIE_SPAWN_EGG,
        Items.VINDICATOR_SPAWN_EGG,
        Items.PIGLIN_SPAWN_EGG,
        Items.FIRE_CHARGE,
        Items.LEATHER,
        Items.SHULKER_SHELL,
        Items.EXPERIENCE_BOTTLE,
        Items.WITHER_ROSE,
        Items.EMERALD,
        Items.SUGAR,
        Items.GHAST_TEAR,
        Items.DRAGON_BREATH,
        Items.VEX_SPAWN_EGG,
        Items.ENDERMITE_SPAWN_EGG,
        Items.CAT_SPAWN_EGG,
        Items.ENCHANTING_TABLE,
        Items.DIAMOND_HELMET,
        Items.DIAMOND_CHESTPLATE,
        Items.DIAMOND_LEGGINGS,
        Items.DIAMOND_BOOTS
    );
    private static final Set<Item> MEDIUM_FOODS = Set.of(
        Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, Items.RABBIT, Items.COD, Items.SALMON, Items.POTATO
    );
    private static final Set<Item> EXCLUDED_FOODS = Set.of(Items.CHORUS_FRUIT, Items.PUFFERFISH, Items.DRIED_KELP);

    private WardenItems() {
    }

    public static boolean isWorthLooting(ItemStack itemStack, String string) {
        return string.equals("low") ? false : isHighValue(itemStack) || string.equals("high") && isMediumValue(itemStack);
    }

    public static boolean isInvisibilityPotion(ItemStack itemStack) {
        Holder registryEntry = itemStack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion().orElse(null);
        return registryEntry != null && (registryEntry.equals(Potions.INVISIBILITY) || registryEntry.equals(Potions.LONG_INVISIBILITY));
    }

    public static boolean isSpeedPotion(ItemStack itemStack) {
        if (!itemStack.is(Items.POTION)) {
            return false;
        }

        for (MobEffectInstance statusEffectInstance : itemStack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects()) {
            if (statusEffectInstance.getEffect().equals(MobEffects.SPEED)) {
                return true;
            }
        }

        return false;
    }

    public static boolean hasEnchantedTrim(ItemStack itemStack) {
        Equippable equippableComponent = itemStack.get(DataComponents.EQUIPPABLE);
        return equippableComponent != null && equippableComponent.slot().isArmor();
    }

    public static int getFoodPriority(ItemStack itemStack) {
        if (!itemStack.has(DataComponents.FOOD) || EXCLUDED_FOODS.contains(itemStack.getItem()) || itemStack.has(DataComponents.CUSTOM_NAME)) {
            return -1;
        } else if (itemStack.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            return 3;
        } else if (itemStack.is(Items.GOLDEN_APPLE)) {
            return 2;
        } else {
            return MEDIUM_FOODS.contains(itemStack.getItem()) ? 1 : 0;
        }
    }

    private static boolean isHighValue(ItemStack itemStack) {
        Item item = itemStack.getItem();
        boolean flag;
        if (item instanceof SmithingTemplateItem) {
            flag = !itemStack.is(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE);
        } else {
            flag = false;
        }

        return itemStack.is(ItemTags.SHOVELS) || itemStack.is(ItemTags.AXES) || item instanceof BannerItem || flag || VALUABLE_ITEMS.contains(item);
    }

    private static boolean isMediumValue(ItemStack itemStack) {
        Item item = itemStack.getItem();
        return item instanceof ArrowItem
            || itemStack.is(ItemTags.PICKAXES)
            || itemStack.is(ItemTags.AXES)
            || MEDIUM_ITEMS.contains(item)
            || itemStack.has(DataComponents.JUKEBOX_PLAYABLE)
            || hasFtid(itemStack, "potion-popper");
    }

    private static boolean hasFtid(ItemStack itemStack, String string) {
        CustomData nbtComponent = itemStack.get(DataComponents.CUSTOM_DATA);
        return nbtComponent != null && string.equals(nbtComponent.copyTag().getCompoundOrEmpty("PublicBukkitValues").getStringOr("minecraft:ftid", ""));
    }
}

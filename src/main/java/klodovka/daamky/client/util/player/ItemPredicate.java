package klodovka.daamky.client.util.player;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import klodovka.daamky.client.server.SpecialPotion;

@FunctionalInterface
public interface ItemPredicate extends Predicate<ItemStack> {
    Set<String> MODIFIER_TAGS = Set.of("modificator", "modifier-item");
    Map<CustomData, String> NBT_STRING_CACHE = Collections.synchronizedMap(new LinkedHashMap<CustomData, String>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Entry<CustomData, String> entry) {
            return this.size() > 256;
        }
    });

    default ItemPredicate and(ItemPredicate itemPredicate) {
        return itemStack -> this.test(itemStack) && itemPredicate.test(itemStack);
    }

    static ItemPredicate anyOf(ItemPredicate... itemPredicates) {
        return itemStack -> {
            for (ItemPredicate itemPredicate : itemPredicates) {
                if (itemPredicate.test(itemStack)) {
                    return true;
                }
            }

            return false;
        };
    }

    static ItemPredicate ofItem(Item item2) {
        return itemStack -> itemStack.is(item2);
    }

    static ItemPredicate anyPotion() {
        return itemStack -> itemStack.is(Items.POTION) || itemStack.is(Items.SPLASH_POTION) || itemStack.is(Items.LINGERING_POTION);
    }

    static ItemPredicate ofPotionType(SpecialPotion specialPotion) {
        return itemStack -> SpecialPotion.fromStack(itemStack) == specialPotion;
    }

    static String getNbtString(CustomData nbtComponent) {
        String string = NBT_STRING_CACHE.get(nbtComponent);
        if (string == null) {
            string = nbtComponent.copyTag().toString();
            NBT_STRING_CACHE.put(nbtComponent, string);
        }

        return string;
    }

    static boolean containsIgnoreCase(String string, String string2) {
        int i = string.length() - string2.length();

        for (int i2 = 0; i2 <= i; i2++) {
            if (string.regionMatches(true, i2, string2, 0, string2.length())) {
                return true;
            }
        }

        return false;
    }

    static ItemPredicate nbtContains(String string, String string2) {
        return nbtContains(string, string2, true);
    }

    static ItemPredicate nbtContains(String string, String string2, boolean flag) {
        return itemStack -> {
            CustomData nbtComponent = itemStack.get(DataComponents.CUSTOM_DATA);
            if (nbtComponent == null) {
                return false;
            }

            String string3 = getNbtString(nbtComponent);
            if (!string3.contains(string)) {
                return false;
            }

            if (flag) {
                for (String string4 : MODIFIER_TAGS) {
                    if (string3.contains(string4) && !string2.contains(string4)) {
                        return false;
                    }
                }
            }

            return string3.contains(string2);
        };
    }

    static ItemPredicate nbtContainsIgnoreCase(String string) {
        String string2 = string.toLowerCase(Locale.ROOT);
        return itemStack -> {
            CustomData nbtComponent = itemStack.get(DataComponents.CUSTOM_DATA);
            return nbtComponent != null && containsIgnoreCase(getNbtString(nbtComponent), string2);
        };
    }

    static ItemPredicate nameContains(String string) {
        String string2 = string.toLowerCase(Locale.ROOT);
        return itemStack -> {
            Component text = itemStack.getHoverName();
            return text != null && text.getString().toLowerCase(Locale.ROOT).contains(string2);
        };
    }

    static ItemPredicate loreContains(String string) {
        String string2 = string.toLowerCase(Locale.ROOT);
        return itemStack -> {
            ItemLore loreComponent = itemStack.get(DataComponents.LORE);
            if (loreComponent == null) {
                return false;
            }

            for (Component text : loreComponent.lines()) {
                if (text.getString().toLowerCase(Locale.ROOT).contains(string2)) {
                    return true;
                }
            }

            return false;
        };
    }

    static ItemPredicate nameOrLoreContains(String string) {
        String string2 = string.toLowerCase(Locale.ROOT);
        return itemStack -> {
            Component text = itemStack.getHoverName();
            if (text != null && text.getString().toLowerCase(Locale.ROOT).contains(string2)) {
                return true;
            }

            ItemLore loreComponent = itemStack.get(DataComponents.LORE);
            if (loreComponent == null) {
                return false;
            }

            for (Component text2 : loreComponent.lines()) {
                if (text2.getString().toLowerCase(Locale.ROOT).contains(string2)) {
                    return true;
                }
            }

            return false;
        };
    }
}

package klodovka.daamky.client.server.autobuy;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class VanillaEnchantRequirement extends EnchantRequirement {
    private final ResourceKey<Enchantment> enchantment;

    public VanillaEnchantRequirement(ResourceKey<Enchantment> registryKey, int i) {
        super(i);
        this.enchantment = registryKey;
    }

    @Override
    public String getKey() {
        return this.enchantment.identifier().toString();
    }

    @Override
    public String getDisplayName() {
        Identifier identifier = this.enchantment.identifier();
        return Component.translatable("enchantment." + identifier.getNamespace() + "." + identifier.getPath()).getString();
    }

    @Override
    protected int getLevel(ItemStack itemStack) {
        int i = this.getLevelIn(itemStack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        return i > 0 ? i : this.getLevelIn(itemStack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY));
    }

    private int getLevelIn(ItemEnchantments itemEnchantmentsComponent) {
        for (Holder registryEntry : itemEnchantmentsComponent.keySet()) {
            if (registryEntry.is(this.enchantment)) {
                return itemEnchantmentsComponent.getLevel(registryEntry);
            }
        }

        return 0;
    }

    public ResourceKey<Enchantment> getEnchantment() {
        return this.enchantment;
    }
}

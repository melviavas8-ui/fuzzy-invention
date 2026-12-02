package klodovka.daamky.client.server.autobuy;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import klodovka.daamky.client.util.player.ItemPredicate;

public class FunTimeItem extends EnchantedAutoBuyItem {
    private final String displayName;
    private final List<String> loreLines;
    private final List<ItemPredicate> lorePredicates;
    private ResourceKey<TrimMaterial> trimPattern;
    private ResourceKey<TrimPattern> trimMaterial;
    private boolean trimApplied;

    public FunTimeItem(Item item, int i, String string, String[] strings, EnchantRequirement... enchantRequirements) {
        super(item, i, enchantRequirements);
        this.displayName = string;
        this.loreLines = List.of(strings);
        ArrayList arrayList = new ArrayList(this.loreLines.size());

        for (String string2 : this.loreLines) {
            arrayList.add(ItemPredicate.loreContains(string2));
        }

        this.lorePredicates = arrayList;
    }

    public FunTimeItem withSkullTexture(String string) {
        super.withSkullTexture(string);
        return this;
    }

    public FunTimeItem withFixedRequirements(EnchantRequirement... enchantRequirements) {
        super.withFixedRequirements(enchantRequirements);
        return this;
    }

    public FunTimeItem withTrim(ResourceKey<TrimMaterial> registryKey, ResourceKey<TrimPattern> registryKey2) {
        this.trimPattern = registryKey;
        this.trimMaterial = registryKey2;
        return this;
    }

    @Override
    public ItemStack createStack() {
        ItemStack itemStack = super.createStack();
        this.applyTrim(itemStack);
        return itemStack;
    }

    @Override
    public boolean isStrictMatch() {
        return this.trimPattern != null && !this.trimApplied && Minecraft.getInstance().level != null;
    }

    private void applyTrim(ItemStack itemStack) {
        this.trimApplied = false;
        if (this.trimPattern != null && this.trimMaterial != null) {
            ClientLevel clientWorld = Minecraft.getInstance().level;
            if (clientWorld != null) {
                RegistryAccess dynamicRegistryManager = clientWorld.registryAccess();
                Holder registryEntry = dynamicRegistryManager.lookupOrThrow(Registries.TRIM_MATERIAL).get(this.trimPattern).orElse(null);
                Holder registryEntry2 = dynamicRegistryManager.lookupOrThrow(Registries.TRIM_PATTERN).get(this.trimMaterial).orElse(null);
                if (registryEntry != null && registryEntry2 != null) {
                    itemStack.set(DataComponents.TRIM, new ArmorTrim(registryEntry, registryEntry2));
                    this.trimApplied = true;
                }
            }
        }
    }

    @Override
    public String getName() {
        return super.getName() + "|" + this.displayName;
    }

    @Override
    public String getId() {
        return this.displayName;
    }

    @Override
    public String getCategoryName() {
        return this.displayName.replaceAll("\\s*\\([^)]*\\)$", "");
    }

    @Override
    public boolean matches(ItemStack itemStack) {
        if (!super.matches(itemStack)) {
            return false;
        }

        int i = this.lorePredicates.size();

        for (int i2 = 0; i2 < i; i2++) {
            if (!this.lorePredicates.get(i2).test(itemStack)) {
                return false;
            }
        }

        return true;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public List<String> getLoreLines() {
        return this.loreLines;
    }
}

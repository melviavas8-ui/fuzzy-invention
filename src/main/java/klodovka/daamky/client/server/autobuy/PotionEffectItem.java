package klodovka.daamky.client.server.autobuy;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import klodovka.daamky.client.server.AutoBuyItem;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.Setting;

public final class PotionEffectItem extends AutoBuyItem {
    private final String id;
    private final List<Holder<MobEffect>> effects;
    private final NumberSetting potionLevel = new NumberSetting("autobuy.setting.potionlevel", 1.0F, 1.0F, 3.0F, 1.0F);

    public PotionEffectItem(int i, String string, List<Holder<MobEffect>> registryEntries) {
        super(Items.POTION, i);
        this.id = string;
        this.effects = List.copyOf(registryEntries);
    }

    @Override
    public NumberSetting getDiscountSetting() {
        return this.potionLevel;
    }

    @Override
    public List<Setting<?>> getSettings() {
        ArrayList arrayList = new ArrayList();
        arrayList.add(this.potionLevel);
        arrayList.addAll(super.getSettings());
        return arrayList;
    }

    @Override
    public void save(JsonObject jsonObject) {
        super.save(jsonObject);
        jsonObject.addProperty("potionLevel", this.potionLevel.getValue());
    }

    @Override
    public void load(JsonObject jsonObject) {
        super.load(jsonObject);
        if (jsonObject.has("potionLevel")) {
            this.potionLevel.setValue(Float.valueOf(jsonObject.get("potionLevel").getAsFloat()));
        }
    }

    @Override
    public String getName() {
        StringBuilder builder = new StringBuilder(super.getName());

        for (Holder registryEntry : this.effects) {
            builder.append('#').append(registryEntry.getRegisteredName());
        }

        return builder.toString();
    }

    @Override
    public String getId() {
        return this.id;
    }

    @Override
    public int getMaxCount() {
        return 64;
    }

    @Override
    public String getCategoryName() {
        int i = this.id.indexOf(" + ");
        return i > 0 ? this.id.substring(0, i) : this.id;
    }

    @Override
    public ItemStack createStack() {
        ItemStack itemStack = new ItemStack(Items.POTION);
        ArrayList arrayList = new ArrayList();

        for (Holder registryEntry : this.effects) {
            arrayList.add(new MobEffectInstance(registryEntry, 1800, 0));
        }

        itemStack.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.empty(), arrayList, Optional.empty()));
        return itemStack;
    }

    @Override
    public boolean matches(ItemStack itemStack) {
        if (itemStack != null && itemStack.is(Items.POTION)) {
            PotionContents potionContentsComponent = itemStack.get(DataComponents.POTION_CONTENTS);
            if (potionContentsComponent == null) {
                return false;
            }

            int i = (int)this.potionLevel.getValue().floatValue();
            ArrayList<Holder<MobEffect>> registryEntries = new ArrayList<>();

            for (MobEffectInstance statusEffectInstance : potionContentsComponent.getAllEffects()) {
                if (statusEffectInstance.getAmplifier() + 1 < i) {
                    return false;
                }

                registryEntries.add(statusEffectInstance.getEffect());
            }

            if (registryEntries.size() != this.effects.size()) {
                return false;
            }

            ArrayList arrayList = new ArrayList<>(this.effects);

            for (Holder registryEntry : registryEntries) {
                if (!arrayList.remove(registryEntry)) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }
}

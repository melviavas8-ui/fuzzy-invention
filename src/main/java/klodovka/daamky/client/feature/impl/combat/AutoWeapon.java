package klodovka.daamky.client.feature.impl.combat;

import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import net.minecraft.core.Holder;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.enchantment.Enchantments;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.AttackEntityEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;

@FeatureInfo(
    name = "AutoWeapon",
    description = "feature.impl.combat.autoweapon",
    displayName = "feature.impl.combat.autoweapon",
    category = Category.COMBAT,
    subcategory = Subcategory.COMBAT_WEAPONS
)
public final class AutoWeapon extends Feature {
    @EventHandler
    public void onAttack(AttackEntityEvent attackEntityEvent) {
        if (attackEntityEvent.getStage() == AttackEntityEvent.Stage.PRE && mc.player != null && mc.level != null) {
            if (attackEntityEvent.getPlayer() == mc.player && !mc.player.isSpectator()) {
                AttributeInstance entityAttributeInstance = new AttributeInstance(Attributes.ATTACK_DAMAGE, entityAttributeInstance2 -> {});
                entityAttributeInstance.replaceFrom(mc.player.getAttribute(Attributes.ATTACK_DAMAGE));
                mc.player.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (registryEntry, entityAttributeModifier) -> {
                    if (registryEntry.is(Attributes.ATTACK_DAMAGE)) {
                        entityAttributeInstance.removeModifier(entityAttributeModifier.id());
                    }
                });
                int i = mc.player.getInventory().getSelectedSlot();
                int i2 = i;
                double d = this.getAttackDamage(mc.player.getMainHandItem(), attackEntityEvent.getTarget(), entityAttributeInstance);

                for (int i3 = 0; i3 < 9; i3++) {
                    ItemStack itemStack = mc.player.getInventory().getItem(i3);
                    if (i3 != i && !itemStack.isEmpty()) {
                        double d2 = this.getAttackDamage(itemStack, attackEntityEvent.getTarget(), entityAttributeInstance);
                        if (!(d2 <= d)) {
                            d = d2;
                            i2 = i3;
                        }
                    }
                }

                if (i2 != i) {
                    attackEntityEvent.setWeaponSlot(i2);
                }
            }
        }
    }

    private double getAttackDamage(ItemStack itemStack, Entity entity2, AttributeInstance entityAttributeInstance) {
        AttributeInstance entityAttributeInstance2 = new AttributeInstance(Attributes.ATTACK_DAMAGE, entityAttributeInstance3 -> {});
        entityAttributeInstance2.replaceFrom(entityAttributeInstance);
        itemStack.forEachModifier(EquipmentSlot.MAINHAND, (registryEntry, entityAttributeModifier) -> {
            if (registryEntry.is(Attributes.ATTACK_DAMAGE)) {
                entityAttributeInstance2.removeModifier(entityAttributeModifier.id());
                entityAttributeInstance2.addTransientModifier(entityAttributeModifier);
            }
        });
        double d = entityAttributeInstance2.getValue();
        double d2 = d + itemStack.getItem().getAttackDamageBonus(entity2, (float)d, mc.player.damageSources().playerAttack(mc.player));
        return d2 + this.getEnchantmentBonus(itemStack, entity2);
    }

    private double getEnchantmentBonus(ItemStack itemStack, Entity entity) {
        double d = 0.0;
        boolean flag;
        if (itemStack.is(Items.MACE)) {
            flag = MaceItem.canSmashAttack(mc.player);
        } else {
            flag = false;
        }

        for (Entry entry : itemStack.getEnchantments().entrySet()) {
            Holder registryEntry = (Holder)entry.getKey();
            int i = entry.getIntValue();
            if (registryEntry.is(Enchantments.SHARPNESS)) {
                d += 0.5 * i + 0.5;
            }

            if (registryEntry.is(Enchantments.SMITE) && entity.is(EntityTypeTags.SENSITIVE_TO_SMITE)) {
                d += 2.5 * i;
            }

            if (registryEntry.is(Enchantments.BANE_OF_ARTHROPODS) && entity.is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)) {
                d += 2.5 * i;
            }

            if (registryEntry.is(Enchantments.IMPALING) && entity.is(EntityTypeTags.SENSITIVE_TO_IMPALING)) {
                d += 2.5 * i;
            }

            if (registryEntry.is(Enchantments.DENSITY) && flag) {
                d += 0.5 * i * mc.player.fallDistance;
            }
        }

        return d;
    }
}

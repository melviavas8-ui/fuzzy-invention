package klodovka.daamky.client.script.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import klodovka.daamky.client.script.ScriptValues;
import tech.sadnes.libs.rhino.NativeObject;

public final class ScriptConvertUtil {
    private static final Object STACK_KEY = new Object();

    private ScriptConvertUtil() {
    }

    public static NativeObject vec(double d, double d2, double d3) {
        NativeObject nativeObject = ScriptValues.newObject();
        ScriptValues.putValue(nativeObject, "x", d);
        ScriptValues.putValue(nativeObject, "y", d2);
        ScriptValues.putValue(nativeObject, "z", d3);
        return nativeObject;
    }

    public static NativeObject wrapVec(Vec3 vec3d) {
        return vec3d == null ? null : vec(vec3d.x, vec3d.y, vec3d.z);
    }

    public static NativeObject wrapBox(AABB box) {
        if (box == null) {
            return null;
        }

        NativeObject nativeObject = ScriptValues.newObject();
        ScriptValues.putValue(nativeObject, "x1", box.minX);
        ScriptValues.putValue(nativeObject, "y1", box.minY);
        ScriptValues.putValue(nativeObject, "z1", box.minZ);
        ScriptValues.putValue(nativeObject, "x2", box.maxX);
        ScriptValues.putValue(nativeObject, "y2", box.maxY);
        ScriptValues.putValue(nativeObject, "z2", box.maxZ);
        ScriptValues.putValue(nativeObject, "width", box.getXsize());
        ScriptValues.putValue(nativeObject, "height", box.getYsize());
        ScriptValues.putValue(nativeObject, "depth", box.getZsize());
        return nativeObject;
    }

    public static NativeObject wrapStack(ItemStack itemStack) {
        NativeObject nativeObject = ScriptValues.newObject();
        boolean flag;
        if (itemStack != null && !itemStack.isEmpty()) {
            flag = false;
            nativeObject.associateValue(STACK_KEY, itemStack);
        } else {
            flag = true;
        }

        ScriptValues.putValue(nativeObject, "empty", flag);
        if (flag) {
            ScriptValues.putValue(nativeObject, "id", "minecraft:air");
            ScriptValues.putValue(nativeObject, "name", "");
            ScriptValues.putValue(nativeObject, "count", 0);
            return nativeObject;
        }

        ScriptValues.putValue(nativeObject, "id", BuiltInRegistries.ITEM.getKey(itemStack.getItem()).toString());
        ScriptValues.putValue(nativeObject, "name", itemStack.getHoverName().getString());
        ScriptValues.putValue(nativeObject, "count", itemStack.getCount());
        ScriptValues.putValue(nativeObject, "maxCount", itemStack.getMaxStackSize());
        ScriptValues.putValue(nativeObject, "damage", itemStack.getDamageValue());
        ScriptValues.putValue(nativeObject, "maxDamage", itemStack.getMaxDamage());
        ScriptValues.putValue(nativeObject, "durability", itemStack.getMaxDamage() <= 0 ? 1.0F : 1.0F - (float)itemStack.getDamageValue() / itemStack.getMaxDamage());
        ScriptValues.putValue(nativeObject, "damageable", itemStack.isDamageableItem());
        ScriptValues.putValue(nativeObject, "stackable", itemStack.isStackable());
        FoodProperties foodComponent = itemStack.get(DataComponents.FOOD);
        ScriptValues.putValue(nativeObject, "food", foodComponent != null);
        if (foodComponent != null) {
            ScriptValues.putValue(nativeObject, "nutrition", foodComponent.nutrition());
            ScriptValues.putValue(nativeObject, "saturation", foodComponent.saturation());
        }

        PotionContents potionContentsComponent = itemStack.get(DataComponents.POTION_CONTENTS);
        if (potionContentsComponent != null) {
            ArrayList arrayList = new ArrayList();

            for (MobEffectInstance statusEffectInstance : potionContentsComponent.getAllEffects()) {
                arrayList.add(wrapEffect(statusEffectInstance));
            }

            ScriptValues.putValue(nativeObject, "effects", ScriptValues.toArray(arrayList));
        }

        ScriptValues.putValue(nativeObject, "block", itemStack.getItem() instanceof BlockItem);
        ScriptValues.putValue(nativeObject, "customName", itemStack.has(DataComponents.CUSTOM_NAME));
        Minecraft minecraftClient = Minecraft.getInstance();
        ScriptValues.putValue(nativeObject, "onCooldown", minecraftClient.player != null && minecraftClient.player.getCooldowns().isOnCooldown(itemStack));
        ArrayList arrayList2 = new ArrayList();
        collectEnchants(itemStack, DataComponents.ENCHANTMENTS, arrayList2);
        collectEnchants(itemStack, DataComponents.STORED_ENCHANTMENTS, arrayList2);
        ScriptValues.putValue(nativeObject, "enchants", ScriptValues.toArray(arrayList2));
        ScriptValues.putFunction(nativeObject, "enchant", objects -> getEnchantLevel(itemStack, ScriptValues.argString(objects, 0)));
        ScriptValues.putFunction(nativeObject, "hasEnchant", objects2 -> getEnchantLevel(itemStack, ScriptValues.argString(objects2, 0)) > 0 ? true : false);
        ScriptValues.putFunction(nativeObject, "is", objects3 -> BuiltInRegistries.ITEM.getKey(itemStack.getItem()).toString().equals(ScriptValues.argString(objects3, 0)));
        ArrayList arrayList3 = new ArrayList();
        ItemLore loreComponent = itemStack.get(DataComponents.LORE);
        if (loreComponent != null) {
            loreComponent.lines().forEach(text2 -> arrayList3.add(text2.getString()));
        }

        ScriptValues.putValue(nativeObject, "lore", ScriptValues.toArray(arrayList3));
        return nativeObject;
    }

    public static ItemStack unwrapStack(Object object) {
        Object object2 = object instanceof NativeObject ? ((NativeObject)object).getAssociatedValue(STACK_KEY) : null;
        return object2 instanceof ItemStack ? (ItemStack)object2 : null;
    }

    private static void collectEnchants(ItemStack itemStack, DataComponentType<ItemEnchantments> componentType, List<Object> objects) {
        ItemEnchantments itemEnchantmentsComponent = itemStack.getOrDefault(componentType, ItemEnchantments.EMPTY);

        for (Holder<net.minecraft.world.item.enchantment.Enchantment> registryEntry : itemEnchantmentsComponent.keySet()) {
            NativeObject nativeObject = ScriptValues.newObject();
            ScriptValues.putValue(nativeObject, "id", registryEntry.unwrapKey().map(registryKey -> registryKey.identifier().toString()).orElse("unknown"));
            ScriptValues.putValue(nativeObject, "level", itemEnchantmentsComponent.getLevel(registryEntry));
            objects.add(nativeObject);
        }
    }

    private static int getEnchantLevel(ItemStack itemStack, String string) {
        int i = findEnchantLevel(itemStack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY), string);
        return i > 0 ? i : findEnchantLevel(itemStack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY), string);
    }

    private static int findEnchantLevel(ItemEnchantments itemEnchantmentsComponent, String string) {
        for (Holder<net.minecraft.world.item.enchantment.Enchantment> registryEntry : itemEnchantmentsComponent.keySet()) {
            String string2 = registryEntry.unwrapKey().map(registryKey -> registryKey.identifier().toString()).orElse("");
            if (string2.equals(string) || string2.endsWith(":" + string)) {
                return itemEnchantmentsComponent.getLevel(registryEntry);
            }
        }

        return 0;
    }

    public static NativeObject wrapBlock(BlockPos blockPos, BlockState blockState) {
        NativeObject nativeObject = ScriptValues.newObject();
        if (blockPos != null) {
            ScriptValues.putValue(nativeObject, "x", blockPos.getX());
            ScriptValues.putValue(nativeObject, "y", blockPos.getY());
            ScriptValues.putValue(nativeObject, "z", blockPos.getZ());
        }

        if (blockState == null) {
            ScriptValues.putValue(nativeObject, "id", "minecraft:air");
            ScriptValues.putValue(nativeObject, "air", true);
            return nativeObject;
        }

        ScriptValues.putValue(nativeObject, "id", BuiltInRegistries.BLOCK.getKey(blockState.getBlock()).toString());
        ScriptValues.putValue(nativeObject, "air", blockState.isAir());
        ScriptValues.putValue(nativeObject, "liquid", !blockState.getFluidState().isEmpty());
        ScriptValues.putValue(nativeObject, "solid", blockState.isRedstoneConductor(Minecraft.getInstance().level, blockPos == null ? BlockPos.ZERO : blockPos));
        ScriptValues.putValue(nativeObject, "replaceable", blockState.canBeReplaced());
        ScriptValues.putValue(nativeObject, "luminance", blockState.getLightEmission());
        ClientLevel clientWorld = Minecraft.getInstance().level;
        if (clientWorld != null && blockPos != null) {
            VoxelShape voxelShape = blockState.getShape(clientWorld, blockPos);
            ScriptValues.putValue(nativeObject, "box", voxelShape.isEmpty() ? null : wrapBox(voxelShape.bounds().move(blockPos)));
            ScriptValues.putValue(nativeObject, "full", blockState.isCollisionShapeFullBlock(clientWorld, blockPos));
        }

        ScriptValues.putFunction(nativeObject, "is", objects -> BuiltInRegistries.BLOCK.getKey(blockState.getBlock()).toString().equals(ScriptValues.argString(objects, 0)));
        NativeObject nativeObject2 = ScriptValues.newObject();
        blockState.getProperties()
            .forEach(property2 -> ScriptValues.putValue(nativeObject2, property2.getName(), String.valueOf(blockState.getValue((Property<?>)property2)).toLowerCase(Locale.ROOT)));
        ScriptValues.putValue(nativeObject, "properties", nativeObject2);
        return nativeObject;
    }

    public static NativeObject wrapEffect(MobEffectInstance statusEffectInstance) {
        if (statusEffectInstance == null) {
            return null;
        }

        NativeObject nativeObject = ScriptValues.newObject();
        ScriptValues.putValue(nativeObject, "id", BuiltInRegistries.MOB_EFFECT.getKey(statusEffectInstance.getEffect().value()).toString());
        ScriptValues.putValue(nativeObject, "level", statusEffectInstance.getAmplifier() + 1);
        ScriptValues.putValue(nativeObject, "duration", statusEffectInstance.getDuration());
        ScriptValues.putValue(nativeObject, "ambient", statusEffectInstance.isAmbient());
        return nativeObject;
    }

    public static NativeObject wrapHitResult(HitResult hitResult) {
        if (hitResult == null) {
            return null;
        }

        NativeObject nativeObject = ScriptValues.newObject();
        ScriptValues.putValue(nativeObject, "type", hitResult.getType().name().toLowerCase(Locale.ROOT));
        ScriptValues.putValue(nativeObject, "pos", wrapVec(hitResult.getLocation()));
        if (hitResult instanceof BlockHitResult blockHitResult) {
            ScriptValues.putValue(nativeObject, "side", blockHitResult.getDirection().name().toLowerCase(Locale.ROOT));
            BlockPos blockPos = blockHitResult.getBlockPos();
            Minecraft minecraftClient = Minecraft.getInstance();
            if (minecraftClient.level == null) {
                ScriptValues.putValue(nativeObject, "block", wrapBlock(blockPos, null));
                return nativeObject;
            } else {
                ScriptValues.putValue(nativeObject, "block", wrapBlock(blockPos, minecraftClient.level.getBlockState(blockPos)));
                return nativeObject;
            }
        } else {
            if (hitResult instanceof EntityHitResult entityHitResult) {
                ScriptValues.putValue(nativeObject, "entity", ScriptPlayerApi.wrapEntity(entityHitResult.getEntity()));
            }

            return nativeObject;
        }
    }

    public static String handName(InteractionHand hand) {
        return hand == InteractionHand.OFF_HAND ? "off" : "main";
    }

    public static InteractionHand parseHand(String string) {
        return "off".equalsIgnoreCase(string) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    public static NativeObject wrapEquipment(LivingEntity livingEntity) {
        NativeObject nativeObject = ScriptValues.newObject();
        ScriptValues.putValue(nativeObject, "mainHand", wrapStack(livingEntity.getMainHandItem()));
        ScriptValues.putValue(nativeObject, "offHand", wrapStack(livingEntity.getOffhandItem()));
        ArrayList arrayList = new ArrayList();

        for (EquipmentSlot equipmentSlot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            arrayList.add(wrapStack(livingEntity.getItemBySlot(equipmentSlot)));
        }

        ScriptValues.putValue(nativeObject, "armor", ScriptValues.toArray(arrayList));
        return nativeObject;
    }

    public static Object wrapEffects(LivingEntity livingEntity) {
        ArrayList arrayList = new ArrayList();

        for (MobEffectInstance statusEffectInstance : livingEntity.getActiveEffects()) {
            arrayList.add(wrapEffect(statusEffectInstance));
        }

        return ScriptValues.toArray(arrayList);
    }

    public static String getScreenName(Screen screen) {
        if (screen == null) {
            return "";
        } else if (screen instanceof InventoryScreen) {
            return "InventoryScreen";
        } else if (screen instanceof CreativeModeInventoryScreen) {
            return "CreativeInventoryScreen";
        } else if (screen instanceof ChatScreen) {
            return "ChatScreen";
        } else if (screen instanceof PauseScreen) {
            return "GameMenuScreen";
        } else if (screen instanceof DeathScreen) {
            return "DeathScreen";
        } else {
            return screen instanceof AbstractContainerScreen ? "HandledScreen" : screen.getClass().getSimpleName();
        }
    }

    public static String getEntityTypeId(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }
}

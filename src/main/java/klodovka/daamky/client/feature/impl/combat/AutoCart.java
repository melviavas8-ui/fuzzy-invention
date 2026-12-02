package klodovka.daamky.client.feature.impl.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.api.mixin.accessor.PlayerInventoryAccessor;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.deobf.ExactMath;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.ScreenKeyEvent;
import klodovka.daamky.client.event.impl.ScreenMouseClickEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.KeybindSetting;
import klodovka.daamky.client.util.ActionSequence;
import klodovka.daamky.client.util.chat.ChatUtil;
import klodovka.daamky.client.util.function.Action;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.player.InventoryUtil;
import net.minecraft.world.item.component.SwingAnimation;

@FeatureInfo(
    name = "AutoCart",
    description = "feature.impl.combat.autocart",
    displayName = "feature.impl.combat.autocart",
    category = Category.COMBAT,
    subcategory = Subcategory.COMBAT_WEAPONS
)
public final class AutoCart extends Feature {
    private final KeybindSetting key = new KeybindSetting("autocart.key");
    private final ActionSequence actionQueue = new ActionSequence();
    private Vec3 aimTarget;
    private boolean holdingUseKey;
    private boolean placing;

    public static AutoCart getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager == null ? null : featureManager.getFeature(AutoCart.class);
    }

    public boolean isPlacing() {
        return this.placing;
    }

    @Override
    public void onEnable() {
        super.onEnable();
        this.reset();
    }

    @EventHandler
    public void onKeyPress(ScreenMouseClickEvent screenMouseClickEvent) {
        if (screenMouseClickEvent.isPress()) {
            Screen screen = screenMouseClickEvent.getScreen();
            KeybindSetting keybindSetting = this.key;
            if (screen == null) {
                int i = screenMouseClickEvent.getButton();
                if (keybindSetting.matchesKey(i)) {
                    this.startSequence();
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onMousePress(ScreenKeyEvent screenKeyEvent) {
        if (screenKeyEvent.isPress()) {
            Screen screen = screenKeyEvent.getScreen();
            KeybindSetting keybindSetting = this.key;
            if (screen == null) {
                int i = screenKeyEvent.getKey();
                if (keybindSetting.matchesKey(i)) {
                    this.startSequence();
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        boolean flag = ServerManager.isNullWorld();
        Vec3 vec3d = this.aimTarget;
        ActionSequence actionSequence = this.actionQueue;
        if (flag) {
            this.reset();
        } else if (vec3d != null) {
            this.aimAt(vec3d);
            actionSequence.tick();
        } else {
            actionSequence.tick();
        }
    }

    private void startSequence() {
        boolean flag = ServerManager.isNullWorld();
        ActionSequence actionSequence = this.actionQueue;
        if (!flag && actionSequence.isFinished()) {
            BlockHitResult blockHitResult = this.findPlacementHit();
            if (blockHitResult != null) {
                int i = this.findRailSlot();
                int i2 = InventoryUtil.findHotbarIndex(Items.TNT_MINECART);
                int i3 = this.findFlameBowSlot();
                if (i != -1 && i2 != -1 && i3 != -1) {
                    LocalPlayer clientPlayerEntity = mc.player;
                    ItemStack itemStack = mc.player.getInventory().getItem(i3);
                    if (clientPlayerEntity.getProjectile(itemStack).isEmpty()) {
                        String string = Language.translate("autocart.needArrows", "AutoCart: РЅРµС‚ СЃС‚СЂРµР»");
                        Object[] objects = new Object[0];
                        ChatUtil.print(string, objects);
                    } else {
                        BlockPos blockPos = blockHitResult.getBlockPos();
                        Direction direction = blockHitResult.getDirection();
                        BlockPos blockPos2 = blockPos.relative(direction);
                        Vec3 vec3d = Vec3.upFromBottomCenterOf(blockPos2, -0.4375);
                        Direction direction2 = Direction.UP;
                        BlockHitResult blockHitResult2 = new BlockHitResult(vec3d, direction2, blockPos2, false);
                        Vec3 vec3d2 = Vec3.upFromBottomCenterOf(blockPos2, -0.15);
                        int i4 = this.getSelectedSlot();
                        Vec3 vec3d3 = blockHitResult.getLocation();
                        this.aimTarget = vec3d3;
                        ActionSequence actionSequence2 = actionSequence.clear();
                        Action action = () -> {
                            this.setSelectedSlot(i);
                            this.interactBlock(blockHitResult);
                        };
                        ActionSequence actionSequence3 = actionSequence2.addTicked(1, action);
                        Action action2 = () -> this.aimTarget = vec3d2;
                        ActionSequence actionSequence4 = actionSequence3.addTicked(0, action2);
                        Action action3 = () -> {
                            this.setSelectedSlot(i2);
                            this.interactBlock(blockHitResult2);
                        };
                        ActionSequence actionSequence5 = actionSequence4.addTicked(1, action3);
                        Action action4 = () -> this.setSelectedSlot(i3);
                        ActionSequence actionSequence6 = actionSequence5.addTicked(0, action4);
                        Action action5 = () -> {
                            mc.options.keyUse.setDown(true);
                            this.holdingUseKey = true;
                        };
                        ActionSequence actionSequence7 = actionSequence6.addTicked(0, action5);
                        Action action6 = this::releaseUseKey;
                        ActionSequence actionSequence8 = actionSequence7.addTicked(20, action6);
                        Action action7 = () -> {
                            this.setSelectedSlot(i4);
                            this.aimTarget = null;
                        };
                        actionSequence8.addTicked(2, action7);
                    }
                } else {
                    String string2 = Language.translate(
                        "autocart.needItems", "AutoCart: РІ С…РѕС‚Р±Р°СЂРµ РЅСѓР¶РЅС‹ СЂРµР»СЊСЃР°, РўРќРў-РІР°РіРѕРЅРµС‚РєР° Рё Р»СѓРє СЃ В«РћРіРѕРЅСЊВ»"
                    );
                    Object[] objects2 = new Object[0];
                    ChatUtil.print(string2, objects2);
                }
            } else {
                String string3 = Language.translate("autocart.noSpot", "AutoCart: РЅРµРєСѓРґР° РїРѕСЃС‚Р°РІРёС‚СЊ СЂРµР»СЊСЃСѓ");
                Object[] objects3 = new Object[0];
                ChatUtil.print(string3, objects3);
            }
        }
    }

    private BlockHitResult findPlacementHit() {
        if (mc.hitResult instanceof BlockHitResult blockHitResult) {
            Type type = blockHitResult.getType();
            Type type2 = Type.BLOCK;
            if (type == type2) {
                BlockPos blockPos = blockHitResult.getBlockPos();
                Direction direction = blockHitResult.getDirection();
                BlockPos blockPos2 = blockPos.relative(direction);
                if (this.canPlaceRailAt(blockPos2)) {
                    return blockHitResult;
                }
            }
        }

        BlockPos blockPos3 = mc.player.blockPosition();
        if (this.canPlaceRailAt(blockPos3)) {
            Vec3 vec3d = Vec3.upFromBottomCenterOf(blockPos3, -0.5);
            Direction direction2 = Direction.UP;
            BlockPos blockPos4 = blockPos3.below();
            return new BlockHitResult(vec3d, direction2, blockPos4, false);
        } else {
            return null;
        }
    }

    private boolean canPlaceRailAt(BlockPos blockPos) {
        if (mc.level.getBlockState(blockPos).canBeReplaced()) {
            ClientLevel clientWorld = mc.level;
            BlockPos blockPos2 = blockPos.below();
            return Block.canSupportRigidBlock(clientWorld, blockPos2);
        } else {
            return false;
        }
    }

    private void interactBlock(BlockHitResult blockHitResult) {
        boolean flag;
        label79: {
            label81: {
                Minecraft minecraftClient;
                try {
                    this.placing = true;
                    minecraftClient = mc;
                } catch (Throwable throwable) {
                    break label81;
                }

                MultiPlayerGameMode clientPlayerInteractionManager;
                try {
                    clientPlayerInteractionManager = minecraftClient.gameMode;
                } catch (Throwable throwable2) {
                    break label81;
                }

                Minecraft minecraftClient2;
                try {
                    minecraftClient2 = mc;
                } catch (Throwable throwable3) {
                    break label81;
                }

                LocalPlayer clientPlayerEntity;
                try {
                    clientPlayerEntity = minecraftClient2.player;
                } catch (Throwable throwable4) {
                    break label81;
                }

                InteractionHand hand;
                try {
                    hand = InteractionHand.MAIN_HAND;
                } catch (Throwable throwable5) {
                    break label81;
                }

                InteractionResult actionResult;
                try {
                    actionResult = clientPlayerInteractionManager.useItemOn(clientPlayerEntity, hand, blockHitResult);
                } catch (Throwable throwable6) {
                    break label81;
                }

                boolean flag2;
                try {
                    flag2 = actionResult.consumesAction();
                } catch (Throwable throwable7) {
                    break label81;
                }

                if (!flag2) {
                    flag = false;
                    break label79;
                }

                Minecraft minecraftClient3;
                try {
                    minecraftClient3 = mc;
                } catch (Throwable throwable8) {
                    break label81;
                }

                LocalPlayer clientPlayerEntity2;
                try {
                    clientPlayerEntity2 = minecraftClient3.player;
                } catch (Throwable throwable9) {
                    break label81;
                }

                InteractionHand hand2;
                try {
                    hand2 = InteractionHand.MAIN_HAND;
                } catch (Throwable throwable10) {
                    break label81;
                }

                try {
                    clientPlayerEntity2.swing(hand2, SwingAnimation.DEFAULT, false);
                } catch (Throwable throwable11) {
                    break label81;
                }

                flag = false;
                break label79;
            }

            this.placing = false;
            flag = this.placing;
        }

        this.placing = flag;
    }

    private void aimAt(Vec3 vec3d) {
        Vec3 vec3d2 = mc.player.getEyePosition();
        double d = vec3d.x;
        double d2 = vec3d2.x;
        double d3 = vec3d.y;
        double d4 = vec3d2.y;
        double d5 = vec3d.z;
        double d6 = vec3d2.z;
        double d7 = ExactMath.subtract(d5, d6);
        double d8 = ExactMath.multiply(d7, d7);
        double d9 = ExactMath.subtract(d, d2);
        double d10 = ExactMath.multiply(d9, d9);
        double d11 = Math.sqrt(ExactMath.add(d8, d10));
        double d12 = Mth.atan2(d7, d9);
        double d13 = Mth.atan2(ExactMath.subtract(d3, d4), d11);
        float f = Mth.clamp((float)ExactMath.divide(ExactMath.multiply(180.0, d13), (float) -Math.PI), -89.0F, 89.0F);
        float f2 = ExactMath.add((float)ExactMath.divide(ExactMath.multiply(d12, 180.0), (float) Math.PI), -90.0F);
        RotationComponent.rotateTo(new Rotation(f2, f), 180.0F, 90.0F, 2, 10);
    }

    private void releaseUseKey() {
        if (this.holdingUseKey) {
            mc.options.keyUse.setDown(false);
            this.holdingUseKey = false;
        }
    }

    private void reset() {
        this.releaseUseKey();
        ActionSequence actionSequence = this.actionQueue;
        this.aimTarget = null;
        actionSequence.clear();
    }

    private int findRailSlot() {
        long l = 0L;

        while (true) {
            Inventory playerInventory = mc.player.getInventory();
            int i = (int)l;
            ItemStack itemStack = playerInventory.getItem(i);
            TagKey tagKey = ItemTags.RAILS;
            if (itemStack.is(tagKey)) {
                break;
            }

            if (++l == 9L) {
                l = 4294967295L;
                break;
            }
        }

        return (int)l;
    }

    private int findFlameBowSlot() {
        long l = 0L;

        while (true) {
            Inventory playerInventory = mc.player.getInventory();
            int i = (int)l;
            ItemStack itemStack = playerInventory.getItem(i);
            if (this.isFlameBow(itemStack)) {
                break;
            }

            if (++l == 9L) {
                l = 4294967295L;
                break;
            }
        }

        return (int)l;
    }

    private boolean isFlameBow(ItemStack itemStack) {
        Item item = Items.BOW;
        if (itemStack.is(item)) {
            if (itemStack.isEnchanted()) {
                RegistryAccess dynamicRegistryManager = mc.level.registryAccess();
                ResourceKey registryKey = Registries.ENCHANTMENT;
                Registry registry = dynamicRegistryManager.lookupOrThrow(registryKey);
                ResourceKey registryKey2 = Enchantments.FLAME;
                return EnchantmentHelper.getItemEnchantmentLevel(registry.getOrThrow(registryKey2), itemStack) > 0;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private void setSelectedSlot(int i) {
        ((PlayerInventoryAccessor)mc.player.getInventory()).daamky$setSelectedSlot(i);
    }

    private int getSelectedSlot() {
        return ((PlayerInventoryAccessor)mc.player.getInventory()).daamky$getSelectedSlot();
    }
}

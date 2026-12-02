package klodovka.daamky.client.feature.impl.player;

import java.lang.reflect.Array;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;
import klodovka.daamky.client.util.Glfw;
import klodovka.daamky.api.mixin.accessor.ClientPlayerInteractionManagerAccessor;
import klodovka.daamky.api.mixin.client.MinecraftClientAccessor;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.deobf.ExactMath;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.ScreenKeyEvent;
import klodovka.daamky.client.event.impl.ScreenMouseClickEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.feature.component.ThrowComponent;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.KeybindSetting;
import klodovka.daamky.client.ui.notification.NotificationSources;
import klodovka.daamky.client.ui.notification.NotificationType;
import klodovka.daamky.client.util.Key;
import klodovka.daamky.client.util.chat.NotificationUtil;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.math.StopWatch;
import klodovka.daamky.client.util.player.InventoryUtil;
import klodovka.daamky.client.util.player.RaycastUtil;

@FeatureInfo(
    name = "ClickAction",
    description = "feature.impl.player.clickaction",
    displayName = "feature.impl.player.clickaction",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_ITEMS
)
public class ClickAction extends Feature {
    private final KeybindSetting pearlBind = new KeybindSetting("clickaction.pearlBind");
    private final KeybindSetting expBind = new KeybindSetting("clickaction.expBind");
    private final KeybindSetting crossbowBind = new KeybindSetting("clickaction.crossbowBind");
    private final KeybindSetting spearBind = new KeybindSetting("clickaction.spearBind");
    private final KeybindSetting friendBind = new KeybindSetting("clickaction.friendBind");
    private final KeybindSetting windBind = new KeybindSetting("clickaction.windBind");
    private final BooleanSetting boostJump = new BooleanSetting("clickaction.boostJump", false).setVisibleWhen(this.windBind::hasBindsRecursive);
    private final BooleanSetting checkJump = new BooleanSetting("clickaction.checkJump", false).setVisibleWhen(this.windBind::hasBindsRecursive);
    private final BooleanSetting windPause = new BooleanSetting("clickaction.windPause", false).setVisibleWhen(this.windBind::hasBindsRecursive);
    private final BooleanSetting syncHead = new BooleanSetting("clickaction.syncHead", false).setVisibleWhen(this.pearlBind::hasBindsRecursive);
    private final StopWatch actionTimer = new StopWatch();
    private final StopWatch useTimer = new StopWatch();
    private final StopWatch swapBackTimer = new StopWatch();
    private int swapBackStage = -1;
    private boolean actionPending;
    private Runnable pendingAction;
    private final ClickAction.ItemBind[] itemBinds = new ClickAction.ItemBind[]{
        new ClickAction.ItemBind(Items.ENDER_PEARL, this.pearlBind),
        new ClickAction.ItemBind(Items.EXPERIENCE_BOTTLE, this.expBind),
        new ClickAction.ItemBind(Items.CROSSBOW, this.crossbowBind),
        new ClickAction.ItemBind(Items.WIND_CHARGE, this.windBind)
    };

    public static ClickAction getInstance() {
        return Daamky.getInstance().getFeatureManager() == null ? null : Daamky.getInstance().getFeatureManager().getFeature(ClickAction.class);
    }

    public boolean isUsingItem() {
        boolean flag = this.isEnabled();
        StopWatch stopWatch = this.useTimer;
        return flag ? !stopWatch.hasPassed(250.0) : false;
    }

    public List<ClickAction.ItemBind> getItemBinds() {
        return List.of(this.itemBinds);
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        this.runPendingAction();
        this.processSwapBack();
    }

    @Override
    public void onEnable() {
        this.resetState();
        super.onEnable();
    }

    private void processSwapBack() {
        label27: {
            if (this.swapBackStage >= 0) {
                boolean flag = ServerManager.isNullWorld();
                int i = this.swapBackStage;
                StopWatch stopWatch = this.swapBackTimer;
                if (flag) {
                    break label27;
                }

                if (++i == 2) {
                    this.swapBackStage = i;
                    stopWatch.reset();
                    Slot slot = InventoryUtil.findSlotReverse(Items.WIND_CHARGE);
                    if (slot != null) {
                        Item item = Items.WIND_CHARGE;
                        KeybindSetting keybindSetting = this.windBind;
                        ClickAction.ItemBind itemBind = new ClickAction.ItemBind(item, keybindSetting);
                        this.useItemFromSlot(itemBind, slot);
                        return;
                    }
                } else {
                    if (i > 2) {
                        this.swapBackStage = i;
                        boolean flag2 = ThrowComponent.getInstance().isIdle();
                        i = this.swapBackStage;
                        if (flag2) {
                            boolean flag3 = stopWatch.hasPassed(150.0);
                            i = this.swapBackStage;
                            if (flag3) {
                                break label27;
                            }
                        }
                    }

                    this.swapBackStage = i;
                    if (stopWatch.hasPassed(1500.0)) {
                        break label27;
                    }
                }
            }

            return;
        }

        this.resetState();
    }

    private void resetState() {
        if (this.swapBackStage >= 0) {
            this.swapBackStage = -1;
            ThrowComponent.getInstance().setBlockMovement(false);
        }
    }

    private void runPendingAction() {
        if (ServerManager.isNullWorld()) {
            this.pendingAction = null;
        } else {
            ThrowComponent throwComponent = ThrowComponent.getInstance();
            Runnable runnable = this.pendingAction;
            if (this.actionPending) {
                Screen screen = mc.gui.screen();
                Runnable runnable2 = this.pendingAction;
                if (screen == null) {
                    if (runnable2 != null) {
                        ItemStack itemStack = mc.player.getMainHandItem();
                        Item item = Items.EXPERIENCE_BOTTLE;
                        if (itemStack.is(item)) {
                            if (RotationComponent.getInstance() != null) {
                                float f = mc.player.getYRot();
                                RotationComponent.rotateTo(new Rotation(f, 80.0F), 160.0F, 20.0F, 1, 6);
                            }

                            throwComponent.useHeldItem(null);
                            return;
                        }

                        if (throwComponent.isIdle()) {
                            if (InventoryUtil.findSlotReverse(Items.EXPERIENCE_BOTTLE) != null) {
                                Item item2 = Items.EXPERIENCE_BOTTLE;
                                throwComponent.switchToItem(item2);
                                return;
                            }

                            return;
                        }

                        return;
                    }

                    if (throwComponent.isIdle()) {
                        Item item3 = Items.EXPERIENCE_BOTTLE;
                        Runnable runnable3 = throwComponent.switchToItem(item3);
                        if (runnable3 != null) {
                            this.pendingAction = runnable3;
                            return;
                        }

                        return;
                    }

                    return;
                }

                if (runnable2 == null) {
                    return;
                }
            } else if (runnable == null) {
                return;
            }

            boolean flag = throwComponent.isIdle();
            Runnable runnable4 = this.pendingAction;
            if (flag) {
                runnable4.run();
                this.pendingAction = null;
            }
        }
    }

    @EventHandler
    public void onKey(ScreenMouseClickEvent screenMouseClickEvent) {
        KeybindSetting keybindSetting = this.expBind;
        int i = screenMouseClickEvent.getButton();
        boolean flag = keybindSetting.matchesKey(i);
        boolean flag2 = this.actionPending;
        ClickAction clickAction;
        boolean flag3;
        if (flag) {
            if (!screenMouseClickEvent.isRelease()) {
                if (screenMouseClickEvent.getScreen() != null) {
                    clickAction = this;
                    flag3 = false;
                } else {
                    clickAction = this;
                    flag3 = true;
                }
            } else {
                clickAction = this;
                flag3 = false;
            }
        } else {
            clickAction = this;
            flag3 = flag2;
        }

        clickAction.actionPending = flag3;
        if (screenMouseClickEvent.isPress() && screenMouseClickEvent.getScreen() == null) {
            int i2 = screenMouseClickEvent.getButton();
            this.handleBindPress(i2);
        }
    }

    @EventHandler
    public void onMouseButton(ScreenKeyEvent screenKeyEvent) {
        KeybindSetting keybindSetting = this.expBind;
        int i = screenKeyEvent.getKey();
        boolean flag = keybindSetting.matchesKey(i);
        boolean flag2 = this.actionPending;
        ClickAction clickAction;
        boolean flag3;
        if (flag) {
            if (!screenKeyEvent.isRelease()) {
                if (screenKeyEvent.getScreen() != null) {
                    clickAction = this;
                    flag3 = false;
                } else {
                    clickAction = this;
                    flag3 = true;
                }
            } else {
                clickAction = this;
                flag3 = false;
            }
        } else {
            clickAction = this;
            flag3 = flag2;
        }

        clickAction.actionPending = flag3;
        if (screenKeyEvent.isPress() && screenKeyEvent.getScreen() == null) {
            int i2 = screenKeyEvent.getKey();
            this.handleBindPress(i2);
        }
    }

    private void handleBindPress(int i) {
        boolean flag = this.friendBind.matchesKey(i);
        KeybindSetting keybindSetting = this.spearBind;
        if (flag) {
            this.toggleFriendOnTarget();
        } else {
            boolean flag2 = keybindSetting.matchesKey(i);
            ClickAction.ItemBind[] itemBinds2 = this.itemBinds;
            if (flag2) {
                this.useSpear();
            } else {
                int i2 = Array.getLength(itemBinds2);
                if (i2 > 0) {
                    int i3 = i2 & 2147483647;
                    long l = 0L;

                    do {
                        int i4 = (int)l;
                        Object object = Array.get(itemBinds2, i4);
                        Item item2 = ((ClickAction.ItemBind)object).item;
                        Item item3 = Items.EXPERIENCE_BOTTLE;
                        if (item2 != item3 && ((ClickAction.ItemBind)object).bind.matchesKey(i)) {
                            Slot slot = InventoryUtil.findSlotReverse(((ClickAction.ItemBind)object).item);
                            if (slot != null) {
                                this.useItemFromSlot((ClickAction.ItemBind)object, slot);
                                return;
                            }

                            NotificationType notificationType = NotificationType.WARNING;
                            String string = this.getDisplayName();
                            ItemStack itemStack = ((ClickAction.ItemBind)object).item.asItem().getDefaultInstance();
                            String string2 = Language.translate("clickaction.noItem", "РџСЂРµРґРјРµС‚Р° %s РЅРµС‚ РІ РёРЅРІРµРЅС‚Р°СЂРµ!");
                            Object[] objects = new Object[1];
                            String string3 = ((ClickAction.ItemBind)object).item.asItem().getDefaultInstance().getHoverName().getString();
                            Array.set(objects, 0, string3);
                            String string4 = String.format(string2, objects);
                            NotificationUtil.notify(notificationType, string, itemStack, string4);
                            return;
                        }
                    } while (Integer.toUnsignedLong(i3) != ++l);
                }
            }
        }
    }

    private void useItemFromSlot(ClickAction.ItemBind itemBind, Slot slot) {
        Item item2 = itemBind.item;
        Item item3 = Items.WIND_CHARGE;
        BooleanSetting booleanSetting = this.checkJump;
        if (item2 == item3 && booleanSetting.getValue()) {
            if (!mc.player.isFallFlying()) {
                double d = mc.player.fallDistance;
                int i = this.swapBackStage;
                int i2 = !Double.isNaN(d) ? (d == 0.0 ? 0 : 1) : 0;
                if (Double.isNaN(d) || i2 != 0) {
                    this.swapBackStage = i;
                    NotificationType notificationType = NotificationType.WARNING;
                    String string = this.getDisplayName();
                    ItemStack itemStack = Items.WIND_CHARGE.getDefaultInstance();
                    String string2 = Language.translate(
                        "clickaction.windFalling", "Р’С‹ РІ РїР°РґРµРЅРёРё вЂ” Р·Р°СЂСЏРґ РІРµС‚СЂР° РїСЂРѕРїР°РґС‘С‚ РІРїСѓСЃС‚СѓСЋ"
                    );
                    NotificationUtil.notify(notificationType, string, itemStack, string2);
                    return;
                }

                this.swapBackStage = i;
                if (this.canBoostJump()) {
                    NotificationType notificationType2 = NotificationType.WARNING;
                    String string3 = this.getDisplayName();
                    ItemStack itemStack2 = Items.WIND_CHARGE.getDefaultInstance();
                    String string4 = Language.translate(
                        "clickaction.windNoGround", "РџРѕРґ РІР°РјРё РЅРµС‚ РѕРїРѕСЂС‹ вЂ” Р·Р°СЂСЏРґ РІРµС‚СЂР° СѓР»РµС‚РёС‚ РІРЅРёР·"
                    );
                    NotificationUtil.notify(notificationType2, string3, itemStack2, string4);
                    return;
                }
            }

            if (this.isInsideBlock()) {
                NotificationType notificationType3 = NotificationType.WARNING;
                String string5 = this.getDisplayName();
                ItemStack itemStack3 = Items.WIND_CHARGE.getDefaultInstance();
                String string6 = Language.translate("clickaction.windBlocked", "РќР°Рґ РІР°РјРё Р±Р»РѕРєРё вЂ” Р·Р°СЂСЏРґ РІРµС‚СЂР° РЅРµ РїРѕРґР±СЂРѕСЃРёС‚");
                NotificationUtil.notify(notificationType3, string5, itemStack3, string6);
                return;
            }
        }

        Item item4 = itemBind.item;
        Item item5 = Items.WIND_CHARGE;
        BooleanSetting booleanSetting2 = this.windPause;
        int i3 = this.swapBackStage;
        StopWatch stopWatch = this.useTimer;
        if (item4 == item5) {
            boolean flag = booleanSetting2.getValue();
            i3 = this.swapBackStage;
            StopWatch stopWatch2 = this.swapBackTimer;
            if (flag) {
                if (i3 < 0) {
                    this.swapBackStage = 0;
                    stopWatch2.reset();
                    ThrowComponent.getInstance().setBlockMovement(true);
                    return;
                }

                if (Integer.compareUnsigned(i3, 2) < 0) {
                    this.swapBackStage = i3;
                    return;
                }
            }
        }

        this.swapBackStage = i3;
        stopWatch.reset();
        ThrowComponent throwComponent = ThrowComponent.getInstance();
        Item item6 = itemBind.item;
        Item item7 = Items.WIND_CHARGE;
        if (item6 != item7) {
            InteractionHand hand;
            label96: {
                InteractionHand hand2 = mc.player.getUsedItemHand();
                InteractionHand hand3 = InteractionHand.MAIN_HAND;
                InteractionHand hand4;
                BooleanSetting booleanSetting3;
                if (hand2 == hand3) {
                    if (mc.player.getTicksUsingItem() == 0) {
                        InteractionHand hand5 = InteractionHand.MAIN_HAND;
                        Item item8 = itemBind.item;
                        Item item9 = Items.ENDER_PEARL;
                        BooleanSetting booleanSetting4 = this.syncHead;
                        if (item8 != item9) {
                            hand = hand5;
                            break label96;
                        }

                        hand4 = hand5;
                        booleanSetting3 = booleanSetting4;
                    } else {
                        InteractionHand hand6 = InteractionHand.OFF_HAND;
                        Item item10 = itemBind.item;
                        Item item11 = Items.ENDER_PEARL;
                        BooleanSetting booleanSetting5 = this.syncHead;
                        if (item10 != item11) {
                            hand = hand6;
                            break label96;
                        }

                        hand4 = hand6;
                        booleanSetting3 = booleanSetting5;
                    }
                } else {
                    InteractionHand hand7 = InteractionHand.MAIN_HAND;
                    Item item12 = itemBind.item;
                    Item item13 = Items.ENDER_PEARL;
                    BooleanSetting booleanSetting6 = this.syncHead;
                    if (item12 != item13) {
                        hand = hand7;
                        break label96;
                    }

                    hand4 = hand7;
                    booleanSetting3 = booleanSetting6;
                }

                if (booleanSetting3.getValue()) {
                    float f = Rotation.getCameraYaw();
                    float f2 = Rotation.getCameraPitch();
                    RotationComponent.rotateTo(new Rotation(f, f2), 999.0F, 999.0F, 2, 6);
                }

                throwComponent.useSlotRotating(slot, hand4);
                return;
            }

            throwComponent.useSlotFull(slot, hand, null);
        } else if (!ServerManager.isServer("spookytime") && !ServerManager.isServer("dildo")) {
            if (RotationComponent.getInstance() != null) {
                float f3 = mc.player.getYRot();
                RotationComponent.rotateTo(new Rotation(f3, 90.0F), 999.0F, 999.0F, 2, 6);
            }

            float f4 = mc.player.getYRot();
            float f5 = mc.player.getXRot();
            Vector2f vector2f = new Vector2f(f4, f5);
            throwComponent.useSlotWithRotation(slot, vector2f);
        } else {
            float f6 = Rotation.getCameraYaw();
            Vector2f vector2f2 = new Vector2f(f6, 89.0F);
            throwComponent.useSlotWithRotation(slot, vector2f2);
        }
    }

    private boolean isInsideBlock() {
        if (!ServerManager.isNullWorld()) {
            AABB box = mc.player.getBoundingBox();
            double d = box.minX;
            double d2 = box.maxY;
            double d3 = box.minZ;
            double d4 = box.maxX;
            double d5 = box.maxY;
            double d6 = box.maxZ;
            double d7 = ExactMath.add(d5, 5.0);
            AABB box2 = new AABB(d, d2, d3, d4, d7, d6).deflate(1.0E-7);
            ClientLevel clientWorld = mc.level;
            LocalPlayer clientPlayerEntity = mc.player;
            return !clientWorld.noCollision(clientPlayerEntity, box2);
        } else {
            return false;
        }
    }

    private boolean canBoostJump() {
        if (!ServerManager.isNullWorld()) {
            Vec3 vec3d = mc.player.position().add(0.0, 0.05, 0.0);
            Vec3 vec3d2 = vec3d.add(0.0, -2.0, 0.0);
            ClientLevel clientWorld = mc.level;
            Block shapeType = Block.COLLIDER;
            Fluid fluidHandling = Fluid.NONE;
            LocalPlayer clientPlayerEntity = mc.player;
            ClipContext raycastContext = new ClipContext(vec3d, vec3d2, shapeType, fluidHandling, clientPlayerEntity);
            Type type = clientWorld.clip(raycastContext).getType();
            Type type2 = Type.MISS;
            return type == type2;
        } else {
            return false;
        }
    }

    public void useSpear() {
        if (!ServerManager.isNullWorld()) {
            if (mc.level != null && mc.gameMode != null && !mc.player.isUsingItem() && !mc.options.keyUse.isDown()) {
                int i = Key.MOUSE_RIGHT.getKeyCode();
                if (i >= 0) {
                    Minecraft minecraftClient = Minecraft.getInstance();
                    if (minecraftClient != null && minecraftClient.getWindow() != null) {
                        long l = minecraftClient.getWindow().handle();
                        if (l != 0L) {
                            if (Integer.compareUnsigned(i, 8) < 0) {
                                int i2 = i & 7;
                                if (Glfw.glfwGetMouseButton(l, i2) == 1) {
                                    return;
                                }
                            } else {
                                int i3 = i & 2147483647;
                                if (Glfw.glfwGetKey(l, i3) == 1) {
                                    return;
                                }
                            }
                        }
                    }
                }

                RegistryAccess dynamicRegistryManager = mc.level.registryAccess();
                ResourceKey registryKey = Registries.ENCHANTMENT;
                Registry registry = dynamicRegistryManager.lookupOrThrow(registryKey);
                ResourceKey registryKey2 = Enchantments.LUNGE;
                Optional optional = registry.get(registryKey2);
                if (!optional.isEmpty()) {
                    Holder registryEntry = (Holder)optional.get();
                    Inventory playerInventory = mc.player.getInventory();
                    long l2 = 0L;

                    while (true) {
                        int i4 = (int)l2;
                        ItemStack itemStack = playerInventory.getItem(i4);
                        if (!itemStack.isEmpty()) {
                            TagKey tagKey = ItemTags.SPEARS;
                            if (itemStack.is(tagKey)) {
                                if (EnchantmentHelper.getItemEnchantmentLevel(registryEntry, itemStack) != 0) {
                                    int i5 = playerInventory.getSelectedSlot();
                                    if ((int)l2 != i5) {
                                        int i6 = (int)l2;
                                        playerInventory.setSelectedSlot(i6);
                                    }

                                    ((MinecraftClientAccessor)mc).daamky$invokeDoAttack();
                                    if ((int)l2 != i5) {
                                        playerInventory.setSelectedSlot(i5);
                                        ((ClientPlayerInteractionManagerAccessor)mc.gameMode).daamky$invokeSyncSelectedSlot();
                                        return;
                                    }

                                    return;
                                }

                                if (++l2 == 9L) {
                                    break;
                                }
                            } else {
                                if (++l2 != 9L) {
                                    continue;
                                }
                                break;
                            }
                        } else {
                            if (++l2 != 9L) {
                                continue;
                            }
                            break;
                        }
                    }

                    NotificationType notificationType = NotificationType.WARNING;
                    String string = this.getDisplayName();
                    ItemStack itemStack2 = Items.IRON_SPEAR.getDefaultInstance();
                    String string2 = Language.translate("clickaction.noSpear", "РљРѕРїСЊСЏ СЃ Р±СѓСЃС‚РѕРј РЅРµС‚ РІ С…РѕС‚Р±Р°СЂРµ!");
                    NotificationUtil.notify(notificationType, string, itemStack2, string2);
                    return;
                }
            }
        }
    }

    private void toggleFriendOnTarget() {
        if (!ServerManager.isNullWorld()) {
            Player playerEntity = this.getTargetedPlayer();
            if (playerEntity != null) {
                String string = ChatFormatting.stripFormatting(playerEntity.getGameProfile().name());
                if (string != null) {
                    if (!Daamky.getInstance().getFriendManager().isFriend(string)) {
                        Daamky.getInstance().getFriendManager().addFriend(string);
                        String string2 = NotificationSources.friends();
                        String string3 = Language.translate("clickaction.friendAdded", "\"%s\" РґРѕР±Р°РІР»РµРЅ РІ СЃРїРёСЃРѕРє РґСЂСѓР·РµР№.");
                        Object[] objects = new Object[1];
                        Array.set(objects, 0, string);
                        String string4 = String.format(string3, objects);
                        NotificationUtil.success(string2, string4);
                    } else {
                        Daamky.getInstance().getFriendManager().removeFriend(string);
                        String string5 = NotificationSources.friends();
                        String string6 = Language.translate("clickaction.friendRemoved", "\"%s\" СѓРґР°Р»С‘РЅ РёР· СЃРїРёСЃРєР° РґСЂСѓР·РµР№.");
                        Object[] objects2 = new Object[1];
                        Array.set(objects2, 0, string);
                        String string7 = String.format(string6, objects2);
                        NotificationUtil.warning(string5, string7);
                    }
                }
            }
        }
    }

    private Player getTargetedPlayer() {
        Entity entity2 = mc.getCameraEntity();
        if (entity2 != null) {
            if (mc.level != null) {
                if (mc.player != null) {
                    double d = mc.player.entityInteractionRange();
                    Vec3 vec3d = entity2.getEyePosition();
                    Vec3 vec3d2 = entity2.getViewVector(1.0F);
                    Vec3 vec3d3 = vec3d2.scale(d);
                    Vec3 vec3d4 = vec3d.add(vec3d3);
                    AABB box = entity2.getBoundingBox();
                    Vec3 vec3d5 = vec3d2.scale(d);
                    AABB box2 = box.expandTowards(vec3d5).inflate(1.0);
                    Predicate<Entity> predicate = entity3 -> entity3 instanceof Player && !entity3.isSpectator() && entity3.isPickable();
                    EntityHitResult entityHitResult = RaycastUtil.raycastEntities(entity2, vec3d, vec3d4, box2, predicate, d);
                    if (entityHitResult != null) {
                        Entity entity4 = entityHitResult.getEntity();
                        return entity4 instanceof Player ? (Player)entity4 : null;
                    } else {
                        return null;
                    }
                } else {
                    return null;
                }
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    public KeybindSetting getPearlBind() {
        return this.pearlBind;
    }

    public KeybindSetting getExpBind() {
        return this.expBind;
    }

    public KeybindSetting getCrossbowBind() {
        return this.crossbowBind;
    }

    public KeybindSetting getSpearBind() {
        return this.spearBind;
    }

    public KeybindSetting getFriendBind() {
        return this.friendBind;
    }

    public KeybindSetting getWindBind() {
        return this.windBind;
    }

    public BooleanSetting getBoostJump() {
        return this.boostJump;
    }

    public BooleanSetting getCheckJump() {
        return this.checkJump;
    }

    public BooleanSetting getWindPause() {
        return this.windPause;
    }

    public BooleanSetting getSyncHead() {
        return this.syncHead;
    }

    public StopWatch getActionTimer() {
        return this.actionTimer;
    }

    public StopWatch getUseTimer() {
        return this.useTimer;
    }

    public StopWatch getSwapBackTimer() {
        return this.swapBackTimer;
    }

    public int getSwapBackStage() {
        return this.swapBackStage;
    }

    public boolean isActionPending() {
        return this.actionPending;
    }

    public Runnable getPendingAction() {
        return this.pendingAction;
    }

    public record ItemBind(Item item, KeybindSetting bind) {
    }
}

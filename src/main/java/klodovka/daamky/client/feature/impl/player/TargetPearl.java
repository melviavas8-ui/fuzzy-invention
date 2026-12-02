package klodovka.daamky.client.feature.impl.player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector2f;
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
import klodovka.daamky.client.feature.impl.combat.AttackAura;
import klodovka.daamky.client.feature.impl.combat.AutoCrystal;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.KeybindSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.Unit;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.math.StopWatch;
import klodovka.daamky.client.util.player.InventoryUtil;
import klodovka.daamky.client.util.player.PearlTrajectoryUtil;

@FeatureInfo(
    name = "TargetPearl",
    description = "feature.impl.misc.targetpearl",
    displayName = "feature.impl.misc.targetpearl",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_ITEMS
)
public final class TargetPearl extends Feature {
    private final ModeSetting mode = new ModeSetting("targetpearl.mode", new String[]{"key", "auto"});
    private final KeybindSetting bind = new KeybindSetting("targetpearl.bind").setVisibleWhen(() -> this.mode.is("key"));
    private final BooleanSetting onlyTarget = new BooleanSetting("targetpearl.onlyTarget", false);
    private final NumberSetting distance = new NumberSetting("targetpearl.distance", 10.0F, 8.0F, 20.0F, 1.0F);
    private final BooleanSetting pingCompensation = new BooleanSetting("targetpearl.pingCompensation", true);
    private final NumberSetting delay = new NumberSetting("targetpearl.delay", 0.0F, 0.0F, 500.0F, 10.0F, Unit.MILLISECOND);
    private final Set<Integer> handledPearls = new HashSet<>();
    private final Map<UUID, Long> recentTargets = new HashMap<>();
    private final StopWatch throwTimer = new StopWatch();
    private Vector2f pendingRotation;
    private boolean keyPressed;

    @Override
    public void onEnable() {
        this.handledPearls.clear();
        this.recentTargets.clear();
        this.pendingRotation = null;
        this.keyPressed = false;
        super.onEnable();
    }

    @EventHandler
    public void onKey(ScreenMouseClickEvent screenMouseClickEvent) {
        if (this.mode.is("key")) {
            boolean flag = screenMouseClickEvent.isPress();
            KeybindSetting keybindSetting = this.bind;
            if (flag) {
                int i = screenMouseClickEvent.getButton();
                if (keybindSetting.matchesKey(i)) {
                    this.keyPressed = true;
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onMouseButton(ScreenKeyEvent screenKeyEvent) {
        if (this.mode.is("key")) {
            boolean flag = screenKeyEvent.isPress();
            KeybindSetting keybindSetting = this.bind;
            if (flag) {
                int i = screenKeyEvent.getKey();
                if (keybindSetting.matchesKey(i)) {
                    this.keyPressed = true;
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (!ServerManager.isNullWorld()) {
            if (mc.player.isAlive()) {
                this.updateRecentTargets();
                Set<Integer> integers = this.handledPearls;
                Predicate<Integer> predicate = integer -> !(mc.level.getEntity(integer) instanceof ThrownEnderpearl);
                integers.removeIf(predicate);
                boolean flag = this.handlePendingThrow();
                ModeSetting modeSetting = this.mode;
                if (!flag) {
                    boolean flag2 = modeSetting.is("key");
                    boolean flag3 = this.keyPressed;
                    if (!flag2 || flag3) {
                        this.processPearls();
                        return;
                    }
                }
            }
        }
    }

    private void processPearls() {
        ItemCooldowns itemCooldownManager = mc.player.getCooldowns();
        ItemStack itemStack = Items.ENDER_PEARL.getDefaultInstance();
        boolean flag = itemCooldownManager.isOnCooldown(itemStack);
        if (ThrowComponent.getInstance().isIdle() && !flag) {
            Slot slot = InventoryUtil.findSlotReverse(Items.ENDER_PEARL);
            if (slot == null) {
                this.keyPressed = false;
                return;
            }

            Iterator iterator2 = this.findEnemyPearls().iterator();

            ThrownEnderpearl enderPearlEntity;
            TargetPearl.PearlAim pearlAim;
            do {
                if (!iterator2.hasNext()) {
                    this.keyPressed = false;
                    return;
                }

                enderPearlEntity = (ThrownEnderpearl)iterator2.next();
                pearlAim = this.computePearlAim(enderPearlEntity);
            } while (pearlAim == null);

            if (pearlAim.rotation() != null) {
                Vector2f vector2f = pearlAim.rotation();
                this.throwPearl(enderPearlEntity, slot, vector2f);
                return;
            }
        }
    }

    private TargetPearl.PearlAim computePearlAim(ThrownEnderpearl enderPearlEntity) {
        PearlTrajectoryUtil.Flight flight2 = PearlTrajectoryUtil.simulatePearl(enderPearlEntity);
        if (flight2 != null && !(mc.player.position().distanceTo(flight2.destination()) <= this.distance.getValue().floatValue())) {
            Entity entity = enderPearlEntity.getOwner();
            PearlTrajectoryUtil.Solution solution = PearlTrajectoryUtil.solveThrow(flight2.impact(), entity);
            if (solution != null) {
                if (solution.flight().destination().distanceTo(flight2.destination()) > 3.0) {
                    return null;
                }

                PearlTrajectoryUtil.Flight flight3 = PearlTrajectoryUtil.simulateThrow(solution.rotation().x, solution.rotation().y, null);
                boolean flag = flight3 != null && flight3.hitEntity() == entity;
                double d = this.pingCompensation.getValue() ? ServerManager.getPing() / 50.0 : 0.0;
                double d2 = 2.0 + d / 2.0;
                double d3 = flight2.ticks() - d / 2.0;
                boolean flag2 = flag && d2 + flight3.ticks() < d3 + 1.0;
                boolean flag3 = enderPearlEntity.tickCount + d < this.delay.getValue().floatValue() / 50.0;
                return new TargetPearl.PearlAim(!flag2 && !flag3 ? solution.rotation() : null);
            }
        }

        return null;
    }

    private void throwPearl(ThrownEnderpearl enderPearlEntity, Slot slot, Vector2f vector2f) {
        InteractionHand hand = mc.player.getUsedItemHand();
        InteractionHand hand2 = InteractionHand.MAIN_HAND;
        if (hand == hand2) {
            if (mc.player.getTicksUsingItem() != 0) {
                float f = vector2f.x;
                float f2 = vector2f.y;
                RotationComponent.rotateTo(new Rotation(f, f2), 999.0F, 999.0F, 2, 6);
                ThrowComponent throwComponent = ThrowComponent.getInstance();
                InteractionHand hand3 = InteractionHand.OFF_HAND;
                throwComponent.useSlotFull(slot, hand3, vector2f);
                Set set = this.handledPearls;
                Integer integer = enderPearlEntity.getId();
                set.add(integer);
                StopWatch stopWatch = this.throwTimer;
                this.pendingRotation = vector2f;
                stopWatch.reset();
                this.keyPressed = false;
            } else {
                float f3 = vector2f.x;
                float f4 = vector2f.y;
                RotationComponent.rotateTo(new Rotation(f3, f4), 999.0F, 999.0F, 2, 6);
                ThrowComponent throwComponent2 = ThrowComponent.getInstance();
                InteractionHand hand4 = InteractionHand.MAIN_HAND;
                throwComponent2.useSlotFull(slot, hand4, vector2f);
                Set set2 = this.handledPearls;
                Integer integer2 = enderPearlEntity.getId();
                set2.add(integer2);
                StopWatch stopWatch2 = this.throwTimer;
                this.pendingRotation = vector2f;
                stopWatch2.reset();
                this.keyPressed = false;
            }
        } else {
            float f5 = vector2f.x;
            float f6 = vector2f.y;
            RotationComponent.rotateTo(new Rotation(f5, f6), 999.0F, 999.0F, 2, 6);
            ThrowComponent throwComponent3 = ThrowComponent.getInstance();
            InteractionHand hand5 = InteractionHand.MAIN_HAND;
            throwComponent3.useSlotFull(slot, hand5, vector2f);
            Set set3 = this.handledPearls;
            Integer integer3 = enderPearlEntity.getId();
            set3.add(integer3);
            StopWatch stopWatch3 = this.throwTimer;
            this.pendingRotation = vector2f;
            stopWatch3.reset();
            this.keyPressed = false;
        }
    }

    private boolean handlePendingThrow() {
        Vector2f vector2f = this.pendingRotation;
        boolean flag;
        if (vector2f != null) {
            boolean flag2 = ThrowComponent.getInstance().isIdle();
            Vector2f vector2f2 = this.pendingRotation;
            if (flag2) {
                ItemCooldowns itemCooldownManager = mc.player.getCooldowns();
                ItemStack itemStack = Items.ENDER_PEARL.getDefaultInstance();
                boolean flag3 = itemCooldownManager.isOnCooldown(itemStack);
                StopWatch stopWatch = this.throwTimer;
                if (!flag3) {
                    int i = ServerManager.getPing();
                    double d = 150 + i;
                    boolean flag4 = stopWatch.hasPassed(d);
                    vector2f = this.pendingRotation;
                    if (!flag4) {
                        flag = true;
                    } else {
                        flag = false;
                        vector2f = null;
                    }
                } else {
                    flag = false;
                    vector2f = null;
                }
            } else {
                float f = vector2f2.x;
                float f2 = this.pendingRotation.y;
                RotationComponent.rotateTo(new Rotation(f, f2), 999.0F, 999.0F, 2, 6);
                this.throwTimer.reset();
                vector2f = this.pendingRotation;
                flag = true;
            }
        } else {
            flag = false;
        }

        this.pendingRotation = vector2f;
        return flag;
    }

    private List<ThrownEnderpearl> findEnemyPearls() {
        ArrayList arrayList = new ArrayList();

        for (Entity entity2 : mc.level.entitiesForRendering()) {
            if (entity2 instanceof ThrownEnderpearl enderPearlEntity && !this.handledPearls.contains(enderPearlEntity.getId())) {
                Entity entity3 = enderPearlEntity.getOwner();
                boolean flag;
                if (entity3 instanceof Player && entity3 != mc.player) {
                    flag = entity3.isAlive();
                } else {
                    flag = false;
                }

                if (flag && (!this.onlyTarget.getValue() || this.isRecentTarget(entity3))) {
                    arrayList.add(enderPearlEntity);
                }
            }
        }

        arrayList.sort(
            Comparator.<ThrownEnderpearl, Boolean>comparing(enderPearlEntity2 -> !this.isRecentTarget(enderPearlEntity2.getOwner()) ? true : false)
                .thenComparingDouble(enderPearlEntity3 -> mc.player.distanceToSqr(enderPearlEntity3.getOwner()))
        );
        return arrayList;
    }

    private void updateRecentTargets() {
        long l = System.currentTimeMillis();
        AttackAura attackAura = AttackAura.getInstance();
        if (attackAura != null && attackAura.isEnabled() && attackAura.getCurrentTarget() != null) {
            this.recentTargets.put(attackAura.getCurrentTarget().getUUID(), l);
        }

        AutoCrystal autoCrystal = AutoCrystal.getInstance();
        if (autoCrystal != null) {
            LivingEntity livingEntity = autoCrystal.getActiveTarget();
            if (livingEntity != null) {
                this.recentTargets.put(livingEntity.getUUID(), l);
            }
        }

        this.recentTargets.values().removeIf(longValue -> l - longValue > 5000L);
    }

    private boolean isRecentTarget(Entity entity) {
        return this.recentTargets.containsKey(entity.getUUID());
    }

    record PearlAim(Vector2f rotation) {
    }
}

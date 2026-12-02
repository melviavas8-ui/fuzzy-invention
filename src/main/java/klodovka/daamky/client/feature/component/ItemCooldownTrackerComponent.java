package klodovka.daamky.client.feature.component;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.Map.Entry;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.GameJoinEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.event.impl.UsingItemChangeEvent;
import klodovka.daamky.client.feature.FeatureComponent;
import klodovka.daamky.client.feature.impl.hud.TargetCooldowns;
import klodovka.daamky.client.server.CooldownItem;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.util.math.StopWatch;

public final class ItemCooldownTrackerComponent extends FeatureComponent {
    private static final long USE_TOLERANCE_MS = 200L;
    private final Map<UUID, Map<CooldownItem, StopWatch>> cooldowns = new HashMap<>();
    private final Map<UUID, ItemCooldownTrackerComponent.UsageSession> activeUses = new HashMap<>();

    public static ItemCooldownTrackerComponent getInstance() {
        return Daamky.getInstance().getComponentManager().getComponent(ItemCooldownTrackerComponent.class);
    }

    @EventHandler
    public void onUsingItemChange(UsingItemChangeEvent usingItemChangeEvent) {
        if (usingItemChangeEvent.getEntity() instanceof Player playerEntity) {
            if (usingItemChangeEvent.isUsingItem()) {
                ItemStack itemStack = playerEntity.getUseItem();
                CooldownItem cooldownItem = CooldownItem.fromStack(itemStack);
                if (cooldownItem != null) {
                    this.activeUses.put(playerEntity.getUUID(), new ItemCooldownTrackerComponent.UsageSession(cooldownItem, itemStack.getUseDuration(playerEntity) * 50L, new StopWatch()));
                }
            } else {
                ItemCooldownTrackerComponent.UsageSession usageSession = this.activeUses.remove(playerEntity.getUUID());
                if (usageSession != null) {
                    boolean flag = usageSession.watch.getElapsed() + 200L >= usageSession.requiredMs;
                    if (flag) {
                        this.startCooldown(playerEntity, usageSession.item);
                    }
                }
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (mc.level != null) {
            this.cooldowns.values().removeIf(map -> {
                map.entrySet().removeIf(entry -> this.computeRemaining(entry.getKey(), entry.getValue()) == 0L);
                return map.isEmpty();
            });
            this.activeUses.keySet().removeIf(uuid -> mc.level.getPlayerByUUID(uuid) == null);
        }
    }

    @EventHandler
    public void onWorldChange(GameJoinEvent gameJoinEvent) {
        this.cooldowns.clear();
        this.activeUses.clear();
    }

    public void startCooldown(Player playerEntity, CooldownItem cooldownItem) {
        if (playerEntity != null && cooldownItem != null) {
            this.cooldowns.computeIfAbsent(playerEntity.getUUID(), uuid -> new EnumMap<>(CooldownItem.class)).computeIfAbsent(cooldownItem, cooldownItem2 -> new StopWatch()).reset();
        }
    }

    public boolean isOnCooldown(Player playerEntity, CooldownItem cooldownItem) {
        return this.getRemainingMs(playerEntity, cooldownItem) > 0L;
    }

    public long getRemainingMs(Player playerEntity, CooldownItem cooldownItem) {
        if (playerEntity != null && cooldownItem != null) {
            Map map = this.cooldowns.get(playerEntity.getUUID());
            if (map == null) {
                return 0L;
            }

            StopWatch stopWatch = (StopWatch)map.get(cooldownItem);
            return stopWatch == null ? 0L : this.computeRemaining(cooldownItem, stopWatch);
        } else {
            return 0L;
        }
    }

    public Map<CooldownItem, Long> getCooldowns(Player playerEntity) {
        if (playerEntity == null) {
            return Map.of();
        }

        Map<CooldownItem, StopWatch> map = this.cooldowns.get(playerEntity.getUUID());
        if (map != null && !map.isEmpty()) {
            EnumMap enumMap = new EnumMap<>(CooldownItem.class);

            for (Entry<CooldownItem, StopWatch> entry : map.entrySet()) {
                long l = this.computeRemaining((CooldownItem)entry.getKey(), (StopWatch)entry.getValue());
                if (l > 0L) {
                    enumMap.put((CooldownItem)entry.getKey(), l);
                }
            }

            return enumMap;
        } else {
            return Map.of();
        }
    }

    public float getProgress(Player playerEntity, CooldownItem cooldownItem) {
        return cooldownItem == null ? 0.0F : (float)this.getRemainingMs(playerEntity, cooldownItem) / (float)this.getDurationMs(cooldownItem);
    }

    public long getDurationMs(CooldownItem cooldownItem) {
        TargetCooldowns targetCooldowns = TargetCooldowns.getInstance();
        if (targetCooldowns != null && targetCooldowns.isCustomDurations()) {
            return targetCooldowns.getCustomDurationMs(cooldownItem);
        } else {
            return ServerManager.isHolyWorld() ? cooldownItem.getHolyWorldCooldownMs() : cooldownItem.getCooldownMs();
        }
    }

    public void clearPlayer(Player playerEntity) {
        if (playerEntity != null) {
            this.cooldowns.remove(playerEntity.getUUID());
            this.activeUses.remove(playerEntity.getUUID());
        }
    }

    private long computeRemaining(CooldownItem cooldownItem, StopWatch stopWatch) {
        return Math.max(this.getDurationMs(cooldownItem) - stopWatch.getElapsed(), 0L);
    }

    record UsageSession(CooldownItem item, long requiredMs, StopWatch watch) {
    }
}

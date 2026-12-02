package klodovka.daamky.client.feature.component;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.CloseScreenEvent;
import klodovka.daamky.client.feature.FeatureComponent;
import klodovka.daamky.client.util.chat.ChatUtil;

public final class InventoryLayoutComponent extends FeatureComponent {
    private static final long STEP_DELAY_MS = 200L;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "daamky-layout");
        thread.setDaemon(true);
        return thread;
    });
    private ScheduledFuture<?> task;
    private final Map<Integer, Integer> attempts = new HashMap<>();

    public static InventoryLayoutComponent getInstance() {
        return Daamky.getInstance().getComponentManager().getComponent(InventoryLayoutComponent.class);
    }

    @EventHandler
    public void onEvent(CloseScreenEvent closeScreenEvent) {
        if (this.task != null) {
            closeScreenEvent.setCancelled(true);
        }
    }

    public Map<Integer, String> captureLayout() {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        if (mc.player == null) {
            return linkedHashMap;
        }

        InventoryMenu playerScreenHandler2 = mc.player.inventoryMenu;

        for (int i = 5; i <= 45; i++) {
            ItemStack itemStack = playerScreenHandler2.getSlot(i).getItem();
            if (!itemStack.isEmpty()) {
                linkedHashMap.put(i, getStackKey(itemStack));
            }
        }

        return linkedHashMap;
    }

    public void loadLayout(Map<Integer, String> map) {
        if (mc.player != null && mc.gameMode != null) {
            if (this.task != null) {
                this.task.cancel(false);
                this.task = null;
            }

            LinkedHashMap linkedHashMap = new LinkedHashMap();

            for (Entry entry : map.entrySet()) {
                int i = (Integer)entry.getKey();
                if (i >= 5 && i <= 45) {
                    linkedHashMap.put(i, (String)entry.getValue());
                }
            }

            if (mc.gui.screen() != null) {
                mc.player.closeContainer();
            }

            mc.gui.setScreen(new InventoryScreen(mc.player));
            this.attempts.clear();
            this.scheduleStep(linkedHashMap, new HashSet<>(), 0L);
        }
    }

    private void scheduleStep(Map<Integer, String> map, Set<Integer> integers, long l) {
        this.task = this.scheduler.schedule(() -> mc.execute(() -> this.step(map, integers)), l, TimeUnit.MILLISECONDS);
    }

    private void step(Map<Integer, String> map, Set<Integer> integers) {
        if (this.task != null) {
            if (mc.player == null || mc.gameMode == null) {
                this.stop();
            } else if (!(mc.gui.screen() instanceof InventoryScreen)) {
                mc.gui.setScreen(new InventoryScreen(mc.player));
                this.scheduleStep(map, integers, 200L);
            } else if (mc.player.containerMenu != mc.player.inventoryMenu) {
                this.scheduleStep(map, integers, 200L);
            } else {
                InventoryMenu playerScreenHandler2 = mc.player.inventoryMenu;
                if (!playerScreenHandler2.getCarried().isEmpty()) {
                    int i = this.findEmptySlot(playerScreenHandler2, -1, -1);
                    if (i != -1) {
                        this.clickPickup(playerScreenHandler2.containerId, i);
                    }

                    this.scheduleStep(map, integers, 200L);
                } else {
                    int i2 = -1;

                    for (Entry entry : map.entrySet()) {
                        int i3 = (Integer)entry.getKey();
                        if (!integers.contains(i3) && !this.getSlotKey(playerScreenHandler2, i3).equals(entry.getValue())) {
                            i2 = i3;
                            break;
                        }
                    }

                    if (i2 == -1) {
                        ChatUtil.print("Раскладка загружена.");
                        this.stop();
                    } else {
                        String string = (String)map.get(i2);
                        int i4 = this.findSourceSlot(playerScreenHandler2, map, string, i2);
                        if (i4 != -1 && this.attempts.merge(i2, 1, Integer::sum) <= 6) {
                            this.swapSlots(playerScreenHandler2, i4, i2, integers);
                            this.scheduleStep(map, integers, 200L);
                        } else {
                            integers.add(i2);
                            this.scheduleStep(map, integers, 200L);
                        }
                    }
                }
            }
        }
    }

    private void swapSlots(AbstractContainerMenu screenHandler, int i, int i2, Set<Integer> integers) {
        ItemStack itemStack = screenHandler.getSlot(i).getItem();
        ItemStack itemStack2 = screenHandler.getSlot(i2).getItem();
        boolean flag = itemStack2.isEmpty();
        if (!screenHandler.getSlot(i2).mayPlace(itemStack)) {
            integers.add(i2);
        } else if (!flag && !screenHandler.getSlot(i).mayPlace(itemStack2)) {
            integers.add(i2);
        } else {
            int i3 = this.findHotbarBuffer(screenHandler, i, i2);
            if (i3 == -1) {
                integers.add(i2);
            } else {
                int i4 = screenHandler.containerId;
                boolean flag2 = !screenHandler.getSlot(36 + i3).hasItem();
                this.clickSwap(i4, i, i3);
                this.clickSwap(i4, i2, i3);
                if (!flag || !flag2) {
                    this.clickSwap(i4, i, i3);
                }
            }
        }
    }

    private int findHotbarBuffer(AbstractContainerMenu screenHandler, int i, int i2) {
        int i3 = -1;

        for (int i4 = 0; i4 < 9; i4++) {
            int i5 = 36 + i4;
            if (i5 != i && i5 != i2) {
                ItemStack itemStack = screenHandler.getSlot(i5).getItem();
                if (itemStack.isEmpty()) {
                    return i4;
                }

                if (i3 == -1 && screenHandler.getSlot(i).mayPlace(itemStack) && screenHandler.getSlot(i2).mayPlace(itemStack)) {
                    i3 = i4;
                }
            }
        }

        return i3;
    }

    private void clickSwap(int i, int i2, int i3) {
        mc.gameMode.handleContainerInput(i, i2, i3, ContainerInput.SWAP, mc.player);
    }

    private int findSourceSlot(AbstractContainerMenu screenHandler, Map<Integer, String> map, String string, int i) {
        for (int i2 = 5; i2 <= 45; i2++) {
            if (i2 != i && this.getSlotKey(screenHandler, i2).equals(string) && !string.equals(map.get(i2))) {
                return i2;
            }
        }

        return -1;
    }

    private int findEmptySlot(AbstractContainerMenu screenHandler, int i, int i2) {
        for (int i3 = 9; i3 <= 44; i3++) {
            if (i3 != i && i3 != i2 && !screenHandler.getSlot(i3).hasItem()) {
                return i3;
            }
        }

        return -1;
    }

    private void clickPickup(int i, int i2) {
        mc.gameMode.handleContainerInput(i, i2, 0, ContainerInput.PICKUP, mc.player);
    }

    private String getSlotKey(AbstractContainerMenu screenHandler, int i) {
        return getStackKey(screenHandler.getSlot(i).getItem());
    }

    private static String getStackKey(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return "";
        }

        String string = BuiltInRegistries.ITEM.getKey(itemStack.getItem()).toString();
        if (mc.level == null) {
            return string;
        }

        RegistryOps registryOps = RegistryOps.create(NbtOps.INSTANCE, mc.level.registryAccess());
        ArrayList arrayList = new ArrayList();

        for (TypedDataComponent component : itemStack.getComponents()) {
            if (component.type() != DataComponents.BUNDLE_CONTENTS) {
                String string2 = encodeComponent(component, registryOps);
                if (string2 != null) {
                    arrayList.add(string2);
                }
            }
        }

        Collections.sort(arrayList);
        return string + arrayList;
    }

    private static <T> String encodeComponent(TypedDataComponent<T> component, RegistryOps<Tag> registryOps) {
        Codec codec = component.type().codec();
        if (codec == null) {
            return null;
        }

        Identifier identifier = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(component.type());
        return identifier + "=" + codec.encodeStart(registryOps, component.value()).result().map(Object::toString).orElse("");
    }

    private void stop() {
        if (this.task != null) {
            this.task.cancel(false);
        }

        this.task = null;
        if (mc.gui.screen() instanceof InventoryScreen) {
            mc.gui.setScreen(null);
        }
    }
}

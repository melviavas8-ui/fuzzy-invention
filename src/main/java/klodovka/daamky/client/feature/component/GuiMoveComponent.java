package klodovka.daamky.client.feature.component;

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.feature.FeatureComponent;
import klodovka.daamky.client.feature.impl.movement.GuiWalk;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.util.compat.ProtocolUtil;
import klodovka.daamky.client.util.network.PacketQueue;
import klodovka.daamky.client.util.player.InventoryUtil;
import klodovka.daamky.client.util.player.ServerInputTracker;

public class GuiMoveComponent extends FeatureComponent {
    private static final ScheduledExecutorService EXECUTOR = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "GuiMoveService");
        thread.setDaemon(true);
        return thread;
    });
    private static final AtomicInteger PENDING_TASKS = new AtomicInteger();
    private static volatile boolean executingAction;
    public static boolean forceActive = false;

    public static boolean isActive() {
        return PENDING_TASKS.get() > 0 || PacketQueue.hasDelayed() || forceActive;
    }

    public static boolean isExecutingAction() {
        return executingAction;
    }

    public static void scheduleAction(Runnable runnable, float f, float f2) {
        PENDING_TASKS.incrementAndGet();
        ScheduledExecutorService scheduledExecutorService = EXECUTOR;
        Float floatValue = f;
        Float floatValue2 = f2;
        Runnable runnable2 = () -> {
            try {
                try {
                    Thread.sleep((long)(floatValue * 50.0F));
                    AtomicBoolean atomicBoolean = new AtomicBoolean();

                    for (int i = 0; i < 10 && !atomicBoolean.get(); i++) {
                        boolean flag = i == 9;
                        boolean flag2 = runOnMainThread(() -> {
                            boolean flag3;
                            if (ServerManager.isDonut()) {
                                flag3 = !ServerInputTracker.isStandingStill();
                            } else {
                                flag3 = false;
                            }

                            if (!flag3 || flag) {
                                executeAction(runnable);
                                atomicBoolean.set(true);
                            }
                        });
                        if (!flag2) {
                            return;
                        }
                    }

                    Thread.sleep((long)(floatValue2 * 50.0F));
                    if (mc.player != null) {
                        PacketQueue.queueDelayed(() -> {
                            if (mc.player != null && mc.player.containerMenu != null) {
                                boolean flag4 = mc.player.containerMenu == mc.player.inventoryMenu;
                                ItemStack itemStack = mc.player.containerMenu.getCarried();
                                if (flag4 && itemStack.isEmpty()) {
                                    mc.getConnection().send(new ServerboundContainerClosePacket(0));
                                }
                            }
                        });
                    }

                    return;
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                } catch (Throwable throwable) {
                }
            } finally {
                finishTask();
                PacketQueue.queueDelayed(() -> {
                    GuiWalk guiWalk = GuiWalk.getInstance();
                    if (guiWalk != null) {
                        guiWalk.clearQueuedClicks();
                    }
                });
            }
        };
        scheduledExecutorService.submit(runnable2);
    }

    public static void scheduleActions(List<Runnable> runnables, Runnable runnable) {
        List<Runnable> runnables2 = List.copyOf(runnables);
        PENDING_TASKS.incrementAndGet();
        EXECUTOR.submit(() -> {
            try {
                try {
                    Thread.sleep(100L);

                    for (Runnable runnable2 : runnables2) {
                        if (!runOnMainThread(() -> executeAction(runnable2))) {
                            return;
                        }
                    }

                    if (ServerManager.isReallyWorld()) {
                        runOnMainThread(() -> {
                            GuiWalk guiWalk = GuiWalk.getInstance();
                            if (guiWalk != null) {
                                guiWalk.clearQueuedClicks();
                            }
                        });
                    }

                    if (ServerManager.isServer("donut")) {
                        runOnMainThread(() -> {
                            GuiWalk guiWalk2 = GuiWalk.getInstance();
                            if (guiWalk2 != null) {
                                sendFakeClick();
                            }
                        });
                    }

                    if (runnable != null) {
                        runOnMainThread(runnable);
                    }

                    Thread.sleep(100L);
                    return;
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                } catch (Throwable throwable) {
                }
            } finally {
                finishTask();
            }
        });
    }

    public static void sendFakeClick() {
        AbstractContainerMenu screenHandler = mc.player.containerMenu;
        ItemStack itemStack = BuiltInRegistries.ITEM.byId(ThreadLocalRandom.current().nextInt(0, 100)).getDefaultInstance();
        HashedStack itemStackHash = HashedStack.create(itemStack, mc.player.connection.decoratedHashOpsGenenerator());
        mc.player
            .connection
            .send(
                new ServerboundContainerClickPacket(screenHandler.containerId, screenHandler.getStateId(), (short)0, (byte)0, ContainerInput.PICKUP_ALL, Int2ObjectMaps.singleton(0, itemStackHash), itemStackHash)
            );
    }

    private static boolean runOnMainThread(Runnable runnable) throws InterruptedException {
        if (mc.player != null && mc.player.connection != null) {
            CountDownLatch countDownLatch = new CountDownLatch(1);
            AtomicBoolean atomicBoolean = new AtomicBoolean(true);
            PacketQueue.queueDelayed(() -> {
                if (!atomicBoolean.compareAndSet(true, false)) {
                    countDownLatch.countDown();
                } else {
                    try {
                        runnable.run();
                    } finally {
                        countDownLatch.countDown();
                    }
                }
            });
            return countDownLatch.await(5L, TimeUnit.SECONDS) ? true : !atomicBoolean.compareAndSet(true, false) && countDownLatch.await(1L, TimeUnit.SECONDS);
        } else {
            return false;
        }
    }

    public static void executeAction(Runnable runnable) {
        executingAction = true;

        try {
            if (ServerManager.isSpookyTime() && ProtocolUtil.isOlderThan("26.2")) {
                InventoryUtil.clickSlot(0, 0, ContainerInput.PICKUP);
            }

            runnable.run();
        } finally {
            executingAction = false;
        }
    }

    private static void finishTask() {
        PENDING_TASKS.decrementAndGet();
    }

    @EventHandler(priority = -500)
    private void onMovementInput(MoveInputEvent moveInputEvent) {
        if (isActive()) {
            moveInputEvent.setCancelled(true);
        }
    }

    @EventHandler
    private void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive() && mc.player != null) {
            GuiWalk guiWalk = GuiWalk.getInstance();
            if (guiWalk != null && guiWalk.shouldDelayPacket(packetEvent.getPacket())) {
                packetEvent.cancel();
            }
        }
    }
}

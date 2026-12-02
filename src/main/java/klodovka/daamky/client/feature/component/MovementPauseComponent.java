package klodovka.daamky.client.feature.component;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import klodovka.daamky.client.util.Glfw;
import klodovka.daamky.api.mixin.accessor.KeyBindingAccessor;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.event.impl.PlayerTickEvent;
import klodovka.daamky.client.feature.FeatureComponent;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.util.TickQueue;
import klodovka.daamky.client.util.player.MovementSimulator;

public final class MovementPauseComponent extends FeatureComponent {
    private static final TickQueue TASK_QUEUE = new TickQueue();
    private static final Set<Object> PAUSE_HOLDERS = Collections.newSetFromMap(new IdentityHashMap<>());

    public static boolean hasPendingTasks() {
        return TASK_QUEUE.isEmpty();
    }

    public static boolean isPaused() {
        return !PAUSE_HOLDERS.isEmpty();
    }

    public static void clearPause() {
        PAUSE_HOLDERS.clear();
    }

    public static void setDelay(int i) {
        TASK_QUEUE.delay(i);
    }

    public static void queue(Runnable runnable) {
        if (ServerManager.isHolyWorld()) {
            TASK_QUEUE.then(() -> {
                runnable.run();
                resumeMovement();
            });
        } else {
            if (ServerManager.isSpookyTime()) {
                MovementSimulator movementSimulator = MovementSimulator.simulate(2);
                boolean flag;
                if (!movementSimulator.isOnGround()) {
                    flag = !movementSimulator.isTouchingWater();
                } else {
                    flag = false;
                }

                if (flag) {
                    TASK_QUEUE.then(MovementPauseComponent::pauseMovement).then(runnable).then(MovementPauseComponent::resumeMovement);
                    return;
                }
            }

            TASK_QUEUE.then(MovementPauseComponent::pauseMovement).then(() -> {
                runnable.run();
                resumeMovement();
            });
        }
    }

    public static void pause(Object object) {
        PAUSE_HOLDERS.add(object);
        Iterator iterator2 = getMovementKeys().iterator();

        while (iterator2.hasNext()) {
            ((KeyMapping)iterator2.next()).setDown(false);
        }
    }

    public static void resume(Object object) {
        PAUSE_HOLDERS.remove(object);
        if (PAUSE_HOLDERS.isEmpty()) {
            for (KeyMapping keyBinding : getMovementKeys()) {
                keyBinding.setDown(isPhysicallyPressed(keyBinding));
            }
        }
    }

    public static void closeAndResume(Object object) {
        if (mc.player != null) {
            mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.containerMenu.containerId));
        }

        resume(object);
    }

    private static boolean isPhysicallyPressed(KeyMapping keyBinding) {
        if (keyBinding.isUnbound()) {
            return false;
        }

        Key key = ((KeyBindingAccessor)keyBinding).daamky$getBoundKey();
        switch (key.getType()) {
            case KEYBOARD:
                return InputConstants.isKeyDown(key.getValue());
            case MOUSE:
                if (Glfw.glfwGetMouseButton(mc.getWindow().handle(), key.getValue() - 1) == 1) {
                    return true;
                }

                return false;
            default:
                return false;
        }
    }

    @EventHandler(priority = -250)
    public void onUpdate(PlayerTickEvent playerTickEvent) {
        TASK_QUEUE.tick();
        TASK_QUEUE.resetIfEmpty();
    }

    @EventHandler(priority = -500)
    public void onMovementInput(MoveInputEvent moveInputEvent) {
        if (!PAUSE_HOLDERS.isEmpty()) {
            moveInputEvent.setCancelled(true);
        }
    }

    private static void pauseMovement() {
        pause(TASK_QUEUE);
    }

    private static void resumeMovement() {
        closeAndResume(TASK_QUEUE);
    }

    private static List<KeyMapping> getMovementKeys() {
        boolean flag = mc.options.toggleSprint().get();
        return flag
            ? List.of(mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump)
            : List.of(mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump, mc.options.keySprint);
    }
}

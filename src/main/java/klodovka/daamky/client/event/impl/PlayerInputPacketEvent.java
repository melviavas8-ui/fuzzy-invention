package klodovka.daamky.client.event.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.entity.player.Input;
import klodovka.daamky.client.event.CancellableEvent;

public final class PlayerInputPacketEvent extends CancellableEvent {
    private Input input;
    private final List<Packet<?>> extraPackets = new ArrayList<>();
    private final List<Runnable> callbacks = new ArrayList<>();

    public PlayerInputPacketEvent(Input playerInput) {
        this.input = playerInput;
    }

    public void addPacket(Packet<?> packet) {
        if (packet != null) {
            this.extraPackets.add(packet);
        }
    }

    public void addInputPacket(Input playerInput) {
        if (playerInput != null) {
            this.extraPackets.add(new ServerboundPlayerInputPacket(playerInput));
        }
    }

    public void addCallback(Runnable runnable) {
        if (runnable != null) {
            this.callbacks.add(runnable);
        }
    }

    public List<Packet<?>> getExtraPackets() {
        return Collections.unmodifiableList(this.extraPackets);
    }

    public List<Runnable> getCallbacks() {
        return Collections.unmodifiableList(this.callbacks);
    }

    public void setJump(boolean flag) {
        this.input = new Input(
            this.input.forward(), this.input.backward(), this.input.left(), this.input.right(), flag, this.input.shift(), this.input.sprint()
        );
    }

    public void setSneak(boolean flag) {
        this.input = new Input(
            this.input.forward(), this.input.backward(), this.input.left(), this.input.right(), this.input.jump(), flag, this.input.sprint()
        );
    }

    public void setSprint(boolean flag) {
        this.input = new Input(
            this.input.forward(), this.input.backward(), this.input.left(), this.input.right(), this.input.jump(), this.input.shift(), flag
        );
    }

    public Input getInput() {
        return this.input;
    }

    public void setInput(Input playerInput) {
        this.input = playerInput;
    }
}

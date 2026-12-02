package klodovka.daamky.client.event.impl;

import net.minecraft.world.InteractionHand;
import klodovka.daamky.client.event.CancellableEvent;

public final class UseItemEvent extends CancellableEvent {
    private final UseItemEvent.Stage stage;
    private final InteractionHand hand;

    public UseItemEvent(UseItemEvent.Stage stage2) {
        this(stage2, null);
    }

    public UseItemEvent(UseItemEvent.Stage stage2, InteractionHand hand2) {
        this.stage = stage2;
        this.hand = hand2;
    }

    public UseItemEvent.Stage getStage() {
        return this.stage;
    }

    public InteractionHand getHand() {
        return this.hand;
    }

    public enum Stage {
        START,
        PRE,
        POST,
        ON;
    }
}

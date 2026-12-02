package klodovka.daamky.client.event.impl;

import klodovka.daamky.client.event.Event;

public final class PreRotationEvent extends Event {
    private static final PreRotationEvent INSTANCE = new PreRotationEvent();

    public static PreRotationEvent getInstance() {
        return INSTANCE;
    }
}

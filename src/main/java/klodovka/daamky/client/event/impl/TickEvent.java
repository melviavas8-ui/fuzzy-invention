package klodovka.daamky.client.event.impl;

import klodovka.daamky.client.event.Event;

public final class TickEvent extends Event {
    private static final TickEvent INSTANCE = new TickEvent();

    public static TickEvent getInstance() {
        return INSTANCE;
    }
}

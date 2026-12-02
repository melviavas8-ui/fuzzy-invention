package klodovka.daamky.client.event.impl;

import klodovka.daamky.client.event.Event;

public final class PostMotionEvent extends Event {
    private static final PostMotionEvent INSTANCE = new PostMotionEvent();

    public static PostMotionEvent getInstance() {
        return INSTANCE;
    }
}

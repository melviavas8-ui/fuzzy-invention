package klodovka.daamky.client.event.impl;

import klodovka.daamky.client.event.Event;

public class GameJoinEvent extends Event {
    private static final GameJoinEvent INSTANCE = new GameJoinEvent();

    public static GameJoinEvent getInstance() {
        return INSTANCE;
    }
}

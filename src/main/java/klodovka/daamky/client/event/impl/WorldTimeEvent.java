package klodovka.daamky.client.event.impl;

import net.minecraft.world.level.Level;
import klodovka.daamky.client.event.Event;

public final class WorldTimeEvent extends Event {
    private Level world;
    private long time;

    public Level getWorld() {
        return this.world;
    }

    public long getTime() {
        return this.time;
    }

    public void setWorld(Level world2) {
        this.world = world2;
    }

    public void setTime(long l) {
        this.time = l;
    }

    public WorldTimeEvent(Level world2, long l) {
        this.world = world2;
        this.time = l;
    }
}

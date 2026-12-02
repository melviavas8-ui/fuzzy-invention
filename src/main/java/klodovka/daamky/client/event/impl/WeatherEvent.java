package klodovka.daamky.client.event.impl;

import net.minecraft.world.level.Level;
import klodovka.daamky.client.event.Event;

public final class WeatherEvent extends Event {
    private Level world;
    private WeatherEvent.Type type;
    private float gradient;

    public Level getWorld() {
        return this.world;
    }

    public WeatherEvent.Type getType() {
        return this.type;
    }

    public float getGradient() {
        return this.gradient;
    }

    public void setWorld(Level world2) {
        this.world = world2;
    }

    public void setType(WeatherEvent.Type type2) {
        this.type = type2;
    }

    public void setGradient(float f) {
        this.gradient = f;
    }

    public WeatherEvent(Level world2, WeatherEvent.Type type2, float f) {
        this.world = world2;
        this.type = type2;
        this.gradient = f;
    }

    public enum Type {
        RAIN,
        THUNDER;
    }
}

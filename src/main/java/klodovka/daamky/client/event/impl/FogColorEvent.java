package klodovka.daamky.client.event.impl;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import klodovka.daamky.client.event.Event;

public final class FogColorEvent extends Event {
    private ClientLevel world;
    private Camera camera;
    private int viewDistance;
    private float skyDarkness;
    private int color;

    public ClientLevel getWorld() {
        return this.world;
    }

    public Camera getCamera() {
        return this.camera;
    }

    public int getViewDistance() {
        return this.viewDistance;
    }

    public float getSkyDarkness() {
        return this.skyDarkness;
    }

    public int getColor() {
        return this.color;
    }

    public void setWorld(ClientLevel clientWorld) {
        this.world = clientWorld;
    }

    public void setCamera(Camera camera2) {
        this.camera = camera2;
    }

    public void setViewDistance(int i) {
        this.viewDistance = i;
    }

    public void setSkyDarkness(float f) {
        this.skyDarkness = f;
    }

    public void setColor(int i) {
        this.color = i;
    }

    public FogColorEvent(ClientLevel clientWorld, Camera camera2, int i, float f, int i2) {
        this.world = clientWorld;
        this.camera = camera2;
        this.viewDistance = i;
        this.skyDarkness = f;
        this.color = i2;
    }
}

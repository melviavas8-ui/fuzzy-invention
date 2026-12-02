package klodovka.daamky.client.event.impl;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import klodovka.daamky.client.event.CancellableEvent;

public final class AttackEntityEvent extends CancellableEvent {
    private final Player player;
    private final Entity target;
    private final AttackEntityEvent.Stage stage;
    private int weaponSlot = -1;

    public Player getPlayer() {
        return this.player;
    }

    public Entity getTarget() {
        return this.target;
    }

    public AttackEntityEvent.Stage getStage() {
        return this.stage;
    }

    public int getWeaponSlot() {
        return this.weaponSlot;
    }

    public AttackEntityEvent(Player playerEntity, Entity entity, AttackEntityEvent.Stage stage2) {
        this.player = playerEntity;
        this.target = entity;
        this.stage = stage2;
    }

    public void setWeaponSlot(int i) {
        this.weaponSlot = i;
    }

    public enum Stage {
        PRE,
        POST;
    }
}

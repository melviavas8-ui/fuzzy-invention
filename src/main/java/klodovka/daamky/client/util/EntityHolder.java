package klodovka.daamky.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public class EntityHolder {
    public Entity entity;
    private final Minecraft client = Minecraft.getInstance();

    public EntityHolder(Entity entity2) {
        this.entity = entity2;
    }

    public void update() {
    }
}

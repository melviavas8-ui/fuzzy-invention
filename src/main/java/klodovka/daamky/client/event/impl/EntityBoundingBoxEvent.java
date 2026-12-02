package klodovka.daamky.client.event.impl;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import klodovka.daamky.client.event.CancellableEvent;

public final class EntityBoundingBoxEvent extends CancellableEvent {
    private static final EntityBoundingBoxEvent INSTANCE = new EntityBoundingBoxEvent();
    private AABB box;
    private Entity entity;

    private EntityBoundingBoxEvent() {
    }

    public static AABB fire(AABB box2, Entity entity2) {
        EntityBoundingBoxEvent entityBoundingBoxEvent = INSTANCE;
        AABB box3 = entityBoundingBoxEvent.box;
        Entity entity3 = entityBoundingBoxEvent.entity;
        boolean flag = entityBoundingBoxEvent.isCancelled();
        entityBoundingBoxEvent.box = box2;
        entityBoundingBoxEvent.entity = entity2;
        entityBoundingBoxEvent.post();
        AABB box4 = entityBoundingBoxEvent.box != null ? entityBoundingBoxEvent.box : box2;
        if (entityBoundingBoxEvent.isCancelled()) {
            box4 = shrinkToCenter(box4);
        }

        entityBoundingBoxEvent.box = box3;
        entityBoundingBoxEvent.entity = entity3;
        entityBoundingBoxEvent.setCancelled(flag);
        return box4;
    }

    private static AABB shrinkToCenter(AABB box2) {
        double d = (box2.minX + box2.maxX) * 0.5;
        double d2 = (box2.minY + box2.maxY) * 0.5;
        double d3 = (box2.minZ + box2.maxZ) * 0.5;
        return new AABB(d - 0.001, d2 - 0.001, d3 - 0.001, d + 0.001, d2 + 0.001, d3 + 0.001);
    }

    public AABB getBox() {
        return this.box;
    }

    public void setBox(AABB box2) {
        this.box = box2;
    }

    public Entity getEntity() {
        return this.entity;
    }
}

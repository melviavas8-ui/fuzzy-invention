package klodovka.daamky.client.render;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import klodovka.daamky.api.mixin.accessor.EntityAccessor;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

public final class EntityStateCache {
    private static final Map<Integer, Entity> ENTITIES = new ConcurrentHashMap<>();
    private static Entity currentEntity;
    private static final AtomicInteger NEXT_PREVIEW_ID = new AtomicInteger(-1);

    private EntityStateCache() {
    }

    public static EntityRenderState createRenderState(EntityRenderer entityRenderer, Entity entity) {
        // Client-only GUI entities are not assigned an ID by network spawning.
        if (((EntityAccessor)entity).daamky$getAssignedId() == 0) {
            entity.setId(NEXT_PREVIEW_ID.getAndDecrement());
        }
        track(entity);
        currentEntity = entity;

        try {
            return entityRenderer.createRenderState(entity, 1.0F);
        } finally {
            currentEntity = null;
        }
    }

    public static boolean isCurrent(Entity entity) {
        return entity == currentEntity;
    }

    public static void track(Entity entity) {
        if (entity != null) {
            ENTITIES.put(entity.getId(), entity);
        }
    }

    public static Entity getEntity(int i) {
        return ENTITIES.get(i);
    }
}

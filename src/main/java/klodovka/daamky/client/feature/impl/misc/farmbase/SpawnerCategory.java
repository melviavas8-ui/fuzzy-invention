package klodovka.daamky.client.feature.impl.misc.farmbase;

import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;
import klodovka.daamky.client.render.texture.Icon;

enum SpawnerCategory {
    HOSTILE("hostile", Icon.SKULL),
    PASSIVE("passive", Icon.HEART),
    EMPTY("empty", Icon.CUBE),
    DAMAGER("damager", Icon.BOLT);

    private final String key;
    private final Icon icon;

    static SpawnerCategory fromEntityType(@Nullable EntityType<?> entityType) {
        if (entityType == null) {
            return EMPTY;
        } else {
            return entityType.getCategory().isFriendly() ? PASSIVE : HOSTILE;
        }
    }

    public String getKey() {
        return this.key;
    }

    public Icon getIcon() {
        return this.icon;
    }

    SpawnerCategory(String string, Icon icon2) {
        this.key = string;
        this.icon = icon2;
    }
}

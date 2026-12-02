package klodovka.daamky.client.feature.impl.combat.aura.rotation;

import net.minecraft.world.entity.LivingEntity;
import klodovka.daamky.client.feature.TaskHandler;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.feature.impl.combat.AttackAura;

public final class TestRotation extends TaskHandler {
    public TestRotation(AttackAura attackAura) {
        super(attackAura);
    }

    @Override
    public void update(LivingEntity livingEntity) {
        RotationComponent.rotateHuman(livingEntity, 2, 5);
    }
}

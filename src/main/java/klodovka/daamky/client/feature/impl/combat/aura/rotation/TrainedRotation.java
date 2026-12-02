package klodovka.daamky.client.feature.impl.combat.aura.rotation;

import net.minecraft.world.entity.LivingEntity;
import klodovka.daamky.client.feature.TaskHandler;
import klodovka.daamky.client.feature.impl.combat.AttackAura;
import klodovka.daamky.client.neuro.NeuroAim;

public final class TrainedRotation extends TaskHandler {
    public TrainedRotation(AttackAura attackAura) {
        super(attackAura);
    }

    @Override
    public void update(LivingEntity livingEntity) {
        NeuroAim neuroAim = NeuroAim.INSTANCE;
        float f = (float)this.feature.getAttackRange();
        float[] floats = neuroAim.computeRotation(livingEntity, f);
        this.applyRotation(floats);
    }

    @Override
    public void onStart() {
        cancelRotation();
    }
}

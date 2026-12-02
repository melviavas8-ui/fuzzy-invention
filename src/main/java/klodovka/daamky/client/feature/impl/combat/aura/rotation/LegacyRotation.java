package klodovka.daamky.client.feature.impl.combat.aura.rotation;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;
import org.joml.Vector4f;
import klodovka.daamky.client.feature.TaskHandler;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.feature.impl.combat.AttackAura;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.player.CombatUtil;
import klodovka.daamky.client.util.rotation.SensitivityUtil;

/**
 * Adapter for Daamky 1.1 "Angle" rotations: the old limitAngleChange(current, target) logic
 * runs as a strategy, the result is snapped to mouse sensitivity and sent via RotationComponent.
 */
public final class LegacyRotation extends TaskHandler {
    public record Ctx(AttackAura aura, LivingEntity target, Rotation current, Rotation goal, Vec3 eye) {
        public float yawDelta() { return Mth.wrapDegrees(goal.getYaw() - current.getYaw()); }
        public float pitchDelta() { return goal.getPitch() - current.getPitch(); }
        /** Old StrikeManager.canAttack(config, ticks). */
        public boolean canAttackIn(int ticks) { return ticks <= 0 ? aura.canAttack() : aura.canAttackIn(-50L * ticks); }
    }

    public interface Strategy {
        Rotation step(Ctx ctx);
        default void reset() {}
    }

    private final Strategy strategy;

    public LegacyRotation(AttackAura attackAura, Strategy strategy) {
        super(attackAura);
        this.strategy = strategy;
    }

    @Override
    public void update(LivingEntity target) {
        if (mc.player == null || mc.level == null || target == null) { reset(); return; }
        Vector4f aim = CombatUtil.getRotationsTo(target, (float)this.feature.getAttackRange(), false);
        Vector2f server = this.feature.getServerRotation();
        Rotation current = new Rotation(server.x, server.y);
        Rotation next = this.strategy.step(new Ctx(this.feature, target, current, new Rotation(aim.x, aim.y), mc.player.getEyePosition()));
        if (next == null) next = current;
        float yaw = current.getYaw() + SensitivityUtil.snapDelta(Mth.wrapDegrees(next.getYaw() - current.getYaw()));
        float pitch = current.getPitch() + SensitivityUtil.snapDelta(next.getPitch() - current.getPitch());
        RotationComponent.rotate(new Rotation(Mth.wrapDegrees(yaw), Mth.clamp(pitch, -89.0F, 89.0F)), 360.0F, 360.0F, 30.0F, 18.0F, 1, 6, false);
    }

    @Override
    public void reset() { this.strategy.reset(); }

    public static boolean rayHits(Vec3 eye, AABB box, float yaw, float pitch, double dist) {
        float yawRad = yaw * ((float)Math.PI / 180.0F);
        float pitchRad = pitch * ((float)Math.PI / 180.0F);
        Vec3 look = new Vec3(-Mth.sin(yawRad) * Mth.cos(pitchRad), -Mth.sin(pitchRad), Mth.cos(yawRad) * Mth.cos(pitchRad));
        return box.contains(eye) || box.clip(eye, eye.add(look.scale(dist))).isPresent();
    }
}

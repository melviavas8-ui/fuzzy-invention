package klodovka.daamky.client.feature.impl.combat.aura.rotation;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.client.feature.TaskHandler;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.feature.impl.combat.AttackAura;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.rotation.RotationUtil;
import klodovka.daamky.client.util.rotation.SensitivityUtil;

/** Daamky 1.1 Shard strategy adapted to the 26.3 TaskHandler/RotationComponent API. */
public final class ShardRotation extends TaskHandler {
    private int targetId = Integer.MIN_VALUE;
    private ClientLevel world;
    private float yaw, pitch, phase, aimFactor = 1.0F, yawMomentum, pitchMomentum;
    private boolean reversing, attackPause;

    public ShardRotation(AttackAura attackAura) { super(attackAura); }

    @Override
    public void update(LivingEntity target) {
        if (mc.player == null || mc.level == null || target == null) { reset(); return; }
        Rotation current = new Rotation(mc.player.getYRot(), mc.player.getXRot());
        if (targetId != target.getId() || world != mc.level) resetState(target.getId(), mc.level, current);

        float externalYaw = Math.abs(Mth.wrapDegrees(current.getYaw() - yaw));
        float externalPitch = Math.abs(current.getPitch() - pitch);
        if (externalYaw > 45.0F || externalPitch > 35.0F) {
            yaw = current.getYaw(); pitch = current.getPitch();
            yawMomentum = pitchMomentum = 0.0F;
        }

        AABB box = target.getBoundingBox();
        Vec3 eye = mc.player.getEyePosition();
        float[] desired = RotationUtil.getRotationArray(eye, box.getCenter());
        float yawDelta = Mth.wrapDegrees(desired[0] - yaw);
        float pitchDelta = desired[1] - pitch;

        boolean eyeInside = box.inflate(-0.3).contains(eye) || box.inflate(0.3).contains(eye);
        float desiredAimFactor = eyeInside ? 0.05F : 1.0F;
        aimFactor = Mth.clamp(aimFactor + (desiredAimFactor - aimFactor) * (eyeInside ? 1.0F : 0.01F), 0.05F, 1.0F);

        boolean rayHits = rayHits(new Rotation(yaw, pitch), box, eye);
        boolean attackWindow = mc.player.getAttackStrengthScale(0.5F) >= 0.65F
            || (!mc.player.onGround() && mc.player.getDeltaMovement().y < 0.0 && mc.player.fallDistance > 0.0F);
        if (attackPause && attackWindow) { attackPause = false; reversing = false; phase = 0.0F; }

        float nextYaw = yaw, nextPitch = pitch;
        if (attackPause) {
            phase = Math.min(phase, 0.0F);
        } else if (!rayHits) {
            if (reversing) {
                if (phase >= -0.1F) phase -= Math.abs(yawDelta) > 30.0F ? 0.01F : 0.046F;
                if (phase <= -0.1F) reversing = false;
            } else {
                phase += 0.003F;
                if (phase >= 0.25F) reversing = true;
            }
            float progress = Math.max(phase, 0.0F) * aimFactor;
            nextYaw += yawDelta * Mth.clamp(progress * 1.8F, 0.0F, 1.0F);
            nextPitch += pitchDelta * Mth.clamp(progress * 0.4F, 0.0F, 1.0F);
        }

        if (Math.abs(yawDelta) > 18.0F && Math.abs(phase) > 0.08F) {
            yawMomentum = Math.signum(yawDelta) * Math.min(Math.abs(yawDelta) * 0.06F, 1.2F) * 0.9F;
            pitchMomentum = Math.signum(pitchDelta) * Math.min(Math.abs(pitchDelta) * 0.04F, 0.8F) * 0.9F;
        } else {
            yawMomentum *= 0.65F; pitchMomentum *= 0.65F;
        }

        nextYaw = Mth.wrapDegrees(nextYaw + yawMomentum);
        nextPitch = Mth.clamp(nextPitch + pitchMomentum, -89.0F, 89.0F);
        float snappedYaw = current.getYaw() + SensitivityUtil.snapDelta(Mth.wrapDegrees(nextYaw - current.getYaw()));
        float snappedPitch = current.getPitch() + SensitivityUtil.snapDelta(nextPitch - current.getPitch());
        Rotation result = new Rotation(Mth.wrapDegrees(snappedYaw), Mth.clamp(snappedPitch, -89.0F, 89.0F));
        yaw = result.getYaw(); pitch = result.getPitch();
        RotationComponent.rotate(result, 360.0F, 360.0F, 30.0F, 18.0F, 1, 6, false);
    }

    /** Call only after AttackAura confirms a successful hit. */
    public void onSuccessfulAttack() { attackPause = true; reversing = true; phase = -0.04F; }

    @Override
    public void reset() {
        Rotation current = mc.player == null ? new Rotation() : new Rotation(mc.player.getYRot(), mc.player.getXRot());
        resetState(Integer.MIN_VALUE, mc.level, current);
    }

    private void resetState(int id, ClientLevel level, Rotation current) {
        targetId = id; world = level; yaw = current.getYaw(); pitch = current.getPitch();
        phase = 0.0F; aimFactor = 1.0F; yawMomentum = pitchMomentum = 0.0F;
        reversing = false; attackPause = false;
    }

    private static boolean rayHits(Rotation rotation, AABB box, Vec3 eye) {
        float yawRad = rotation.getYaw() * ((float)Math.PI / 180.0F);
        float pitchRad = rotation.getPitch() * ((float)Math.PI / 180.0F);
        Vec3 direction = new Vec3(-Mth.sin(yawRad) * Mth.cos(pitchRad), -Mth.sin(pitchRad),
            Mth.cos(yawRad) * Mth.cos(pitchRad));
        AABB narrowed = box.inflate(-0.3);
        return narrowed.contains(eye) || narrowed.clip(eye, eye.add(direction.scale(1950.0))).isPresent();
    }
}

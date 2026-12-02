package klodovka.daamky.client.feature.impl.combat.aura.rotation;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult.Type;
import klodovka.daamky.api.mixin.client.MinecraftClientAccessor;
import klodovka.daamky.client.feature.impl.combat.AttackAura;
import klodovka.daamky.client.feature.impl.combat.aura.AttackTimer;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.util.IMinecraft;
import klodovka.daamky.client.util.player.CombatUtil;
import klodovka.daamky.client.util.player.RaycastUtil;

public final class SnapAttackHelper implements IMinecraft {
    private final AttackAura aura;
    private int activeTicks;
    private int idleTicks;
    private boolean checkLookToggle;
    private int activeBudget = -1;
    private int usedTicks;

    public SnapAttackHelper(AttackAura attackAura) {
        this.aura = attackAura;
    }

    public void tryAttack(LivingEntity livingEntity) {
        this.activeTicks++;
        if (livingEntity != null && this.aura.getHitRandom().getValue()) {
            boolean flag;
            label63: {
                boolean flag2;
                if (this.activeTicks >= 2) {
                    if (this.activeTicks != 4) {
                        flag = CombatUtil.randomBoolean();
                        break label63;
                    }

                    flag2 = true;
                } else {
                    flag2 = false;
                }

                flag = flag2;
            }

            boolean flag3 = this.idleTicks >= 33 && (getEffectiveHealth(livingEntity) > 6.0F || this.idleTicks > 43);
            if ((!this.checkLookToggle || !RaycastUtil.isLookingAtSafe(livingEntity, mc.player.getYRot(), mc.player.getXRot(), 3.0, false)) && flag && flag3) {
                boolean flag4 = mc.hitResult != null && mc.hitResult.getType() == Type.ENTITY;
                ((MinecraftClientAccessor)mc).daamky$invokeDoAttack();
                if (flag4) {
                    AttackTimer.onAttack();
                }

                if (CombatUtil.randomBoolean()) {
                    if (!this.checkLookToggle) {
                        this.checkLookToggle = true;
                        this.idleTicks = (int)CombatUtil.randomLerp(-10.0F, 10.0F);
                        return;
                    }

                    this.checkLookToggle = false;
                }

                this.idleTicks = (int)CombatUtil.randomLerp(-10.0F, 10.0F);
                return;
            }
        }
    }

    public void onStop() {
        this.activeTicks = 0;
        this.idleTicks++;
        this.activeBudget = -1;
    }

    public boolean isActive() {
        if (this.aura.getHitRandom().getValue() && mc.player.onGround() && this.aura.isTargetReachable()) {
            if (this.activeBudget < 0) {
                this.activeBudget = CombatUtil.randomFloat() < 0.2F ? 1 : 0;
                this.usedTicks = 0;
            }

            if (this.usedTicks >= this.activeBudget) {
                return false;
            }

            this.usedTicks++;
            return true;
        } else {
            return false;
        }
    }

    public void reset() {
        this.activeBudget = -1;
    }

    private static float getEffectiveHealth(LivingEntity livingEntity) {
        float f = livingEntity.getHealth() + livingEntity.getAbsorptionAmount();
        return livingEntity instanceof Player ? ServerManager.getScoreboardHealth((Player)livingEntity, f) : f;
    }
}

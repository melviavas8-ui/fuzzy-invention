package klodovka.daamky.client.feature.impl.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.HudPostRenderEvent;
import klodovka.daamky.client.event.impl.Render3DEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.TargetComponent;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.GroupSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.RangeSetting;
import klodovka.daamky.client.setting.curve.CurvePreset;
import klodovka.daamky.client.setting.curve.CurveSetting;
import klodovka.daamky.client.util.math.StopWatch;
import klodovka.daamky.client.util.player.CombatUtil;
import klodovka.daamky.client.util.player.RaycastUtil;
import klodovka.daamky.client.util.rotation.SensitivityUtil;

@FeatureInfo(
    name = "AimAssist",
    description = "feature.impl.combat.aimassist",
    displayName = "feature.impl.combat.aimassist",
    category = Category.COMBAT,
    subcategory = Subcategory.AURA
)
public final class AimAssist extends Feature {
    private final ModeSetting mode = new ModeSetting("aimassist.mode", new String[]{"normal", "adaptive"}).setValue("normal");
    private final MultiSetting targets = new MultiSetting(
        "aimassist.targets",
        BooleanSetting.of("players", true),
        BooleanSetting.of("invisible", true),
        BooleanSetting.of("naked", true),
        BooleanSetting.of("teammates", false),
        BooleanSetting.of("animals", false),
        BooleanSetting.of("mobs", false)
    );
    private final ModeSetting sortMode = new ModeSetting("aimassist.sortMode", new String[]{"adaptive", "distance", "health", "aim"}).setValue("aim");
    private final NumberSetting adaptiveStrength = new NumberSetting("aimassist.adaptiveStrength", 4.0F, 1.0F, 10.0F, 0.5F)
        .setVisibleWhen(() -> this.mode.is("adaptive"));
    private final NumberSetting range = new NumberSetting("aimassist.range", 4.0F, 2.0F, 6.0F, 0.1F);
    private final NumberSetting fov = new NumberSetting("aimassist.fov", 90.0F, 10.0F, 180.0F, 1.0F);
    private final RangeSetting speed = new RangeSetting("aimassist.speed", 0.8F, 1.2F, 0.1F, 3.0F, 0.05F);
    private final CurveSetting curveYaw = new CurveSetting("aimassist.curveYaw", CurvePreset.MAGNET.createCurve());
    private final CurveSetting curvePitch = new CurveSetting("aimassist.curvePitch", CurvePreset.MAGNET.createCurve())
        .setVisibleWhen(() -> this.pitchAssist.getValue());
    private final GroupSetting arc = new GroupSetting("aimassist.arc", true);
    private final CurveSetting arcCurve = new CurveSetting(this.arc, "aimassist.arcCurve", CurvePreset.BELL.createCurve());
    private final NumberSetting arcHeight = new NumberSetting(this.arc, "aimassist.arcHeight", 1.5F, 0.0F, 4.0F, 0.1F);
    private final NumberSetting arcLength = new NumberSetting(this.arc, "aimassist.arcLength", 40.0F, 10.0F, 120.0F, 1.0F);
    private final BooleanSetting throughWalls = new BooleanSetting("aimassist.throughWalls", true);
    private final BooleanSetting pitchAssist = new BooleanSetting("aimassist.pitchAssist", true);
    private final Random random = new Random();
    private final StopWatch frameTimer = new StopWatch();
    private LivingEntity target;
    private LivingEntity lastTarget;
    private float arcProgress;
    private float arcDirection = 1.0F;
    private float lastYaw;
    private float lastPitch;
    private float arcSign;
    private float lastArcOffset;

    public static AimAssist getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager == null ? null : featureManager.getFeature(AimAssist.class);
    }

    @Override
    public void onEnable() {
        this.target = null;
        this.lastTarget = null;
        this.lastYaw = 0.0F;
        this.lastPitch = 0.0F;
        super.onEnable();
    }

    @EventHandler
    public void onHudPostRender(HudPostRenderEvent hudPostRenderEvent) {
        this.updateTarget();
    }

    @EventHandler
    public void onRender3D(Render3DEvent render3DEvent) {
        LivingEntity livingEntity = this.target;
        if (mc.player != null && mc.level != null && livingEntity != null && livingEntity.isAlive()) {
            float f = Math.min((float)this.frameTimer.getElapsed() / 1000.0F, 0.1F);
            this.frameTimer.reset();
            float f2 = mc.player.getYRot();
            float f3 = mc.player.getXRot();
            Vec3 vec3d = mc.player.getEyePosition();
            Vec3 vec3d2 = RaycastUtil.getDirection(f2, f3);
            float f4 = this.range.getValue();
            AABB box = livingEntity.getBoundingBox();
            if (box.clip(vec3d, vec3d.add(vec3d2.scale(f4))).isPresent()) {
                this.resetArc();
                this.lastYaw = f2;
                this.lastPitch = f3;
            } else {
                Vec3 vec3d3 = vec3d.add(vec3d2.scale(Math.max(mc.player.distanceTo(livingEntity), 1.0F)));
                Vec3 vec3d4 = CombatUtil.clampToBox(vec3d3, box);
                Vec3 vec3d5 = vec3d4.subtract(vec3d);
                float f5 = (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(vec3d5.z, vec3d5.x)) - 90.0);
                float f6 = (float)(-Math.toDegrees(Math.atan2(vec3d5.y, Math.sqrt(vec3d5.x * vec3d5.x + vec3d5.z * vec3d5.z))));
                float f7 = Mth.wrapDegrees(f5 - f2);
                float f8 = f6 - f3;
                float f9 = Mth.wrapDegrees(f2 - this.lastYaw);
                float f10 = f3 - this.lastPitch;
                float f11 = Math.max(this.fov.getValue(), 1.0F);
                if (Math.hypot(f7, f8) > f11) {
                    this.resetArc();
                    this.lastYaw = f2;
                    this.lastPitch = f3;
                } else {
                    float f12 = this.randomSpeed();
                    float f13 = f * 60.0F;
                    float f14 = clamp01(this.curveYaw.getValue().evaluate(clamp01(Math.abs(f7) / f11)) * f12 * f13);
                    if (this.mode.is("adaptive")) {
                        float f15 = Math.abs(f9);
                        if (Math.signum(f9) != Math.signum(f7)) {
                            f14 = 0.0F;
                        } else {
                            f14 *= Math.min(f15 / this.adaptiveStrength.getValue(), 1.0F);
                        }
                    }

                    float f16 = f7 * f14;
                    float f17 = 0.0F;
                    if (this.pitchAssist.getValue()) {
                        float f18 = clamp01(this.curvePitch.getValue().evaluate(clamp01(Math.abs(f8) / f11)) * f12 * f13);
                        if (this.mode.is("adaptive")) {
                            float f19 = Math.abs(f10);
                            if (Math.signum(f10) != Math.signum(f8)) {
                                f18 = 0.0F;
                            } else {
                                f18 *= Math.min(f19 / this.adaptiveStrength.getValue(), 1.0F);
                            }
                        }

                        f17 = f8 * f18;
                    }

                    if (this.arc.isEnabled()) {
                        float f20 = Math.signum(f16);
                        if (f20 != 0.0F && f20 != this.arcSign) {
                            this.arcProgress = 0.0F;
                            this.lastArcOffset = 0.0F;
                            this.arcDirection = this.random.nextBoolean() ? 1.0F : -1.0F;
                            this.arcSign = f20;
                        }

                        this.arcProgress = this.arcProgress + Math.abs(f16);
                        float f21 = this.arcProgress / this.arcLength.getValue() % 1.0F;
                        float f22 = this.arcHeight.getValue() * this.arcDirection * clamp01(this.arcCurve.getValue().evaluate(f21));
                        f17 += f22 - this.lastArcOffset;
                        this.lastArcOffset = f22;
                    }

                    float f23 = SensitivityUtil.snapDelta(f2 + f16 + CombatUtil.randomFloat(-0.02F, 0.02F));
                    float f24 = SensitivityUtil.snapDelta(f3 + f17 + CombatUtil.randomFloat(-0.02F, 0.02F));
                    mc.player.setYRot(f23);
                    mc.player.setXRot(Mth.clamp(f24, -89.0F, 89.0F));
                    this.lastYaw = mc.player.getYRot();
                    this.lastPitch = mc.player.getXRot();
                }
            }
        } else {
            this.frameTimer.reset();
            if (mc.player != null) {
                this.lastYaw = mc.player.getYRot();
                this.lastPitch = mc.player.getXRot();
            }
        }
    }

    private void resetArc() {
        this.arcProgress = 0.0F;
        this.lastArcOffset = 0.0F;
        this.arcSign = 0.0F;
    }

    private float randomSpeed() {
        float[] floats = this.speed.getValue();
        return floats[0] + this.random.nextFloat() * (floats[1] - floats[0]);
    }

    private void updateTarget() {
        if (mc.player != null && mc.level != null) {
            double d = this.range.getValue().floatValue();
            boolean flag = this.throughWalls.getValue();
            if (this.isTargetInCrosshair(d, flag)) {
                this.lastTarget = this.target;
            } else {
                if (this.isValidTarget(this.lastTarget, d, flag)) {
                    this.target = this.lastTarget;
                } else {
                    this.target = this.findTarget(d, flag);
                }

                if (this.target != null) {
                    this.lastTarget = this.target;
                }
            }
        } else {
            this.target = null;
        }
    }

    private LivingEntity findTarget(double d, boolean flag) {
        ArrayList arrayList = new ArrayList();

        for (LivingEntity livingEntity : TargetComponent.LIVING_ENTITIES) {
            if (TargetComponent.isValidTarget(livingEntity, this.targets, flag) && CombatUtil.getDistance(livingEntity) <= d) {
                arrayList.add(livingEntity);
            }
        }

        if (arrayList.isEmpty()) {
            return null;
        }

        arrayList.sort(this.getComparator());
        return (LivingEntity)arrayList.get(0);
    }

    private Comparator<LivingEntity> getComparator() {
        if (this.sortMode.is("distance")) {
            return Comparator.<LivingEntity>comparingDouble(livingEntity -> CombatUtil.getDistance(livingEntity)).thenComparingDouble(this::effectiveHealth);
        } else if (this.sortMode.is("health")) {
            return Comparator.<LivingEntity>comparingDouble(livingEntity2 -> this.effectiveHealth(livingEntity2))
                .thenComparingDouble(livingEntity3 -> CombatUtil.getDistance(livingEntity3));
        } else {
            return this.sortMode.is("adaptive")
                ? Comparator.<LivingEntity>comparingDouble(livingEntity4 -> -livingEntity4.getArmorValue())
                    .thenComparingDouble(livingEntity5 -> CombatUtil.getCenterRotationDistance(livingEntity5))
                    .thenComparingDouble(livingEntity6 -> CombatUtil.getDistance(livingEntity6))
                    .thenComparingDouble(this::effectiveHealth)
                : Comparator.<LivingEntity>comparingDouble(livingEntity7 -> CombatUtil.getCenterRotationDistance(livingEntity7))
                    .thenComparingDouble(livingEntity8 -> CombatUtil.getDistance(livingEntity8));
        }
    }

    private double effectiveHealth(LivingEntity livingEntity) {
        return livingEntity.getHealth() + livingEntity.getAbsorptionAmount();
    }

    private boolean isValidTarget(LivingEntity livingEntity, double d, boolean flag) {
        return livingEntity != null && livingEntity.isAlive() && CombatUtil.getDistance(livingEntity) <= d && TargetComponent.isValidTarget(livingEntity, this.targets, flag);
    }

    private boolean isTargetInCrosshair(double d, boolean flag) {
        return this.target == null
            ? false
            : this.target.isAlive() && CombatUtil.getRayDistance(this.target) <= d && TargetComponent.isValidTarget(this.target, this.targets, flag);
    }

    private static float clamp01(float f) {
        if (f < 0.0F) {
            return 0.0F;
        } else {
            return f > 1.0F ? 1.0F : f;
        }
    }

    public ModeSetting getMode() {
        return this.mode;
    }

    public MultiSetting getTargets() {
        return this.targets;
    }

    public ModeSetting getSortMode() {
        return this.sortMode;
    }

    public NumberSetting getAdaptiveStrength() {
        return this.adaptiveStrength;
    }

    public NumberSetting getRange() {
        return this.range;
    }

    public NumberSetting getFov() {
        return this.fov;
    }

    public RangeSetting getSpeed() {
        return this.speed;
    }

    public CurveSetting getCurveYaw() {
        return this.curveYaw;
    }

    public CurveSetting getCurvePitch() {
        return this.curvePitch;
    }

    public GroupSetting getArc() {
        return this.arc;
    }

    public CurveSetting getArcCurve() {
        return this.arcCurve;
    }

    public NumberSetting getArcHeight() {
        return this.arcHeight;
    }

    public NumberSetting getArcLength() {
        return this.arcLength;
    }

    public BooleanSetting getThroughWalls() {
        return this.throughWalls;
    }

    public BooleanSetting getPitchAssist() {
        return this.pitchAssist;
    }

    public Random getRandom() {
        return this.random;
    }

    public StopWatch getFrameTimer() {
        return this.frameTimer;
    }

    public LivingEntity getTarget() {
        return this.target;
    }

    public LivingEntity getLastTarget() {
        return this.lastTarget;
    }

    public float getArcProgress() {
        return this.arcProgress;
    }

    public float getArcDirection() {
        return this.arcDirection;
    }

    public float getLastYaw() {
        return this.lastYaw;
    }

    public float getLastPitch() {
        return this.lastPitch;
    }

    public float getArcSign() {
        return this.arcSign;
    }

    public float getLastArcOffset() {
        return this.lastArcOffset;
    }
}

package klodovka.daamky.client.feature.impl.combat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector4f;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.AttackEntityEvent;
import klodovka.daamky.client.event.impl.TargetingMarginEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.Unit;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.player.CombatUtil;

@FeatureInfo(
    name = "Hitbox",
    description = "feature.impl.combat.hitbox",
    displayName = "feature.impl.combat.hitbox",
    category = Category.COMBAT,
    subcategory = Subcategory.COMBAT_TWEAKS
)
public final class Hitbox extends Feature {
    private final MultiSetting targets = new MultiSetting("hitbox.targets", BooleanSetting.of("players", true), BooleanSetting.of("mobs", true));
    private final NumberSetting players = new NumberSetting("hitbox.players", 0.3F, 0.0F, 2.0F, 0.05F, Unit.EMPTY).setVisibleWhen(() -> this.targets.has("players"));
    private final NumberSetting mobs = new NumberSetting("hitbox.mobs", 0.3F, 0.0F, 2.0F, 0.05F, Unit.EMPTY).setVisibleWhen(() -> this.targets.has("mobs"));
    private final ModeSetting bypass = new ModeSetting("hitbox.bypass", new String[]{"none", "snap"}).setValue("none");

    public static Hitbox getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager == null ? null : featureManager.getFeature(Hitbox.class);
    }

    @EventHandler
    public void onTargetingMargin(TargetingMarginEvent targetingMarginEvent) {
        if (targetingMarginEvent.getEntity() instanceof LivingEntity livingEntity) {
            targetingMarginEvent.setMargin(targetingMarginEvent.getMargin() + this.getExpansion(livingEntity));
        }
    }

    @EventHandler
    public void onAttack(AttackEntityEvent attackEntityEvent) {
        if (!this.bypass.isNot("snap") && attackEntityEvent.getStage() == AttackEntityEvent.Stage.PRE && mc.player != null) {
            if (attackEntityEvent.getTarget() instanceof LivingEntity livingEntity && !(this.getExpansion(livingEntity) <= 0.0F)) {
                Vector4f vector4f = CombatUtil.getRotationsTo(livingEntity, 3.0F, true);
                RotationComponent.rotateTo(new Rotation(vector4f.x, vector4f.y), 180.0F, 180.0F, 0, 3);
            }
        }
    }

    private float getExpansion(LivingEntity livingEntity) {
        if (livingEntity == mc.player) {
            return 0.0F;
        }

        if (livingEntity instanceof Player playerEntity) {
            if (Daamky.getInstance().getFriendManager() != null && Daamky.getInstance().getFriendManager().isFriend(playerEntity.getGameProfile().name())) {
                return 0.0F;
            }

            if (this.targets.has("players")) {
                return this.players.getValue();
            }
        } else if (livingEntity instanceof Mob && this.targets.has("mobs")) {
            return this.mobs.getValue();
        }

        return 0.0F;
    }
}

package klodovka.daamky.client.feature.impl.movement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.util.network.PacketSender;
import klodovka.daamky.client.util.player.MoveUtil;

@FeatureInfo(
    name = "NoWeb",
    description = "feature.impl.movement.noweb",
    displayName = "feature.impl.movement.noweb",
    category = Category.MOVEMENT,
    subcategory = Subcategory.MOVEMENT_TERRAIN
)
public final class NoWeb extends Feature {
    private final ModeSetting mode = new ModeSetting("noweb.mode", new String[]{"none", "Grim", "Matrix", "ReallyWorld"});
    private final BooleanSetting normalizedMotion = new BooleanSetting("noweb.normalizedMotion", false)
        .setVisibleWhen(() -> !this.mode.is("Grim") && !this.mode.is("Matrix") ? false : true);

    public static NoWeb getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(NoWeb.class);
    }

    public static boolean shouldApplyWebSlowdown() {
        NoWeb noWeb = getInstance();
        return ServerManager.isInCobweb() && (noWeb == null || !noWeb.isIgnoringWeb());
    }

    public boolean isIgnoringWeb() {
        return this.isEnabled() && (this.mode.is("none") || this.mode.is("ReallyWorld"));
    }

    public void breakWeb(BlockPos blockPos) {
        if (this.isEnabled() && this.mode.is("ReallyWorld") && mc.player != null && mc.gameMode != null) {
            BlockPos blockPos2 = blockPos.immutable();
            PacketSender.sendSequenced(i -> new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, blockPos2, Direction.UP, i));
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (mc.player != null && MoveUtil.isInCobwebMultiplier()) {
            boolean flag = mc.options.keyJump.isDown();
            boolean flag2 = mc.options.keyShift.isDown();
            if (this.mode.is("Grim")) {
                double[] doubles = MoveUtil.getMotionForInput(0.64);
                mc.player.push(doubles[0], 0.0, doubles[1]);
                Vec3 vec3d = mc.player.getDeltaMovement();
                double d = this.normalizedMotion.getValue() ? vec3d.y : (flag ? 1.2 : (flag2 ? -2.0 : 0.0));
                mc.player.setDeltaMovement(vec3d.x, d, vec3d.z);
            } else {
                if (this.mode.is("Matrix")) {
                    double[] doubles2 = MoveUtil.getMotionForInput(flag2 ? 0.32 : 0.42);
                    mc.player.push(doubles2[0], 0.0, doubles2[1]);
                    Vec3 vec3d2 = mc.player.getDeltaMovement();
                    double d2 = this.normalizedMotion.getValue() ? vec3d2.y : (flag ? 1.2 : (flag2 ? -1.2 : 0.0));
                    mc.player.setDeltaMovement(vec3d2.x, d2, vec3d2.z);
                }
            }
        }
    }
}

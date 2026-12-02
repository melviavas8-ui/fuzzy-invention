package klodovka.daamky.client.feature.impl.movement;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.PositionAndRotation;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.util.network.PacketSender;

@FeatureInfo(
    name = "BedrockClip",
    description = "feature.impl.movement.bedrockclip",
    displayName = "feature.impl.movement.bedrockclip",
    category = Category.MOVEMENT,
    subcategory = Subcategory.MOVEMENT_TERRAIN
)
public final class BedrockClip extends Feature {
    public static boolean active;
    private Entity target;

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        boolean flag = ServerManager.isNullWorld();
        Entity entity = this.target;
        if (!flag) {
            boolean flag2;
            if (entity != null) {
                Vec3 vec3d = entity.getDeltaMovement();
                Vec3 vec3d2 = Vec3.ZERO;
                flag2 = !vec3d.equals(vec3d2);
            } else {
                flag2 = false;
            }

            active = flag2;
            Entity entity2 = mc.player.getControlledVehicle();
            boolean flag3 = entity2 instanceof AbstractBoat;
            Entity entity3 = this.target;
            if (flag3) {
                AbstractBoat abstractBoatEntity = (AbstractBoat)entity2;
                Vec3 vec3d3 = mc.player.position();
                float f = abstractBoatEntity.getYRot();
                float f2 = abstractBoatEntity.getXRot();
                PacketSender.sendSilent(new ServerboundMoveVehiclePacket(PositionAndRotation.of(vec3d3, f, f2), false));
                this.target = abstractBoatEntity;
                mc.options.keyShift.setDown(true);
                mc.options.keyRight.setDown(true);
                return;
            }

            if (entity3 == null) {
                return;
            }

            LocalPlayer clientPlayerEntity = mc.player;
            Entity entity4 = this.target;
            if (!(clientPlayerEntity.distanceTo(entity4) >= 6.0F)) {
                mc.options.keyShift.setDown(false);
                mc.options.keyRight.setDown(false);
                MultiPlayerGameMode clientPlayerInteractionManager = mc.gameMode;
                LocalPlayer clientPlayerEntity2 = mc.player;
                Entity entity5 = this.target;
                EntityHitResult entityHitResult = new EntityHitResult(entity5);
                InteractionHand hand = InteractionHand.MAIN_HAND;
                clientPlayerInteractionManager.interact(clientPlayerEntity2, entity5, entityHitResult, hand);
                return;
            }
        }
    }

    @Override
    public void onEnable() {
        super.onEnable();
        active = false;
        this.target = null;
        mc.options.keyShift.setDown(false);
        mc.options.keyRight.setDown(false);
    }
}

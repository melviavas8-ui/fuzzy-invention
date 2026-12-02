package klodovka.daamky.client.feature.impl.movement;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.ModeSetting;

@FeatureInfo(
    name = "ElytraRecast",
    description = "feature.impl.movement.elytrarecast",
    displayName = "feature.impl.movement.elytrarecast",
    category = Category.MOVEMENT,
    subcategory = Subcategory.MOVEMENT_ELYTRA
)
public final class ElytraRecast extends Feature {
    private final ModeSetting mode = new ModeSetting("elytrarecast.mode", new String[]{"rage", "legit"}).setValue("legit");
    private int ticks;

    public static ElytraRecast getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(ElytraRecast.class);
    }

    @EventHandler
    public void onInput(MoveInputEvent moveInputEvent) {
        if (mc.player != null && mc.level != null) {
            Pose entityPose = Pose.STANDING;
            Vec3 vec3d = mc.player.position().add(0.0, 0.4F, 0.0);
            boolean flag = this.canFitPose(entityPose, vec3d);
            ModeSetting modeSetting = this.mode;
            if (flag) {
                if (modeSetting.is("legit")) {
                    if (mc.player.input.keyPresses.jump()) {
                        if (mc.player.isFallFlying()) {
                            this.ticks = 0;
                            return;
                        }

                        if (moveInputEvent.isMoving()) {
                            LocalPlayer clientPlayerEntity = mc.player;
                            EquipmentSlot equipmentSlot = EquipmentSlot.CHEST;
                            ItemStack itemStack = clientPlayerEntity.getItemBySlot(equipmentSlot);
                            Item item = Items.ELYTRA;
                            if (itemStack.is(item)) {
                                int i = itemStack.getDamageValue();
                                if (itemStack.getMaxDamage() - 1 > i) {
                                    if (!mc.player.getAbilities().flying) {
                                        if (!mc.player.isPassenger()) {
                                            if (!mc.player.isInWater()) {
                                                if (!mc.player.isInLava()) {
                                                    LocalPlayer clientPlayerEntity2 = mc.player;
                                                    Holder registryEntry = MobEffects.LEVITATION;
                                                    if (!clientPlayerEntity2.hasEffect(registryEntry)) {
                                                        boolean flag2 = mc.player.onGround();
                                                        int i2 = this.ticks;
                                                        if (flag2) {
                                                            this.ticks = 0;
                                                            moveInputEvent.setJump(true);
                                                            return;
                                                        }

                                                        int i3 = (int)(Integer.toUnsignedLong(i2) + 1L);
                                                        this.ticks = i3;
                                                        if (i3 < 2) {
                                                            moveInputEvent.setJump(false);
                                                            return;
                                                        }

                                                        int i4 = i2 & 1;
                                                        if (i4 == 0) {
                                                            moveInputEvent.setJump(false);
                                                            return;
                                                        }

                                                        moveInputEvent.setJump(true);
                                                        return;
                                                    }

                                                    this.ticks = 0;
                                                    return;
                                                }

                                                this.ticks = 0;
                                                return;
                                            }

                                            this.ticks = 0;
                                            return;
                                        }

                                        this.ticks = 0;
                                        return;
                                    }

                                    this.ticks = 0;
                                    return;
                                }

                                this.ticks = 0;
                                return;
                            }

                            this.ticks = 0;
                            return;
                        }

                        this.ticks = 0;
                        return;
                    }
                } else {
                    if (mc.player.isFallFlying()) {
                        return;
                    }

                    LocalPlayer clientPlayerEntity3 = mc.player;
                    EquipmentSlot equipmentSlot2 = EquipmentSlot.CHEST;
                    ItemStack itemStack2 = clientPlayerEntity3.getItemBySlot(equipmentSlot2);
                    Item item2 = Items.ELYTRA;
                    if (itemStack2.is(item2)) {
                        int i5 = itemStack2.getDamageValue();
                        if (itemStack2.getMaxDamage() - 1 > i5) {
                            mc.player.startFallFlying();
                            ClientPacketListener clientPlayNetworkHandler = mc.player.connection;
                            LocalPlayer clientPlayerEntity4 = mc.player;
                            Action mode2 = Action.START_FALL_FLYING;
                            ServerboundPlayerCommandPacket clientCommandC2SPacket = new ServerboundPlayerCommandPacket(clientPlayerEntity4, mode2);
                            clientPlayNetworkHandler.send(clientCommandC2SPacket);
                            return;
                        }

                        return;
                    }
                }
            } else if (mc.player.isFallFlying() && mc.player.onGround()) {
                mc.player.stopFallFlying();
                return;
            }
        }
    }

    public boolean canFitPose(Pose entityPose, Vec3 vec3d) {
        Level world = mc.player.level();
        LocalPlayer clientPlayerEntity = mc.player;
        AABB box = mc.player.getDimensions(entityPose).makeBoundingBox(vec3d).deflate(1.0E-7);
        return world.noCollision(clientPlayerEntity, box);
    }
}

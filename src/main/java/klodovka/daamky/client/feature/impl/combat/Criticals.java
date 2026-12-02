package klodovka.daamky.client.feature.impl.combat;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Items;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.AttackEntityEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.util.math.MathUtil;
import klodovka.daamky.client.util.network.PacketSender;

@FeatureInfo(
    name = "Criticals",
    description = "feature.impl.combat.criticals",
    displayName = "feature.impl.combat.criticals",
    category = Category.COMBAT,
    subcategory = Subcategory.COMBAT_TWEAKS
)
public final class Criticals extends Feature {
    private final ModeSetting type = new ModeSetting("criticals.type", new String[]{"Grim 1.17+ Air", "NCP+", "Macespoof", "Post", "legit"});

    public static Criticals getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(Criticals.class);
    }

    public static boolean isPostMode() {
        if (mc.player == null) {
            return false;
        }
        Criticals criticals = getInstance();
        boolean flag;
        if (!mc.player.getMainHandItem().is(Items.MACE)) {
            flag = mc.player.getOffhandItem().is(Items.MACE);
        } else {
            flag = true;
        }

        return criticals != null && criticals.isEnabled() && criticals.type.is("Post") && !flag;
    }

    @EventHandler
    public void onAttack(AttackEntityEvent attackEntityEvent) {
        if (mc.player == null || mc.player.connection == null) {
            return;
        }
        label83: {
            label84: {
                label69: {
                    String string = this.type.getValue();
                    byte b = -1;
                    switch (string.hashCode()) {
                        case 2390608:
                            if (string.equals("NCP+")) {
                                break label84;
                            }
                            break;
                        case 102851513:
                            if (string.equals("legit")) {
                                b = 3;
                            }
                            break;
                        case 483584947:
                            if (string.equals("Macespoof")) {
                                break label83;
                            }
                            break;
                        case 2100270369:
                            if (string.equals("Grim 1.17+ Air")) {
                                break label69;
                            }
                    }

                    switch (b) {
                        case 0:
                            break;
                        case 1:
                            break label84;
                        case 2:
                            break label83;
                        case 3:
                            if (attackEntityEvent.getStage() != AttackEntityEvent.Stage.POST) {
                                return;
                            }

                            if (attackEntityEvent.getTarget() instanceof Boat boatEntity) {
                                for (int i = 0; i < 15; i++) {
                                    PacketSender.sendSilent(new ServerboundPunchPacket());
                                    PacketSender.sendSilent(new ServerboundAttackPacket(boatEntity.getId()));
                                }
                            }

                            return;
                        default:
                            return;
                    }
                }

                if (attackEntityEvent.getStage() != AttackEntityEvent.Stage.PRE) {
                    return;
                }

                if (!mc.player.onGround() && mc.player.fallDistance == 0.0) {
                    mc.player
                        .connection
                        .send(
                            new PosRot(
                                mc.player.getX(),
                                mc.player.getY() - (mc.player.fallDistance = MathUtil.random(1.0E-5F, 1.0E-4F)),
                                mc.player.getZ(),
                                mc.player.getYRot(),
                                mc.player.getXRot(),
                                mc.player.onGround(),
                                mc.player.horizontalCollision
                            )
                        );
                    return;
                }

                return;
            }

            if (attackEntityEvent.getStage() != AttackEntityEvent.Stage.PRE) {
                return;
            }

            if (mc.player.onGround()) {
                mc.player
                    .connection
                    .send(
                        new PosRot(
                            mc.player.getX(),
                            mc.player.getY() + 0.0625,
                            mc.player.getZ(),
                            mc.player.getYRot(),
                            mc.player.getXRot(),
                            false,
                            mc.player.horizontalCollision
                        )
                    );
                mc.player
                    .connection
                    .send(
                        new PosRot(
                            mc.player.getX(),
                            mc.player.getY(),
                            mc.player.getZ(),
                            mc.player.getYRot(),
                            mc.player.getXRot(),
                            false,
                            mc.player.horizontalCollision
                        )
                    );
                return;
            }

            return;
        }

        if (attackEntityEvent.getStage() == AttackEntityEvent.Stage.PRE) {
            if (mc.player.getMainHandItem().getItem() == Items.MACE && mc.player.fallDistance < 9.0) {
                mc.player
                    .connection
                    .send(
                        new PosRot(
                            mc.player.getX(),
                            mc.player.getY() + 9.0,
                            mc.player.getZ(),
                            mc.player.getYRot(),
                            mc.player.getXRot(),
                            false,
                            mc.player.horizontalCollision
                        )
                    );
                mc.player
                    .connection
                    .send(
                        new PosRot(
                            mc.player.getX(),
                            mc.player.getY(),
                            mc.player.getZ(),
                            mc.player.getYRot(),
                            mc.player.getXRot(),
                            false,
                            mc.player.horizontalCollision
                        )
                    );
            }
        }
    }

    public ModeSetting getType() {
        return this.type;
    }
}

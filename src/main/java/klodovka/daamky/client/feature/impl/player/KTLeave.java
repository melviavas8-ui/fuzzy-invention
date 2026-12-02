package klodovka.daamky.client.feature.impl.player;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.deobf.ExactMath;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.util.math.TimerUtil;

@FeatureInfo(
    name = "KTLeave",
    description = "feature.impl.player.ktleave",
    displayName = "feature.impl.player.ktleave",
    category = Category.MISC,
    subcategory = Subcategory.MISC_SAFETY
)
public final class KTLeave extends Feature {
    private final ModeSetting mode = new ModeSetting("ktleave.mode", new String[]{"kick", "damage_spoof"});
    private final BooleanSetting additionalBypass = new BooleanSetting("ktleave.additionalBypass", false).setVisibleWhen(() -> this.mode.is("damage_spoof"));
    private final TimerUtil leaveTimer = new TimerUtil();
    private boolean leaving;

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        LocalPlayer clientPlayerEntity = mc.player;
        ModeSetting modeSetting = this.mode;
        if (clientPlayerEntity != null) {
            boolean flag = modeSetting.is("damage_spoof");
            BooleanSetting booleanSetting = this.additionalBypass;
            TimerUtil timerUtil = this.leaveTimer;
            if (flag) {
                if (booleanSetting.getValue()) {
                    double d = mc.player.getX();
                    double d2 = mc.player.getY();
                    double d3 = mc.player.getZ();
                    boolean flag2 = this.leaving;
                    double d4 = ExactMath.add(d2, 0.096);
                    int i = 350;

                    while (true) {
                        this.leaving = flag2;
                        ClientPacketListener clientPlayNetworkHandler = mc.player.connection;
                        Pos positionAndOnGround = new Pos(d, d4, d3, false, false);
                        clientPlayNetworkHandler.send(positionAndOnGround);
                        ClientPacketListener clientPlayNetworkHandler2 = mc.player.connection;
                        Pos positionAndOnGround2 = new Pos(d, d2, d3, false, false);
                        clientPlayNetworkHandler2.send(positionAndOnGround2);
                        flag2 = this.leaving;
                        int i2 = i - 1;
                        if (i - 1 == 0) {
                            ClientPacketListener clientPlayNetworkHandler3 = mc.player.connection;
                            Pos positionAndOnGround3 = new Pos(d, d2, d3, true, false);
                            clientPlayNetworkHandler3.send(positionAndOnGround3);
                            break;
                        }

                        i = i2;
                    }
                }

                ClientPacketListener clientPlayNetworkHandler4 = mc.player.connection;
                LocalPlayer clientPlayerEntity2 = mc.player;
                boolean flag3 = mc.player.isShiftKeyDown();
                ServerboundAttackPacket playerInteractEntityC2SPacket = new ServerboundAttackPacket(clientPlayerEntity2.getId());
                clientPlayNetworkHandler4.send(playerInteractEntityC2SPacket);
                this.setEnabled(false);
                return;
            }

            boolean flag4 = timerUtil.isReached();
            boolean flag5 = this.leaving;
            if (!flag4) {
                this.leaving = true;
                Daamky.guiScale = 20.0F;
                return;
            }

            if (!flag5) {
                return;
            }
        }

        this.setEnabled(false);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        this.leaveTimer.setDelay(450L);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        if (this.leaving) {
            Daamky.guiScale = 1.0F;
        }

        this.leaving = false;
    }
}

package klodovka.daamky.client.feature.impl.player;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import klodovka.daamky.api.mixin.accessor.ClientPlayerInteractionManagerAccessor;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.Unit;

@FeatureInfo(
    name = "FastBreak",
    description = "feature.impl.player.fastbreak",
    displayName = "feature.impl.player.fastbreak",
    category = Category.PLAYER,
    subcategory = Subcategory.INTERACT
)
public class FastBreak extends Feature {
    private final NumberSetting threshold = new NumberSetting("fastbreak.threshold", 0.5F, 0.1F, 1.0F, 0.05F, Unit.EMPTY);
    private final BooleanSetting legacyGrimBypass = new BooleanSetting("fastbreak.legacyGrimBypass", false);
    public BlockPos breakingPos;
    public Direction breakingDirection;
    public boolean brokeEarly;

    public static FastBreak getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(FastBreak.class);
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (this.isEnabled() && mc.player != null) {
            MultiPlayerGameMode clientPlayerInteractionManager = mc.gameMode;
            BlockPos blockPos = this.breakingPos;
            Direction direction = this.breakingDirection;
            boolean flag = this.brokeEarly;
            if (clientPlayerInteractionManager != null && blockPos != null && direction != null && !flag) {
                float f = ((ClientPlayerInteractionManagerAccessor)mc.gameMode).daamky$getCurrentBreakingProgress();
                float f2 = this.threshold.getValue();
                if (f >= f2) {
                    ClientPacketListener clientPlayNetworkHandler = mc.player.connection;
                    Action action = Action.STOP_DESTROY_BLOCK;
                    BlockPos blockPos2 = this.breakingPos;
                    Direction direction2 = this.breakingDirection;
                    ServerboundPlayerActionPacket playerActionC2SPacket = new ServerboundPlayerActionPacket(action, blockPos2, direction2);
                    clientPlayNetworkHandler.send(playerActionC2SPacket);
                    ClientPacketListener clientPlayNetworkHandler2 = mc.player.connection;
                    Action action2 = Action.ABORT_DESTROY_BLOCK;
                    BlockPos blockPos3 = this.breakingPos;
                    Direction direction3 = this.breakingDirection;
                    ServerboundPlayerActionPacket playerActionC2SPacket2 = new ServerboundPlayerActionPacket(action2, blockPos3, direction3);
                    clientPlayNetworkHandler2.send(playerActionC2SPacket2);
                    this.brokeEarly = true;
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (this.isEnabled() && this.legacyGrimBypass.getValue() && packetEvent.isSend() && mc.player != null) {
            if (packetEvent.getPacket() instanceof ServerboundPlayerActionPacket playerActionC2SPacket && playerActionC2SPacket.getAction() == Action.STOP_DESTROY_BLOCK) {
                mc.player.connection.send(new ServerboundPlayerActionPacket(Action.ABORT_DESTROY_BLOCK, playerActionC2SPacket.getPos().above(500), playerActionC2SPacket.getDirection()));
            }
        }
    }
}

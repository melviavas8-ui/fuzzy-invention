package klodovka.daamky.client.feature.impl.misc;

import java.util.Locale;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.ui.notification.NotificationType;
import klodovka.daamky.client.util.chat.NotificationUtil;
import klodovka.daamky.client.util.math.TimerUtil;

@FeatureInfo(
    name = "PvPSafe",
    description = "feature.impl.misc.pvpsafe",
    displayName = "feature.impl.misc.pvpsafe",
    category = Category.MISC,
    subcategory = Subcategory.MISC_SAFETY
)
public final class PvPSafe extends Feature {
    private final MultiSetting protections = new MultiSetting("pvpsafe.protections", BooleanSetting.of("button", true), BooleanSetting.of("command", true));
    private final TimerUtil notifyTimer = new TimerUtil();

    public static PvPSafe getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(PvPSafe.class);
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isSend() && this.protections.has("command") && ServerManager.isInPvp()) {
            String string = this.extractCommand(packetEvent.getPacket());
            if (string != null && this.isBlockedCommand(string)) {
                packetEvent.cancel();
                if (this.notifyTimer.isReached()) {
                    NotificationUtil.notify(NotificationType.INFO, this.getDisplayName(), Language.translate("pvpsafe.blocked"));
                    this.notifyTimer.setDelay(1500L);
                }
            }
        }
    }

    public boolean shouldBlockButton() {
        return this.isEnabled() && this.protections.has("button") && ServerManager.isInPvp();
    }

    private String extractCommand(Packet<?> packet) {
        if (packet instanceof ServerboundChatCommandPacket) {
            return ((ServerboundChatCommandPacket)packet).command();
        } else {
            return packet instanceof ServerboundChatCommandSignedPacket ? ((ServerboundChatCommandSignedPacket)packet).command() : null;
        }
    }

    private boolean isBlockedCommand(String string) {
        String string2 = string.trim().toLowerCase(Locale.ROOT);
        int i = string2.indexOf(32);
        if (i != -1) {
            string2 = string2.substring(0, i);
        }

        return string2.equals("hub") || string2.equals("limbo") || string2.matches("an\\d*");
    }
}

package klodovka.daamky.client.util.network;

import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;
import klodovka.daamky.client.util.IMinecraft;
import klodovka.daamky.client.util.math.StopWatch;

public final class AutoReconnector implements IMinecraft {
    private final StopWatch retryTimer = new StopWatch();
    private String reason;
    private int attempts;

    public void disconnect(String string) {
        this.reason = string;
        this.attempts = 0;
        this.retryTimer.reset();
        mc.getConnection().getConnection().disconnect(Component.literal(string));
    }

    public void tick() {
        if (this.reason != null) {
            Screen screen = mc.gui.screen();
            if (screen instanceof TitleScreen || screen instanceof JoinMultiplayerScreen) {
                this.cancel();
            }

            if (this.reason != null && screen instanceof DisconnectedScreen) {
                if (this.retryTimer.hasPassed(this.attempts == 0 ? 2000.0 : 15000.0)) {
                    if (this.attempts == 10) {
                        this.cancel();
                    } else {
                        this.attempts++;
                        this.retryTimer.reset();
                        ConnectScreen.startConnecting(new TitleScreen(), mc, LastServerInfo.getAddress(), LastServerInfo.getServerInfo(), false, null);
                    }
                }
            }
        }
    }

    public String consumeReason() {
        String string = this.reason;
        this.cancel();
        return string;
    }

    public void cancel() {
        this.reason = null;
    }
}

package klodovka.daamky.client.party;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.WorldTickEvent;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.network.DaamkySocketClient;
import klodovka.daamky.client.util.IMinecraft;
import klodovka.daamky.client.util.math.StopWatch;

public final class PartyPresenceReporter {
    private static final long IDLE_INTERVAL_MS = 60000L;
    private static final long CHANGED_INTERVAL_MS = 15000L;
    private static final long CHECK_INTERVAL_MS = 1000L;
    private final DaamkySocketClient connection;
    private final StopWatch checkTimer = new StopWatch();
    private final StopWatch sendTimer = new StopWatch();
    private String lastServer = "";
    private List<String> lastFeatures = List.of();

    public PartyPresenceReporter(DaamkySocketClient daamkySocketClient) {
        this.connection = daamkySocketClient;
    }

    public void start() {
        this.sendTimer.setElapsed(60000L);
        Daamky.getEventBus().subscribe(this);
    }

    public void stop() {
        Daamky.getEventBus().unsubscribe(this);
    }

    @EventHandler
    public void onUpdate(WorldTickEvent worldTickEvent) {
        if (this.connection.isConnected() && this.checkTimer.hasPassed(1000.0)) {
            this.checkTimer.reset();
            String string = currentServer();
            List list = enabledFeatures();
            boolean flag;
            if (string.equals(this.lastServer)) {
                flag = !list.equals(this.lastFeatures);
            } else {
                flag = true;
            }

            if (this.sendTimer.hasPassed(flag ? 15000.0 : 60000.0)) {
                this.connection.sendNamedList(string, list);
                this.lastServer = string;
                this.lastFeatures = list;
                this.sendTimer.reset();
            }
        }
    }

    private static String currentServer() {
        if (IMinecraft.mc.getCurrentServer() != null && IMinecraft.mc.getCurrentServer().ip != null) {
            String string = IMinecraft.mc.getCurrentServer().ip.toLowerCase(Locale.ROOT);
            return string.length() <= 128 ? string : string.substring(0, 128);
        } else {
            return IMinecraft.mc.level != null ? "singleplayer" : "";
        }
    }

    private static List<String> enabledFeatures() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        if (featureManager == null) {
            return List.of();
        }

        ArrayList arrayList = new ArrayList();

        for (Feature feature : featureManager.values()) {
            if (feature.isEnabled()) {
                arrayList.add(feature.getDisplayName());
                if (arrayList.size() == 512) {
                    break;
                }
            }
        }

        return arrayList;
    }
}

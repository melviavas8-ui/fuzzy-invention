package klodovka.daamky.client;

import java.util.List;
import local.daamky.OfflineRouting;

public final class ClientInfo {
    public static final String NAME = "Daamky";
    public static final String MOD_ID = "Daamky".toLowerCase();
    public static final String MC_VERSION = "26.3";
    public static final String WEBSITE = OfflineRouting.BACKEND_HOST;
    public static final String BACKEND_URL = OfflineRouting.HTTP_BASE;
    public static final String VERSION_STRING = String.format("%s %s -> %s", "DaamkyClient", MC_VERSION, BACKEND_URL);
    public static final String FILE_EXTENSION = ".file";
    public static final List<String> DEVELOPERS = List.of("fuflik", "yeekhira", "ElytraBobik");

    private ClientInfo() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}

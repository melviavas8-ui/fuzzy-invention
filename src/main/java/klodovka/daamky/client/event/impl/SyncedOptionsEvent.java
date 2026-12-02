package klodovka.daamky.client.event.impl;

import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.ChatVisiblity;
import klodovka.daamky.client.event.Event;

public final class SyncedOptionsEvent extends Event {
    private String language;
    private int viewDistance;
    private ChatVisiblity chatVisibility;
    private boolean chatColorsEnabled;
    private int playerModelParts;
    private HumanoidArm mainArm;
    private boolean filtersText;
    private boolean allowsServerListing;
    private ParticleStatus particleStatus;

    public SyncedOptionsEvent(ClientInformation syncedClientOptions) {
        this.language = syncedClientOptions.language();
        this.viewDistance = syncedClientOptions.viewDistance();
        this.chatVisibility = syncedClientOptions.chatVisibility();
        this.chatColorsEnabled = syncedClientOptions.chatColors();
        this.playerModelParts = syncedClientOptions.modelCustomisation();
        this.mainArm = syncedClientOptions.mainHand();
        this.filtersText = syncedClientOptions.textFilteringEnabled();
        this.allowsServerListing = syncedClientOptions.allowsListing();
        this.particleStatus = syncedClientOptions.particleStatus();
    }

    public ClientInformation toOptions() {
        return new ClientInformation(
            this.language,
            this.viewDistance,
            this.chatVisibility,
            this.chatColorsEnabled,
            this.playerModelParts,
            this.mainArm,
            this.filtersText,
            this.allowsServerListing,
            this.particleStatus
        );
    }

    public String getLanguage() {
        return this.language;
    }

    public int getViewDistance() {
        return this.viewDistance;
    }

    public ChatVisiblity getChatVisibility() {
        return this.chatVisibility;
    }

    public boolean isChatColorsEnabled() {
        return this.chatColorsEnabled;
    }

    public int getPlayerModelParts() {
        return this.playerModelParts;
    }

    public HumanoidArm getMainArm() {
        return this.mainArm;
    }

    public boolean isFiltersText() {
        return this.filtersText;
    }

    public boolean isAllowsServerListing() {
        return this.allowsServerListing;
    }

    public ParticleStatus getParticleStatus() {
        return this.particleStatus;
    }

    public void setLanguage(String string) {
        this.language = string;
    }

    public void setViewDistance(int i) {
        this.viewDistance = i;
    }

    public void setChatVisibility(ChatVisiblity chatVisibility2) {
        this.chatVisibility = chatVisibility2;
    }

    public void setChatColorsEnabled(boolean flag) {
        this.chatColorsEnabled = flag;
    }

    public void setPlayerModelParts(int i) {
        this.playerModelParts = i;
    }

    public void setMainArm(HumanoidArm arm) {
        this.mainArm = arm;
    }

    public void setFiltersText(boolean flag) {
        this.filtersText = flag;
    }

    public void setAllowsServerListing(boolean flag) {
        this.allowsServerListing = flag;
    }

    public void setParticleStatus(ParticleStatus particlesMode) {
        this.particleStatus = particlesMode;
    }
}

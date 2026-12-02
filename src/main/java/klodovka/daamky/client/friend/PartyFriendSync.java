package klodovka.daamky.client.friend;

import java.util.HashSet;
import java.util.Set;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PlayerTickEvent;
import klodovka.daamky.client.network.BackendService;
import klodovka.daamky.client.network.packet.PlayerState;
import klodovka.daamky.client.party.PartyManager;
import klodovka.daamky.client.party.PartyMemberView;
import ua.mintantileak.profile.Profile;

public final class PartyFriendSync {
    private final BackendService partyService;
    private final FriendManager friendManager;

    public PartyFriendSync(BackendService backendService, FriendManager friendManager2) {
        this.partyService = backendService;
        this.friendManager = friendManager2;
    }

    public void register() {
        Daamky.getEventBus().subscribe(this);
    }

    @EventHandler
    public void onUpdate(PlayerTickEvent playerTickEvent) {
        PartyManager partyManager = this.partyService != null ? this.partyService.getPartyManager() : null;
        if (partyManager != null && partyManager.inParty()) {
            int i = Profile.getUid();
            HashSet hashSet = new HashSet();

            for (PartyMemberView partyMemberView : partyManager.getMemberViews()) {
                if (partyMemberView.uid() != i) {
                    PlayerState playerState = partyMemberView.state();
                    if (playerState != null && !playerState.getUsername().isBlank()) {
                        hashSet.add(playerState.getUsername());
                    }
                }
            }

            this.friendManager.setSharedFriends(hashSet);
        } else {
            this.friendManager.setSharedFriends(Set.of());
        }
    }
}

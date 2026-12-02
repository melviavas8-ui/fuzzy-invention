package klodovka.daamky.client.party;

import klodovka.daamky.client.network.packet.PartyMember;
import klodovka.daamky.client.network.packet.PlayerState;

public record PartyMemberView(PartyMember member, PlayerState state) {
    public int uid() {
        return this.member.uid();
    }

    public String username() {
        return this.member.username();
    }

    public boolean online() {
        return this.member.online();
    }

    public boolean hasState() {
        return this.state != null;
    }
}

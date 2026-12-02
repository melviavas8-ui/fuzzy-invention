package klodovka.daamky.client.network.listener;

import klodovka.daamky.client.network.packet.ConfigDataPacket;
import klodovka.daamky.client.network.packet.ConfigListPacket;
import klodovka.daamky.client.network.packet.ConfigResultPacket;
import klodovka.daamky.client.network.packet.DisconnectPacket;
import klodovka.daamky.client.network.packet.FavoritesPacket;
import klodovka.daamky.client.network.packet.KeepAlivePacket;
import klodovka.daamky.client.network.packet.ModerationResultPacket;
import klodovka.daamky.client.network.packet.PartyInviteReceivedPacket;
import klodovka.daamky.client.network.packet.PartyLooksPacket;
import klodovka.daamky.client.network.packet.PartyResultPacket;
import klodovka.daamky.client.network.packet.PartyStatePacket;
import klodovka.daamky.client.network.packet.PlayerStateResponsePacket;
import klodovka.daamky.client.network.packet.PlayerStatesPacket;
import klodovka.daamky.client.network.packet.ShareCodesPacket;
import klodovka.daamky.client.network.packet.ShareResultPacket;
import klodovka.daamky.client.network.packet.UserSearchResultPacket;

public interface ClientMainPacketListener extends ClientPacketListener {
    ClientMainPacketListener.Connection connection();

    ClientMainPacketListener.Moderation moderation();

    ClientMainPacketListener.Players players();

    ClientMainPacketListener.Party party();

    ClientMainPacketListener.Configs configs();

    void onDisconnect(DisconnectPacket disconnectPacket);

    interface Configs {
        void onConfigList(ConfigListPacket configListPacket);

        void onConfigData(ConfigDataPacket configDataPacket);

        void onConfigResult(ConfigResultPacket configResultPacket);

        void onShareResult(ShareResultPacket shareResultPacket);

        void onShareCodes(ShareCodesPacket shareCodesPacket);

        void onFavorites(FavoritesPacket favoritesPacket);
    }

    interface Connection {
        void onKeepAlive(KeepAlivePacket keepAlivePacket);
    }

    interface Moderation {
        void onModerationResult(ModerationResultPacket moderationResultPacket);
    }

    interface Party {
        void onPartyState(PartyStatePacket partyStatePacket);

        void onPartyResult(PartyResultPacket partyResultPacket);

        void onPartyInvite(PartyInviteReceivedPacket partyInviteReceivedPacket);

        void onPartyLooks(PartyLooksPacket partyLooksPacket);
    }

    interface Players {
        void onPlayerStateResponse(PlayerStateResponsePacket playerStateResponsePacket);

        void onPlayerStates(PlayerStatesPacket playerStatesPacket);

        void onUserSearchResult(UserSearchResultPacket userSearchResultPacket);
    }
}

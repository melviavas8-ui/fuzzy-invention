package klodovka.daamky.client.network.listener;

import klodovka.daamky.client.network.packet.ClearPlayerStatePacket;
import klodovka.daamky.client.network.packet.DeleteConfigPacket;
import klodovka.daamky.client.network.packet.GenerateShareCodePacket;
import klodovka.daamky.client.network.packet.ImportSharedConfigPacket;
import klodovka.daamky.client.network.packet.KeepAliveResponsePacket;
import klodovka.daamky.client.network.packet.ModerationRequestPacket;
import klodovka.daamky.client.network.packet.PartyCreatePacket;
import klodovka.daamky.client.network.packet.PartyDisbandPacket;
import klodovka.daamky.client.network.packet.PartyInvitePacket;
import klodovka.daamky.client.network.packet.PartyJoinPacket;
import klodovka.daamky.client.network.packet.PartyKickPacket;
import klodovka.daamky.client.network.packet.PartyLeavePacket;
import klodovka.daamky.client.network.packet.PartySyncRequestPacket;
import klodovka.daamky.client.network.packet.PlayerLookUpdatePacket;
import klodovka.daamky.client.network.packet.PlayerStateUpdatePacket;
import klodovka.daamky.client.network.packet.RequestConfigDataPacket;
import klodovka.daamky.client.network.packet.RequestConfigListPacket;
import klodovka.daamky.client.network.packet.RequestFavoritesPacket;
import klodovka.daamky.client.network.packet.RequestPlayerStatePacket;
import klodovka.daamky.client.network.packet.RequestPlayerStatesPacket;
import klodovka.daamky.client.network.packet.RequestShareCodesPacket;
import klodovka.daamky.client.network.packet.SaveConfigPacket;
import klodovka.daamky.client.network.packet.SelectConfigPacket;
import klodovka.daamky.client.network.packet.SetFavoritePacket;
import klodovka.daamky.client.network.packet.ShareConfigPacket;
import klodovka.daamky.client.network.packet.TelemetryReportPacket;
import klodovka.daamky.client.network.packet.UserSearchPacket;

public interface ServerMainPacketListener extends ServerPacketListener {
    ServerMainPacketListener.Connection connection();

    ServerMainPacketListener.Moderation moderation();

    ServerMainPacketListener.Players players();

    ServerMainPacketListener.Party party();

    ServerMainPacketListener.Configs configs();

    ServerMainPacketListener.Telemetry telemetry();

    interface Configs {
        void onRequestConfigList(RequestConfigListPacket requestConfigListPacket);

        void onSaveConfig(SaveConfigPacket saveConfigPacket);

        void onRequestConfigData(RequestConfigDataPacket requestConfigDataPacket);

        void onDeleteConfig(DeleteConfigPacket deleteConfigPacket);

        void onSelectConfig(SelectConfigPacket selectConfigPacket);

        void onShareConfig(ShareConfigPacket shareConfigPacket);

        void onImportSharedConfig(ImportSharedConfigPacket importSharedConfigPacket);

        void onRequestShareCodes(RequestShareCodesPacket requestShareCodesPacket);

        void onGenerateShareCode(GenerateShareCodePacket generateShareCodePacket);

        void onRequestFavorites(RequestFavoritesPacket requestFavoritesPacket);

        void onSetFavorite(SetFavoritePacket setFavoritePacket);
    }

    interface Connection {
        void onKeepAliveResponse(KeepAliveResponsePacket keepAliveResponsePacket);
    }

    interface Moderation {
        void onModerationRequest(ModerationRequestPacket moderationRequestPacket);
    }

    interface Party {
        void onPartyCreate(PartyCreatePacket partyCreatePacket);

        void onPartyJoin(PartyJoinPacket partyJoinPacket);

        void onPartyInvite(PartyInvitePacket partyInvitePacket);

        void onPartyLeave(PartyLeavePacket partyLeavePacket);

        void onPartyKick(PartyKickPacket partyKickPacket);

        void onPartyDisband(PartyDisbandPacket partyDisbandPacket);

        void onPartySyncRequest(PartySyncRequestPacket partySyncRequestPacket);

        void onPlayerLook(PlayerLookUpdatePacket playerLookUpdatePacket);
    }

    interface Players {
        void onPlayerStateUpdate(PlayerStateUpdatePacket playerStateUpdatePacket);

        void onPlayerStateClear(ClearPlayerStatePacket clearPlayerStatePacket);

        void onPlayerStateRequest(RequestPlayerStatePacket requestPlayerStatePacket);

        void onPlayerStatesRequest(RequestPlayerStatesPacket requestPlayerStatesPacket);

        void onUserSearch(UserSearchPacket userSearchPacket);
    }

    interface Telemetry {
        void onReport(TelemetryReportPacket telemetryReportPacket);
    }
}

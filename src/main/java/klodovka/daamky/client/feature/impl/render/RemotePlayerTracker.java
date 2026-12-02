package klodovka.daamky.client.feature.impl.render;

import com.mojang.authlib.GameProfile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.network.BackendService;
import klodovka.daamky.client.network.packet.PlayerState;
import klodovka.daamky.client.party.PartyManager;
import klodovka.daamky.client.party.PartyMemberView;
import klodovka.daamky.client.party.WorldIdentity;
import klodovka.daamky.client.util.IMinecraft;
import ua.mintantileak.profile.Profile;

public final class RemotePlayerTracker implements IMinecraft {
    private static final double TELEPORT_DIST_SQ = 1024.0;
    private static final long INTERP_DELAY_MS = 150L;
    private static final long HISTORY_MS = 600L;
    private final Map<String, RemotePlayerTracker.RemotePlayer> players = new HashMap<>();
    private final List<Entity> entities = new ArrayList<>();
    private ClientLevel lastWorld;

    public List<Entity> update(float f) {
        this.entities.clear();
        if (mc.player != null && mc.level != null) {
            BackendService backendService = Daamky.getInstance().getBackend();
            PartyManager partyManager = backendService != null ? backendService.getPartyManager() : null;
            if (partyManager != null) {
                if (!partyManager.inParty()) {
                    this.players.clear();
                    return this.entities;
                }

                if (this.lastWorld != mc.level) {
                    this.players.clear();
                    this.lastWorld = mc.level;
                }

                String string = WorldIdentity.currentWorldId();
                int i = Profile.getUid();
                long l = System.currentTimeMillis();
                HashSet hashSet = new HashSet();

                for (PartyMemberView partyMemberView : partyManager.getMemberViews()) {
                    if (partyMemberView.uid() != i) {
                        PlayerState playerState = partyMemberView.state();
                        if (playerState != null && WorldIdentity.sameWorld(string, playerState.getWorld()) && !this.isLoaded(playerState.getUsername())) {
                            String string2 = partyMemberView.username();
                            hashSet.add(string2);
                            RemotePlayerTracker.RemotePlayer remotePlayer = this.players.computeIfAbsent(string2, string3 -> this.createPlayer(playerState, l));
                            this.updatePlayer(remotePlayer, playerState, l);
                            this.entities.add(remotePlayer.entity);
                        }
                    }
                }

                this.players.keySet().removeIf(string4 -> !hashSet.contains(string4));
                return this.entities;
            }
        }

        this.players.clear();
        return this.entities;
    }

    private RemotePlayerTracker.RemotePlayer createPlayer(PlayerState playerState, long l) {
        net.minecraft.client.player.RemotePlayer otherClientPlayerEntity = new net.minecraft.client.player.RemotePlayer(mc.level, this.resolveProfile(playerState.getUsername()));
        otherClientPlayerEntity.setYRot(0.0F);
        otherClientPlayerEntity.setYHeadRot(0.0F);
        otherClientPlayerEntity.setXRot(0.0F);
        otherClientPlayerEntity.yRotO = 0.0F;
        otherClientPlayerEntity.yBodyRot = 0.0F;
        otherClientPlayerEntity.yBodyRotO = 0.0F;
        return new RemotePlayerTracker.RemotePlayer(otherClientPlayerEntity, playerState, l);
    }

    private GameProfile resolveProfile(String string) {
        if (mc.getConnection() != null) {
            PlayerInfo playerListEntry = mc.getConnection().getPlayerInfo(string);
            if (playerListEntry != null) {
                return playerListEntry.getProfile();
            }
        }

        return new GameProfile(UUID.nameUUIDFromBytes(("OfflinePlayer:" + string).getBytes(StandardCharsets.UTF_8)), string);
    }

    private void updatePlayer(RemotePlayerTracker.RemotePlayer remotePlayer, PlayerState playerState, long l) {
        remotePlayer.addSample(playerState, l);
        remotePlayer.interpolate(l);
        this.updateEquipment(remotePlayer, playerState);
    }

    private void updateEquipment(RemotePlayerTracker.RemotePlayer remotePlayer, PlayerState playerState) {
        List list = playerState.getArmor();
        String string = playerState.getMainHand() + "|" + playerState.getOffHand() + "|" + String.join(",", list);
        if (!string.equals(remotePlayer.equipmentKey)) {
            remotePlayer.equipmentKey = string;
            net.minecraft.client.player.RemotePlayer otherClientPlayerEntity = remotePlayer.entity;
            otherClientPlayerEntity.setItemSlot(EquipmentSlot.MAINHAND, parseItem(playerState.getMainHand()));
            otherClientPlayerEntity.setItemSlot(EquipmentSlot.OFFHAND, parseItem(playerState.getOffHand()));
            if (list.size() >= 4) {
                otherClientPlayerEntity.setItemSlot(EquipmentSlot.HEAD, parseItem((String)list.get(0)));
                otherClientPlayerEntity.setItemSlot(EquipmentSlot.CHEST, parseItem((String)list.get(1)));
                otherClientPlayerEntity.setItemSlot(EquipmentSlot.LEGS, parseItem((String)list.get(2)));
                otherClientPlayerEntity.setItemSlot(EquipmentSlot.FEET, parseItem((String)list.get(3)));
            }
        }
    }

    private static ItemStack parseItem(String string) {
        if (string != null && !string.isEmpty()) {
            Identifier identifier = Identifier.tryParse(string);
            if (identifier == null) {
                return ItemStack.EMPTY;
            }

            Item item = BuiltInRegistries.ITEM.getValue(identifier);
            return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
        } else {
            return ItemStack.EMPTY;
        }
    }

    private boolean isLoaded(String string) {
        for (AbstractClientPlayer abstractClientPlayerEntity : mc.level.players()) {
            if (abstractClientPlayerEntity != mc.player && string.equalsIgnoreCase(abstractClientPlayerEntity.getGameProfile().name())) {
                return true;
            }
        }

        return false;
    }

    record PositionSample(double x, double y, double z, long at) {
    }

    static final class RemotePlayer {
        final net.minecraft.client.player.RemotePlayer entity;
        private final ArrayDeque<RemotePlayerTracker.PositionSample> history = new ArrayDeque<>();
        String equipmentKey = "";

        RemotePlayer(net.minecraft.client.player.RemotePlayer otherClientPlayerEntity, PlayerState playerState, long l) {
            this.entity = otherClientPlayerEntity;
            this.history.addLast(new RemotePlayerTracker.PositionSample(playerState.getX(), playerState.getY(), playerState.getZ(), l));
            this.setPosition(playerState.getX(), playerState.getY(), playerState.getZ());
        }

        void addSample(PlayerState playerState, long l) {
            RemotePlayerTracker.PositionSample positionSample = this.history.peekLast();
            double d = playerState.getX() - positionSample.x();
            double d2 = playerState.getY() - positionSample.y();
            double d3 = playerState.getZ() - positionSample.z();
            double d4 = d * d + d2 * d2 + d3 * d3;
            if (d4 != 0.0) {
                if (d4 > 1024.0) {
                    this.history.clear();
                }

                this.history.addLast(new RemotePlayerTracker.PositionSample(playerState.getX(), playerState.getY(), playerState.getZ(), l));

                while (this.history.size() > 2 && l - this.history.peekFirst().at() > 600L) {
                    this.history.pollFirst();
                }
            }
        }

        void interpolate(long l) {
            long l2 = l - 150L;
            RemotePlayerTracker.PositionSample positionSample = this.history.peekFirst();
            if (l2 <= positionSample.at()) {
                this.setPosition(positionSample.x(), positionSample.y(), positionSample.z());
            } else {
                for (RemotePlayerTracker.PositionSample positionSample2 : this.history) {
                    if (positionSample2.at() > l2) {
                        double d = (double)(l2 - positionSample.at()) / (positionSample2.at() - positionSample.at());
                        this.setPosition(
                            Mth.lerp(d, positionSample.x(), positionSample2.x()), Mth.lerp(d, positionSample.y(), positionSample2.y()), Mth.lerp(d, positionSample.z(), positionSample2.z())
                        );
                        return;
                    }

                    positionSample = positionSample2;
                }

                this.setPosition(positionSample.x(), positionSample.y(), positionSample.z());
            }
        }

        private void setPosition(double d, double d2, double d3) {
            this.entity.setPos(d, d2, d3);
            this.entity.xOld = d;
            this.entity.yOld = d2;
            this.entity.zOld = d3;
        }
    }
}

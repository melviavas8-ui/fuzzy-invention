package klodovka.daamky.client.feature.impl.misc;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import org.apache.commons.lang3.RandomStringUtils;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.GameJoinEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.ScreenKeyEvent;
import klodovka.daamky.client.event.impl.ScreenMouseClickEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.impl.render.AuctionHelper;
import klodovka.daamky.client.friend.FriendManager;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.KeybindSetting;
import klodovka.daamky.client.util.chat.ChatUtil;
import klodovka.daamky.client.util.math.TimerUtil;

@FeatureInfo(
    name = "AutoClan",
    description = "feature.impl.misc.autoclan",
    displayName = "feature.impl.misc.autoclan",
    category = Category.MISC,
    subcategory = Subcategory.MISC_SOCIAL
)
public final class AutoClan extends Feature {
    private final KeybindSetting bindKey = new KeybindSetting("autoclan.bindKey");
    int inviteLimit = -1;
    int balance = -1;
    boolean clanCreated = false;
    boolean nameTaken = false;
    private final List<String> inviteQueue = new ArrayList<>();
    private final List<String> processedPlayers = new ArrayList<>();
    private final TimerUtil inviteTimer = new TimerUtil();
    private int invitesSent = 0;
    private String pendingInvite = null;
    boolean active = false;

    public static AutoClan getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(AutoClan.class);
    }

    @EventHandler
    public void onKey(ScreenMouseClickEvent screenMouseClickEvent) {
        if (screenMouseClickEvent.isPress() && this.bindKey.matchesKey(screenMouseClickEvent.getButton())) {
            this.start();
            this.active = true;
        }
    }

    @EventHandler
    public void onMouse(ScreenKeyEvent screenKeyEvent) {
        if (screenKeyEvent.isPress() && this.bindKey.matchesKey(screenKeyEvent.getKey())) {
            this.start();
            this.active = true;
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (this.active) {
            if (!ServerManager.isFunTime() && !ServerManager.isSpookyTime()) {
                ChatUtil.print(this.getName() + " работает только на Funtime/Spookytime");
                this.setEnabled(false);
            } else {
                if (this.clanCreated && !this.nameTaken) {
                    if (this.inviteLimit == -1) {
                        return;
                    }

                    if (this.invitesSent >= this.inviteLimit) {
                        this.active = false;
                        return;
                    }

                    if (!this.inviteTimer.isReached()) {
                        return;
                    }

                    if (this.inviteQueue.isEmpty()) {
                        this.collectFriends();
                    }

                    if (this.inviteQueue.isEmpty()) {
                        this.active = false;
                        return;
                    }

                    String string = this.inviteQueue.removeFirst();
                    this.processedPlayers.add(string);
                    this.pendingInvite = string;
                    mc.player.connection.sendCommand("clan invite " + string);
                    this.inviteTimer.setDelay(250L);
                } else if (this.balance >= 10000 && this.inviteLimit != -1) {
                    if (mc.player.tickCount % 10 != 0) {
                        return;
                    }

                    mc.player.connection.sendCommand("clan create " + RandomStringUtils.randomAlphanumeric(3, 5));
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (!(packetEvent.getPacket() instanceof ClientboundSystemChatPacket gameMessageS2CPacket)) {
            Packet packet = packetEvent.getPacket();
            if (packet instanceof ServerboundChatPacket) {
                ;
            }
        } else {
            String string = gameMessageS2CPacket.content().getString().toLowerCase();
            if (string.contains("вы успешно создали клан") || string.contains("ты уже состоишь в клане")) {
                this.clanCreated = true;
                this.nameTaken = false;
            } else if (string.contains("клан с таким названием уже существует")) {
                this.nameTaken = true;
            }

            if (this.pendingInvite != null) {
                if (string.contains("вы отправили приглашение в клан игроку")) {
                    this.invitesSent++;
                    this.processedPlayers.add(this.pendingInvite);
                    this.pendingInvite = null;
                    return;
                }

                if (string.contains("игрок") && string.contains("не в сети")) {
                    this.processedPlayers.add(this.pendingInvite);
                    this.pendingInvite = null;
                    this.collectFriends();
                    return;
                }

                if (string.contains("игрок состоит в другом клане")) {
                    this.processedPlayers.add(this.pendingInvite);
                    this.pendingInvite = null;
                    this.collectFriends();
                    return;
                }

                if (string.contains("в клане больше игроков быть не может")) {
                    this.active = false;
                    this.balance = -1;
                    this.inviteLimit = -1;
                    this.clanCreated = false;
                    this.nameTaken = false;
                    this.inviteQueue.clear();
                    this.processedPlayers.clear();
                    this.invitesSent = 0;
                    this.pendingInvite = null;
                }
            }
        }
    }

    @EventHandler
    public void onWorldChange(GameJoinEvent gameJoinEvent) {
        this.clanCreated = false;
        this.nameTaken = false;
        this.inviteQueue.clear();
        this.processedPlayers.clear();
        this.invitesSent = 0;
        this.pendingInvite = null;
        this.start();
    }

    private void start() {
        this.balance = AuctionHelper.getInstance().getBalance();
        int i = Integer.toString(Math.abs(ServerManager.getAnarchyNumber())).charAt(0) - '0';
        this.inviteLimit = i == 1 ? -1 : (i > 1 && i < 9 ? i - 1 : i);
        this.collectFriends();
        if (this.inviteQueue.isEmpty()) {
            this.inviteLimit = -1;
        }
    }

    private void collectFriends() {
        this.inviteQueue.clear();
        if (mc.player != null && mc.getConnection() != null) {
            FriendManager friendManager = Daamky.getInstance().getFriendManager();

            for (PlayerInfo playerListEntry : mc.getConnection().getOnlinePlayers()) {
                String string = playerListEntry.getProfile().name();
                if (!string.equalsIgnoreCase(mc.player.getName().getString()) && friendManager.isFriend(string) && !this.processedPlayers.contains(string)) {
                    this.inviteQueue.add(string);
                }
            }
        }
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (!ServerManager.isFunTime() && !ServerManager.isSpookyTime()) {
            ChatUtil.print(this.getName() + " работает только на Funtime/Spookytime");
            this.setEnabled(false);
        } else {
            this.clanCreated = false;
            this.nameTaken = false;
            this.inviteQueue.clear();
            this.processedPlayers.clear();
            this.invitesSent = 0;
            this.pendingInvite = null;
            this.inviteLimit = -1;
            this.balance = -1;
            this.active = false;
        }
    }

    @Override
    public void onEnable() {
        super.onEnable();
        this.clanCreated = false;
        this.nameTaken = false;
        this.inviteQueue.clear();
        this.processedPlayers.clear();
        this.invitesSent = 0;
        this.pendingInvite = null;
        this.inviteLimit = -1;
        this.balance = -1;
        this.active = false;
    }
}

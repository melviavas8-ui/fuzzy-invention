package klodovka.daamky.client.server.donut;

import java.util.List;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundShowDialogPacket;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.GameJoinEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.WorldTickEvent;
import klodovka.daamky.client.feature.ComponentManager;
import klodovka.daamky.client.feature.FeatureComponent;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.util.chat.ChatMessageUtil;
import klodovka.daamky.client.util.player.ServerInputTracker;
import ua.mintantileak.profile.Profile;
import ua.mintantileak.profile.Role;

public final class CommandTraceComponent extends FeatureComponent {
    private static final Logger LOGGER = LoggerFactory.getLogger(CommandTraceComponent.class);
    private volatile String pendingCommand;
    private volatile long commandSentTime;
    private String firstServerLine;
    private long inventoryCloseDelay = -1L;
    private int clicksSent;
    private int clicksWhileMoving;
    private int clicksCancelled;
    private List<String> lastMenuButtons = List.of();
    private volatile long lastServerTickTime;

    public static CommandTraceComponent getInstance() {
        ComponentManager componentManager = Daamky.getInstance().getComponentManager();
        return componentManager == null ? null : componentManager.getComponent(CommandTraceComponent.class);
    }

    public void onPacketSent(Packet<?> packet) {
        if (this.isTracedPacket(packet) && this.isTracingEnabled()) {
            if (!mc.isSameThread()) {
                mc.execute(() -> this.onPacketSent(packet));
            } else {
                String string = this.extractCommand(packet);
                String string2 = mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getSimpleName();
                long l = System.currentTimeMillis();
                if (string != null) {
                    if (this.pendingCommand != null) {
                        this.reportUnanswered("before the next command");
                    }

                    LOGGER.info(
                        "CommandTrace: /{} sent | server sees: {} | screen {}, window #{} | server tick {} ms ago",
                        string,
                        ServerInputTracker.describeInput(),
                        string2,
                        mc.player.containerMenu.containerId,
                        l - this.lastServerTickTime
                    );
                    this.pendingCommand = string;
                    this.commandSentTime = l;
                    this.firstServerLine = null;
                    this.inventoryCloseDelay = -1L;
                } else if (packet instanceof ServerboundCustomClickActionPacket customClickActionC2SPacket) {
                    LOGGER.info(
                        "CommandTrace: menu button sent: {}{} | server sees: {} | screen {}",
                        customClickActionC2SPacket.id(),
                        customClickActionC2SPacket.payload().map(nbtElement -> " " + nbtElement).orElse(""),
                        ServerInputTracker.describeInput(),
                        string2
                    );
                } else if (packet instanceof ServerboundContainerClosePacket closeHandledScreenC2SPacket) {
                    LOGGER.info(
                        "CommandTrace: close of window #{} sent | server sees: {} | clicks sent {}, of them on the move {}, cancelled by modules {}",
                        closeHandledScreenC2SPacket.getContainerId(),
                        ServerInputTracker.describeInput(),
                        this.clicksSent,
                        this.clicksWhileMoving,
                        this.clicksCancelled
                    );
                    this.clicksSent = 0;
                    this.clicksWhileMoving = 0;
                    this.clicksCancelled = 0;
                } else {
                    this.clicksSent++;
                    if (!ServerInputTracker.isStandingStill()) {
                        this.clicksWhileMoving++;
                    }
                }
            }
        }
    }

    public void onPacketCancelled(Packet<?> packet) {
        if (this.isTracedPacket(packet) && this.isTracingEnabled()) {
            String string = this.extractCommand(packet);
            if (string != null) {
                LOGGER.info("CommandTrace: /{} cancelled by a module | server sees: {}", string, ServerInputTracker.describeInput());
            } else if (packet instanceof ServerboundContainerClosePacket closeHandledScreenC2SPacket) {
                LOGGER.warn("CommandTrace: close of window #{} CANCELLED by a module", closeHandledScreenC2SPacket.getContainerId());
            } else {
                if (packet instanceof ServerboundContainerClickPacket) {
                    this.clicksCancelled++;
                }
            }
        }
    }

    private boolean isTracedPacket(Packet<?> packet) {
        return this.extractCommand(packet) != null
            || packet instanceof ServerboundCustomClickActionPacket
            || packet instanceof ServerboundContainerClosePacket
            || packet instanceof ServerboundContainerClickPacket;
    }

    private String extractCommand(Packet<?> packet) {
        if (packet instanceof ServerboundChatCommandPacket) {
            return ((ServerboundChatCommandPacket)packet).command();
        } else {
            return packet instanceof ServerboundChatCommandSignedPacket ? ((ServerboundChatCommandSignedPacket)packet).command() : null;
        }
    }

    @EventHandler(priority = 500)
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive()) {
            Packet packet = packetEvent.getPacket();
            if (packet instanceof ClientboundSetTimePacket) {
                this.lastServerTickTime = System.currentTimeMillis();
            }

            boolean flag;
            label55: {
                boolean flag2;
                if (!(packet instanceof ClientboundOpenScreenPacket) && !(packet instanceof ClientboundContainerClosePacket) && !(packet instanceof ClientboundShowDialogPacket)) {
                    if (this.pendingCommand != null) {
                        flag = packet instanceof ClientboundSystemChatPacket;
                        break label55;
                    }

                    flag2 = false;
                } else {
                    flag2 = true;
                }

                flag = flag2;
            }

            if (flag && this.isTracingEnabled()) {
                long l = System.currentTimeMillis();
                if (packet instanceof ClientboundOpenScreenPacket openScreenS2CPacket) {
                    String string = String.format("window #%d \"%s\"", openScreenS2CPacket.getContainerId(), openScreenS2CPacket.getTitle().getString());
                    mc.execute(() -> this.onWindowOpened(string, l));
                } else if (packet instanceof ClientboundShowDialogPacket showDialogS2CPacket) {
                    String string2 = String.format("menu \"%s\"", showDialogS2CPacket.dialog().value().common().title().getString());
                    mc.execute(() -> this.onWindowOpened(string2, l));
                } else if (packet instanceof ClientboundContainerClosePacket closeScreenS2CPacket) {
                    mc.execute(() -> this.onWindowClosedByServer(closeScreenS2CPacket.getContainerId(), l));
                } else if (packet instanceof ClientboundSystemChatPacket gameMessageS2CPacket && !gameMessageS2CPacket.overlay()) {
                    String string3 = ChatMessageUtil.getPlainText(gameMessageS2CPacket);
                    if (!ChatMessageUtil.isPlayerMessage(string3)) {
                        mc.execute(() -> {
                            if (this.firstServerLine == null) {
                                this.firstServerLine = string3;
                            }
                        });
                    }
                }
            }
        }
    }

    private void onWindowOpened(String string, long l) {
        if (this.pendingCommand == null) {
            LOGGER.info("CommandTrace: {} opened with no command waiting", string);
        } else {
            LOGGER.info("CommandTrace: /{} -> {} after {} ms", this.pendingCommand, string, l - this.commandSentTime);
            this.pendingCommand = null;
        }
    }

    private void onWindowClosedByServer(int i, long l) {
        LOGGER.info("CommandTrace: window #{} closed by the server", i);
        if (this.pendingCommand != null && this.inventoryCloseDelay < 0L) {
            this.inventoryCloseDelay = l - this.commandSentTime;
        }
    }

    @EventHandler
    public void onTick(WorldTickEvent worldTickEvent) {
        if (this.pendingCommand != null && System.currentTimeMillis() - this.commandSentTime >= 3000L) {
            this.reportUnanswered("in 3 s");
        }
    }

    private void reportUnanswered(String string) {
        if (this.inventoryCloseDelay >= 0L) {
            LOGGER.info("CommandTrace: /{} -> no window, the server closed the inventory after {} ms", this.pendingCommand, this.inventoryCloseDelay);
            this.pendingCommand = null;
        } else if (this.firstServerLine != null) {
            LOGGER.info("CommandTrace: /{} -> no window, first server line: \"{}\"", this.pendingCommand, this.firstServerLine);
            this.pendingCommand = null;
        } else {
            LOGGER.warn(
                "CommandTrace: /{} -> NOTHING {}: no window, no close, no chat line | server tick {} ms ago, ping {} ms",
                this.pendingCommand,
                string,
                System.currentTimeMillis() - this.lastServerTickTime,
                ServerManager.getPing()
            );
            this.pendingCommand = null;
        }
    }

    @EventHandler
    public void onWorldJoin(GameJoinEvent gameJoinEvent) {
        ServerInputTracker.reset();
        this.pendingCommand = null;
        if (this.isTracingEnabled()) {
            LOGGER.info("CommandTrace: joined a world or respawned");
            List<String> strings = QuickActionsUtil.describeActions();
            if (!strings.equals(this.lastMenuButtons)) {
                this.lastMenuButtons = strings;

                for (String string : strings) {
                    LOGGER.info("CommandTrace: menu button {}", string);
                }
            }
        }
    }

    private boolean isTracingEnabled() {
        Role role = Profile.getRole();
        return role != null && role.ordinal() >= Role.ADMIN.ordinal() && mc.player != null && ServerManager.isDonut();
    }
}

package klodovka.daamky.client.feature.impl.movement;

import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.feature.component.MovementPauseComponent;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.ui.notification.NotificationType;
import klodovka.daamky.client.util.IMinecraft;
import klodovka.daamky.client.util.TickQueue;
import klodovka.daamky.client.util.chat.NotificationUtil;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.math.StopWatch;
import klodovka.daamky.client.util.network.PacketSender;
import klodovka.daamky.client.util.player.InventoryUtil;
import klodovka.daamky.client.util.player.MovementSimulator;
import klodovka.daamky.client.util.rotation.RotationUtil;

final class DamagerFlightHelper implements IMinecraft {
    private final String featureName;
    private final BooleanSetting notifyEnabled;
    private final TickQueue actionQueue = new TickQueue();
    private final StopWatch placeTimer = new StopWatch();
    private final AtomicLong lastPlaceTime = new AtomicLong();
    private boolean slotSwapped;

    void tick() {
        if ("FunTime".equals(ServerManager.getServerType())) {
            BlockPos blockPos = mc.player.blockPosition().below();
            AABB box = new AABB(blockPos).deflate(0.01);
            if (mc.level.getBlockState(blockPos).getShape(mc.level, BlockPos.ZERO).isEmpty()
                && !mc.player.getBoundingBox().intersects(box)
                && !mc.player.getBoundingBox().contains(blockPos.getX(), blockPos.getY(), blockPos.getZ())
                && mc.level.getEntities(null, box).isEmpty()) {
                if (!MovementSimulator.isRecentlyReset()) {
                    boolean flag = BlockPos.containing(MovementSimulator.simulate(2).getPosition()).getY() <= blockPos.getY();
                    boolean flag2;
                    if (this.actionQueue.isEmpty()) {
                        flag2 = MovementPauseComponent.hasPendingTasks();
                    } else {
                        flag2 = false;
                    }

                    if (flag && flag2 && this.placeTimer.hasPassedAndReset(2000.0)) {
                        int i = InventoryUtil.findHotbarIndex(Items.JIGSAW);
                        if (i != -1) {
                            Vec3 vec3d = Vec3.atCenterOf(blockPos).add(0.0, 0.5, 0.0);
                            RotationComponent.rotate(new Rotation(RotationUtil.getRotationsTo(vec3d)), 999.0F, 999.0F, 999.0F, 999.0F, 2, 12, false);
                            this.actionQueue.clear().then(() -> {
                                this.slotSwapped = true;
                                mc.player.connection.send(new ServerboundSetCarriedItemPacket(i));
                                this.sendPlace(blockPos, vec3d);
                                mc.level.setBlockAndUpdate(blockPos, Blocks.JIGSAW.defaultBlockState());
                                this.sendPlace(blockPos, vec3d);
                                this.lastPlaceTime.set(System.currentTimeMillis());
                            }).then(this::restoreSelectedSlot);
                            return;
                        }

                        if (this.notifyEnabled.getValue()) {
                            NotificationUtil.notify(
                                NotificationType.WARNING,
                                this.featureName,
                                Items.JIGSAW.getDefaultInstance(),
                                Language.translate("flight.damager.missing", "Нет блока-дамагера в быстром доступе")
                            );
                            return;
                        }
                    }
                }
            }
        }
    }

    void processQueue() {
        this.actionQueue.tick().resetIfEmpty();
    }

    void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive() && packetEvent.getPacket() instanceof ClientboundOpenScreenPacket openScreenS2CPacket) {
            if (openScreenS2CPacket.getTitle().getString().toLowerCase().contains("дамагер")) {
                long l = this.lastPlaceTime.getAndSet(0L);
                if (l != 0L && System.currentTimeMillis() - l <= 2000L) {
                    int i = openScreenS2CPacket.getContainerId();
                    ClientPacketListener clientPlayNetworkHandler = mc.getConnection();
                    packetEvent.cancel();
                    mc.execute(() -> this.closeDamagerScreen(i, clientPlayNetworkHandler));
                }
            }
        }
    }

    void reset() {
        this.actionQueue.clear();
        this.placeTimer.setElapsed(2000L);
        this.slotSwapped = false;
        this.lastPlaceTime.set(0L);
    }

    void cancel() {
        this.actionQueue.clear();
        this.restoreSelectedSlot();
        this.lastPlaceTime.set(0L);
    }

    private void closeDamagerScreen(int i, ClientPacketListener clientPlayNetworkHandler) {
        if (mc.player != null && mc.getConnection() == clientPlayNetworkHandler) {
            MovementPauseComponent.queue(() -> {
                if (mc.player != null && mc.getConnection() == clientPlayNetworkHandler) {
                    InventoryUtil.sendClickPacket(i, 14, 0, ContainerInput.QUICK_MOVE, Items.BARRIER.getDefaultInstance());
                    clientPlayNetworkHandler.send(new ServerboundContainerClosePacket(i));
                    this.placeTimer.setElapsed(2000L);
                }
            });
        }
    }

    private void restoreSelectedSlot() {
        if (this.slotSwapped && mc.player != null) {
            mc.player.connection.send(new ServerboundSetCarriedItemPacket(InventoryUtil.getSelectedSlot()));
            this.slotSwapped = false;
        }
    }

    private void sendPlace(BlockPos blockPos, Vec3 vec3d) {
        BlockHitResult blockHitResult = new BlockHitResult(vec3d, Direction.UP, blockPos, false);
        PacketSender.sendSequenced(i -> new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, blockHitResult, i));
    }

    public DamagerFlightHelper(String string, BooleanSetting booleanSetting) {
        this.featureName = string;
        this.notifyEnabled = booleanSetting;
    }
}

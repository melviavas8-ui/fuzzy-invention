package klodovka.daamky.client.command.impl;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.world.entity.player.Player;
import klodovka.daamky.client.command.Command;
import klodovka.daamky.client.command.CommandManager;
import klodovka.daamky.client.util.chat.ChatUtil;
import klodovka.daamky.client.util.player.ClipUtil;

public final class TeleportCommand extends Command {
    public TeleportCommand() {
        super("tp");
    }

    @Override
    public void execute(String[] strings) {
        if (mc.player != null && mc.level != null) {
            if (strings.length >= 3) {
                double d = ClipUtil.parseDouble(strings[0]);
                double d2 = ClipUtil.parseDouble(strings[1]);
                double d3 = ClipUtil.parseDouble(strings[2]);
                ClipUtil.teleport(d, d2, d3);
                ChatUtil.print(String.format("Телепортация на координаты: %.1f, %.1f, %.1f", d, d2, d3));
            } else if (strings.length == 1) {
                Player playerEntity = this.findPlayer(strings[0]);
                if (playerEntity == null) {
                    ChatUtil.printError("Игрок " + strings[0] + " не найден.");
                } else {
                    double d4 = this.findGroundY(playerEntity);
                    if (d4 == Double.MIN_VALUE) {
                        ChatUtil.printError("Не удалось найти твердый блок рядом с игроком " + playerEntity.getName().getString() + ".");
                    } else {
                        this.teleportWithPackets(playerEntity.getX(), d4, playerEntity.getZ(), mc.player.distanceTo(playerEntity));
                        ChatUtil.print("Телепортация к игроку " + playerEntity.getName().getString() + " выполнена.");
                        ChatUtil.print(String.format("Координаты: %.1f %.1f %.1f", playerEntity.getX(), d4, playerEntity.getZ()));
                    }
                }
            } else {
                ChatUtil.print("Используй: .tp NICK или .tp X Y Z");
            }
        }
    }

    private Player findPlayer(String string) {
        for (Player playerEntity : mc.level.players()) {
            if (playerEntity.getName().getString().equalsIgnoreCase(string)) {
                return playerEntity;
            }
        }

        return null;
    }

    private void teleportWithPackets(double d, double d2, double d3, double d4) {
        if (mc.player != null && mc.player.connection != null) {
            int i = Math.max((int)(d4 / 1000.0), 3);
            boolean flag = mc.player.horizontalCollision;

            for (int i2 = 0; i2 < i; i2++) {
                mc.player.connection.send(new StatusOnly(mc.player.onGround(), flag));
            }

            mc.player.connection.send(new Pos(d, d2, d3, false, flag));
            mc.player.setPos(d, d2, d3);
        }
    }

    private double findGroundY(Player playerEntity) {
        if (mc.level == null) {
            return Double.MIN_VALUE;
        }

        BlockPos blockPos = playerEntity.blockPosition();
        int i = mc.level.getMinY();
        int i2 = mc.level.getMaxY();

        for (int i3 = blockPos.getY() - 1; i3 >= i; i3--) {
            BlockPos blockPos2 = new BlockPos(blockPos.getX(), i3, blockPos.getZ());
            if (this.isSolid(blockPos2)) {
                return i3 + 0.25;
            }
        }

        for (int i4 = blockPos.getY() + 1; i4 <= i2; i4++) {
            BlockPos blockPos3 = new BlockPos(blockPos.getX(), i4, blockPos.getZ());
            if (this.isSolid(blockPos3)) {
                return i4 + 0.25;
            }
        }

        return Double.MIN_VALUE;
    }

    private boolean isSolid(BlockPos blockPos) {
        return mc.level == null ? false : !mc.level.getBlockState(blockPos).getCollisionShape(mc.level, blockPos).isEmpty();
    }

    @Override
    public List<String> complete(String[] strings) {
        return strings.length == 1 ? CommandManager.filterByPrefix(this.getTabPlayerNames(), strings[0]) : List.of();
    }

    private List<String> getTabPlayerNames() {
        ArrayList arrayList = new ArrayList();
        if (mc.getConnection() == null) {
            return arrayList;
        }

        for (PlayerInfo playerListEntry : mc.getConnection().getListedOnlinePlayers()) {
            arrayList.add(playerListEntry.getProfile().name());
        }

        return arrayList;
    }
}

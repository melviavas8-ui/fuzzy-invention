package klodovka.daamky.client.command.impl;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.scores.PlayerTeam;
import klodovka.daamky.client.command.Command;
import klodovka.daamky.client.command.CommandManager;
import klodovka.daamky.client.util.chat.ChatUtil;
import klodovka.daamky.client.util.chat.TextDebugUtil;

public final class PrefixCommand extends Command {
    public PrefixCommand() {
        super("prefix");
    }

    @Override
    public void execute(String[] strings) {
        if (mc.level != null && mc.getConnection() != null) {
            if (strings.length == 0) {
                ChatUtil.print("[prefix] .prefix <nick>");
            } else {
                PlayerInfo playerListEntry = this.findPlayerEntry(strings[0]);
                if (playerListEntry == null) {
                    ChatUtil.printError("[prefix] " + strings[0] + " not in tab");
                } else {
                    String string = playerListEntry.getProfile().name();
                    PlayerTeam team = mc.level.getScoreboard().getPlayersTeam(string);
                    ChatUtil.print("[prefix] " + string + " team=" + (team == null ? "-" : team.getName()));
                    if (team != null) {
                        ChatUtil.print("[prefix] prefix: " + TextDebugUtil.describeText(team.getPlayerPrefix()));
                        ChatUtil.print("[prefix] suffix: " + TextDebugUtil.describeText(team.getPlayerSuffix()));
                    }

                    ChatUtil.print("[prefix] tab: " + TextDebugUtil.describeText(playerListEntry.getTabListDisplayName()));
                }
            }
        }
    }

    private PlayerInfo findPlayerEntry(String string) {
        for (PlayerInfo playerListEntry : mc.getConnection().getListedOnlinePlayers()) {
            if (playerListEntry.getProfile().name().equalsIgnoreCase(string)) {
                return playerListEntry;
            }
        }

        return null;
    }

    @Override
    public List<String> complete(String[] strings) {
        if (strings.length <= 1 && mc.getConnection() != null) {
            ArrayList arrayList = new ArrayList();

            for (PlayerInfo playerListEntry : mc.getConnection().getListedOnlinePlayers()) {
                arrayList.add(playerListEntry.getProfile().name());
            }

            return strings.length == 0 ? CommandManager.filterByPrefix(arrayList, "") : CommandManager.filterByPrefix(arrayList, strings[0]);
        } else {
            return List.of();
        }
    }
}

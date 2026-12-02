package klodovka.daamky.client.command.impl;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.account.Account;
import klodovka.daamky.client.account.AccountManager;
import klodovka.daamky.client.command.Command;
import klodovka.daamky.client.command.CommandManager;
import klodovka.daamky.client.util.NickGeneratorUtil;
import klodovka.daamky.client.util.chat.ChatUtil;
import klodovka.daamky.client.util.network.LastServerInfo;

public final class LoginCommand extends Command {
    public LoginCommand() {
        super("login");
    }

    @Override
    public List<String> getAliases() {
        return List.of("l");
    }

    @Override
    public void execute(String[] strings) {
        if (strings.length < 1) {
            ChatUtil.print("Используй: .login NICKNAME | .login random");
        } else {
            String string = strings[0].trim();
            if (string.isEmpty()) {
                ChatUtil.printError("Ник не может быть пустым.");
            } else {
                if (string.equalsIgnoreCase("random")) {
                    string = NickGeneratorUtil.generate();
                }

                ServerData serverInfo = mc.getCurrentServer() != null ? mc.getCurrentServer() : LastServerInfo.getServerInfo();
                ServerAddress serverAddress = serverInfo != null ? ServerAddress.parseString(serverInfo.ip) : LastServerInfo.getAddress();
                if (serverInfo != null && serverAddress != null) {
                    AccountManager accountManager = Daamky.getInstance().getAccountManager();
                    Account account = this.findOrCreateAccount(accountManager, string);
                    if (!accountManager.apply(account)) {
                        ChatUtil.printError("Не удалось применить аккаунт " + string + ".");
                    } else {
                        ClientPacketListener clientPlayNetworkHandler = mc.getConnection();
                        if (clientPlayNetworkHandler != null) {
                            clientPlayNetworkHandler.getConnection().disconnect(Component.literal("Смена ника: " + string));
                        }

                        ChatUtil.print("Перезаход под ником " + string + "...");
                        mc.execute(() -> ConnectScreen.startConnecting(new TitleScreen(), mc, serverAddress, serverInfo, false, null));
                    }
                } else {
                    ChatUtil.printError("Не на сервере — сменить ник нельзя.");
                }
            }
        }
    }

    private Account findOrCreateAccount(AccountManager accountManager, String string) {
        for (Account account : accountManager.getAccounts()) {
            if (account.getType() == Account.Type.OFFLINE && account.getUsername().equalsIgnoreCase(string)) {
                return account;
            }
        }

        return accountManager.addOffline(string);
    }

    @Override
    public List<String> complete(String[] strings) {
        if (strings.length != 1) {
            return List.of();
        }

        ArrayList arrayList = new ArrayList();
        arrayList.add("random");

        for (Account account : Daamky.getInstance().getAccountManager().getAccounts()) {
            arrayList.add(account.getUsername());
        }

        return CommandManager.filterByPrefix(arrayList, strings[0]);
    }
}

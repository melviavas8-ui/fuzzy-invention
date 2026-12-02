package klodovka.daamky.client.util.chat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import klodovka.daamky.client.util.IMinecraft;

public final class ChatUtil implements IMinecraft {
    public static void print(Object object, Object... objects) {
        if (mc.player != null) {
            if (object == null) {
                print("Object is null");
            } else {
                String string = objects.length == 0 ? String.valueOf(object) : String.format(String.valueOf(object), objects);
                mc.execute(
                    () -> {
                        if (mc.player != null && mc.gui != null) {
                            MutableComponent mutableText = ChatTextUtil.createBoldColored(" Daamky client")
                                .append(Component.literal(" → ").setStyle(Style.EMPTY.withColor(ChatFormatting.WHITE)))
                                .append(Component.literal(string).setStyle(Style.EMPTY.withColor(ChatFormatting.RESET)));
                            mc.gui.hud.getChat().addClientSystemMessage(mutableText);
                        }
                    }
                );
            }
        }
    }

    public static void printError(Object object) {
        print("ERROR " + object);
    }

    public static void sendChat(String string) {
        if (mc.getConnection() != null) {
            mc.getConnection().sendCommand(string);
        }
    }
}

package klodovka.daamky.client.util.chat;

import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;

public final class ChatMessageUtil {
    private static final Pattern ERROR_PATTERN = Pattern.compile("не можете|подождать|не существует|\\b(?:can(?:['’]|no)t|wait|unknown)\\b|not exist", 66);

    private ChatMessageUtil() {
    }

    public static String getPlainText(ClientboundSystemChatPacket gameMessageS2CPacket) {
        return ChatFormatting.stripFormatting(gameMessageS2CPacket.content().getString()).strip();
    }

    public static boolean isPlayerMessage(String string) {
        return string.startsWith("<") || string.startsWith("⇄");
    }

    public static boolean isErrorMessage(String string) {
        return !isPlayerMessage(string) && ERROR_PATTERN.matcher(string).find();
    }
}

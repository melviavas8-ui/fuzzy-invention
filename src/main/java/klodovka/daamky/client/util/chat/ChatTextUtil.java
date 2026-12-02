package klodovka.daamky.client.util.chat;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

public final class ChatTextUtil {
    public static MutableComponent createBoldColored(String string) {
        MutableComponent mutableText = Component.literal("");

        for (int i = 0; i < string.length(); i++) {
            mutableText.append(Component.literal(String.valueOf(string.charAt(i))).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(15022389)).withBold(Boolean.TRUE)));
        }

        return mutableText;
    }

    private ChatTextUtil() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}

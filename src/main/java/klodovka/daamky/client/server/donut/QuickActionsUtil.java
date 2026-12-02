package klodovka.daamky.client.server.donut;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.ClickEvent.Custom;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogListDialog;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.tags.DialogTags;
import klodovka.daamky.client.util.IMinecraft;

public final class QuickActionsUtil implements IMinecraft {
    private QuickActionsUtil() {
    }

    public static boolean trigger(String string, String... strings) {
        Custom custom = findCustomAction(collectButtons(), string, strings);
        if (custom == null) {
            return false;
        }

        mc.player.connection.send(new ServerboundCustomClickActionPacket(custom.id(), custom.payload()));
        return true;
    }

    public static List<String> describeActions() {
        List<String> strings = new ArrayList<>();

        for (ActionButton dialogActionButtonData : collectButtons()) {
            ClickEvent clickEvent = getClickEvent(dialogActionButtonData);
            String string = switch (clickEvent) {
                case null -> "nothing";
                case Custom custom -> "custom " + custom.id() + custom.payload().map(nbtElement -> " " + nbtElement).orElse("");
                case ClickEvent.RunCommand runCommand -> "command " + runCommand.command();
                case ClickEvent.ShowDialog showDialog -> "submenu \"" + showDialog.dialog().value().common().title().getString() + "\"";
                default -> clickEvent.action().getSerializedName();
            };
            strings.add("\"" + getButtonLabel(dialogActionButtonData) + "\" -> " + string);
        }

        return strings;
    }

    private static Custom findCustomAction(List<ActionButton> dialogActionButtonDatas, String string, String[] strings) {
        for (ActionButton dialogActionButtonData : dialogActionButtonDatas) {
            String string2 = getButtonLabel(dialogActionButtonData);
            boolean flag;
            if (!string2.equalsIgnoreCase(string)) {
                flag = Arrays.stream(strings).anyMatch(string2::equalsIgnoreCase);
            } else {
                flag = true;
            }

            if (flag) {
                ClickEvent clickEvent = getClickEvent(dialogActionButtonData);
                if (clickEvent instanceof Custom) {
                    return (Custom)clickEvent;
                }
            }
        }

        for (ActionButton dialogActionButtonData2 : dialogActionButtonDatas) {
            if (getClickEvent(dialogActionButtonData2) instanceof Custom custom && matchesActionId(custom, string)) {
                return custom;
            }
        }

        return null;
    }

    private static boolean matchesActionId(Custom custom, String string) {
        String string2 = custom.id().getPath().toLowerCase(Locale.ROOT);
        boolean flag;
        if (!string2.equals(string)) {
            flag = string2.endsWith("/" + string);
        } else {
            flag = true;
        }

        return custom.payload().orElse(null) instanceof CompoundTag nbtCompound
                && nbtCompound.keySet().stream().anyMatch(string3 -> nbtCompound.getStringOr(string3, "").equalsIgnoreCase(string))
            || flag;
    }

    private static ClickEvent getClickEvent(ActionButton dialogActionButtonData) {
        return dialogActionButtonData.action().flatMap(dialogAction -> dialogAction.createAction(Map.of())).orElse(null);
    }

    private static String getButtonLabel(ActionButton dialogActionButtonData) {
        return ChatFormatting.stripFormatting(dialogActionButtonData.button().label().getString()).strip();
    }

    private static List<ActionButton> collectButtons() {
        ArrayList arrayList = new ArrayList();
        if (mc.player == null) {
            return arrayList;
        }

        Registry registry = mc.player.connection.registryAccess().lookupOrThrow(Registries.DIALOG);
        Iterator iterator2 = registry.getTagOrEmpty(DialogTags.PAUSE_SCREEN_ADDITIONS).iterator();

        while (iterator2.hasNext()) {
            collectFromDialog((Dialog)((Holder)iterator2.next()).value(), arrayList, 0);
        }

        return arrayList;
    }

    private static void collectFromDialog(Dialog dialog, List<ActionButton> dialogActionButtonDatas, int i) {
        if (dialog instanceof MultiActionDialog multiActionDialog && multiActionDialog.common().inputs().isEmpty()) {
            dialogActionButtonDatas.addAll(multiActionDialog.actions());
        }

        if (dialog instanceof DialogListDialog dialogListDialog && i < 3) {
            Iterator iterator2 = dialogListDialog.dialogs().iterator();

            while (iterator2.hasNext()) {
                collectFromDialog((Dialog)((Holder)iterator2.next()).value(), dialogActionButtonDatas, i + 1);
            }
        }
    }
}

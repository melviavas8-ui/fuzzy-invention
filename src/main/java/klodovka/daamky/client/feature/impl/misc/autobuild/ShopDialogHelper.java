package klodovka.daamky.client.feature.impl.misc.autobuild;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.ClickEvent.Custom;
import net.minecraft.network.chat.ClickEvent.RunCommand;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.ConfirmationDialog;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.Input;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.Action.ValueGetter;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.ItemBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.dialog.input.BooleanInput;
import net.minecraft.server.dialog.input.InputControl;
import net.minecraft.server.dialog.input.NumberRangeInput;
import net.minecraft.server.dialog.input.SingleOptionInput;
import net.minecraft.server.dialog.input.TextInput;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import java.util.Map.Entry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import klodovka.daamky.api.mixin.accessor.PlayerListHudAccessor;
import klodovka.daamky.client.server.donut.DonutPriceUtil;
import klodovka.daamky.client.util.IMinecraft;
import klodovka.daamky.client.util.player.InventoryUtil;

final class ShopDialogHelper implements IMinecraft {
    private static final Logger LOGGER = LoggerFactory.getLogger(ShopDialogHelper.class);
    private static final Set<String> CANCEL_LABELS = Set.of("no", "нет", "cancel", "отмена");
    private final Set<String> dumpedKeys = new HashSet<>();
    private Map<String, String> englishNames;

    long getBalance() {
        Component text = ((PlayerListHudAccessor)mc.gui.hud.getTabList()).daamky$getFooter();
        return text == null ? -1L : DonutPriceUtil.parsePrice(ChatFormatting.stripFormatting(text.getString()));
    }

    boolean canAfford(long l) {
        long l2 = this.getBalance();
        return l2 < 0L || l <= l2 + DonutPriceUtil.getPriceStep(l2);
    }

    boolean canInteract() {
        return !mc.player.isShiftKeyDown() && !InventoryUtil.isMovementActive();
    }

    String getEnglishName(Item item) {
        if (this.englishNames == null) {
            this.englishNames = this.loadEnglishNames();
        }

        String string = this.englishNames.get(item.getDescriptionId());
        return string != null ? string : BuiltInRegistries.ITEM.getKey(item).getPath().replace('_', ' ');
    }

    private Map<String, String> loadEnglishNames() {
        HashMap hashMap = new HashMap();
        Optional optional = mc.getResourceManager().getResource(Identifier.withDefaultNamespace("lang/en_us.json"));
        if (optional.isEmpty()) {
            return hashMap;
        }

        try (BufferedReader bufferedReader = ((Resource)optional.get()).openAsReader()) {
            JsonObject jsonObject = JsonParser.parseReader(bufferedReader).getAsJsonObject();

            for (Entry entry : jsonObject.entrySet()) {
                boolean flag = ((String)entry.getKey()).startsWith("block.minecraft.") || ((String)entry.getKey()).startsWith("item.minecraft.");
                if (flag) {
                    hashMap.put((String)entry.getKey(), ((JsonElement)entry.getValue()).getAsString());
                }
            }
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("AutoBuild: english item names are unavailable", exception);
        }

        return hashMap;
    }

    List<ActionButton> getButtons(Dialog dialog) {
        if (dialog instanceof MultiActionDialog) {
            return ((MultiActionDialog)dialog).actions();
        } else {
            return dialog instanceof ConfirmationDialog confirmationDialog ? List.of(confirmationDialog.yesButton(), confirmationDialog.noButton()) : List.of();
        }
    }

    String getButtonLabel(ActionButton dialogActionButtonData) {
        String string = ChatFormatting.stripFormatting(dialogActionButtonData.button().label().getString());
        return string.substring(string.lastIndexOf(93) + 1).strip();
    }

    ActionButton findConfirmButton(Dialog dialog2) {
        List<ActionButton> dialogActionButtonDatas = this.getButtons(dialog2);
        boolean flag;
        if (dialogActionButtonDatas.size() <= 3) {
            flag = dialogActionButtonDatas.stream().anyMatch(this::isCancelButton);
        } else {
            flag = false;
        }

        return flag ? dialogActionButtonDatas.stream().filter(dialogActionButtonData -> !this.isCancelButton(dialogActionButtonData)).findFirst().orElse(null) : null;
    }

    ActionButton findCancelButton(Dialog dialog) {
        List<ActionButton> dialogActionButtonDatas = this.getButtons(dialog);
        return dialogActionButtonDatas.size() <= 3 ? dialogActionButtonDatas.stream().filter(this::isCancelButton).findFirst().orElse(null) : null;
    }

    private boolean isCancelButton(ActionButton dialogActionButtonData) {
        ClickEvent clickEvent = dialogActionButtonData.action().flatMap(dialogAction -> dialogAction.createAction(Map.of())).orElse(null);
        String string = clickEvent instanceof Custom && ((Custom)clickEvent).payload().orElse(null) instanceof CompoundTag nbtCompound
            ? nbtCompound.getStringOr("args", "").toLowerCase(Locale.ROOT)
            : "";
        return CANCEL_LABELS.contains(this.getButtonLabel(dialogActionButtonData).toLowerCase(Locale.ROOT)) || string.equals("cancel") || string.endsWith(" no");
    }

    long getDialogPrice(Dialog dialog) {
        for (DialogBody dialogBody : dialog.common().body()) {
            Component text = dialogBody instanceof PlainMessage
                ? ((PlainMessage)dialogBody).contents()
                : (dialogBody instanceof ItemBody ? ((ItemBody)dialogBody).description().map(PlainMessage::contents).orElse(null) : null);
            long l = text == null ? -1L : DonutPriceUtil.parsePrice(ChatFormatting.stripFormatting(text.getString()));
            if (l >= 0L) {
                return l;
            }
        }

        return -1L;
    }

    int getDialogItemCount(Dialog dialog) {
        for (DialogBody dialogBody : dialog.common().body()) {
            if (dialogBody instanceof ItemBody) {
                return ((ItemBody)dialogBody).item().count();
            }
        }

        return 0;
    }

    Map<String, String> fillTextInputs(Dialog dialog, String string) {
        HashMap hashMap = new HashMap();

        for (Input dialogInput : dialog.common().inputs()) {
            if (dialogInput.control() instanceof TextInput) {
                hashMap.put(dialogInput.key(), string);
            }
        }

        return hashMap;
    }

    boolean clickButton(Dialog dialog2, ActionButton dialogActionButtonData, Map<String, String> map) {
        Map<String, ValueGetter> map2 = new HashMap<>();

        for (Input dialogInput : dialog2.common().inputs()) {
            String string = (String)map.get(dialogInput.key());
            map2.put(dialogInput.key(), string != null ? ValueGetter.of(string) : defaultInputValue(dialogInput.control()));
        }

        ClickEvent clickEvent = dialogActionButtonData.action().flatMap(dialogAction -> dialogAction.createAction(map2)).orElse(null);
        if (clickEvent instanceof Custom custom) {
            mc.player.connection.send(new ServerboundCustomClickActionPacket(custom.id(), custom.payload()));
        } else if (clickEvent instanceof RunCommand runCommand) {
            mc.player.connection.sendCommand(runCommand.command().startsWith("/") ? runCommand.command().substring(1) : runCommand.command());
        }

        this.closeDialog();
        return clickEvent instanceof Custom || clickEvent instanceof RunCommand;
    }

    private static ValueGetter defaultInputValue(InputControl control) {
        switch (control) {
            case TextInput text:
                return ValueGetter.of(text.initial());
            case BooleanInput bool:
                if (bool.initial()) {
                    return inputValue(bool.onTrue(), ByteTag.valueOf(bool.initial()));
                }
                return inputValue(bool.onFalse(), ByteTag.valueOf(bool.initial()));
            case NumberRangeInput range:
                float value = range.rangeInfo().computeScaledValue(range.rangeInfo().initialSliderValue());
                if ((float)(int)value == value) {
                    return inputValue(Integer.toString((int)value), FloatTag.valueOf(value));
                }
                return inputValue(Float.toString(value), FloatTag.valueOf(value));
            case SingleOptionInput option:
                return ValueGetter.of(option.initial().orElse(option.entries().getFirst()).id());
            default:
                return ValueGetter.of("");
        }
    }

    private static ValueGetter inputValue(final String string, final Tag nbtElement) {
        return new ValueGetter() {
            @Override
            public String asTemplateSubstitution() {
                return string;
            }

            @Override
            public Tag asTag() {
                return nbtElement;
            }
        };
    }

    void closeDialog() {
        if (mc.gui.screen() instanceof DialogScreen dialogScreen) {
            mc.gui.setScreen(dialogScreen.previousScreen());
        }
    }

    void dumpScreen(String string, AbstractContainerMenu screenHandler) {
        if (this.dumpedKeys.add(string)) {
            StringBuilder builder = new StringBuilder();
            int i = screenHandler instanceof ChestMenu ? ((ChestMenu)screenHandler).getRowCount() * 9 : 0;

            for (int i2 = 0; i2 < i; i2++) {
                ItemStack itemStack = screenHandler.getSlot(i2).getItem();
                if (!itemStack.isEmpty()) {
                    builder.append("\n  ")
                        .append(i2)
                        .append(": ")
                        .append(itemStack.getCount())
                        .append("x ")
                        .append(BuiltInRegistries.ITEM.getKey(itemStack.getItem()))
                        .append(" \"")
                        .append(itemStack.getHoverName().getString())
                        .append('"');
                    ItemLore loreComponent = itemStack.get(DataComponents.LORE);
                    if (loreComponent != null) {
                        for (Component text : loreComponent.lines()) {
                            builder.append(" | ").append(text.getString());
                        }
                    }
                }
            }

            String string2 = mc.gui.screen() == null ? "" : mc.gui.screen().getTitle().getString();
            LOGGER.info("AutoBuild: {}, window \"{}\":{}", string, string2, builder);
        }
    }

    void dumpDialog(String string, Dialog dialog2) {
        if (this.dumpedKeys.add(string)) {
            List list = this.getButtons(dialog2);
            StringBuilder builder = new StringBuilder();
            int i = Math.min(list.size(), 6);

            for (int i2 = 0; i2 < i; i2++) {
                ActionButton dialogActionButtonData = (ActionButton)list.get(i2);
                builder.append("\n  \"")
                    .append(this.getButtonLabel(dialogActionButtonData))
                    .append("\" -> ")
                    .append(dialogActionButtonData.action().flatMap(dialogAction -> dialogAction.createAction(Map.of())).orElse(null));
            }

            LOGGER.info(
                "AutoBuild: {}, dialog \"{}\", price {}, {} buttons:{}", string, dialog2.common().title().getString(), this.getDialogPrice(dialog2), list.size(), builder
            );
        }
    }
}

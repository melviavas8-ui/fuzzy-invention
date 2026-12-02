package klodovka.daamky.api.mixin.screen;

import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.api.mixin.accessor.ChatInputSuggestorAccessor;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.command.CommandManager;
import klodovka.daamky.client.party.PartyCommandCompletion;

@Mixin(CommandSuggestions.class)
public abstract class ChatInputSuggestorMixin {
    @Shadow
    @Final
    private EditBox input;

    @Shadow
    public abstract void hide();

    @Shadow
    public abstract void showSuggestions(boolean flag);

    @Shadow
    public abstract void setAllowSuggestions(boolean flag);

    @Inject(method = "updateCommandInfo", at = @At("TAIL"))
    private void daamky$commandPopup(CallbackInfo callbackInfo) {
        CommandManager commandManager = Daamky.getInstance().getCommandManager();
        if (commandManager != null) {
            String string = this.input.getValue();
            if (string != null) {
                if (string.startsWith("/")) {
                    this.daamky$partyLogins(string);
                } else if (string.startsWith(".")) {
                    CommandManager.Suggestions suggestions = commandManager.getSuggestions(string, this.input.getCursorPosition());
                    if (suggestions != null && !suggestions.values().isEmpty()) {
                        this.daamky$showSuggestions(suggestions.start(), suggestions.end(), suggestions.values());
                    } else {
                        this.hide();
                    }
                }
            }
        }
    }

    @Unique
    private void daamky$partyLogins(String string) {
        PartyCommandCompletion.Suggestion suggestion = PartyCommandCompletion.suggest(string, Math.min(this.input.getCursorPosition(), string.length()));
        if (suggestion != null) {
            this.daamky$showSuggestions(suggestion.start(), suggestion.end(), suggestion.logins());
        }
    }

    @Unique
    private void daamky$showSuggestions(int i, int i2, List<String> strings) {
        ArrayList arrayList = new ArrayList();
        StringRange stringRange = StringRange.between(i, i2);

        for (String string : strings) {
            arrayList.add(new Suggestion(stringRange, string));
        }

        this.setAllowSuggestions(true);
        ((ChatInputSuggestorAccessor)this).daamky$setPendingSuggestions(CompletableFuture.completedFuture(new Suggestions(stringRange, arrayList)));
        this.showSuggestions(false);
    }
}

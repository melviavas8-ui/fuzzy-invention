package klodovka.daamky.api.mixin.accessor;

import com.mojang.brigadier.suggestion.Suggestions;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.components.CommandSuggestions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CommandSuggestions.class)
public interface ChatInputSuggestorAccessor {
    @Accessor("pendingSuggestions")
    void daamky$setPendingSuggestions(CompletableFuture<Suggestions> completableFuture);
}

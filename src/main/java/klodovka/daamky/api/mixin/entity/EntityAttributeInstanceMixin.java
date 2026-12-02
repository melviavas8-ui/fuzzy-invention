package klodovka.daamky.api.mixin.entity;

import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AttributeInstance.class)
public class EntityAttributeInstanceMixin {
    @Mutable
    @Shadow
    @Final
    private Map<Identifier, AttributeModifier> modifierById;

    @Inject(method = {"addModifier", "addTransientModifier"}, at = @At("HEAD"), require = 0)
    private void onAddModifier(AttributeModifier entityAttributeModifier, CallbackInfo callbackInfo) {
        if (this.modifierById instanceof Object2ObjectArrayMap && this.modifierById.size() >= 16) {
            this.modifierById = new Object2ObjectOpenHashMap<>(this.modifierById);
        }
    }
}

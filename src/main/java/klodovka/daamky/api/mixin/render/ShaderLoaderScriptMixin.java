package klodovka.daamky.api.mixin.render;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.script.ScriptShaders;

@Mixin(ShaderManager.Configs.class)
public class ShaderLoaderScriptMixin {
    @Inject(method = "getShader", at = @At("HEAD"), cancellable = true)
    private void daamky$scriptShaderSource(Identifier identifier, ShaderType shaderType, CallbackInfoReturnable<String> callbackInfoReturnable) {
        String string = ScriptShaders.getShaderSource(identifier, shaderType);
        if (string != null) {
            callbackInfoReturnable.setReturnValue(string);
        }
    }
}

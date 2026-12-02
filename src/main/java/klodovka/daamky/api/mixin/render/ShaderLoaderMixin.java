package klodovka.daamky.api.mixin.render;

import java.util.List;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import klodovka.daamky.client.ClientInfo;

@Mixin(ShaderManager.class)
public class ShaderLoaderMixin {
    private static final Logger LOGGER = LoggerFactory.getLogger(ClientInfo.MOD_ID);

    @Redirect(method = "apply", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean daamky$skipOwnFailedPipeline(List<Object> objects, Object object) {
        if (object instanceof Identifier identifier && ClientInfo.MOD_ID.equals(identifier.getNamespace())) {
            LOGGER.error("Shader pipeline '{}' failed to compile on this GPU/driver; skipping it so the client stays usable (this effect won't render).", identifier);
            return false;
        } else {
            return objects.add(object);
        }
    }
}

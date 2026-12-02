package klodovka.daamky.api.mixin.accessor;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Camera.class)
public interface CameraAccessor {
    @Accessor("detached")
    boolean daamky$isThirdPerson();

    @Accessor("detached")
    void daamky$setThirdPerson(boolean flag);

    @Accessor("depthFar")
    float daamky$getDepthFar();
}

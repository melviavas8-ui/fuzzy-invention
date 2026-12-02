package klodovka.daamky.api.mixin.render;

import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import klodovka.daamky.api.duck.TumbleState;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStateMixin implements TumbleState {
    @Unique
    private boolean daamky$tumbling;
    @Unique
    private float daamky$tumblePitch;

    @Override
    public boolean daamky$tumbling() {
        return this.daamky$tumbling;
    }

    @Override
    public void daamky$setTumbling(boolean flag) {
        this.daamky$tumbling = flag;
    }

    @Override
    public float daamky$tumblePitch() {
        return this.daamky$tumblePitch;
    }

    @Override
    public void daamky$setTumblePitch(float f) {
        this.daamky$tumblePitch = f;
    }
}

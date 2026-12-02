package klodovka.daamky.api.mixin.render;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import klodovka.daamky.api.duck.ChinaHatHolder;
import klodovka.daamky.api.duck.LabelHideable;
import klodovka.daamky.api.duck.TransparentAlphaHolder;
import klodovka.daamky.client.render.ChinaHatPhysics;

@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateMixin implements ChinaHatHolder, LabelHideable, TransparentAlphaHolder {
    @Unique
    private float daamky$transparentAlpha = 1.0F;
    @Unique
    private boolean daamky$hideLabel;
    @Unique
    private ChinaHatPhysics daamky$chinaHat;
    @Unique
    private boolean daamky$chinaHatHelmet;

    @Override
    public float daamky$getTransparentAlpha() {
        return this.daamky$transparentAlpha;
    }

    @Override
    public void daamky$setTransparentAlpha(float f) {
        this.daamky$transparentAlpha = f;
    }

    @Override
    public boolean daamky$hideLabel() {
        return this.daamky$hideLabel;
    }

    @Override
    public void daamky$setHideLabel(boolean flag) {
        this.daamky$hideLabel = flag;
    }

    @Override
    public ChinaHatPhysics daamky$chinaHat() {
        return this.daamky$chinaHat;
    }

    @Override
    public void daamky$setChinaHat(ChinaHatPhysics chinaHatPhysics) {
        this.daamky$chinaHat = chinaHatPhysics;
    }

    @Override
    public boolean daamky$chinaHatHelmet() {
        return this.daamky$chinaHatHelmet;
    }

    @Override
    public void daamky$setChinaHatHelmet(boolean flag) {
        this.daamky$chinaHatHelmet = flag;
    }
}

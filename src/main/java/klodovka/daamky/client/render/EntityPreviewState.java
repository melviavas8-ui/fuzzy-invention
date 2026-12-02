package klodovka.daamky.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Consumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public record EntityPreviewState(
    EntityRenderState renderState,
    Vector3f translation,
    Quaternionf rotation,
    @Nullable Quaternionf overrideCameraAngle,
    @Nullable Consumer<PoseStack> overlay,
    float alpha,
    int x0,
    int y0,
    int x1,
    int y1,
    float scale,
    int glowTint,
    float glowRadius,
    int chamsTint,
    int chamsStyle,
    float chamsSpeed,
    float chamsScale,
    boolean hideModel,
    @Nullable ScreenRectangle scissorArea,
    @Nullable ScreenRectangle bounds
) implements PictureInPictureRenderState {
    public EntityPreviewState(
        EntityRenderState entityRenderState,
        Vector3f vector3f,
        Quaternionf quaternionf,
        @Nullable Quaternionf quaternionf2,
        @Nullable Consumer<PoseStack> consumer,
        float f,
        int i,
        int i2,
        int i3,
        int i4,
        float f2,
        int i5,
        float f3,
        int i6,
        int i7,
        float f4,
        float f5,
        boolean flag,
        @Nullable ScreenRectangle screenRect
    ) {
        this(
            entityRenderState,
            vector3f,
            quaternionf,
            quaternionf2,
            consumer,
            f,
            i,
            i2,
            i3,
            i4,
            f2,
            i5,
            f3,
            i6,
            i7,
            f4,
            f5,
            flag,
            screenRect,
            PictureInPictureRenderState.getBounds(i, i2, i3, i4, screenRect)
        );
    }

    public EntityPreviewState(
        EntityRenderState entityRenderState,
        Vector3f vector3f,
        Quaternionf quaternionf,
        @Nullable Quaternionf quaternionf2,
        @Nullable Consumer<PoseStack> consumer,
        float f,
        int i,
        int i2,
        int i3,
        int i4,
        float f2,
        int i5,
        float f3,
        int i6,
        int i7,
        float f4,
        float f5,
        @Nullable ScreenRectangle screenRect
    ) {
        this(entityRenderState, vector3f, quaternionf, quaternionf2, consumer, f, i, i2, i3, i4, f2, i5, f3, i6, i7, f4, f5, false, screenRect);
    }
}

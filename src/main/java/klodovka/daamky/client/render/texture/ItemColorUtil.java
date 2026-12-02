package klodovka.daamky.client.render.texture;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import klodovka.daamky.api.mixin.accessor.SpriteContentsAccessor;
import klodovka.daamky.client.util.color.ColorUtil;

public final class ItemColorUtil {
    private static final Map<Item, Integer> CACHE = new HashMap<>();
    private static final ItemStackRenderState RENDER_STATE = new ItemStackRenderState();
    private static final int MIN_ALPHA = 16;

    private ItemColorUtil() {
    }

    public static int getAverageColor(ItemStack itemStack) {
        if (itemStack != null && !itemStack.isEmpty()) {
            Item item = itemStack.getItem();
            Integer integer = CACHE.get(item);
            if (integer != null) {
                return integer;
            }

            Integer integer2 = computeAverageColor(itemStack);
            if (integer2 == null) {
                return ColorUtil.WHITE;
            }

            CACHE.put(item, integer2);
            return integer2;
        } else {
            return ColorUtil.WHITE;
        }
    }

    private static Integer computeAverageColor(ItemStack itemStack) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.level == null) {
            return null;
        }

        minecraftClient.getItemModelResolver().updateForTopItem(RENDER_STATE, itemStack, ItemDisplayContext.GUI, minecraftClient.level, null, 0);
        net.minecraft.client.resources.model.sprite.Material.Baked particleMaterial = RENDER_STATE.pickParticleMaterial(RandomSource.create());
        TextureAtlasSprite sprite = particleMaterial != null ? particleMaterial.sprite() : null;
        if (sprite == null) {
            return null;
        }

        NativeImage nativeImage = ((SpriteContentsAccessor)sprite.contents()).daamky$getImage();
        if (nativeImage == null) {
            return null;
        }

        long l = 0L;
        long l2 = 0L;
        long l3 = 0L;
        long l4 = 0L;
        int i = nativeImage.getWidth();
        int i2 = nativeImage.getHeight();

        for (int i3 = 0; i3 < i2; i3++) {
            for (int i4 = 0; i4 < i; i4++) {
                int i5 = nativeImage.getPixel(i4, i3);
                if (ColorUtil.alpha(i5) >= 16) {
                    l += ColorUtil.red(i5);
                    l2 += ColorUtil.green(i5);
                    l3 += ColorUtil.blue(i5);
                    l4++;
                }
            }
        }

        return l4 == 0L ? null : ColorUtil.rgb((int)(l / l4), (int)(l2 / l4), (int)(l3 / l4));
    }
}

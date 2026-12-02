package klodovka.daamky.api.mixin.accessor;

import net.minecraft.world.level.biome.BiomeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BiomeManager.class)
public interface BiomeAccessAccessor {
    @Accessor("biomeZoomSeed")
    long daamky$getSeed();
}

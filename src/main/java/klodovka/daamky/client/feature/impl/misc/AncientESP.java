package klodovka.daamky.client.feature.impl.misc;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.GameJoinEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.RenderEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.render.world.Render3DUtil;
import klodovka.daamky.client.setting.ColorSetting;
import klodovka.daamky.client.util.color.ColorUtil;

@FeatureInfo(
    name = "AncientESP",
    description = "feature.impl.misc.ancientesp",
    displayName = "feature.impl.misc.ancientesp",
    category = Category.VISUALS,
    subcategory = Subcategory.HIGHLIGHTS
)
public final class AncientESP extends Feature {
    private final ColorSetting color = new ColorSetting("ancientesp.color", -2069973);
    private final Set<BlockPos> debrisPositions = ConcurrentHashMap.newKeySet();

    @Override
    public void onEnable() {
        super.onEnable();
        this.debrisPositions.clear();
    }

    @EventHandler
    public void onPacket(PacketEvent event) {
        if (!event.isReceive()) {
            return;
        }

        switch (event.getPacket()) {
            case ClientboundSectionBlocksUpdatePacket packet -> packet.runUpdates(this::updateDebrisPosition);
            case ClientboundBlockUpdatePacket packet -> this.updateDebrisPosition(packet.getPos(), packet.getBlockState());
            default -> {
            }
        }
    }

    @EventHandler
    public void onWorldChange(GameJoinEvent gameJoinEvent) {
        this.debrisPositions.clear();
    }

    @EventHandler
    public void onRender3D(RenderEvent renderEvent) {
        if (renderEvent.isWorld() && mc.level != null && !this.debrisPositions.isEmpty()) {
            int i = this.color.getValue();
            int i2 = ColorUtil.multiplyAlpha(i, 0.25F);

            for (BlockPos blockPos : this.debrisPositions) {
                if (mc.level.getBlockState(blockPos).is(Blocks.ANCIENT_DEBRIS)) {
                    Render3DUtil.drawBox(renderEvent.getMatrices(), new AABB(blockPos), i, i2);
                } else {
                    this.debrisPositions.remove(blockPos);
                }
            }
        }
    }

    private void updateDebrisPosition(BlockPos blockPos, BlockState blockState) {
        if (blockState.is(Blocks.ANCIENT_DEBRIS)) {
            this.debrisPositions.add(blockPos.immutable());
        } else {
            this.debrisPositions.remove(blockPos);
        }
    }
}

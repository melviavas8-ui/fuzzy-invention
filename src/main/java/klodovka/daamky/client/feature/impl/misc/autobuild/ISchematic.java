package klodovka.daamky.client.feature.impl.misc.autobuild;

import java.util.List;
import net.minecraft.world.level.block.state.BlockState;

public interface ISchematic {
    boolean inSchematic(int x, int y, int z, BlockState blockState);
    BlockState desiredState(int x, int y, int z, BlockState blockState, List<BlockState> blockStates);
    void reset();
    int widthX();
    int heightY();
    int lengthZ();
}

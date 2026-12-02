package klodovka.daamky.client.feature.impl.misc.autobuild;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.world.level.block.state.BlockState;

public final class BaritoneBuilderControl {
    private final BooleanSupplier activeSupplier;
    private final Set<BlockState> missingStates = new HashSet<>();
    private final Set<BlockState> missingStatesView = Collections.unmodifiableSet(this.missingStates);
    private boolean doneBuilding;
    private boolean parseFailed;

    public BaritoneBuilderControl(BooleanSupplier booleanSupplier) {
        this.activeSupplier = booleanSupplier;
    }

    public void saveSettings() {
    }

    public void restoreSettings() {
    }

    public void applyBuildSettings(boolean flag, boolean flag2, String string) {
    }

    public void applyMovementSettings(int i, boolean flag, float f) {
    }

    public void reset() {
        this.doneBuilding = false;
        this.resetMissing();
    }

    public void resetMissing() {
        this.missingStates.clear();
        this.parseFailed = false;
    }

    public Set<BlockState> getMissingStates() {
        return this.missingStatesView;
    }

    public boolean isDoneBuilding() {
        return this.doneBuilding;
    }

    public boolean isParseFailed() {
        return this.parseFailed;
    }
}

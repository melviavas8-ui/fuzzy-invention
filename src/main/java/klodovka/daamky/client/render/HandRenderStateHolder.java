package klodovka.daamky.client.render;

import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;

public final class HandRenderStateHolder {
    private static volatile float partialTicks;
    private static volatile PlayerRenderState playerState;
    private static volatile FirstPersonHandsAndItemsRenderState handsState;

    private HandRenderStateHolder() {
    }

    public static void capture(float f, PlayerRenderState playerRenderState, FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState) {
        partialTicks = f;
        playerState = playerRenderState;
        handsState = firstPersonHandsAndItemsRenderState;
    }

    public static float getPartialTicks() {
        return partialTicks;
    }

    public static PlayerRenderState getPlayerState() {
        return playerState;
    }

    public static FirstPersonHandsAndItemsRenderState getHandsState() {
        return handsState;
    }
}

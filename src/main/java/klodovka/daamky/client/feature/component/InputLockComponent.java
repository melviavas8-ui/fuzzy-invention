package klodovka.daamky.client.feature.component;

import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.feature.FeatureComponent;
import klodovka.daamky.client.ui.clickgui.ClickGuiScreen;

public final class InputLockComponent extends FeatureComponent {
    @EventHandler(priority = -500)
    public void onMoveInput(MoveInputEvent moveInputEvent) {
        if (ClickGuiScreen.isTypingText()) {
            moveInputEvent.setCancelled(true);
        }
    }
}

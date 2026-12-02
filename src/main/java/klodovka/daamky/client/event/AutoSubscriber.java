package klodovka.daamky.client.event;

import klodovka.daamky.client.Daamky;

public abstract class AutoSubscriber {
    protected AutoSubscriber() {
        Daamky.getEventBus().subscribe(this);
    }
}

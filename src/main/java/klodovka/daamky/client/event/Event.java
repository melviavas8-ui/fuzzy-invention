package klodovka.daamky.client.event;

import klodovka.daamky.client.Daamky;

public class Event {
    public void post() {
        if (this instanceof Cancellable cancellable) {
            Daamky.getEventBus().postCancellable(cancellable);
        } else {
            Daamky.getEventBus().post(this);
        }
    }
}

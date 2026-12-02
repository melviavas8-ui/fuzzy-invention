package klodovka.daamky.api.duck;

public interface TumbleState {
    boolean daamky$tumbling();

    void daamky$setTumbling(boolean flag);

    float daamky$tumblePitch();

    void daamky$setTumblePitch(float f);
}

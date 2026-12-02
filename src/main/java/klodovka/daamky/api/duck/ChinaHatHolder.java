package klodovka.daamky.api.duck;

import klodovka.daamky.client.render.ChinaHatPhysics;

public interface ChinaHatHolder {
    ChinaHatPhysics daamky$chinaHat();

    void daamky$setChinaHat(ChinaHatPhysics chinaHatPhysics);

    boolean daamky$chinaHatHelmet();

    void daamky$setChinaHatHelmet(boolean flag);
}

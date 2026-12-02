package klodovka.daamky.client.ui.clickgui.search;

import klodovka.daamky.client.feature.Module;
import klodovka.daamky.client.setting.Setting;

public record SearchResult(String chain, String module, String values, Module feature, Setting<?> setting, boolean openSetting) {
    public boolean isModule() {
        return this.setting == null;
    }
}

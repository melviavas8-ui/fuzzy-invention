package klodovka.daamky.client.feature.impl.render.esp;

import klodovka.daamky.client.feature.impl.render.EspElement;
import klodovka.daamky.client.render.texture.Icon;
import klodovka.daamky.client.script.Script;
import klodovka.daamky.client.setting.Setting;

public abstract class ScriptEspElement extends EspElement {
    private final Script script;
    private final String alias;
    private final Icon icon;

    protected ScriptEspElement(Script script2, String string, boolean flag, EspTargetType espTargetType, String string2, Icon icon2) {
        super(string, flag, espTargetType);
        this.script = script2;
        this.alias = string2;
        this.icon = icon2;
    }

    public Script getScript() {
        return this.script;
    }

    public void registerSetting(Setting<?> setting) {
        this.settings.add(setting);
    }

    @Override
    public boolean isActive() {
        return this.script.isActive() && super.isActive();
    }

    @Override
    public Icon getIcon() {
        return this.icon;
    }

    @Override
    public String getAlias() {
        return this.alias;
    }
}

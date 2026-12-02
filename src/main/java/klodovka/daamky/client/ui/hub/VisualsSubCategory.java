package klodovka.daamky.client.ui.hub;

import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.render.texture.Icon;

public enum VisualsSubCategory implements SubCategory {
    PLAYER(Icon.USERS, "category.visuals.player", "Player"),
    WORLD(Icon.GLOBE, "category.visuals.world", "World");

    private final Icon icon;
    private final String translationKey;
    private final String defaultName;

    public static VisualsSubCategory fromSubcategory(Subcategory subcategory) {
        return subcategory != Subcategory.ENTITIES && subcategory != Subcategory.HAND ? WORLD : PLAYER;
    }

    @Override
    public String getDisplayName() {
        return Language.translate(this.translationKey, this.defaultName);
    }

    VisualsSubCategory(Icon icon2, String string, String string2) {
        this.icon = icon2;
        this.translationKey = string;
        this.defaultName = string2;
    }

    @Override
    public Icon getIcon() {
        return this.icon;
    }
}

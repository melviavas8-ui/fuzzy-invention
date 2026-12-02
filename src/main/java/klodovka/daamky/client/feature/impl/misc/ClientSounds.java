package klodovka.daamky.client.feature.impl.misc;

import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.sounds.ClientSoundManager;

/** Daamky 1.1 ClientSounds port. GUI call sites can use the static allow/play methods. */
@FeatureInfo(
    name = "Client Sounds",
    description = "Client sounds for module and interface actions.",
    displayName = "Client Sounds",
    category = Category.MISC,
    subcategory = Subcategory.MISC_CLIENT
)
public final class ClientSounds extends Feature {
    private static final long DEBOUNCE_MS = 120L;
    private static final float UI_VOLUME_MULTIPLIER = 2.5F;
    private static long lastOpening, lastClosing, lastCategory;
    private final ModeSetting soundType = new ModeSetting("Sound Type", new String[]{"New", "Old", "Alternative"});
    private final NumberSetting volume = new NumberSetting("Volume", 1.0F, 0.0F, 1.0F, 0.05F);
    private final NumberSetting pitch = new NumberSetting("Pitch", 1.0F, 0.5F, 2.0F, 0.05F);
    private final BooleanSetting searchTyping = new BooleanSetting("Search Typing", true);
    private final BooleanSetting slider = new BooleanSetting("Slider", true);
    private final BooleanSetting switchCategory = new BooleanSetting("Switch Category", true);
    private final BooleanSetting noSettings = new BooleanSetting("No Settings", true);
    private final BooleanSetting buttonClick = new BooleanSetting("Button", true);
    private final BooleanSetting opening = new BooleanSetting("Opening", true);
    private final BooleanSetting closing = new BooleanSetting("Closing", true);
    private final BooleanSetting unknownCommand = new BooleanSetting("Unknown Command", true);

    public static ClientSounds getInstance() {
        return Daamky.getInstance().getFeatureManager() == null ? null
            : Daamky.getInstance().getFeatureManager().getFeature(ClientSounds.class);
    }

    /** Feature invokes this for every toggle; self-toggle is intentionally ignored. */
    public static void onFeatureToggle(Feature feature, boolean enabled) {
        ClientSounds sounds = getInstance();
        if (sounds != null && sounds.isEnabled() && feature != sounds) sounds.playToggle(enabled);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        this.playToggle(true);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        this.playToggle(false);
    }

    private void playToggle(boolean enabled) {
        float vol = this.volume.getValue().floatValue();
        float tone = this.pitch.getValue().floatValue();
        String type = this.soundType.getValue();
        if ("Old".equalsIgnoreCase(type)) {
            ClientSoundManager.playDirect(enabled ? ClientSoundManager.ON : ClientSoundManager.OFF, vol, tone);
        } else if ("Alternative".equalsIgnoreCase(type)) {
            ClientSoundManager.playDirect(enabled ? ClientSoundManager.MODULE_ENABLE_TYPE2 : ClientSoundManager.MODULE_DISABLE_TYPE2, vol, tone);
        } else {
            ClientSoundManager.playDirect(enabled ? ClientSoundManager.MODULE_ENABLE : ClientSoundManager.MODULE_DISABLE, vol, tone);
        }
    }

    public float getVolume() { return this.volume.getValue().floatValue(); }
    public float getPitch() { return this.pitch.getValue().floatValue(); }

    private static boolean enabled(BooleanSetting setting) {
        ClientSounds sounds = getInstance();
        return sounds != null && sounds.isEnabled() && setting.getValue();
    }

    public static boolean allowSearchTypingSound() { ClientSounds s = getInstance(); return s != null && s.isEnabled() && s.searchTyping.getValue(); }
    public static boolean allowSliderSound() { ClientSounds s = getInstance(); return s != null && s.isEnabled() && s.slider.getValue(); }
    public static boolean allowSwitchCategorySound() { ClientSounds s = getInstance(); return s != null && s.isEnabled() && s.switchCategory.getValue(); }
    public static boolean allowNoSettingsSound() { ClientSounds s = getInstance(); return s != null && s.isEnabled() && s.noSettings.getValue(); }
    public static boolean allowButtonClickSound() { ClientSounds s = getInstance(); return s != null && s.isEnabled() && s.buttonClick.getValue(); }
    public static boolean allowUnknownCommandSound() { ClientSounds s = getInstance(); return s != null && s.isEnabled() && s.unknownCommand.getValue(); }

    public static void playSwitchCategorySound() {
        ClientSounds s = getInstance();
        if (s != null && (!s.isEnabled() || !s.switchCategory.getValue())) return;
        long now = System.currentTimeMillis();
        if (now - lastCategory < DEBOUNCE_MS) return;
        lastCategory = now;
        ClientSoundManager.playDirect(ClientSoundManager.SWITCH_CATEGORY,
            (s == null ? 1.0F : s.getVolume()) * UI_VOLUME_MULTIPLIER, s == null ? 1.0F : s.getPitch());
    }

    public static void playClickGuiOpeningSound() { playClickGuiSound(true); }
    public static void playClickGuiClosingSound() { playClickGuiSound(false); }

    private static void playClickGuiSound(boolean open) {
        ClientSounds s = getInstance();
        if (s != null && (!s.isEnabled() || !(open ? s.opening.getValue() : s.closing.getValue()))) return;
        long now = System.currentTimeMillis();
        if (open) {
            if (now - lastOpening < DEBOUNCE_MS) return;
            lastOpening = now;
        } else {
            if (now - lastClosing < DEBOUNCE_MS) return;
            lastClosing = now;
        }
        ClientSoundManager.playDirect(open ? ClientSoundManager.MENU_OPEN : ClientSoundManager.MENU_CLOSE,
            (s == null ? 1.0F : s.getVolume()) * UI_VOLUME_MULTIPLIER, s == null ? 1.0F : s.getPitch());
    }

    public static void playSearchTypingSound() { playIfAllowed(allowSearchTypingSound(), ClientSoundManager.SEARCH_TYPING); }
    public static void playSliderSound() { playIfAllowed(allowSliderSound(), ClientSoundManager.SLIDER); }
    public static void playNoSettingsSound() { playIfAllowed(allowNoSettingsSound(), ClientSoundManager.NO_SETTINGS); }
    public static void playButtonClickSound() { playIfAllowed(allowButtonClickSound(), ClientSoundManager.BUTTON_CLICK); }
    public static void playUnknownCommandSound() { playIfAllowed(allowUnknownCommandSound(), ClientSoundManager.UNKNOWN_COMMAND); }

    private static void playIfAllowed(boolean allowed, net.minecraft.sounds.SoundEvent event) {
        ClientSounds s = getInstance();
        if (allowed) ClientSoundManager.playDirect(event, s.getVolume() * UI_VOLUME_MULTIPLIER, s.getPitch());
    }
}

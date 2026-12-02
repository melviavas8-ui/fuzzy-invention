package klodovka.daamky.client.feature.impl.misc;

import java.util.Locale;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.ui.notification.NotificationType;
import klodovka.daamky.client.util.SoundPlayer;
import klodovka.daamky.client.util.math.StopWatch;

@FeatureInfo(
    name = "Sounds",
    description = "feature.impl.misc.sounds",
    displayName = "feature.impl.misc.sounds",
    category = Category.MISC,
    subcategory = Subcategory.MISC_CLIENT,
    autoEnabled = true,
    allowDisable = false
)
public final class Sounds extends Feature {
    private final MultiSetting types = new MultiSetting(
        "sounds.types",
        BooleanSetting.of("info", true),
        BooleanSetting.of("success", true),
        BooleanSetting.of("warning", true),
        BooleanSetting.of("error", true)
    );
    private final NumberSetting volume = new NumberSetting("sounds.volume", 0.5F, 0.1F, 1.0F, 0.1F);
    private final StopWatch cooldown = new StopWatch();

    public Sounds() {
        SoundPlayer.preload("info.wav", "success.wav", "warning.wav", "error.wav");
    }

    public static Sounds getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(Sounds.class);
    }

    public void playNotificationSound(NotificationType notificationType) {
        if (notificationType != null && mc.player != null && mc.level != null) {
            String string = notificationType.name().toLowerCase(Locale.ROOT);
            if (this.types.has(string) && this.cooldown.isElapsed(70L)) {
                this.cooldown.reset();
                SoundPlayer.play(string + ".wav", this.volume.getValue().floatValue());
            }
        }
    }
}

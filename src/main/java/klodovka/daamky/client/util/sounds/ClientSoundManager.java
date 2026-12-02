package klodovka.daamky.client.util.sounds;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Registry and playback bridge for Daamky's legacy client sound events. */
public final class ClientSoundManager {
    public static final SoundEvent MODULE_ENABLE = sound("module_enable");
    public static final SoundEvent MODULE_DISABLE = sound("module_disable");
    public static final SoundEvent ON = sound("on");
    public static final SoundEvent OFF = sound("off");
    public static final SoundEvent MODULE_ENABLE_TYPE2 = sound("module_enable_type2");
    public static final SoundEvent MODULE_DISABLE_TYPE2 = sound("module_disable_type2");
    public static final SoundEvent SEARCH_TYPING = sound("searchtyping");
    public static final SoundEvent SLIDER = sound("slider");
    public static final SoundEvent SWITCH_CATEGORY = sound("switchcategory");
    public static final SoundEvent NO_SETTINGS = sound("no-settings");
    public static final SoundEvent BUTTON_CLICK = sound("buttonclick");
    public static final SoundEvent MENU_OPEN = sound("menu_open");
    public static final SoundEvent MENU_CLOSE = sound("menu_close");
    public static final SoundEvent UNKNOWN_COMMAND = sound("unknowncommand");
    public static final SoundEvent KILL_V1 = sound("kill_effect_v1");
    public static final SoundEvent KILL_V2 = sound("kill_effect_v2");
    public static final SoundEvent TOTEM_V1 = sound("totem_effect_v1");
    public static final SoundEvent TOTEM_V2 = sound("totem_effect_v2");
    public static final SoundEvent TOTEM_NOTHING1 = sound("totem_effect_nothing1");
    public static final SoundEvent TOTEM_NOTHING2 = sound("totem_effect_nothing2");
    private static boolean initialized;

    private ClientSoundManager() {}

    public static void init() {
        if (initialized) return;
        initialized = true;
        register(MODULE_ENABLE); register(MODULE_DISABLE); register(ON); register(OFF);
        register(MODULE_ENABLE_TYPE2); register(MODULE_DISABLE_TYPE2);
        register(SEARCH_TYPING); register(SLIDER); register(SWITCH_CATEGORY);
        register(NO_SETTINGS); register(BUTTON_CLICK); register(MENU_OPEN);
        register(MENU_CLOSE); register(UNKNOWN_COMMAND); register(KILL_V1);
        register(KILL_V2); register(TOTEM_V1); register(TOTEM_V2);
        register(TOTEM_NOTHING1); register(TOTEM_NOTHING2);
    }

    public static void playDirect(SoundEvent event, float volume, float pitch) {
        Minecraft client = Minecraft.getInstance();
        if (event != null && client.getSoundManager() != null) {
            client.getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
        }
    }

    private static SoundEvent sound(String path) {
        Identifier id = Identifier.fromNamespaceAndPath("daamky", path);
        return SoundEvent.createVariableRangeEvent(id);
    }

    private static void register(SoundEvent event) {
        if (!BuiltInRegistries.SOUND_EVENT.containsKey(event.location())) {
            Registry.register(BuiltInRegistries.SOUND_EVENT, event.location(), event);
        }
    }
}

package klodovka.daamky.client.script;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import klodovka.daamky.client.event.impl.AttackEntityEvent;
import klodovka.daamky.client.event.impl.BlockCollisionEvent;
import klodovka.daamky.client.event.impl.BlockUpdateEvent;
import klodovka.daamky.client.event.impl.CameraRotationEvent;
import klodovka.daamky.client.event.impl.CloseScreenEvent;
import klodovka.daamky.client.event.impl.CloudRenderEvent;
import klodovka.daamky.client.event.impl.DeathScreenEvent;
import klodovka.daamky.client.event.impl.EntityBoundingBoxEvent;
import klodovka.daamky.client.event.impl.EntityRaycastEvent;
import klodovka.daamky.client.event.impl.EntityRemoveEvent;
import klodovka.daamky.client.event.impl.FireworkBoostEvent;
import klodovka.daamky.client.event.impl.FogColorEvent;
import klodovka.daamky.client.event.impl.FogDistanceEvent;
import klodovka.daamky.client.event.impl.GameJoinEvent;
import klodovka.daamky.client.event.impl.HandledScreenRenderEvent;
import klodovka.daamky.client.event.impl.HudPostRenderEvent;
import klodovka.daamky.client.event.impl.ItemPickupEvent;
import klodovka.daamky.client.event.impl.JumpEvent;
import klodovka.daamky.client.event.impl.MouseLookEvent;
import klodovka.daamky.client.event.impl.MoveEvent;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.PlayerInputPacketEvent;
import klodovka.daamky.client.event.impl.PlayerTickEvent;
import klodovka.daamky.client.event.impl.PostMotionEvent;
import klodovka.daamky.client.event.impl.PreRotationEvent;
import klodovka.daamky.client.event.impl.Render2DEvent;
import klodovka.daamky.client.event.impl.Render3DEvent;
import klodovka.daamky.client.event.impl.RenderEvent;
import klodovka.daamky.client.event.impl.ScreenKeyEvent;
import klodovka.daamky.client.event.impl.ScreenMouseClickEvent;
import klodovka.daamky.client.event.impl.ScreenMouseScrollEvent;
import klodovka.daamky.client.event.impl.SendMovementPacketsEvent;
import klodovka.daamky.client.event.impl.SetScreenEvent;
import klodovka.daamky.client.event.impl.SkyColorEvent;
import klodovka.daamky.client.event.impl.SkyRenderEvent;
import klodovka.daamky.client.event.impl.SlimeBounceEvent;
import klodovka.daamky.client.event.impl.SlotClickEvent;
import klodovka.daamky.client.event.impl.SlotTooltipEvent;
import klodovka.daamky.client.event.impl.SlowdownEvent;
import klodovka.daamky.client.event.impl.SprintEvent;
import klodovka.daamky.client.event.impl.SprintResetEvent;
import klodovka.daamky.client.event.impl.StopUsingItemEvent;
import klodovka.daamky.client.event.impl.SyncedOptionsEvent;
import klodovka.daamky.client.event.impl.TargetingMarginEvent;
import klodovka.daamky.client.event.impl.TextEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.event.impl.UseItemEvent;
import klodovka.daamky.client.event.impl.UsingItemChangeEvent;
import klodovka.daamky.client.event.impl.WeatherEvent;
import klodovka.daamky.client.event.impl.WorldTickEvent;
import klodovka.daamky.client.event.impl.WorldTimeEvent;

public final class ScriptEvents {
    public static final Set<String> HOT_EVENTS = Set.of("tick", "render2d", "render3d", "packet");
    public static final Set<String> CUSTOM_EVENTS = Set.of(
        "chat",
        "block_interact",
        "health_change",
        "tab_update",
        "enable",
        "disable",
        "clickgui_bg",
        "clickgui_screen_bg",
        "hud_header_bg",
        "hud_cell_bg",
        "editor_bg"
    );
    private static final Map<String, Class<?>> EVENT_CLASSES = new LinkedHashMap<>();

    private static void register(String string, Class<?> clazz) {
        EVENT_CLASSES.put(string, clazz);
    }

    private ScriptEvents() {
    }

    public static Map<String, Class<?>> getEventClasses() {
        return Collections.unmodifiableMap(EVENT_CLASSES);
    }

    public static boolean isKnownEvent(String string) {
        return EVENT_CLASSES.containsKey(string) || CUSTOM_EVENTS.contains(string);
    }

    static {
        register("tick", WorldTickEvent.class);
        register("update", TickEvent.class);
        register("pre_update", PreRotationEvent.class);
        register("post_motion", PostMotionEvent.class);
        register("player_tick", PlayerTickEvent.class);
        register("game_update", HudPostRenderEvent.class);
        register("slow", SlowdownEvent.class);
        register("move", MoveEvent.class);
        register("move_input", MoveInputEvent.class);
        register("move_sync", SendMovementPacketsEvent.class);
        register("player_input", PlayerInputPacketEvent.class);
        register("jump", JumpEvent.class);
        register("forced_sprint", SprintEvent.class);
        register("keep_sprint", SprintResetEvent.class);
        register("slime_bounce", SlimeBounceEvent.class);
        register("firework_boost", FireworkBoostEvent.class);
        register("bounding_box", EntityBoundingBoxEvent.class);
        register("look", MouseLookEvent.class);
        register("rotation", CameraRotationEvent.class);
        register("attack", AttackEntityEvent.class);
        register("entity_trace", EntityRaycastEvent.class);
        register("entity_hitbox", TargetingMarginEvent.class);
        register("death", DeathScreenEvent.class);
        register("click_slot", SlotClickEvent.class);
        register("use_item", UseItemEvent.class);
        register("stop_use", StopUsingItemEvent.class);
        register("entity_use_item", UsingItemChangeEvent.class);
        register("item_pickup", ItemPickupEvent.class);
        register("packet", PacketEvent.class);
        register("world_change", GameJoinEvent.class);
        register("block_update", BlockUpdateEvent.class);
        register("block_collision", BlockCollisionEvent.class);
        register("entity_remove", EntityRemoveEvent.class);
        register("client_options", SyncedOptionsEvent.class);
        register("screen", HandledScreenRenderEvent.class);
        register("screen_close", CloseScreenEvent.class);
        register("set_screen", SetScreenEvent.class);
        register("screen_tooltip", SlotTooltipEvent.class);
        register("key", ScreenMouseClickEvent.class);
        register("mouse", ScreenKeyEvent.class);
        register("scroll", ScreenMouseScrollEvent.class);
        register("render", RenderEvent.class);
        register("render2d", Render2DEvent.class);
        register("render3d", Render3DEvent.class);
        register("text_factory", TextEvent.class);
        register("custom_sky", SkyRenderEvent.class);
        register("ambience_cloud", CloudRenderEvent.class);
        register("ambience_fog_color", FogColorEvent.class);
        register("ambience_fog_distance", FogDistanceEvent.class);
        register("ambience_sky_color", SkyColorEvent.class);
        register("ambience_time", WorldTimeEvent.class);
        register("ambience_weather", WeatherEvent.class);
    }
}

package klodovka.daamky.client.util.chat;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.impl.hud.Notifications;
import klodovka.daamky.client.ui.notification.NotificationType;

public final class NotificationUtil {
    private NotificationUtil() {
    }

    private static void post(NotificationType notificationType, String string, Component text, String string2, ItemStack itemStack, Holder<MobEffect> registryEntry, String string3) {
        Notifications notifications = Daamky.getInstance().getFeatureManager().getFeature(Notifications.class);
        if (notifications != null) {
            notifications.show(notificationType, string, text, string2, itemStack, registryEntry, string3);
        }
    }

    public static void notifyKeyed(NotificationType notificationType, String string, String string2) {
        post(notificationType, string, null, string2, null, null, string);
    }

    public static boolean isSuppressed() {
        Notifications notifications = Daamky.getInstance().getFeatureManager().getFeature(Notifications.class);
        return notifications == null || notifications.hasNoNotifications();
    }

    public static void notify(NotificationType notificationType, String string) {
        post(notificationType, null, null, string, null, null, null);
    }

    public static void notify(NotificationType notificationType, String string, String string2) {
        post(notificationType, string, null, string2, null, null, null);
    }

    public static void info(String string) {
        notify(NotificationType.INFO, string);
    }

    public static void success(String string) {
        notify(NotificationType.SUCCESS, string);
    }

    public static void warning(String string) {
        notify(NotificationType.WARNING, string);
    }

    public static void error(String string) {
        notify(NotificationType.ERROR, string);
    }

    public static void info(String string, String string2) {
        notify(NotificationType.INFO, string, string2);
    }

    public static void success(String string, String string2) {
        notify(NotificationType.SUCCESS, string, string2);
    }

    public static void warning(String string, String string2) {
        notify(NotificationType.WARNING, string, string2);
    }

    public static void error(String string, String string2) {
        notify(NotificationType.ERROR, string, string2);
    }

    public static void notify(NotificationType notificationType, Component text) {
        post(notificationType, null, text, null, null, null, null);
    }

    public static void notify(NotificationType notificationType, String string, Component text) {
        post(notificationType, string, text, null, null, null, null);
    }

    public static void info(Component text) {
        notify(NotificationType.INFO, text);
    }

    public static void success(Component text) {
        notify(NotificationType.SUCCESS, text);
    }

    public static void warning(Component text) {
        notify(NotificationType.WARNING, text);
    }

    public static void error(Component text) {
        notify(NotificationType.ERROR, text);
    }

    public static void info(String string, Component text) {
        notify(NotificationType.INFO, string, text);
    }

    public static void success(String string, Component text) {
        notify(NotificationType.SUCCESS, string, text);
    }

    public static void warning(String string, Component text) {
        notify(NotificationType.WARNING, string, text);
    }

    public static void error(String string, Component text) {
        notify(NotificationType.ERROR, string, text);
    }

    public static void notify(NotificationType notificationType, ItemStack itemStack, String string) {
        post(notificationType, null, null, string, itemStack, null, null);
    }

    public static void notify(NotificationType notificationType, ItemStack itemStack, Component text) {
        post(notificationType, null, text, null, itemStack, null, null);
    }

    public static void notify(NotificationType notificationType, String string, ItemStack itemStack, String string2) {
        post(notificationType, string, null, string2, itemStack, null, null);
    }

    public static void notify(NotificationType notificationType, String string, ItemStack itemStack, Component text) {
        post(notificationType, string, text, null, itemStack, null, null);
    }

    public static void notify(NotificationType notificationType, Holder<MobEffect> registryEntry, String string) {
        post(notificationType, null, null, string, null, registryEntry, null);
    }

    public static void notify(NotificationType notificationType, Holder<MobEffect> registryEntry, Component text) {
        post(notificationType, null, text, null, null, registryEntry, null);
    }

    public static void notify(NotificationType notificationType, String string, Holder<MobEffect> registryEntry, String string2) {
        post(notificationType, string, null, string2, null, registryEntry, null);
    }

    public static void notify(NotificationType notificationType, String string, Holder<MobEffect> registryEntry, Component text) {
        post(notificationType, string, text, null, null, registryEntry, null);
    }
}

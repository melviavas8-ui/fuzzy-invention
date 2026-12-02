package klodovka.daamky.client.ui.screen.options;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.ChatVisiblity;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.render.texture.Icon;
import klodovka.daamky.client.ui.screen.settings.CycleOptionWidget;
import klodovka.daamky.client.ui.screen.settings.KeybindOptionWidget;
import klodovka.daamky.client.ui.screen.settings.SettingEntry;
import klodovka.daamky.client.ui.screen.settings.SliderOptionWidget;
import klodovka.daamky.client.ui.screen.settings.ToggleOptionWidget;
import klodovka.daamky.client.util.OptionsUtil;

public enum OptionsCategory {
    ESSENTIALS(Icon.GAUGE, "Быстрая настройка", true),
    FAVORITES(Icon.STAR, "Избранное", true),
    VIDEO(Icon.DISPLAY, "Графика", true),
    SOUND(Icon.VOLUME_HIGH, "Звуки", true),
    GENERAL(Icon.SETTINGS, "Главные", true),
    MOUSE(Icon.LOCATION_CROSSHAIRS, "Мышь", true),
    KEYBOARD(Icon.KEYBOARD, "Клавиатура", true),
    LANGUAGE(Icon.GLOBE, "Язык", true),
    RESOURCE_PACKS(Icon.PACKAGE, "Ресурспаки", true),
    CHAT(Icon.LAYOUT_DASHBOARD, "Чат", true),
    ACCESSIBILITY(Icon.FACE_SMILE, "Спец. возможности", true),
    FEATURES(Icon.BOLT, "Возможности", true);

    public final Icon icon;
    public final String title;
    public final boolean enabled;

    OptionsCategory(Icon icon2, String string, boolean flag) {
        this.icon = icon2;
        this.title = string;
        this.enabled = flag;
    }

    public List<SettingEntry> getOptions(Minecraft minecraftClient) {
        switch (this) {
            case ESSENTIALS:
                return buildEssentials(minecraftClient);
            case FAVORITES:
            case LANGUAGE:
            case RESOURCE_PACKS:
            default:
                return Collections.emptyList();
            case VIDEO:
                return buildVideo(minecraftClient);
            case SOUND:
                return buildSound(minecraftClient);
            case GENERAL:
                return buildGeneral(minecraftClient);
            case MOUSE:
                return buildMouse(minecraftClient);
            case KEYBOARD:
                return buildKeyboard(minecraftClient);
            case CHAT:
                return buildChat(minecraftClient);
            case ACCESSIBILITY:
                return buildAccessibility(minecraftClient);
        }
    }

    private static List<SettingEntry> buildEssentials(Minecraft minecraftClient) {
        Options gameOptions = minecraftClient.options;
        ArrayList arrayList = new ArrayList();
        int[] ints = OptionsUtil.getIntRange(gameOptions.renderDistance(), 2, 16);
        int[] ints2 = OptionsUtil.getIntRange(gameOptions.framerateLimit(), 10, 260);
        int i = ints2[1];
        int[] ints3 = OptionsUtil.getIntRange(gameOptions.fov(), 30, 110);
        arrayList.add(SettingEntry.createHeader("Графика"));
        arrayList.add(
            new SettingEntry(
                Icon.DISPLAY,
                "Графика",
                new CycleOptionWidget<>(
                    gameOptions.graphicsPreset(),
                    new GraphicsPreset[]{GraphicsPreset.FAST, GraphicsPreset.FANCY, GraphicsPreset.FABULOUS},
                    OptionsCategory::graphicsModeLabel
                )
            )
        );
        arrayList.add(
            new SettingEntry(
                Icon.GAUGE,
                "Прорисовка",
                new SliderOptionWidget(OptionsUtil.intSlider(gameOptions.renderDistance()), ints[0], ints[1], 1.0F, f -> Math.round(f) + " ч.")
            )
        );
        arrayList.add(
            new SettingEntry(
                    Icon.BOLT,
                    "Макс. FPS",
                    new SliderOptionWidget(
                        OptionsUtil.intSlider(gameOptions.framerateLimit()),
                        ints2[0],
                        ints2[1],
                        1.0F,
                        f2 -> Math.round(f2) >= i ? "∞" : Integer.toString(Math.round(f2))
                    )
                )
                .withKeywords("fps", "кадры")
        );
        arrayList.add(
            new SettingEntry(
                    Icon.EYE,
                    "Поле зрения",
                    new SliderOptionWidget(OptionsUtil.intSlider(gameOptions.fov()), ints3[0], ints3[1], 1.0F, f3 -> Math.round(f3) + "°")
                )
                .withKeywords("fov", "обзор")
        );
        arrayList.add(
            new SettingEntry(
                    Icon.FLAME,
                    "Яркость",
                    new SliderOptionWidget(OptionsUtil.doubleSlider(gameOptions.gamma()), 0.0F, 1.0F, 0.0F, SliderOptionWidget.PERCENT_FORMAT)
                )
                .withKeywords("gamma", "гамма")
        );
        arrayList.add(guiScaleOption(gameOptions));
        arrayList.add(SettingEntry.createHeader("Звук"));
        arrayList.add(soundVolumeOption(minecraftClient, SoundSource.MASTER));
        arrayList.add(soundVolumeOption(minecraftClient, SoundSource.MUSIC));
        arrayList.add(SettingEntry.createHeader("Игра"));
        arrayList.add(new SettingEntry(Icon.RUN, "Авто-прыжок", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.autoJump()))));
        arrayList.add(
            new SettingEntry(
                Icon.EYE,
                "Видимость чата",
                new CycleOptionWidget<>(
                    gameOptions.chatVisibility(),
                    new ChatVisiblity[]{ChatVisiblity.FULL, ChatVisiblity.SYSTEM, ChatVisiblity.HIDDEN},
                    OptionsCategory::chatVisibilityLabel
                )
            )
        );
        return arrayList;
    }

    public List<OptionsCategory.Preset> getPresets(Minecraft minecraftClient) {
        switch (this) {
            case VIDEO:
                return buildVideoPresets(minecraftClient.options);
            case SOUND:
                return buildSoundPresets(minecraftClient);
            default:
                return Collections.emptyList();
        }
    }

    private static List<OptionsCategory.Preset> buildVideoPresets(Options gameOptions) {
        int[] ints = OptionsUtil.getIntRange(gameOptions.renderDistance(), 2, 16);
        int i = Math.max(ints[0], 5);
        int i2 = Math.min(ints[1], 12);
        int i3 = ints[1];
        ArrayList arrayList = new ArrayList();
        arrayList.add(
            new OptionsCategory.Preset("Производительность")
                .set(gameOptions.graphicsPreset(), GraphicsPreset.FAST)
                .set(gameOptions.renderDistance(), i)
                .set(gameOptions.cloudStatus(), CloudStatus.OFF)
                .set(gameOptions.enableVsync(), false)
                .set(gameOptions.entityShadows(), false)
                .set(gameOptions.ambientOcclusion(), false)
                .set(gameOptions.vignette(), false)
        );
        arrayList.add(
            new OptionsCategory.Preset("Баланс")
                .set(gameOptions.graphicsPreset(), GraphicsPreset.FANCY)
                .set(gameOptions.renderDistance(), i2)
                .set(gameOptions.cloudStatus(), CloudStatus.FAST)
                .set(gameOptions.enableVsync(), true)
                .set(gameOptions.entityShadows(), true)
                .set(gameOptions.ambientOcclusion(), true)
                .set(gameOptions.vignette(), true)
        );
        arrayList.add(
            new OptionsCategory.Preset("Качество")
                .set(gameOptions.graphicsPreset(), GraphicsPreset.FABULOUS)
                .set(gameOptions.renderDistance(), i3)
                .set(gameOptions.cloudStatus(), CloudStatus.FANCY)
                .set(gameOptions.enableVsync(), true)
                .set(gameOptions.entityShadows(), true)
                .set(gameOptions.ambientOcclusion(), true)
                .set(gameOptions.vignette(), true)
        );
        return arrayList;
    }

    private static List<OptionsCategory.Preset> buildSoundPresets(Minecraft minecraftClient) {
        Options gameOptions = minecraftClient.options;
        OptionsCategory.Preset preset = new OptionsCategory.Preset("По умолчанию");
        OptionsCategory.Preset preset2 = new OptionsCategory.Preset("Без звука");
        OptionsCategory.Preset preset3 = new OptionsCategory.Preset("Только музыка");

        for (SoundSource soundCategory : SoundSource.values()) {
            preset.set(gameOptions.getSoundSourceOptionInstance(soundCategory), 1.0);
            preset2.set(gameOptions.getSoundSourceOptionInstance(soundCategory), 0.0);
            double d = soundCategory != SoundSource.MASTER && soundCategory != SoundSource.MUSIC ? 0.0 : 1.0;
            preset3.set(gameOptions.getSoundSourceOptionInstance(soundCategory), d);
        }

        ArrayList arrayList = new ArrayList();
        arrayList.add(preset);
        arrayList.add(preset2);
        arrayList.add(preset3);
        return arrayList;
    }

    private static List<SettingEntry> buildSound(Minecraft minecraftClient) {
        ArrayList arrayList = new ArrayList();
        arrayList.add(SettingEntry.createHeader("Основное"));
        arrayList.add(soundVolumeOption(minecraftClient, SoundSource.MASTER));
        arrayList.add(soundVolumeOption(minecraftClient, SoundSource.MUSIC));
        arrayList.add(soundVolumeOption(minecraftClient, SoundSource.RECORDS));
        arrayList.add(SettingEntry.createHeader("Окружение"));
        arrayList.add(soundVolumeOption(minecraftClient, SoundSource.WEATHER));
        arrayList.add(soundVolumeOption(minecraftClient, SoundSource.BLOCKS));
        arrayList.add(soundVolumeOption(minecraftClient, SoundSource.AMBIENT));
        arrayList.add(SettingEntry.createHeader("Существа"));
        arrayList.add(soundVolumeOption(minecraftClient, SoundSource.HOSTILE));
        arrayList.add(soundVolumeOption(minecraftClient, SoundSource.NEUTRAL));
        arrayList.add(soundVolumeOption(minecraftClient, SoundSource.PLAYERS));
        arrayList.add(SettingEntry.createHeader("Прочее"));
        arrayList.add(soundVolumeOption(minecraftClient, SoundSource.VOICE));
        arrayList.add(soundVolumeOption(minecraftClient, SoundSource.UI));
        return arrayList;
    }

    private static SettingEntry soundVolumeOption(Minecraft minecraftClient, SoundSource soundCategory) {
        return new SettingEntry(
            getSoundCategoryIcon(soundCategory),
            getSoundCategoryName(soundCategory),
            new SliderOptionWidget(OptionsUtil.soundVolume(minecraftClient, soundCategory), 0.0F, 1.0F, 0.0F, SliderOptionWidget.PERCENT_FORMAT)
        );
    }

    private static List<SettingEntry> buildGeneral(Minecraft minecraftClient) {
        Options gameOptions = minecraftClient.options;
        ArrayList arrayList = new ArrayList();
        arrayList.add(SettingEntry.createHeader("Геймплей"));
        arrayList.add(new SettingEntry(Icon.RUN, "Авто-прыжок", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.autoJump()))));
        arrayList.add(new SettingEntry(Icon.EYE, "Покачивание камеры", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.bobView()))));
        arrayList.add(new SettingEntry(Icon.TOGGLE_LEFT, "Переключать присед", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.toggleCrouch()))));
        arrayList.add(new SettingEntry(Icon.TOGGLE_RIGHT, "Переключать бег", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.toggleSprint()))));
        arrayList.add(SettingEntry.createHeader("Интерфейс"));
        arrayList.add(new SettingEntry(Icon.INFO_CIRCLE, "Субтитры", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.showSubtitles()))));
        arrayList.add(new SettingEntry(Icon.DEVICE_FLOPPY, "Индикатор автосохранения", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.showAutosaveIndicator()))));
        arrayList.add(new SettingEntry(Icon.SIGNAL, "Уведомления Realms", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.realmsNotifications()))));
        return arrayList;
    }

    private static List<SettingEntry> buildVideo(Minecraft minecraftClient) {
        Options gameOptions = minecraftClient.options;
        ArrayList arrayList = new ArrayList();
        int[] ints = OptionsUtil.getIntRange(gameOptions.renderDistance(), 2, 32);
        int[] ints2 = OptionsUtil.getIntRange(gameOptions.simulationDistance(), 5, 32);
        int[] ints3 = OptionsUtil.getIntRange(gameOptions.framerateLimit(), 10, 260);
        int i = ints3[1];
        int[] ints4 = OptionsUtil.getIntRange(gameOptions.fov(), 30, 110);
        arrayList.add(SettingEntry.createHeader("Производительность"));
        arrayList.add(
            new SettingEntry(
                Icon.DISPLAY,
                "Графика",
                new CycleOptionWidget<>(
                    gameOptions.graphicsPreset(),
                    new GraphicsPreset[]{GraphicsPreset.FAST, GraphicsPreset.FANCY, GraphicsPreset.FABULOUS},
                    OptionsCategory::graphicsModeLabel
                )
            )
        );
        arrayList.add(
            new SettingEntry(
                Icon.GAUGE,
                "Прорисовка",
                new SliderOptionWidget(OptionsUtil.intSlider(gameOptions.renderDistance()), ints[0], ints[1], 1.0F, f -> Math.round(f) + " ч.")
            )
        );
        arrayList.add(
            new SettingEntry(
                Icon.SIGNAL,
                "Симуляция",
                new SliderOptionWidget(OptionsUtil.intSlider(gameOptions.simulationDistance()), ints2[0], ints2[1], 1.0F, f2 -> Math.round(f2) + " ч.")
            )
        );
        arrayList.add(
            new SettingEntry(
                    Icon.BOLT,
                    "Макс. FPS",
                    new SliderOptionWidget(
                        OptionsUtil.intSlider(gameOptions.framerateLimit()),
                        ints3[0],
                        ints3[1],
                        1.0F,
                        f3 -> Math.round(f3) >= i ? "∞" : Integer.toString(Math.round(f3))
                    )
                )
                .withKeywords("fps", "кадры", "framerate")
        );
        arrayList.add(
            new SettingEntry(Icon.REFRESH, "Верт. синхронизация", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.enableVsync())))
                .withKeywords("vsync", "вертикальная синхронизация")
        );
        arrayList.add(SettingEntry.createHeader("Внешний вид"));
        arrayList.add(guiScaleOption(gameOptions));
        arrayList.add(
            new SettingEntry(
                Icon.DROPLET,
                "Облака",
                new CycleOptionWidget<>(
                    gameOptions.cloudStatus(),
                    new CloudStatus[]{CloudStatus.OFF, CloudStatus.FAST, CloudStatus.FANCY},
                    OptionsCategory::cloudModeLabel
                )
            )
        );
        arrayList.add(new SettingEntry(Icon.USER, "Тени сущностей", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.entityShadows()))));
        arrayList.add(new SettingEntry(Icon.PALETTE, "Плавное освещение", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.ambientOcclusion()))));
        arrayList.add(new SettingEntry(Icon.FACE_SMILE, "Виньетка", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.vignette()))));
        arrayList.add(
            new SettingEntry(
                Icon.CIRCLE_NODES,
                "Дальность сущностей",
                new SliderOptionWidget(OptionsUtil.doubleSlider(gameOptions.entityDistanceScaling()), 0.5F, 5.0F, 0.0F, SliderOptionWidget.PERCENT_FORMAT)
            )
        );
        arrayList.add(SettingEntry.createHeader("Камера"));
        arrayList.add(
            new SettingEntry(
                    Icon.EYE,
                    "Поле зрения",
                    new SliderOptionWidget(OptionsUtil.intSlider(gameOptions.fov()), ints4[0], ints4[1], 1.0F, f4 -> Math.round(f4) + "°")
                )
                .withKeywords("fov", "обзор")
        );
        arrayList.add(
            new SettingEntry(
                    Icon.FLAME,
                    "Яркость",
                    new SliderOptionWidget(OptionsUtil.doubleSlider(gameOptions.gamma()), 0.0F, 1.0F, 0.0F, SliderOptionWidget.PERCENT_FORMAT)
                )
                .withKeywords("gamma", "гамма", "brightness")
        );
        return arrayList;
    }

    private static SettingEntry guiScaleOption(Options gameOptions) {
        int[] ints = OptionsUtil.getIntRange(gameOptions.guiScale(), 0, 4);
        String string = Language.translate("settings.gui_scale.auto", "Авто");
        return new SettingEntry(
                Icon.LAYOUT_DASHBOARD,
                Language.translate("settings.gui_scale", "Размер интерфейса"),
                new SliderOptionWidget(
                    OptionsUtil.deferredIntSlider(gameOptions.guiScale()),
                    ints[0],
                    ints[1],
                    1.0F,
                    f -> Math.round(f) == 0 ? string : Integer.toString(Math.round(f))
                )
            )
            .withKeywords("gui scale", "масштаб", "интерфейс", "размер");
    }

    private static List<SettingEntry> buildChat(Minecraft minecraftClient) {
        Options gameOptions = minecraftClient.options;
        ArrayList arrayList = new ArrayList();
        arrayList.add(SettingEntry.createHeader("Поведение"));
        arrayList.add(
            new SettingEntry(
                Icon.EYE,
                "Видимость чата",
                new CycleOptionWidget<>(
                    gameOptions.chatVisibility(),
                    new ChatVisiblity[]{ChatVisiblity.FULL, ChatVisiblity.SYSTEM, ChatVisiblity.HIDDEN},
                    OptionsCategory::chatVisibilityLabel
                )
            )
        );
        arrayList.add(new SettingEntry(Icon.PALETTE, "Цвета чата", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.chatColors()))));
        arrayList.add(new SettingEntry(Icon.LINK, "Ссылки в чате", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.chatLinks()))));
        arrayList.add(new SettingEntry(Icon.INFO_CIRCLE, "Подтверждать ссылки", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.chatLinksPrompt()))));
        arrayList.add(new SettingEntry(Icon.SEARCH, "Автодополнение команд", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.autoSuggestions()))));
        arrayList.add(SettingEntry.createHeader("Размер"));
        arrayList.add(
            new SettingEntry(
                Icon.GAUGE,
                "Масштаб текста",
                new SliderOptionWidget(OptionsUtil.doubleSlider(gameOptions.chatScale()), 0.0F, 1.0F, 0.0F, SliderOptionWidget.PERCENT_FORMAT)
            )
        );
        arrayList.add(
            new SettingEntry(
                Icon.LAYOUT_DASHBOARD,
                "Ширина чата",
                new SliderOptionWidget(OptionsUtil.doubleSlider(gameOptions.chatWidth()), 0.0F, 1.0F, 0.0F, SliderOptionWidget.PERCENT_FORMAT)
            )
        );
        arrayList.add(
            new SettingEntry(
                Icon.SORT_ASC,
                "Высота (фокус)",
                new SliderOptionWidget(OptionsUtil.doubleSlider(gameOptions.chatHeightFocused()), 0.0F, 1.0F, 0.0F, SliderOptionWidget.PERCENT_FORMAT)
            )
        );
        arrayList.add(
            new SettingEntry(
                Icon.SORT_DESC,
                "Высота (свёрнут)",
                new SliderOptionWidget(OptionsUtil.doubleSlider(gameOptions.chatHeightUnfocused()), 0.0F, 1.0F, 0.0F, SliderOptionWidget.PERCENT_FORMAT)
            )
        );
        arrayList.add(SettingEntry.createHeader("Вид"));
        arrayList.add(
            new SettingEntry(
                Icon.DROPLET,
                "Непрозрачность",
                new SliderOptionWidget(OptionsUtil.doubleSlider(gameOptions.chatOpacity()), 0.0F, 1.0F, 0.0F, SliderOptionWidget.PERCENT_FORMAT)
            )
        );
        arrayList.add(
            new SettingEntry(
                Icon.PALETTE,
                "Фон текста",
                new SliderOptionWidget(OptionsUtil.doubleSlider(gameOptions.textBackgroundOpacity()), 0.0F, 1.0F, 0.0F, SliderOptionWidget.PERCENT_FORMAT)
            )
        );
        arrayList.add(
            new SettingEntry(
                Icon.SORT,
                "Межстрочный интервал",
                new SliderOptionWidget(OptionsUtil.doubleSlider(gameOptions.chatLineSpacing()), 0.0F, 1.0F, 0.0F, SliderOptionWidget.PERCENT_FORMAT)
            )
        );
        return arrayList;
    }

    private static String chatVisibilityLabel(ChatVisiblity chatVisibility) {
        switch (chatVisibility) {
            case FULL:
                return "Показывать";
            case SYSTEM:
                return "Команды";
            case HIDDEN:
                return "Скрыт";
            default:
                throw new MatchException(null, null);
        }
    }

    private static List<SettingEntry> buildMouse(Minecraft minecraftClient) {
        Options gameOptions = minecraftClient.options;
        ArrayList arrayList = new ArrayList();
        if (OptionsUtil.isUnitRange(gameOptions.sensitivity())) {
            arrayList.add(
                new SettingEntry(
                        Icon.GAUGE,
                        "Чувствительность",
                        new SliderOptionWidget(
                            OptionsUtil.doubleSlider(gameOptions.sensitivity()), 0.0F, 1.0F, 0.0F, f -> Math.round(f * 200.0F) + "%"
                        )
                    )
                    .withKeywords("sens", "sensitivity", "мышь")
            );
        }

        if (OptionsUtil.isUnitRange(gameOptions.mouseWheelSensitivity())) {
            arrayList.add(
                new SettingEntry(
                    Icon.SORT,
                    "Скорость прокрутки",
                    new SliderOptionWidget(OptionsUtil.doubleSlider(gameOptions.mouseWheelSensitivity()), 0.0F, 1.0F, 0.0F, SliderOptionWidget.PERCENT_FORMAT)
                )
            );
        }

        arrayList.add(new SettingEntry(Icon.SORT_ALPHA_DOWN, "Инверсия оси X", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.invertMouseX()))));
        arrayList.add(new SettingEntry(Icon.SORT_ALPHA_UP, "Инверсия оси Y", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.invertMouseY()))));
        arrayList.add(new SettingEntry(Icon.SORT, "Дискретная прокрутка", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.discreteMouseScroll()))));
        arrayList.add(new SettingEntry(Icon.CIRCLE_NODES, "Изменение курсора", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.allowCursorChanges()))));
        return arrayList;
    }

    private static List<SettingEntry> buildKeyboard(Minecraft minecraftClient) {
        Options gameOptions = minecraftClient.options;
        ArrayList arrayList = new ArrayList();

        for (KeyMapping keyBinding : gameOptions.keyMappings) {
            String string = KeyMapping.createNameSupplier(keyBinding.getName()).get().getString();
            arrayList.add(
                new SettingEntry(Icon.KEYBOARD, string, new KeybindOptionWidget(keyBinding)).withKeywords(keyBinding.getTranslatedKeyMessage().getString(), keyBinding.getName())
            );
        }

        return arrayList;
    }

    private static List<SettingEntry> buildAccessibility(Minecraft minecraftClient) {
        Options gameOptions = minecraftClient.options;
        ArrayList arrayList = new ArrayList();
        int[] ints = OptionsUtil.getIntRange(gameOptions.menuBackgroundBlurriness(), 0, 10);
        arrayList.add(SettingEntry.createHeader("Текст и диктор"));
        arrayList.add(
            new SettingEntry(
                Icon.VOLUME_HIGH, "Диктор", new CycleOptionWidget<>(gameOptions.narrator(), NarratorStatus.values(), OptionsCategory::narratorModeLabel)
            )
        );
        arrayList.add(new SettingEntry(Icon.INFO_CIRCLE, "Субтитры", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.showSubtitles()))));
        arrayList.add(new SettingEntry(Icon.VOLUME_HIGH, "Клавиша диктора", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.narratorHotkey()))));
        arrayList.add(SettingEntry.createHeader("Фон и эффекты"));
        arrayList.add(
            new SettingEntry(
                Icon.DROPLET,
                "Размытие фона",
                new SliderOptionWidget(
                    OptionsUtil.intSlider(gameOptions.menuBackgroundBlurriness()), ints[0], ints[1], 1.0F, f -> Integer.toString(Math.round(f))
                )
            )
        );
        addUnitSlider(arrayList, Icon.PALETTE, "Фон текста", gameOptions.textBackgroundOpacity());
        arrayList.add(new SettingEntry(Icon.LAYOUT_DASHBOARD, "Фон только для чата", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.backgroundForChatOnly()))));
        addUnitSlider(arrayList, Icon.EYE, "Эффект искажения", gameOptions.screenEffectScale());
        addUnitSlider(arrayList, Icon.GAUGE, "Эффект поля зрения", gameOptions.fovEffectScale());
        addUnitSlider(arrayList, Icon.HEART, "Наклон при уроне", gameOptions.damageTiltStrength());
        addUnitSlider(arrayList, Icon.BOLT, "Скорость мерцания", gameOptions.glintSpeed());
        addUnitSlider(arrayList, Icon.BOLT, "Сила мерцания", gameOptions.glintStrength());
        addUnitSlider(arrayList, Icon.CLOCK_HOUR_4, "Время уведомления", gameOptions.notificationDisplayTime());
        arrayList.add(SettingEntry.createHeader("Контраст и прочее"));
        arrayList.add(new SettingEntry(Icon.SIGNAL, "Высокий контраст", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.highContrast()))));
        arrayList.add(new SettingEntry(Icon.PACKAGE, "Контур блоков (контраст)", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.highContrastBlockOutline()))));
        arrayList.add(new SettingEntry(Icon.PALETTE, "Ч/б логотип", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.darkMojangStudiosBackground()))));
        arrayList.add(new SettingEntry(Icon.FACE_SMILE, "Скрывать сплэши", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.hideSplashTexts()))));
        arrayList.add(new SettingEntry(Icon.BOLT, "Скрывать зарницы", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.hideLightningFlash()))));
        arrayList.add(new SettingEntry(Icon.RUN, "Поворот с вагонеткой", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.rotateWithMinecart()))));
        arrayList.add(new SettingEntry(Icon.INFO_CIRCLE, "Сокращённая отладка", new ToggleOptionWidget(OptionsUtil.toggle(gameOptions.reducedDebugInfo()))));
        return arrayList;
    }

    private static void addUnitSlider(List<SettingEntry> settingEntries, Icon icon2, String string, OptionInstance<Double> simpleOption) {
        if (OptionsUtil.isUnitRange(simpleOption)) {
            settingEntries.add(new SettingEntry(icon2, string, new SliderOptionWidget(OptionsUtil.doubleSlider(simpleOption), 0.0F, 1.0F, 0.0F, SliderOptionWidget.PERCENT_FORMAT)));
        }
    }

    private static String narratorModeLabel(NarratorStatus narratorMode) {
        switch (narratorMode) {
            case OFF:
                return "Выкл";
            case ALL:
                return "Всё";
            case CHAT:
                return "Чат";
            case SYSTEM:
                return "Система";
            default:
                throw new MatchException(null, null);
        }
    }

    private static String graphicsModeLabel(GraphicsPreset graphicsMode) {
        switch (graphicsMode) {
            case FAST:
                return "Быстрая";
            case FANCY:
                return "Красивая";
            case FABULOUS:
                return "Превосходная";
            case CUSTOM:
                return "Своя";
            default:
                throw new MatchException(null, null);
        }
    }

    private static String cloudModeLabel(CloudStatus cloudRenderMode) {
        switch (cloudRenderMode) {
            case OFF:
                return "Выкл";
            case FAST:
                return "Быстрые";
            case FANCY:
                return "Красивые";
            default:
                throw new MatchException(null, null);
        }
    }

    private static String getSoundCategoryName(SoundSource soundCategory) {
        switch (soundCategory) {
            case MASTER:
                return "Общая";
            case MUSIC:
                return "Музыка";
            case RECORDS:
                return "Пластинки";
            case WEATHER:
                return "Погода";
            case BLOCKS:
                return "Блоки";
            case HOSTILE:
                return "Враждебные";
            case NEUTRAL:
                return "Дружелюбные";
            case PLAYERS:
                return "Игроки";
            case AMBIENT:
                return "Окружение";
            case VOICE:
                return "Голос";
            case UI:
                return "Интерфейс";
            default:
                throw new MatchException(null, null);
        }
    }

    private static Icon getSoundCategoryIcon(SoundSource soundCategory) {
        switch (soundCategory) {
            case MASTER:
                return Icon.VOLUME_HIGH;
            case MUSIC:
            case RECORDS:
                return Icon.MUSIC;
            case WEATHER:
                return Icon.DROPLET;
            case BLOCKS:
                return Icon.PACKAGE;
            case HOSTILE:
                return Icon.SKULL;
            case NEUTRAL:
                return Icon.DRUMSTICK;
            case PLAYERS:
                return Icon.USER;
            case AMBIENT:
                return Icon.GLOBE;
            case VOICE:
                return Icon.MICROCHIP;
            case UI:
                return Icon.LAYOUT_DASHBOARD;
            default:
                throw new MatchException(null, null);
        }
    }

    public static final class Preset {
        public final String name;
        private final List<Runnable> applyActions = new ArrayList<>();
        private final List<BooleanSupplier> activeChecks = new ArrayList<>();

        public Preset(String string) {
            this.name = string;
        }

        public <T> OptionsCategory.Preset set(OptionInstance<T> simpleOption, T value) {
            this.applyActions.add(() -> simpleOption.set(value));
            this.activeChecks.add(() -> Objects.equals(simpleOption.get(), value));
            return this;
        }

        public void apply() {
            Iterator iterator2 = this.applyActions.iterator();

            while (iterator2.hasNext()) {
                ((Runnable)iterator2.next()).run();
            }
        }

        public boolean isActive() {
            if (this.activeChecks.isEmpty()) {
                return false;
            }

            Iterator iterator2 = this.activeChecks.iterator();

            while (iterator2.hasNext()) {
                if (!((BooleanSupplier)iterator2.next()).getAsBoolean()) {
                    return false;
                }
            }

            return true;
        }
    }
}

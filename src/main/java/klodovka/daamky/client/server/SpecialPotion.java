package klodovka.daamky.client.server;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import klodovka.daamky.client.util.IMinecraft;

public enum SpecialPotion implements IMinecraft {
    HOLY(
        16777215,
        Component.literal("")
            .append(coloredChar("[★]", 16777163))
            .append(coloredChar(" ", 16777215))
            .append(coloredChar("С", 16777163))
            .append(coloredChar("в", 16777148))
            .append(coloredChar("я", 16777132))
            .append(coloredChar("т", 16777117))
            .append(coloredChar("а", 16777102))
            .append(coloredChar("я", 16777087))
            .append(coloredChar(" ", 16776815))
            .append(coloredChar("в", 16776800))
            .append(coloredChar("о", 16776785))
            .append(coloredChar("д", 16776769))
            .append(coloredChar("а", 16776754)),
        Arrays.asList(
            new SpecialPotion.Effect(MobEffects.REGENERATION, 45, 1),
            new SpecialPotion.Effect(MobEffects.INVISIBILITY, 600, 1),
            new SpecialPotion.Effect(MobEffects.INSTANT_HEALTH, 0, 1)
        ),
        Arrays.asList(16580598, 16777205, 16777212, 16775167, 16318453, 16776959, 16252920, 16514303, 16775679)
    ),
    RAGE(
        10040115,
        Component.literal("")
            .append(coloredChar("[★]", 9109504))
            .append(coloredChar(" ", 16777215))
            .append(coloredChar("З", 9109504))
            .append(coloredChar("е", 10620416))
            .append(coloredChar("л", 12131328))
            .append(coloredChar("ь", 13707520))
            .append(coloredChar("е", 15218432))
            .append(coloredChar(" ", 16729344))
            .append(coloredChar("Г", 16732928))
            .append(coloredChar("н", 16736512))
            .append(coloredChar("е", 16740352))
            .append(coloredChar("в", 16743936))
            .append(coloredChar("а", 16747520)),
        Arrays.asList(new SpecialPotion.Effect(MobEffects.STRENGTH, 30, 4), new SpecialPotion.Effect(MobEffects.SLOWNESS, 30, 3)),
        Arrays.asList(16580598, 16777205, 16777212, 16775167, 16318453, 16776959, 16252920, 16514303, 16775679)
    ),
    PALADIN(
        65535,
        Component.literal("")
            .append(coloredChar("[★]", 13762395))
            .append(coloredChar(" ", 16777215))
            .append(coloredChar("З", 13762395))
            .append(coloredChar("е", 14090092))
            .append(coloredChar("л", 14417789))
            .append(coloredChar("ь", 14745486))
            .append(coloredChar("е", 15007648))
            .append(coloredChar(" ", 15335345))
            .append(coloredChar("П", 15663042))
            .append(coloredChar("а", 15990739))
            .append(coloredChar("л", 15663042))
            .append(coloredChar("л", 15335345))
            .append(coloredChar("а", 15007648))
            .append(coloredChar("д", 14745486))
            .append(coloredChar("и", 14417789))
            .append(coloredChar("н", 14090092))
            .append(coloredChar("а", 13762395)),
        Arrays.asList(
            new SpecialPotion.Effect(MobEffects.RESISTANCE, 600, 0),
            new SpecialPotion.Effect(MobEffects.FIRE_RESISTANCE, 600, 0),
            new SpecialPotion.Effect(MobEffects.HEALTH_BOOST, 60, 2),
            new SpecialPotion.Effect(MobEffects.INVISIBILITY, 900, 0)
        ),
        Arrays.asList(16580598, 16777205, 16777212, 16775167, 16318453, 16776959, 16252920, 16514303, 16775679)
    ),
    ASSASSIN(
        3355443,
        Component.literal("")
            .append(coloredChar("[★]", 4277061))
            .append(coloredChar(" ", 16777215))
            .append(coloredChar("З", 4277061))
            .append(coloredChar("е", 4603456))
            .append(coloredChar("л", 4929850))
            .append(coloredChar("ь", 5256245))
            .append(coloredChar("е", 5516848))
            .append(coloredChar(" ", 5843242))
            .append(coloredChar("А", 6169637))
            .append(coloredChar("с", 6496032))
            .append(coloredChar("с", 6822427))
            .append(coloredChar("а", 7148821))
            .append(coloredChar("с", 7409424))
            .append(coloredChar("и", 7735819))
            .append(coloredChar("н", 8062213))
            .append(coloredChar("а", 8388608)),
        Arrays.asList(
            new SpecialPotion.Effect(MobEffects.STRENGTH, 60, 3),
            new SpecialPotion.Effect(MobEffects.SPEED, 300, 2),
            new SpecialPotion.Effect(MobEffects.HASTE, 60, 0),
            new SpecialPotion.Effect(MobEffects.INSTANT_DAMAGE, 0, 1)
        ),
        Arrays.asList(16580598, 16777205, 16777212, 16775167, 16318453, 16776959, 16252920, 16514303, 16775679)
    ),
    RADIATION(
        3329330,
        Component.literal("")
            .append(coloredChar("[★]", 16774970))
            .append(coloredChar(" ", 16777215))
            .append(coloredChar("З", 16774970))
            .append(coloredChar("е", 16250192))
            .append(coloredChar("л", 15659878))
            .append(coloredChar("ь", 15135100))
            .append(coloredChar("е", 14545043))
            .append(coloredChar(" ", 14020265))
            .append(coloredChar("Р", 13429951))
            .append(coloredChar("а", 12905919))
            .append(coloredChar("д", 12382378))
            .append(coloredChar("и", 11858836))
            .append(coloredChar("а", 11269759))
            .append(coloredChar("ц", 10746217))
            .append(coloredChar("и", 10222676))
            .append(coloredChar("и", 9699134)),
        Arrays.asList(
            new SpecialPotion.Effect(MobEffects.POISON, 60, 1),
            new SpecialPotion.Effect(MobEffects.WITHER, 60, 1),
            new SpecialPotion.Effect(MobEffects.SLOWNESS, 90, 2),
            new SpecialPotion.Effect(MobEffects.HUNGER, 60, 4),
            new SpecialPotion.Effect(MobEffects.GLOWING, 120, 0)
        ),
        Arrays.asList(16580598, 16777205, 16777212, 16775167, 16318453, 16776959, 16252920, 16514303, 16775679)
    ),
    SLEEPS(
        255,
        Component.literal("")
            .append(coloredChar("[★]", 4132250))
            .append(coloredChar(" ", 16777215))
            .append(coloredChar("С", 4132250))
            .append(coloredChar("н", 3219615))
            .append(coloredChar("о", 2306725))
            .append(coloredChar("т", 1394090))
            .append(coloredChar("в", 481455))
            .append(coloredChar("о", 812728))
            .append(coloredChar("р", 2322884))
            .append(coloredChar("н", 3833041))
            .append(coloredChar("о", 5408733))
            .append(coloredChar("е", 6918889)),
        Arrays.asList(
            new SpecialPotion.Effect(MobEffects.WEAKNESS, 90, 1),
            new SpecialPotion.Effect(MobEffects.MINING_FATIGUE, 10, 1),
            new SpecialPotion.Effect(MobEffects.WITHER, 90, 2),
            new SpecialPotion.Effect(MobEffects.BLINDNESS, 10, 0)
        ),
        Arrays.asList(4737096, 16777205, 16777212, 16775167, 16318453, 16776959, 16252920, 16514303, 16775679)
    ),
    BOOMKA(
        16738740,
        Component.literal("")
            .append(coloredChar("[★]", 16716947))
            .append(coloredChar(" ", 16777215))
            .append(coloredChar("Х", 16711765))
            .append(coloredChar("л", 16727869))
            .append(coloredChar("л", 16727869))
            .append(coloredChar("о", 16743972))
            .append(coloredChar("п", 16760076))
            .append(coloredChar("у", 14410269))
            .append(coloredChar("ш", 9628759))
            .append(coloredChar("к", 4846994))
            .append(coloredChar("а", 65484)),
        Arrays.asList(
            new SpecialPotion.Effect(MobEffects.SLOWNESS, 10, 9),
            new SpecialPotion.Effect(MobEffects.SPEED, 20, 4),
            new SpecialPotion.Effect(MobEffects.BLINDNESS, 5, 9),
            new SpecialPotion.Effect(MobEffects.GLOWING, 180, 0)
        ),
        Arrays.asList(16580598, 16777205, 16777212, 16775167, 16318453, 16776959, 16252920, 16514303, 16775679)
    ),
    NULL(-1, Component.literal(""), new ArrayList<>(), List.of(-1));

    private final Integer color;
    private final Component displayName;
    private final List<SpecialPotion.Effect> effects;
    private final List<Integer> particleColors;

    private static MutableComponent coloredChar(String string, int i) {
        return Component.literal(string).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(i)).withBold(true));
    }

    public static Slot findSlot(SpecialPotion specialPotion) {
        if (mc.player != null && mc.player.containerMenu != null) {
            ArrayList<Slot> slots2 = new ArrayList<>(mc.player.containerMenu.slots);
            Collections.reverse(slots2);
            return slots2.stream().filter(slot2 -> {
                SpecialPotion specialPotion2 = fromStack(slot2.getItem());
                return specialPotion2 != null && specialPotion2 == specialPotion;
            }).findFirst().orElse(null);
        } else {
            return null;
        }
    }

    public static SpecialPotion fromStack(ItemStack itemStack) {
        if (itemStack != null && !itemStack.isEmpty()) {
            PotionContents potionContentsComponent = itemStack.get(DataComponents.POTION_CONTENTS);
            if (potionContentsComponent == null) {
                return null;
            }

            ArrayList arrayList = new ArrayList();

            for (MobEffectInstance statusEffectInstance : potionContentsComponent.getAllEffects()) {
                arrayList.add(statusEffectInstance);
            }

            for (SpecialPotion specialPotion : values()) {
                if (specialPotion != NULL && matchesEffects(arrayList, specialPotion.getEffects())) {
                    return specialPotion;
                }
            }
        }

        return null;
    }

    public static boolean matchesEffects(List<MobEffectInstance> statusEffectInstances, List<SpecialPotion.Effect> effects2) {
        if (statusEffectInstances.size() != effects2.size()) {
            return false;
        }

        label27:
        for (SpecialPotion.Effect effect2 : effects2) {
            for (MobEffectInstance statusEffectInstance : statusEffectInstances) {
                if (statusEffectInstance.getEffect().equals(effect2.effect()) && statusEffectInstance.getAmplifier() == effect2.amplifier()) {
                    continue label27;
                }
            }

            return false;
        }

        return true;
    }

    public Integer getColor() {
        return this.color;
    }

    public Component getDisplayName() {
        return this.displayName;
    }

    public List<SpecialPotion.Effect> getEffects() {
        return this.effects;
    }

    public List<Integer> getParticleColors() {
        return this.particleColors;
    }

    SpecialPotion(Integer integer, Component text, List<SpecialPotion.Effect> effects2, List<Integer> integers) {
        this.color = integer;
        this.displayName = text;
        this.effects = effects2;
        this.particleColors = integers;
    }

    public record Effect(Holder<MobEffect> effect, Integer durationSeconds, Integer amplifier) {
        public Integer getDurationTicks() {
            return this.durationSeconds * 20;
        }
    }
}

package klodovka.daamky.client.feature.impl.visual.killeffect;

import java.util.List;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.AttackEntityEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.Render3DEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.impl.combat.AttackAura;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ColorSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.chat.NotificationUtil;
import klodovka.daamky.client.util.sounds.ClientSoundManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;

/**
 * Daamky 1.1 Kill Effect, stage 1: kill detection (attack memory + death packet + removal reason),
 * kill / totem sounds, the Frag sound pack, Thunder and the golden totem Cross. Other effects were not requested. Base-class note: onDisable() runs when the feature turns ON, onEnable() when it turns OFF.
 */
@FeatureInfo(
    name = "Kill Effect",
    description = "Thunder on kills, golden cross on totem pops, kill and totem sounds.",
    displayName = "Kill Effect",
    category = Category.VISUALS,
    subcategory = Subcategory.WORLD
)
public final class KillEffect extends Feature {
    // Events from the old sounds.json that ClientSoundManager does not define; resolved by name, like the others.
    private static final SoundEvent FRAG_PULSE = event("frag_effect_pulse");
    private static final SoundEvent FRAG_KNOCK_MAIN = event("frag_effect_knock_main");
    private static final SoundEvent FRAG_SPARKS = event("frag_effect_sparks_collision");
    private static final SoundEvent FRAG_ECHO_MAIN = event("frag_effect_echo_main");

    private final ModeSetting style = new ModeSetting("Kill Style", new String[]{"None", "Frag Sounds", "Thunder"}).setValue("Thunder");
    private final ModeSetting killSound = new ModeSetting("Kill Sound", new String[]{"None", "Kill 1", "Kill 2"}).setValue("Kill 1");
    private final NumberSetting killVolume = new NumberSetting("Kill Volume", 100.0F, 0.0F, 100.0F, 1.0F).setVisibleWhen(() -> !this.killSound.is("None"));
    private final ModeSetting totemSound = new ModeSetting("Totem Sound", new String[]{"None", "Totem 1", "Totem 2", "Nothing 1", "Nothing 2"}).setValue("Totem 1");
    private final NumberSetting totemVolume = new NumberSetting("Totem Volume", 100.0F, 0.0F, 100.0F, 1.0F).setVisibleWhen(() -> !this.totemSound.is("None"));
    private final ModeSetting totemMode = new ModeSetting("Totem Effect", new String[]{"None", "Cross"}).setValue("Cross");
    private final ColorSetting totemColor = new ColorSetting("Totem Color", 0xFFFFD65A).setVisibleWhen(() -> !this.totemMode.is("None"));
    private final BooleanSetting totemSelf = new BooleanSetting("Totem Self", false).setVisibleWhen(() -> !this.totemMode.is("None"));
    private final ColorSetting effectColor = new ColorSetting("Color", 0xFFFF3C3C).setVisibleWhen(() -> this.style.is("Thunder"));
    private final NumberSetting effectSize = new NumberSetting("Effect Size", 150.0F, 50.0F, 300.0F, 5.0F);
    private final NumberSetting speed = new NumberSetting("Speed", 100.0F, 25.0F, 200.0F, 1.0F);
    private final MultiSetting targets = new MultiSetting("Effect Targets", "Players", "Friends", "Animals", "Mobs")
        .setValue(List.of("Players", "Animals", "Mobs"));
    private final BooleanSetting debug = new BooleanSetting("Debug", false);

    private final FragEffectDeathMemoryTracker deathMemoryTracker = new FragEffectDeathMemoryTracker();
    private final FragEffectSoundQueue soundQueue = new FragEffectSoundQueue();
    private final KillFx killFx = new KillFx();

    private static SoundEvent event(String name) {
        return SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("daamky", name));
    }

    /** Turned ON (base class naming). */
    @Override
    public void onDisable() {
        super.onDisable();
        this.resetState();
    }

    /** Turned OFF (base class naming). */
    @Override
    public void onEnable() {
        super.onEnable();
        this.resetState();
    }

    @EventHandler
    public void onAttack(AttackEntityEvent event) {
        if (event.getTarget() instanceof LivingEntity target
            && target.isAlive() && target.getHealth() > 0.0F && this.shouldTriggerFor(target)) {
            this.deathMemoryTracker.remember(target, true);
        }
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (!this.isEnabled() || mc.player == null || mc.level == null) {
            this.resetState();
            return;
        }
        LivingEntity auraTarget = Daamky.getInstance().getFeatureManager().getFeature(AttackAura.class).target;
        if (auraTarget != null && auraTarget.isAlive() && auraTarget.getHealth() > 0.0F && this.shouldTriggerFor(auraTarget)) {
            this.deathMemoryTracker.remember(auraTarget, true);
        }
        this.deathMemoryTracker.tick(this::onTrackedKill);
        if (this.style.is("Frag Sounds")) {
            this.soundQueue.tick();
        } else {
            this.soundQueue.clear();
        }
    }

    @EventHandler
    public void onPacket(PacketEvent event) {
        if (!this.isEnabled() || !event.isReceive()) return;
        if (event.getPacket() instanceof ClientboundEntityEventPacket packet) {
            byte status = packet.getEventId();
            if (status == 3 || status == 35) {
                mc.execute(() -> this.handleStatus(packet, status));
            }
        }
    }

    private void handleStatus(ClientboundEntityEventPacket packet, byte status) {
        if (mc.level == null || mc.player == null) return;
        if (!(packet.getEntity(mc.level) instanceof LivingEntity living)) return;
        if (status == 3) {
            this.deathMemoryTracker.markDeathPacket(living);
        } else {
            this.onTotemPop(living);
        }
    }

    private void onTotemPop(LivingEntity entity) {
        boolean self = entity == mc.player;
        if (!self && !this.matchesEffectTarget(entity)) return;
        if (!self && !this.totemSound.is("None")) {
            SoundEvent sound = switch (this.totemSound.getValue()) {
                case "Totem 2" -> ClientSoundManager.TOTEM_V2;
                case "Nothing 1" -> ClientSoundManager.TOTEM_NOTHING1;
                case "Nothing 2" -> ClientSoundManager.TOTEM_NOTHING2;
                default -> ClientSoundManager.TOTEM_V1;
            };
            ClientSoundManager.playDirect(sound, this.totemVolume.getValue() / 100.0F, 1.0F);
        }
        if (this.totemMode.is("None") || (self && !this.totemSelf.getValue())) return;
        this.killFx.spawn(KillFx.Kind.T_CROSS, entity.position(), entity.getBbHeight(), this.totemColor.getValue(),
            this.speedMultiplier(), this.effectSize.getValue() / 100.0F);
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        if (this.isEnabled()) this.killFx.render(event);
    }

    private float speedMultiplier() {
        return Math.max(0.25F, Math.min(2.0F, this.speed.getValue() / 100.0F));
    }

    private void onTrackedKill(LivingEntity entity) {
        if (this.debug.getValue() && mc.player != null) {
            NotificationUtil.info("[KillEffect] kill: " + entity.getName().getString() + " via " + this.deathMemoryTracker.lastReason);
        }
        if (!this.matchesEffectTarget(entity)) return;
        if (!this.killSound.is("None")) {
            SoundEvent sound = this.killSound.is("Kill 2") ? ClientSoundManager.KILL_V2 : ClientSoundManager.KILL_V1;
            ClientSoundManager.playDirect(sound, this.killVolume.getValue() / 100.0F, 1.0F);
        }
        if (this.style.is("Thunder")) {
            this.killFx.spawn(KillFx.Kind.THUNDER, entity.position(), entity.getBbHeight(), this.effectColor.getValue(),
                this.speedMultiplier(), this.effectSize.getValue() / 100.0F);
        }
        if (this.style.is("Frag Sounds")) {
            long offset = Math.round(150.0F / this.speedMultiplier());
            this.soundQueue.schedule(FRAG_PULSE, 0L, 1.0F);
            this.soundQueue.schedule(FRAG_KNOCK_MAIN, offset, 1.0F);
            this.soundQueue.schedule(FRAG_SPARKS, offset * 2L, 0.2F);
            this.soundQueue.schedule(FRAG_ECHO_MAIN, offset * 3L, 0.6F);
        }
    }

    private boolean shouldTriggerFor(LivingEntity entity) {
        return entity != null && entity != mc.player && entity.isAlive() && entity.getHealth() > 0.0F && this.matchesEffectTarget(entity);
    }

    private boolean matchesEffectTarget(LivingEntity entity) {
        List<String> selected = this.targets.getValue();
        if (entity instanceof Player player) {
            boolean friend = Daamky.getInstance().getFriendManager().isFriend(player.getGameProfile().name());
            return selected.contains(friend ? "Friends" : "Players");
        }
        if (entity instanceof Animal) return selected.contains("Animals");
        return entity instanceof Mob && selected.contains("Mobs");
    }

    private void resetState() {
        this.deathMemoryTracker.clear();
        this.soundQueue.clear();
        this.killFx.clear();
    }
}

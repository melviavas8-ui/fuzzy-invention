package klodovka.daamky.client.feature.impl.visual.music;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.Render2DEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.render.font.Fonts;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ButtonSetting;
import klodovka.daamky.client.setting.ColorSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.chat.NotificationUtil;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;

/**
 * Daamky 1.1 Music Lyrics port: plays an OGG from run/daamky/music and shows the matching .lrc lines
 * floating around the player. NOTE: this Feature base calls onDisable() when the feature turns ON and
 * onEnable() when it turns OFF (see Feature.applyState), so the overrides below follow that convention.
 */
@FeatureInfo(
    name = "Music Lyrics",
    description = "Plays an OGG track and shows synchronized lyrics around the player.",
    displayName = "Music Lyrics",
    category = Category.VISUALS,
    subcategory = Subcategory.WORLD
)
public final class MusicLyrics extends Feature {
    private static final String NONE = "Not selected";
    private final Path musicDirectory = FabricLoader.getInstance().getGameDir().resolve("daamky").resolve("music");

    private final ModeSetting track = new ModeSetting("Track", new String[]{NONE});
    private final ButtonSetting refresh = new ButtonSetting("Refresh list", this::refreshTracks);
    private final NumberSetting volume = new NumberSetting("Volume", 1.0F, 0.0F, 1.0F, 0.05F);
    private final BooleanSetting loop = new BooleanSetting("Loop", false);
    private final ModeSetting animation = new ModeSetting("Animation", new String[]{"Vaporize", "LyricFlow", "Typewriter", "PopScale", "KineticSlide", "Fade"});
    private final ColorSetting textColor = new ColorSetting("Text Color", 0xFFF7FAFF);
    private final ModeSetting glowMode = new ModeSetting("Glow Mode", new String[]{"Gradient", "Custom", "Rainbow"});
    private final ColorSetting glowColor = new ColorSetting("Glow Color", 0xFF7896FF).setVisibleWhen(() -> !this.glowMode.is("Rainbow"));
    private final ColorSetting glowColor2 = new ColorSetting("Glow Color 2", 0xFFFF6EC8).setVisibleWhen(() -> this.glowMode.is("Gradient"));
    private final NumberSetting glowIntensity = new NumberSetting("Glow Intensity", 1.2F, 0.0F, 3.0F, 0.1F);
    private final NumberSetting glowSize = new NumberSetting("Glow Size", 1.0F, 0.4F, 2.5F, 0.1F);
    private final NumberSetting glowCore = new NumberSetting("Glow Core", 1.0F, 0.0F, 2.0F, 0.1F);
    private final BooleanSetting glowPulse = new BooleanSetting("Glow Pulse", true);
    private final NumberSetting glowPulseSpeed = new NumberSetting("Pulse Speed", 1.0F, 0.2F, 3.0F, 0.1F).setVisibleWhen(() -> this.glowPulse.getValue());
    private final NumberSetting afterglow = new NumberSetting("Afterglow", 700.0F, 0.0F, 2000.0F, 50.0F);
    private final NumberSetting maxLines = new NumberSetting("Max Lines", 3.0F, 1.0F, 6.0F, 1.0F);
    private final NumberSetting minDistance = new NumberSetting("Min Distance", 2.0F, 1.2F, 4.0F, 0.1F);
    private final NumberSetting maxDistance = new NumberSetting("Max Distance", 4.5F, 2.0F, 7.0F, 0.1F);
    private final NumberSetting arcSpread = new NumberSetting("Arc Spread", 70.0F, 20.0F, 85.0F, 5.0F);
    private final NumberSetting floatHeight = new NumberSetting("Float Height", 0.5F, 0.1F, 2.0F, 0.1F);

    private final OggStreamPlayer player = new OggStreamPlayer();
    private final LyricGlow glowStyle = new LyricGlow();
    private final List<LyricParticle> activeParticles = new ArrayList<>();
    private List<LrcTrack> lyrics = List.of();
    private long startedAtNanos;
    private long durationMillis;
    private int currentLine;
    private boolean validated;

    public MusicLyrics() {
        this.refreshTracks();
    }

    public static MusicLyrics getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(MusicLyrics.class);
    }

    private void refreshTracks() {
        try {
            Files.createDirectories(this.musicDirectory);
            List<String> names = new ArrayList<>();
            names.add(NONE);
            try (var files = Files.list(this.musicDirectory)) {
                files.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".ogg"))
                    .map(path -> path.getFileName().toString())
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .forEach(names::add);
            }
            this.track.setModes(names);
        } catch (IOException exception) {
            this.track.setModes(NONE);
            this.message("Could not read the daamky/music folder: " + safeMessage(exception));
        }
    }

    /** Runs when the feature turns ON (base class naming): reset the session, start on the first tick. */
    @Override
    public void onDisable() {
        super.onDisable();
        this.validated = false;
        this.currentLine = 0;
        this.lyrics = List.of();
        this.activeParticles.clear();
    }

    /** Runs when the feature turns OFF (base class naming): stop audio and release native resources. */
    @Override
    public void onEnable() {
        super.onEnable();
        this.player.close();
        this.lyrics = List.of();
        this.activeParticles.clear();
        this.currentLine = 0;
        this.durationMillis = 0L;
        this.validated = false;
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (!this.isEnabled() || mc.player == null) return;
        if (!this.validated) {
            this.validated = true;
            if (!this.startSelectedTrack()) {
                this.setEnabled(false);
                return;
            }
        }

        this.player.setVolume(this.volume.getValue());
        this.player.tick();
        long elapsed = (System.nanoTime() - this.startedAtNanos) / 1_000_000L;
        this.spawnDueLyrics(elapsed);
        long now = System.currentTimeMillis();
        long afterglowMs = this.afterglow.getValue().longValue();
        this.activeParticles.removeIf(particle -> particle.isDead(now, afterglowMs));

        boolean durationReached = this.durationMillis > 0L && elapsed >= this.durationMillis;
        if (durationReached && this.player.isDrained()) {
            if (this.loop.getValue()) {
                this.validated = false;
            } else {
                this.setEnabled(false);
            }
        }
    }

    private boolean startSelectedTrack() {
        String selected = this.track.getValue();
        if (selected == null || selected.isBlank() || NONE.equals(selected)) {
            this.message("Music Lyrics: select a track in the settings first.");
            return false;
        }
        if (!selected.toLowerCase(Locale.ROOT).endsWith(".ogg")) {
            this.message("Music Lyrics: only .ogg files are supported.");
            return false;
        }
        Path audio = this.musicDirectory.resolve(selected).normalize();
        if (!audio.startsWith(this.musicDirectory) || !Files.isRegularFile(audio)) {
            this.message("Music Lyrics: the selected OGG file was not found in daamky/music.");
            return false;
        }
        Path lrc = this.musicDirectory.resolve(stripExtension(audio.getFileName().toString()) + ".lrc");
        if (!Files.isRegularFile(lrc)) {
            this.message("Music Lyrics: no " + lrc.getFileName() + " file next to the track.");
            return false;
        }
        try {
            this.lyrics = LrcParser.read(lrc);
            if (this.lyrics.isEmpty()) {
                this.message("Music Lyrics: " + lrc.getFileName() + " has no lines with valid timestamps.");
                return false;
            }
            this.player.open(audio);
            this.player.setVolume(this.volume.getValue());
            this.startedAtNanos = System.nanoTime();
            this.durationMillis = this.player.getDurationMillis();
            this.currentLine = 0;
            this.activeParticles.clear();
            return true;
        } catch (Exception | LinkageError exception) {
            this.message("Music Lyrics: could not start the track: " + safeMessage(exception));
            this.player.close();
            return false;
        }
    }

    private void spawnDueLyrics(long elapsed) {
        if (mc.player == null || mc.gameRenderer == null) return;
        long now = System.currentTimeMillis();
        while (this.currentLine < this.lyrics.size()) {
            LrcTrack line = this.lyrics.get(this.currentLine);
            if (elapsed < line.timeMillis()) break;

            long nextStart = this.currentLine + 1 < this.lyrics.size()
                ? this.lyrics.get(this.currentLine + 1).timeMillis()
                : line.timeMillis() + 3500L;
            long lineDuration = Math.max(1400L, Math.min(5500L, nextStart - line.timeMillis()));
            long age = elapsed - line.timeMillis();
            if (age < lineDuration && !line.text().isBlank()) {
                Vec3 position = this.findSpawnPosition();
                if (position != null) {
                    int maxAllowed = Math.round(this.maxLines.getValue());
                    while (this.countTextAlive(now) >= maxAllowed) {
                        boolean removed = false;
                        for (int i = 0; i < this.activeParticles.size(); i++) {
                            if (this.activeParticles.get(i).isTextAlive(now)) {
                                this.activeParticles.remove(i);
                                removed = true;
                                break;
                            }
                        }
                        if (!removed) break;
                    }
                    this.activeParticles.add(new LyricParticle(
                        line.text(), position, now - age, lineDuration, this.floatHeight.getValue()
                    ));
                }
            }
            this.currentLine++;
        }
    }

    private int countTextAlive(long now) {
        int count = 0;
        for (LyricParticle particle : this.activeParticles) {
            if (particle.isTextAlive(now)) count++;
        }
        return count;
    }

    private void syncGlowStyle() {
        LyricGlow g = this.glowStyle;
        g.textColor = this.textColor.getValue() & 0xFFFFFF;
        g.colorA = this.glowColor.getValue() & 0xFFFFFF;
        g.colorB = this.glowColor2.getValue() & 0xFFFFFF;
        g.rainbow = this.glowMode.is("Rainbow");
        g.gradient = this.glowMode.is("Gradient");
        g.intensity = this.glowIntensity.getValue();
        g.size = this.glowSize.getValue();
        g.core = this.glowCore.getValue();
        g.pulse = this.glowPulse.getValue();
        g.pulseSpeed = this.glowPulseSpeed.getValue();
        g.afterglowMs = this.afterglow.getValue().longValue();
    }

    /** Places lyric text in a forward-facing arc in front of the camera. */
    private Vec3 findSpawnPosition() {
        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 eye = mc.player.getEyePosition();
        double spread = this.arcSpread.getValue();
        double min = this.minDistance.getValue();
        double max = Math.max(min + 0.5, this.maxDistance.getValue());
        Vec3 best = null;
        double bestSeparation = -1.0;

        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = Math.toRadians(camera.yRot() + ThreadLocalRandom.current().nextDouble(-spread, spread));
            double distance = ThreadLocalRandom.current().nextDouble(min, max);
            double yOffset = ThreadLocalRandom.current().nextDouble(-0.25, 0.55);
            Vec3 candidate = new Vec3(
                eye.x - Math.sin(angle) * distance,
                eye.y + yOffset,
                eye.z + Math.cos(angle) * distance
            );

            if (this.activeParticles.isEmpty()) return candidate;
            double nearest = Double.MAX_VALUE;
            for (LyricParticle particle : this.activeParticles) {
                nearest = Math.min(nearest, candidate.distanceTo(particle.getBasePosition()));
            }
            if (nearest >= 1.35) return candidate;
            if (nearest > bestSeparation) {
                bestSeparation = nearest;
                best = candidate;
            }
        }
        return best;
    }

    @EventHandler
    public void onRender2D(Render2DEvent event) {
        if (!this.isEnabled() || this.activeParticles.isEmpty() || mc.player == null || mc.level == null) return;
        this.syncGlowStyle();
        String mode = this.animation.getValue();
        long now = System.currentTimeMillis();
        for (LyricParticle particle : this.activeParticles) {
            particle.render(event.getContext(), Fonts.INTER_MEDIUM, mode, now, this.glowStyle);
        }
    }

    private void message(String text) {
        NotificationUtil.info(text);
    }

    private static String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    private static String safeMessage(Throwable throwable) {
        String message = throwable.getMessage();
        return message == null || message.isBlank() ? throwable.getClass().getSimpleName() : message;
    }
}

package klodovka.daamky.client.feature.impl.render;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.player.RaycastUtil;

@FeatureInfo(
    name = "Removals",
    description = "feature.impl.render.removals",
    displayName = "feature.impl.render.removals",
    category = Category.VISUALS,
    subcategory = Subcategory.WORLD
)
public final class Removals extends Feature {
    private static final Set<Block> SCULK_BLOCKS = Set.of(Blocks.SCULK, Blocks.SCULK_VEIN, Blocks.SCULK_CATALYST, Blocks.SCULK_SHRIEKER);
    private static final Set<Block> SCULK_SENSOR_BLOCKS = Set.of(Blocks.SCULK_SENSOR, Blocks.CALIBRATED_SCULK_SENSOR);
    private static final Set<ParticleType<?>> SCULK_PARTICLES = Set.of(
        ParticleTypes.VIBRATION, ParticleTypes.SCULK_CHARGE, ParticleTypes.SCULK_CHARGE_POP, ParticleTypes.SCULK_SOUL, ParticleTypes.SHRIEK
    );
    private static volatile Set<Block> hiddenBlocks = Set.of();
    private final MultiSetting elements = new MultiSetting(
            "removals.elements",
            BooleanSetting.of("fire", true),
            BooleanSetting.of("fog", false),
            BooleanSetting.of("lava", false),
            BooleanSetting.of("water", false),
            BooleanSetting.of("shake", true),
            BooleanSetting.of("bossbar", false),
            BooleanSetting.of("player_glow", true),
            BooleanSetting.of("enchant_glint", false),
            BooleanSetting.of("bad_effects", true),
            BooleanSetting.of("black_hearts", true),
            BooleanSetting.of("scoreboard", false),
            BooleanSetting.of("totem_anim", false),
            BooleanSetting.of("hand_anim", true),
            BooleanSetting.of("block_particles", false),
            BooleanSetting.of("mace_particles", false),
            BooleanSetting.of("explosion_particles", false),
            BooleanSetting.of("vegetation", false),
            BooleanSetting.of("sculk", false),
            BooleanSetting.of("sculk_sensors", false),
            BooleanSetting.of("sculk_particles", false),
            BooleanSetting.of("eat_bob", false),
            BooleanSetting.of("remove_sounds", false)
        )
        .setOnChange(this::updateHiddenBlocks);
    private final MultiSetting soundCheck = new MultiSetting(
            "removals.soundCheck",
            BooleanSetting.of("event_spawn", true),
            BooleanSetting.of("wither_hit", true),
            BooleanSetting.of("trident", true),
            BooleanSetting.of("exp_bottle", true),
            BooleanSetting.of("thunder", true),
            BooleanSetting.of("totem", true)
        )
        .setVisibleWhen(() -> this.elements.has("remove_sounds"));
    private final BooleanSetting hideEntities = new BooleanSetting("removals.hideEntities", false);
    private final MultiSetting hideTypes = new MultiSetting("removals.hideTypes", BooleanSetting.of("items", true), BooleanSetting.of("players", false))
        .setVisibleWhen(() -> this.hideEntities.getValue());
    private final ModeSetting hideCondition = new ModeSetting("removals.hideCondition", new String[]{"always", "closer", "farther", "wall"})
        .setVisibleWhen(() -> this.hideEntities.getValue());
    private final NumberSetting hideDistance = new NumberSetting("removals.hideDistance", 16.0F, 1.0F, 128.0F, 1.0F)
        .setVisibleWhen(() -> !this.hideEntities.getValue() || !this.hideCondition.is("closer") && !this.hideCondition.is("farther") ? false : true);

    public static Removals getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(Removals.class);
    }

    public static boolean isRemoved(String string) {
        Removals removals = getInstance();
        return removals != null && removals.isEnabled() && removals.elements.has(string);
    }

    public static boolean isEntityHidden(Entity entity) {
        Removals removals = getInstance();
        return removals != null && removals.isEnabled() && removals.shouldHideEntity(entity);
    }

    public static boolean isBlockHidden(Block block) {
        return hiddenBlocks.contains(block);
    }

    public static boolean shouldCullFace(BlockState blockState, BlockState blockState2) {
        boolean flag;
        if (blockState.getBlock() == blockState2.getBlock()) {
            flag = isBlockHidden(blockState2.getBlock());
        } else {
            flag = false;
        }

        return flag && blockState.getFluidState() == blockState2.getFluidState();
    }

    public static boolean isParticleRemoved(ParticleOptions particleEffect) {
        boolean flag = SCULK_PARTICLES.contains(particleEffect.getType()) || particleEffect == DustColorTransitionOptions.SCULK_TO_REDSTONE;
        boolean flag2 = particleEffect.getType() == ParticleTypes.EXPLOSION || particleEffect.getType() == ParticleTypes.EXPLOSION_EMITTER;
        return flag && isRemoved("sculk_particles") || flag2 && isRemoved("explosion_particles");
    }

    @Override
    public void onDisable() {
        super.onDisable();
        this.updateHiddenBlocks();
    }

    @Override
    public void onEnable() {
        super.onEnable();
        this.updateHiddenBlocks();
    }

    private void updateHiddenBlocks() {
        HashSet hashSet = new HashSet();
        if (this.isEnabled() && this.elements.has("sculk")) {
            hashSet.addAll(SCULK_BLOCKS);
        }

        if (this.isEnabled() && this.elements.has("sculk_sensors")) {
            hashSet.addAll(SCULK_SENSOR_BLOCKS);
        }

        if (this.isEnabled() && this.elements.has("vegetation")) {
            hashSet.addAll(
                Set.of(
                    Blocks.SHORT_GRASS,
                    Blocks.TALL_GRASS,
                    Blocks.FERN,
                    Blocks.LARGE_FERN,
                    Blocks.SHORT_DRY_GRASS,
                    Blocks.TALL_DRY_GRASS,
                    Blocks.DEAD_BUSH,
                    Blocks.BUSH,
                    Blocks.FIREFLY_BUSH,
                    Blocks.SEAGRASS,
                    Blocks.TALL_SEAGRASS,
                    Blocks.CRIMSON_ROOTS,
                    Blocks.WARPED_ROOTS,
                    Blocks.NETHER_SPROUTS,
                    Blocks.DANDELION,
                    Blocks.POPPY,
                    Blocks.BLUE_ORCHID,
                    Blocks.ALLIUM,
                    Blocks.AZURE_BLUET,
                    Blocks.RED_TULIP,
                    Blocks.ORANGE_TULIP,
                    Blocks.WHITE_TULIP,
                    Blocks.PINK_TULIP,
                    Blocks.OXEYE_DAISY,
                    Blocks.CORNFLOWER,
                    Blocks.LILY_OF_THE_VALLEY,
                    Blocks.WITHER_ROSE,
                    Blocks.SUNFLOWER,
                    Blocks.LILAC,
                    Blocks.ROSE_BUSH,
                    Blocks.PEONY,
                    Blocks.TORCHFLOWER,
                    Blocks.PITCHER_PLANT,
                    Blocks.OPEN_EYEBLOSSOM,
                    Blocks.CLOSED_EYEBLOSSOM,
                    Blocks.PINK_PETALS,
                    Blocks.WILDFLOWERS,
                    Blocks.SPORE_BLOSSOM
                )
            );
        }

        if (!hashSet.equals(hiddenBlocks)) {
            hiddenBlocks = Set.copyOf(hashSet);
            if (mc.level != null) {
                mc.execute(mc.levelRenderer::resetLevelRenderData);
            }
        }
    }

    private boolean shouldHideEntity(Entity entity) {
        if (!this.hideEntities.getValue() || entity == null || mc.player == null) {
            return false;
        } else if (entity == mc.player) {
            return false;
        } else {
            return !this.isHideType(entity) ? false : this.matchesHideCondition(entity);
        }
    }

    private boolean isHideType(Entity entity) {
        if (entity instanceof ItemEntity) {
            return this.hideTypes.has("items");
        } else {
            return entity instanceof Player ? this.hideTypes.has("players") : false;
        }
    }

    private boolean matchesHideCondition(Entity entity) {
        if (this.hideCondition.is("always")) {
            return true;
        }

        if (this.hideCondition.is("wall")) {
            return this.isBehindWall(entity);
        }

        double d = mc.player.distanceTo(entity);
        return this.hideCondition.is("closer") ? d <= this.hideDistance.getValue().floatValue() : d >= this.hideDistance.getValue().floatValue();
    }

    private boolean isBehindWall(Entity entity) {
        return !RaycastUtil.canSee(mc.player.getEyePosition(), entity.getBoundingBox().getCenter());
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive()) {
            Packet packet = packetEvent.getPacket();
            if (this.elements.has("mace_particles") && packet instanceof ClientboundLevelEventPacket && ((ClientboundLevelEventPacket)packet).getType() == 2013) {
                packetEvent.cancel();
            } else if (this.elements.has("remove_sounds")) {
                if (packet instanceof ClientboundSoundPacket playSoundS2CPacket && this.isSoundBlocked(playSoundS2CPacket.getSound().value())) {
                    packetEvent.cancel();
                }

                if (packet instanceof ClientboundSoundEntityPacket playSoundFromEntityS2CPacket && this.isSoundBlocked(playSoundFromEntityS2CPacket.getSound().value())) {
                    packetEvent.cancel();
                }

                if (packet instanceof ClientboundLevelEventPacket worldEventS2CPacket && worldEventS2CPacket.getType() == 2002 && worldEventS2CPacket.getData() == -13083194 && this.soundCheck.has("exp_bottle")) {
                    packetEvent.cancel();
                }
            }
        }
    }

    private boolean isSoundBlocked(SoundEvent soundEvent) {
        String string = soundEvent.location().getPath();
        if (string.equals("ui.toast.challenge_complete") && this.soundCheck.has("event_spawn")) {
            return true;
        } else if (string.equals("entity.experience_orb.pickup") && this.soundCheck.has("wither_hit")) {
            return true;
        } else if (string.startsWith("item.trident") && this.soundCheck.has("trident")) {
            return true;
        } else {
            return string.equals("item.totem.use") && this.soundCheck.has("totem")
                ? true
                : string.startsWith("entity.lightning_bolt") && this.soundCheck.has("thunder");
        }
    }

    public MultiSetting getElements() {
        return this.elements;
    }

    public MultiSetting getSoundCheck() {
        return this.soundCheck;
    }

    public BooleanSetting getHideEntities() {
        return this.hideEntities;
    }

    public MultiSetting getHideTypes() {
        return this.hideTypes;
    }

    public ModeSetting getHideCondition() {
        return this.hideCondition;
    }

    public NumberSetting getHideDistance() {
        return this.hideDistance;
    }
}

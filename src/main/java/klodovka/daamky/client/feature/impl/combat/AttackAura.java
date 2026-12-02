package klodovka.daamky.client.feature.impl.combat;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.deobf.ExactMath;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.HudPostRenderEvent;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.PostMotionEvent;
import klodovka.daamky.client.event.impl.Render2DEvent;
import klodovka.daamky.client.event.impl.Render3DEvent;
import klodovka.daamky.client.event.impl.SprintEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.TaskHandler;
import klodovka.daamky.client.feature.component.FreeLookComponent;
import klodovka.daamky.client.feature.component.TargetComponent;
import klodovka.daamky.client.feature.impl.combat.aura.AttackTimer;
import klodovka.daamky.client.feature.impl.combat.aura.rotation.FunTimeRotation;
import klodovka.daamky.client.feature.impl.combat.aura.rotation.LegacyRotations;
import klodovka.daamky.client.feature.impl.combat.aura.rotation.LegitRotation;
import klodovka.daamky.client.feature.impl.combat.aura.rotation.MimicalRotation;
import klodovka.daamky.client.feature.impl.combat.aura.rotation.NormalRotation;
import klodovka.daamky.client.feature.impl.combat.aura.rotation.SnapsRotation;
import klodovka.daamky.client.feature.impl.combat.aura.rotation.ShardRotation;
import klodovka.daamky.client.feature.impl.combat.aura.rotation.SpookyRotation;
import klodovka.daamky.client.feature.impl.combat.aura.rotation.TestRotation;
import klodovka.daamky.client.feature.impl.combat.aura.rotation.TrainedRotation;
import klodovka.daamky.client.feature.impl.combat.rotation.HumanizedAimHandler;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.render.Radius;
import klodovka.daamky.client.render.RenderUtil;
import klodovka.daamky.client.script.ScriptAuraHooks;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ButtonSetting;
import klodovka.daamky.client.setting.ColorSetting;
import klodovka.daamky.client.setting.GroupSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.RangeSetting;
import klodovka.daamky.client.setting.Setting;
import klodovka.daamky.client.setting.Unit;
import klodovka.daamky.client.setting.WaveSetting;
import klodovka.daamky.client.util.ActionSequence;
import klodovka.daamky.client.util.chat.ChatUtil;
import klodovka.daamky.client.util.chat.NotificationUtil;
import klodovka.daamky.client.util.color.ColorUtil;
import klodovka.daamky.client.util.color.Theme;
import klodovka.daamky.client.util.compat.ProtocolUtil;
import klodovka.daamky.client.util.math.StopWatch;
import klodovka.daamky.client.util.math.TimerUtil;
import klodovka.daamky.client.util.player.CombatUtil;
import klodovka.daamky.client.util.player.MoveUtil;
import klodovka.daamky.client.util.player.MovementSimulator;
import klodovka.daamky.client.util.player.RaycastUtil;
import ua.mintantileak.profile.Profile;
import ua.mintantileak.profile.Role;

@FeatureInfo(
    name = "AttackAura",
    description = "feature.impl.combat.attackaura",
    displayName = "feature.impl.combat.attackaura",
    category = Category.COMBAT,
    subcategory = Subcategory.AURA
)
public final class AttackAura extends Feature {
    private final MultiSetting targets = new MultiSetting(
        "aura.targets",
        BooleanSetting.of("players", true),
        BooleanSetting.of("invisible", true),
        BooleanSetting.of("naked", true),
        BooleanSetting.of("teammates", false),
        BooleanSetting.of("animals", false),
        BooleanSetting.of("mobs", false)
    );
    private final ModeSetting sortMode = new ModeSetting("aura.sortMode", new String[]{"adaptive", "distance", "health", "aim"}).setValue("aim");
    public final NumberSetting range = new NumberSetting("aura.range", 3.0F, 2.0F, 6.0F, 0.1F);
    private final NumberSetting preRange = new NumberSetting("aura.preRange", 1.0F, 0.0F, 3.0F, 0.1F)
        .setVisibleWhen(() -> !this.componentMode.is("zaporozhets") ? true : false);
    private final BooleanSetting throughWalls = new BooleanSetting("aura.throughWalls", true);
    private static final String[] COMPONENT_MODES = new String[]{
        "normal", "funtime", "ftsnaps", "spooky", "snaps", "legit", "zaporozhets", "mimical", "trained", "test", "shard",
        "snap", "legitsnap", "spookytime", "spookytime2", "spookytime3", "whiterise", "sloth", "reallyworld", "mlsac"
    };
    private static final String[] ESP_STYLES = new String[]{
        "diamond", "circle", "old_circle", "ghosts", "crystal", "lightning", "infinity", "sunlight", "discharge"
    };
    private final ModeSetting componentMode = new ModeSetting("aura.componentMode", COMPONENT_MODES);
    public final ModeSetting moveCorrection = new ModeSetting("aura.moveCorrection", new String[]{"focus", "targeted", "subtle", "none"}).setValue("subtle");
    public final ModeSetting sprint = new ModeSetting("aura.sprint", new String[]{"packet", "legit", "keep"});
    private final NumberSetting snapsFov = new NumberSetting("aura.snapsFov", 360.0F, 30.0F, 360.0F, 5.0F, Unit.DEGREE)
        .setVisibleWhen(() -> this.componentMode.is("snaps"));
    private final NumberSetting legitSpeed = new NumberSetting("aura.legitSpeed", 110.0F, 35.0F, 240.0F, 1.0F, Unit.DEGREE_PER_SECOND)
        .setVisibleWhen(() -> this.componentMode.is("legit"));
    private final NumberSetting ftsnapsFov = new NumberSetting("aura.ftsnapsFov", 180.0F, 10.0F, 360.0F, 5.0F, Unit.DEGREE)
        .setVisibleWhen(() -> this.componentMode.is("ftsnaps"));
    private final RangeSetting ftsnapsHang = new RangeSetting("aura.ftsnapsHang", 2.0F, 8.0F, 1.0F, 20.0F, 1.0F)
        .setVisibleWhen(() -> this.componentMode.is("ftsnaps"));
    private final BooleanSetting hitRandom = new BooleanSetting("aura.hitRandom", true).setVisibleWhen(() -> this.componentMode.is("ftsnaps"));
    private final GroupSetting pitchWave = new GroupSetting("aura.pitchWave", true).setVisibleWhen(() -> this.componentMode.is("funtime"));
    private final WaveSetting pitchWaveShape = new WaveSetting(this.pitchWave, "aura.waveShape", WaveSetting.Axis.YAW).setDisplayName("waveDegrees");
    private final GroupSetting yawWave = new GroupSetting("aura.yawWave", true).setVisibleWhen(() -> this.componentMode.is("funtime"));
    private final WaveSetting yawWaveShape = new WaveSetting(this.yawWave, "aura.waveShape", WaveSetting.Axis.PITCH).setDisplayName("waveDegrees");
    private final Setting<Runnable> trainedPanel = new ButtonSetting("aura.trainedPanel", () -> Daamky.getInstance().getClickGui().toggleNeuroPanel())
        .setVisibleWhen(() -> this.componentMode.is("trained"));
    private final ModeSetting attackMode = new ModeSetting("aura.attackMode", new String[]{"1.8", "1.9+"}).setValue("1.9+");
    private final BooleanSetting smartCrits = new BooleanSetting("aura.smartCrits", false);
    private final MultiSetting checks = new MultiSetting(
        "aura.checks",
        BooleanSetting.of("no_hit_eating", true),
        BooleanSetting.of("no_hit_container", false),
        BooleanSetting.of("no_hit_elytra", true),
        BooleanSetting.of("weapon_only", false),
        BooleanSetting.of("off_on_death", true),
        BooleanSetting.of("break_shield", false),
        BooleanSetting.of("sync_attack", false),
        BooleanSetting.of("swap_on_hit", false),
        BooleanSetting.of("hit_shared_vehicle", true),
        BooleanSetting.of("show_fov", false).setVisibleWhen(() -> this.componentMode.is("snaps"))
    );
    private final GroupSetting targetEsp = new GroupSetting("aura.targetEsp", true);
    private final ModeSetting espStyle = new ModeSetting(this.targetEsp, "aura.espStyle", ESP_STYLES);
    private final ModeSetting espDepth = new ModeSetting(this.targetEsp, "aura.espDepth", new String[]{"auto", "always", "never"})
        .setVisibleWhen(() -> !this.espStyle.is("crystal") && !this.espStyle.is("lightning") ? false : true);
    private final ModeSetting espColorMode = new ModeSetting(this.targetEsp, "aura.espColorMode", new String[]{"client", "fade", "static"});
    private final ColorSetting espColor = new ColorSetting(this.targetEsp, "aura.espColor", -12417035).setVisibleWhen(() -> this.espColorMode.is("static"));
    private final ColorSetting espFadeColor1 = new ColorSetting(this.targetEsp, "aura.espFadeColor1", -12417035)
        .setVisibleWhen(() -> this.espColorMode.is("fade"));
    private final ColorSetting espFadeColor2 = new ColorSetting(this.targetEsp, "aura.espFadeColor2", -5218320).setVisibleWhen(() -> this.espColorMode.is("fade"));
    public LivingEntity target;
    private LivingEntity lastTarget;
    private float inRangeTicks = 0.0F;
    private final Vector2f serverRotation = new Vector2f();
    private boolean boostedJitter;
    public float rotationProgress;
    private int attackCount = 0;
    private final FunTimeHitSwapHandler swapController = new FunTimeHitSwapHandler();
    private final TimerUtil rotationAnimator = new TimerUtil();
    private final ActionSequence tickTracker = new ActionSequence();
    private AttackAura.SnapDirection snapDirection = AttackAura.SnapDirection.READY;
    public final StopWatch hurtTimer = new StopWatch();
    public boolean recentlyHurt = false;
    private final StopWatch attackCooldownTimer = new StopWatch();
    private float fovCircleRadius;
    private long lastFovFrameNanos;
    private final Map<String, TaskHandler> rotationHandlers = this.createRotationHandlers();
    private double jitterX;
    private double jitterY;
    private long lastJitterTime;

    private Map<String, TaskHandler> createRotationHandlers() {
        Map<String, TaskHandler> handlers = new java.util.HashMap<>();
        handlers.put("normal", new NormalRotation(this));
        handlers.put("funtime", new FunTimeRotation(this));
        handlers.put("ftsnaps", new HumanizedAimHandler(this));
        handlers.put("spooky", new SpookyRotation(this));
        handlers.put("snaps", new SnapsRotation(this));
        handlers.put("legit", new LegitRotation(this));
        handlers.put("mimical", new MimicalRotation(this));
        handlers.put("trained", new TrainedRotation(this));
        handlers.put("test", new TestRotation(this));
        handlers.put("shard", new ShardRotation(this));
        LegacyRotations.register(handlers, this);
        return handlers;
    }

    public AttackAura() {
        this.updateModeVisibility();
    }

    public static AttackAura getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager == null ? null : featureManager.getFeature(AttackAura.class);
    }

    private void updateModeVisibility() {
        BooleanSetting booleanSetting = this.componentMode.getModeToggle("test");
        if (booleanSetting != null) {
            booleanSetting.setVisibleWhen(AttackAura::isAdminRole);
        }

        if (!isAdminRole() && this.componentMode.is("test")) {
            this.componentMode.setValue(COMPONENT_MODES[0]);
        }

        for (String string : new String[]{"funtime", "ftsnaps"}) {
            BooleanSetting booleanSetting2 = this.componentMode.getModeToggle(string);
            if (booleanSetting2 != null) {
                booleanSetting2.setVisibleWhen(() -> false);
            }
        }
    }

    private static boolean isAdminRole() {
        Role role = Profile.getRole();
        return role != null && role.ordinal() >= Role.ADMIN.ordinal();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        this.rotationHandlers.values().forEach(TaskHandler::reset);
        if (mc.player != null) {
            this.serverRotation.set(mc.player.getYRot(), mc.player.getXRot());
            if (this.throughWalls.getValue() && ServerManager.isHolyWorld() && !ProtocolUtil.isVersion("1.20.6")) {
                ChatUtil.print(Language.translate("aura.holyWallsVersion", "Для рабочих ударов через стены зайди с версии 1.20.6!"));
            }
        }
    }

    @Override
    public void onEnable() {
        TaskHandler taskHandler = this.getRotationHandler();
        if (taskHandler != null) {
            taskHandler.restart();
        }

        this.reset();
        super.onEnable();
    }

    @EventHandler
    public void onMoveInput(MoveInputEvent moveInputEvent) {
        if (mc.player != null && this.target != null && !MoveUtil.isRidingNautilus()) {
            if (this.moveCorrection.is("focus")) {
                moveInputEvent.setForward(1.0F);
                moveInputEvent.setStrafe(0.0F);
                MoveUtil.fixMovementToTarget(moveInputEvent, mc.player.getYRot(), this.target);
            }

            if (this.moveCorrection.is("targeted")) {
                MoveUtil.fixMovementToTarget(moveInputEvent, mc.player.getYRot(), this.target);
            }

            if (this.moveCorrection.is("none") && this.componentMode.is("ftsnaps") && FreeLookComponent.isActive()) {
                MoveUtil.fixMovement(moveInputEvent, FreeLookComponent.getYaw());
            }
        }
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.getPacket() instanceof ServerboundMovePlayerPacket playerMoveC2SPacket && playerMoveC2SPacket.hasRotation()) {
            this.serverRotation.set(playerMoveC2SPacket.getYRot(this.serverRotation.x), playerMoveC2SPacket.getXRot(this.serverRotation.y));
        } else {
            if (packetEvent.getPacket() instanceof ClientboundPlayerPositionPacket playerPositionLookS2CPacket) {
                this.serverRotation.set(playerPositionLookS2CPacket.change().yRot(), playerPositionLookS2CPacket.change().xRot());
            }
        }
    }

    @EventHandler(priority = -500)
    public void onSprint(SprintEvent sprintEvent) {
        if (this.sprint.is("legit") && CombatUtil.isCritReady(this.target, (float)this.getAttackRange())) {
            sprintEvent.setSprinting(false);
        }
    }

    @EventHandler
    public void onRender2D(Render2DEvent render2DEvent) {
        boolean flag = this.snapsFov.getValue() < 180.0F;
        if (mc.player != null && this.componentMode.is("snaps") && this.checks.getOption("show_fov").getValue() && flag) {
            float f = mc.getWindow().getGuiScaledWidth() / 2.0F;
            float f2 = mc.getWindow().getGuiScaledHeight() / 2.0F;
            float f3 = f2 / (float)Math.tan(Math.toRadians(mc.options.fov().get().intValue() / 2.0));
            float f4 = Math.min(this.snapsFov.getValue() / 2.0F, 89.0F);
            float f5 = Math.min(f3 * (float)Math.tan(Math.toRadians(f4)), f + f2);
            long l = System.nanoTime();
            float f6 = Math.min((float)(l - this.lastFovFrameNanos) / 1.0E9F, 0.1F);
            this.lastFovFrameNanos = l;
            AttackAura attackAura;
            float f7;
            if (this.fovCircleRadius <= 0.0F) {
                attackAura = this;
                f7 = f5;
            } else {
                attackAura = this;
                f7 = this.fovCircleRadius + (f5 - this.fovCircleRadius) * (1.0F - (float)Math.exp(-f6 * 18.0F));
            }

            attackAura.fovCircleRadius = f7;
            float f8 = this.fovCircleRadius;
            int i = ColorUtil.multiplyAlpha(Theme.getPrimary(), 0.75F);
            new RenderUtil(render2DEvent.getContext(), f - f8, f2 - f8, f8 * 2.0F, f8 * 2.0F).shadow(1.0F, i, Radius.all(f8));
        } else {
            this.fovCircleRadius = 0.0F;
        }
    }

    @EventHandler
    public void onRenderWorld(Render3DEvent render3DEvent) {
        TaskHandler taskHandler = this.getRotationHandler();
        if (taskHandler != null && taskHandler.getPhase() == TaskHandler.Phase.RENDER) {
            if (mc.player != null && this.target != null) {
                taskHandler.update(this.target);
            } else {
                taskHandler.reset();
            }
        }
    }

    @EventHandler
    public void onUpdate(HudPostRenderEvent hudPostRenderEvent) {
        this.tickTracker.tick();
        if (mc.player == null || mc.level == null) {
            this.reset();
        } else if (!ProtocolUtil.isAvailable() && this.componentMode.is("zaporozhets")) {
            NotificationUtil.error(this.getDisplayName(), Language.translate("aura.needVersion117", "Нужно зайти на сервер с версии 1.17 и выше!"));
            this.setEnabled(false);
        } else {
            TriggerBot triggerBot = TriggerBot.getInstance();
            if (triggerBot != null && triggerBot.isEnabled()) {
                triggerBot.setEnabled(false);
            }

            if (this.checks.getOption("off_on_death").getValue() && !mc.player.isAlive()) {
                this.setEnabled(false);
            } else {
                this.updateTarget();
                if (this.target == null) {
                    this.reset();
                } else if (this.isTargetReachable()) {
                    this.inRangeTicks++;
                } else {
                    this.inRangeTicks = 0.0F;
                }
            }
        }
    }

    @EventHandler
    public void onUpdateAttack(HudPostRenderEvent hudPostRenderEvent) {
        if (Criticals.isPostMode()) {
            this.tryAttack();
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (!Criticals.isPostMode()) {
            this.tryAttack();
        }

        this.updateSwapState();
        TaskHandler taskHandler = this.getRotationHandler();
        if (taskHandler != null && taskHandler.getPhase() == TaskHandler.Phase.TICK) {
            if (this.target == null) {
                taskHandler.onStart();
            } else {
                taskHandler.update(this.target);
            }
        }
    }

    private void updateSwapState() {
        LocalPlayer clientPlayerEntity = mc.player;
        LivingEntity livingEntity = this.target;
        FunTimeHitSwapHandler funTimeHitSwapHandler = this.swapController;
        if (clientPlayerEntity != null) {
            if (livingEntity != null) {
                boolean flag = ServerManager.isServer("funtime");
                ModeSetting modeSetting = this.attackMode;
                if (!flag && !ServerManager.isLocalProxy()) {
                    funTimeHitSwapHandler.tick(false);
                } else {
                    boolean flag2 = modeSetting.is("1.9+");
                    MultiSetting multiSetting = this.checks;
                    if (flag2) {
                        if (multiSetting.getOption("swap_on_hit").getValue()) {
                            if (this.willAttackInTicks(1)) {
                                if (this.shouldSwapOnHit()) {
                                    funTimeHitSwapHandler.tick(false);
                                } else {
                                    funTimeHitSwapHandler.tick(true);
                                }
                            } else {
                                funTimeHitSwapHandler.tick(false);
                            }
                        } else {
                            funTimeHitSwapHandler.tick(false);
                        }
                    } else {
                        funTimeHitSwapHandler.tick(false);
                    }
                }
            } else {
                funTimeHitSwapHandler.tick(false);
            }
        } else {
            funTimeHitSwapHandler.tick(false);
        }
    }

    private boolean shouldSwapOnHit() {
        return FunTimeHitSwapHandler.isSwapBlocked() ? true : this.isAttackBlocked();
    }

    public boolean willAttackInTicks(int i) {
        if (this.isAttackBlocked()) {
            return false;
        }

        long l = i * -50L;
        if (AttackTimer.hasCooldownPassed(l)) {
            boolean flag = this.canAttackIn(l);
            LivingEntity livingEntity = this.target;
            if (!flag) {
                double d = CombatUtil.getRayDistance(livingEntity);
                double d2 = this.getAttackRange();
                if (!(d > d2)) {
                    MovementSimulator movementSimulator = MovementSimulator.simulate(i);
                    return !movementSimulator.isOnGround() ? movementSimulator.getFallDistance() > 0.0F : false;
                } else {
                    return false;
                }
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    @EventHandler
    public void onAttack(PostMotionEvent postMotionEvent) {
        this.swapController.onAttackFinished();
    }

    @EventHandler(priority = -500)
    public void onPostUpdate(HudPostRenderEvent hudPostRenderEvent) {
        if (mc.player != null) {
            TaskHandler taskHandler = this.getRotationHandler();
            if (this.target == null) {
                if (taskHandler != null && taskHandler.getPhase() != TaskHandler.Phase.TICK) {
                    taskHandler.onStart();
                }
            } else if (ScriptAuraHooks.hasRotationMode(this.componentMode.getValue())) {
                ScriptAuraHooks.applyRotation(this.componentMode.getValue(), this.target, this.getAttackRange());
            } else {
                if (taskHandler != null && taskHandler.getPhase() == TaskHandler.Phase.FRAME) {
                    taskHandler.update(this.target);
                }
            }
        }
    }

    private TaskHandler getRotationHandler() {
        return this.rotationHandlers.get(this.componentMode.getValue().toLowerCase(Locale.ROOT));
    }

    private boolean isAttackBlocked() {
        if (mc.player != null) {
            boolean flag;
            if (mc.player.isUsingItem()) {
                Item item = mc.player.getUseItem().getItem();
                Item item2 = Items.SHIELD;
                if (item != item2) {
                    flag = false;
                } else {
                    flag = true;
                }
            } else {
                flag = false;
            }

            ItemStack itemStack = mc.player.getMainHandItem();
            boolean flag2;
            if (!itemStack.is(ItemTags.AXES)) {
                TagKey tagKey = ItemTags.SWORDS;
                flag2 = itemStack.is(tagKey);
            } else {
                flag2 = true;
            }

            boolean flag3 = mc.player.isUsingItem();
            MultiSetting multiSetting = this.checks;
            if (flag3 && !flag && multiSetting.getOption("no_hit_eating").getValue()) {
                return true;
            }

            Screen screen = mc.gui.screen();
            if (screen instanceof AbstractContainerScreen) {
                if ((AbstractContainerScreen)screen instanceof InventoryScreen) {
                    if (flag2) {
                        return false;
                    }
                } else {
                    if (multiSetting.getOption("no_hit_container").getValue()) {
                        return true;
                    }

                    if (flag2) {
                        return false;
                    }
                }
            } else if (flag2) {
                return false;
            }

            return multiSetting.getOption("weapon_only").getValue();
        } else {
            return true;
        }
    }

    private void tryAttack() {
        LocalPlayer clientPlayerEntity = mc.player;
        LivingEntity livingEntity = this.target;
        if (clientPlayerEntity != null && livingEntity != null) {
            AutoMace autoMace = AutoMace.getInstance();
            if (autoMace != null && autoMace.isActive()) {
                return;
            }

            if (this.canAttack() && !this.isAttackBlocked()) {
                TaskHandler taskHandler = this.getRotationHandler();
                if (taskHandler == null) {
                    this.performAttack();
                    return;
                }

                if (!taskHandler.isActive()) {
                    this.performAttack();
                    return;
                }
            }
        }
    }

    private void performAttack() {
        MultiSetting multiSetting = this.checks;
        boolean flag = multiSetting.getOption("no_hit_eating").getValue();
        LivingEntity livingEntity = this.target;
        if (flag) {
            boolean flag2 = mc.player.isUsingItem();
            livingEntity = this.target;
            if (flag2) {
                Item item = mc.player.getUseItem().getItem();
                Item item2 = Items.SHIELD;
                livingEntity = this.target;
                if (item == item2) {
                    MultiPlayerGameMode clientPlayerInteractionManager = mc.gameMode;
                    LocalPlayer clientPlayerEntity = mc.player;
                    clientPlayerInteractionManager.releaseUsingItem(clientPlayerEntity);
                    return;
                }
            }
        }

        boolean flag3 = multiSetting.getOption("break_shield").getValue();
        AttackAura.AttackHooks attackHooks = CombatUtil.createShieldBreakSwap(livingEntity, flag3);
        boolean flag4 = ServerManager.isServer("funtime");
        FunTimeHitSwapHandler funTimeHitSwapHandler = this.swapController;
        AttackAura.AttackHooks attackHooks2;
        ModeSetting modeSetting;
        if (!flag4 && !ServerManager.isLocalProxy()) {
            AttackAura.AttackHooks attackHooks3 = CombatUtil.createOffhandSwap(multiSetting.isSelected("swap_on_hit"));
            ModeSetting modeSetting2 = this.componentMode;
            attackHooks2 = attackHooks3;
            modeSetting = modeSetting2;
        } else {
            boolean flag5 = this.shouldSwapOnHit();
            AttackAura.AttackHooks attackHooks4 = funTimeHitSwapHandler.createSwapAction(flag5);
            ModeSetting modeSetting3 = this.componentMode;
            attackHooks2 = attackHooks4;
            modeSetting = modeSetting3;
        }

        boolean flag6 = modeSetting.is("zaporozhets");
        LivingEntity livingEntity2 = this.target;
        AttackAura.AttackHooks attackHooks5 = CombatUtil.createRotationPackets(flag6, livingEntity2);
        boolean flag7 = this.throughWalls.getValue();
        LivingEntity livingEntity3 = this.target;
        Vector2f vector2f = this.serverRotation;
        LivingEntity livingEntity4;
        boolean flag8;
        if (flag7) {
            boolean flag9 = ServerManager.isServer("holy");
            LivingEntity livingEntity5 = this.target;
            if (flag9) {
                LocalPlayer clientPlayerEntity2 = mc.player;
                LivingEntity livingEntity6 = this.target;
                boolean flag10 = clientPlayerEntity2.hasLineOfSight(livingEntity6);
                LivingEntity livingEntity7 = this.target;
                flag8 = !flag10;
                livingEntity4 = livingEntity7;
            } else {
                livingEntity4 = livingEntity5;
                flag8 = false;
            }
        } else {
            livingEntity4 = livingEntity3;
            flag8 = false;
        }

        float f = vector2f.x;
        float f2 = vector2f.y;
        AttackAura.AttackHooks attackHooks6 = CombatUtil.createSnapAttack(flag8, livingEntity4, f, f2);
        Runnable[] runnables = CombatUtil.getSprintResetActions(this.sprint.is("packet"));
        AttackAura.AttackHooks attackHooks7 = CombatUtil.createMovementStop();
        TaskHandler taskHandler = this.getRotationHandler();
        LivingEntity livingEntity8 = this.target;
        InteractionHand hand = InteractionHand.MAIN_HAND;
        Runnable runnable = () -> {
            attackHooks2.post.run();
            attackHooks6.post.run();
            attackHooks5.post.run();
            attackHooks7.post.run();
            this.attackCooldownTimer.delay(150L);
            if (taskHandler != null) {
                taskHandler.onStop();
            }
        };
        Runnable runnable2 = () -> {
            attackHooks7.pre.run();
            attackHooks5.pre.run();
            attackHooks6.pre.run();
            attackHooks2.pre.run();
        };
        Runnable runnable3 = () -> {
            attackHooks.post.run();
            runnables[1].run();
            this.attackCount++;
            if (taskHandler instanceof ShardRotation shardRotation) {
                shardRotation.onSuccessfulAttack();
            }
        };
        Runnable runnable4 = () -> {
            attackHooks.pre.run();
            runnables[0].run();
        };
        CombatUtil.attack(livingEntity8, runnable4, runnable3, runnable2, runnable, hand);
    }

    public boolean canAttack() {
        return this.canAttackIn(0L);
    }

    public boolean canAttackIn(long l) {
        if (mc.player == null || mc.level == null || this.target == null) {
            return false;
        }

        double attackRange = this.getAttackRange();
        if (mc.player.isFallFlying() && this.checks.getOption("no_hit_elytra").getValue()
            && CombatUtil.getRayDistance(this.target) > attackRange) {
            return false;
        }
        if ((ServerManager.isServer("skytime") || ServerManager.isServer("funsky.su")) && mc.player.onGround()) {
            return false;
        }
        if ((ServerManager.isServer("spookytime") || ServerManager.isServer("dildo")) && this.inRangeTicks <= 0.0F) {
            return false;
        }

        boolean modernAttack = this.attackMode.is("1.9+");
        // Use the same strength sample as Player.attack; a wall-clock delay alone
        // is insufficient after weapon changes or a low attack-speed weapon.
        float predictedPartialTicks = 0.5F + Math.max(0L, -l) / 50.0F;
        if (modernAttack && mc.player.getAttackStrengthScale(predictedPartialTicks) <= 0.9F) {
            return false;
        }
        boolean checkRay = this.componentMode.is("legit") || this.componentMode.is("test");
        boolean legitSprint = this.sprint.is("legit") && !mc.player.isFallFlying();
        Criticals criticals = Criticals.getInstance();
        boolean airCritical = criticals != null && criticals.isEnabled()
            && criticals.getType().is("Grim 1.17+ Air") && !mc.player.onGround();
        boolean requireCritical = modernAttack && !airCritical;
        return CombatUtil.canAttack(
            this.target, checkRay, legitSprint, requireCritical,
            this.smartCrits.getValue(), l, (float)attackRange, this.throughWalls.getValue()
        );
    }

    public boolean isTargetReachable() {
        if (this.target != null) {
            if (mc.player != null) {
                ClientLevel clientWorld = mc.level;
                LivingEntity livingEntity = this.target;
                if (clientWorld != null) {
                    double d = this.getAttackRange();
                    boolean flag = this.throughWalls.getValue();
                    return CombatUtil.isInAttackRange(livingEntity, d, flag);
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public double getAttackRange() {
        double d = this.range.getValue().floatValue();
        double d2 = Math.max(3.0, d);
        double d3 = ScriptAuraHooks.modifyRange("aura", d2);
        if (this.target != null) {
            if (mc.player != null) {
                if (ServerManager.isSpookyArena()) {
                    Vec3 vec3d = mc.player.getEyePosition();
                    Vec3 vec3d2 = this.target.getPositionCodec().getBase();
                    double d4 = vec3d.distanceTo(vec3d2);
                    Vec3 vec3d3 = this.target.position();
                    double d5 = vec3d.distanceTo(vec3d3);
                    ClientPacketListener clientPlayNetworkHandler = mc.getConnection();
                    UUID uuid = mc.player.getUUID();
                    int i = clientPlayNetworkHandler.getPlayerInfo(uuid).getLatency();
                    int i2 = Math.max(0, i);
                    double d6 = ExactMath.subtract(5.5, d3);
                    double d7 = ExactMath.add(ExactMath.divide(i2, 250.0), 1.0);
                    double d8 = ExactMath.subtract(d4, d5);
                    double d9 = ExactMath.multiply(d7, d8);
                    double d10 = Mth.clamp(ExactMath.subtract(d6, d9), 0.0, 2.5);
                    return Double.longBitsToDouble(Double.doubleToRawLongBits(ExactMath.add(d3, d10)));
                } else {
                    return Double.longBitsToDouble(Double.doubleToRawLongBits(d3));
                }
            } else {
                return Double.longBitsToDouble(Double.doubleToRawLongBits(d3));
            }
        } else {
            long l = Double.doubleToRawLongBits(d3);
            return Double.longBitsToDouble(l);
        }
    }

    public void refreshModes() {
        this.componentMode.setModes(COMPONENT_MODES, ScriptAuraHooks.getRotationModes());
        this.espStyle.setModes(ESP_STYLES, ScriptAuraHooks.getEspModes());
        this.updateModeVisibility();
    }

    private void updateTarget() {
        if (mc.player == null) {
            this.target = null;
        } else {
            double d = this.range.getValue() + this.preRange.getValue();
            boolean flag = this.throughWalls.getValue();
            if (this.isCurrentTargetValid(d, flag)) {
                this.lastTarget = this.target;
            } else {
                if (this.isValidLastTarget(this.lastTarget, d, flag)) {
                    this.target = this.lastTarget;
                } else {
                    this.target = TargetComponent.findTarget(d, this.targets, this.sortMode, flag, this::isWithinSnapsFov);
                }

                if (this.target != null) {
                    this.lastTarget = this.target;
                }
            }
        }
    }

    private boolean isValidLastTarget(LivingEntity livingEntity, double d, boolean flag) {
        return livingEntity != null
            && livingEntity.isAlive()
            && CombatUtil.getDistance(livingEntity) <= d
            && TargetComponent.isValidTarget(livingEntity, this.targets, flag)
            && this.isWithinSnapsFov(livingEntity);
    }

    private boolean isCurrentTargetValid(double d, boolean flag) {
        return this.target == null
            ? false
            : this.target.isAlive()
                && CombatUtil.getRayDistance(this.target) <= d
                && TargetComponent.isValidTarget(this.target, this.targets, flag)
                && this.isWithinSnapsFov(this.target);
    }

    private boolean isWithinSnapsFov(LivingEntity livingEntity) {
        boolean flag = this.componentMode.is("ftsnaps");
        if ((!this.componentMode.is("snaps") || !(this.snapsFov.getValue() < 360.0F)) && !flag) {
            return true;
        }

        boolean flag2 = FreeLookComponent.isActive();
        Vec3 vec3d = flag
            ? RaycastUtil.getDirection(flag2 ? FreeLookComponent.getYaw() : mc.player.getYRot(), flag2 ? FreeLookComponent.getPitch() : mc.player.getXRot())
            : CombatUtil.getServerLookVector();
        Vec3 vec3d2 = mc.player.getEyePosition();
        Vec3 vec3d3 = CombatUtil.getClosestPoint(vec3d2, livingEntity).subtract(vec3d2).normalize();
        float f = flag ? this.ftsnapsFov.getValue() : this.snapsFov.getValue();
        return vec3d.dot(vec3d3) >= Math.cos(Math.toRadians(f / 2.0));
    }

    private void reset() {
        this.swapController.reset();
        this.rotationHandlers.values().forEach(TaskHandler::reset);
        TargetComponent.clearTarget();
        TargetComponent.updateEntities();
        this.target = null;
        this.lastTarget = null;
        this.boostedJitter = false;
    }

    public double[] computeAimJitter() {
        long l = System.currentTimeMillis();
        double d = this.lastJitterTime == 0L ? 0.05 : Math.min((l - this.lastJitterTime) / 1000.0, 0.2);
        this.lastJitterTime = l;
        double d2 = Math.exp(-d / 0.3);
        double d3 = Math.sqrt(1.0 - d2 * d2);
        this.jitterX = this.jitterX * d2 + d3 * CombatUtil.RANDOM.nextGaussian();
        this.jitterY = this.jitterY * d2 + d3 * CombatUtil.RANDOM.nextGaussian();
        double d4 = (this.target != null && this.willAttackInTicks(1) ? 0.1F : (this.boostedJitter ? 12.0 : 9.0)) + Math.sin(l / 1250.0);
        return new double[]{this.jitterX * d4 * 0.45, this.jitterY * d4 * 0.28 * 0.45};
    }

    public boolean shouldRotateTo(LivingEntity livingEntity) {
        if (livingEntity == null) {
            return false;
        }

        if (mc.player.hurtTime > 0) {
            this.recentlyHurt = true;
            this.hurtTimer.reset();
        }

        if (this.hurtTimer.hasPassed(2000.0)) {
            this.recentlyHurt = false;
        }

        return !this.recentlyHurt;
    }

    public LivingEntity getCurrentTarget() {
        return this.target;
    }

    public ModeSetting getRotationMode() {
        return this.componentMode;
    }

    public ModeSetting getMoveCorrectionMode() {
        return this.moveCorrection;
    }

    public ModeSetting getAttackModeSetting() {
        return this.attackMode;
    }

    public GroupSetting getTargetEspGroup() {
        return this.targetEsp;
    }

    public String getActiveEspStyle() {
        return this.targetEsp.isEnabled() ? this.espStyle.getValue() : "";
    }

    public String getEspDepthMode() {
        return this.espDepth.getValue();
    }

    public int getEspColorValue() {
        String string = this.espColorMode.getValue();
        byte b = -1;
        switch (string.hashCode()) {
            case -892481938:
                if (string.equals("static")) {
                    return this.espColor.getValue();
                }
                break;
            case 3135100:
                if (string.equals("fade")) {
                    b = 1;
                }
        }

        switch (b) {
            case 0:
                return this.espColor.getValue();
            case 1:
                return ColorUtil.fade(10, 0, this.espFadeColor1.getValue(), this.espFadeColor2.getValue());
            default:
                return ColorUtil.setAlpha(Theme.getPrimary(), 255);
        }
    }

    public int[] getEspFadeColors() {
        return new int[]{
            ColorUtil.fade(10, 0, this.espFadeColor1.getValue(), this.espFadeColor2.getValue()),
            ColorUtil.fade(10, 90, this.espFadeColor1.getValue(), this.espFadeColor2.getValue()),
            ColorUtil.fade(10, 180, this.espFadeColor1.getValue(), this.espFadeColor2.getValue()),
            ColorUtil.fade(10, 210, this.espFadeColor1.getValue(), this.espFadeColor2.getValue())
        };
    }

    public BooleanSetting getThroughWallsSetting() {
        return this.throughWalls;
    }

    public boolean isHitSharedVehicle() {
        return this.checks.isSelected("hit_shared_vehicle");
    }

    public NumberSetting getPreRangeSetting() {
        return this.preRange;
    }

    public MultiSetting getTargets() {
        return this.targets;
    }

    public ModeSetting getSortMode() {
        return this.sortMode;
    }

    public NumberSetting getRange() {
        return this.range;
    }

    public NumberSetting getPreRange() {
        return this.preRange;
    }

    public BooleanSetting getThroughWalls() {
        return this.throughWalls;
    }

    public ModeSetting getComponentMode() {
        return this.componentMode;
    }

    public ModeSetting getMoveCorrection() {
        return this.moveCorrection;
    }

    public ModeSetting getSprint() {
        return this.sprint;
    }

    public NumberSetting getSnapsFov() {
        return this.snapsFov;
    }

    public NumberSetting getLegitSpeed() {
        return this.legitSpeed;
    }

    public NumberSetting getFtsnapsFov() {
        return this.ftsnapsFov;
    }

    public RangeSetting getFtsnapsHang() {
        return this.ftsnapsHang;
    }

    public BooleanSetting getHitRandom() {
        return this.hitRandom;
    }

    public GroupSetting getPitchWave() {
        return this.pitchWave;
    }

    public WaveSetting getPitchWaveShape() {
        return this.pitchWaveShape;
    }

    public GroupSetting getYawWave() {
        return this.yawWave;
    }

    public WaveSetting getYawWaveShape() {
        return this.yawWaveShape;
    }

    public Setting<Runnable> getTrainedPanel() {
        return this.trainedPanel;
    }

    public ModeSetting getAttackMode() {
        return this.attackMode;
    }

    public BooleanSetting getSmartCrits() {
        return this.smartCrits;
    }

    public MultiSetting getChecks() {
        return this.checks;
    }

    public GroupSetting getTargetEsp() {
        return this.targetEsp;
    }

    public ModeSetting getEspStyle() {
        return this.espStyle;
    }

    public ModeSetting getEspDepth() {
        return this.espDepth;
    }

    public ModeSetting getEspColorMode() {
        return this.espColorMode;
    }

    public ColorSetting getEspColor() {
        return this.espColor;
    }

    public ColorSetting getEspFadeColor1() {
        return this.espFadeColor1;
    }

    public ColorSetting getEspFadeColor2() {
        return this.espFadeColor2;
    }

    public LivingEntity getTarget() {
        return this.target;
    }

    public LivingEntity getLastTarget() {
        return this.lastTarget;
    }

    public float getInRangeTicks() {
        return this.inRangeTicks;
    }

    public Vector2f getServerRotation() {
        return this.serverRotation;
    }

    public boolean isBoostedJitter() {
        return this.boostedJitter;
    }

    public float getRotationProgress() {
        return this.rotationProgress;
    }

    public int getAttackCount() {
        return this.attackCount;
    }

    public TimerUtil getRotationAnimator() {
        return this.rotationAnimator;
    }

    public ActionSequence getTickTracker() {
        return this.tickTracker;
    }

    public AttackAura.SnapDirection getSnapDirection() {
        return this.snapDirection;
    }

    public StopWatch getHurtTimer() {
        return this.hurtTimer;
    }

    public boolean isRecentlyHurt() {
        return this.recentlyHurt;
    }

    public StopWatch getAttackCooldownTimer() {
        return this.attackCooldownTimer;
    }

    public double getJitterX() {
        return this.jitterX;
    }

    public double getJitterY() {
        return this.jitterY;
    }

    public long getLastJitterTime() {
        return this.lastJitterTime;
    }

    public void setBoostedJitter(boolean flag) {
        this.boostedJitter = flag;
    }

    public record AttackHooks(Runnable pre, Runnable post) {
        public static final AttackAura.AttackHooks NONE = new AttackAura.AttackHooks(() -> {}, () -> {});
    }

    public enum SnapDirection {
        UP(0, -1),
        UP_RIGHT(1, -1),
        RIGHT(1, 0),
        DOWN_RIGHT(1, 1),
        DOWN(0, 1),
        DOWN_LEFT(-1, 1),
        LEFT(-1, 0),
        UP_LEFT(-1, -1),
        READY(0, 0);

        private final int dx;
        private final int dy;

        public static AttackAura.SnapDirection randomDiagonalOrSide() {
            AttackAura.SnapDirection[] snapDirections = new AttackAura.SnapDirection[]{UP_RIGHT, RIGHT, DOWN_RIGHT, DOWN_LEFT, LEFT, UP_LEFT};
            return snapDirections[CombatUtil.randomInt(0, snapDirections.length - 1)];
        }

        public static Vector2f scaled(AttackAura.SnapDirection snapDirection2, float f) {
            return scaledXY(snapDirection2, f, f);
        }

        public static Vector2f scaledXY(AttackAura.SnapDirection snapDirection2, float f, float f2) {
            return new Vector2f(snapDirection2.dx * f, snapDirection2.dy * f2);
        }

        public boolean isDiagonal() {
            return this.dx != 0 && this.dy != 0;
        }

        public int getDx() {
            return this.dx;
        }

        public int getDy() {
            return this.dy;
        }

        SnapDirection(int i, int i2) {
            this.dx = i;
            this.dy = i2;
        }
    }

    public enum SnapSide {
        UP(-1),
        UP_RIGHT(1);

        private final int sign;

        public int getSign() {
            return this.sign;
        }

        SnapSide(int i) {
            this.sign = i;
        }
    }
}


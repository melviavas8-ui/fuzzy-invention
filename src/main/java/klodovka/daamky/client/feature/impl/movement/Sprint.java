package klodovka.daamky.client.feature.impl.movement;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import klodovka.daamky.client.util.Glfw;
import klodovka.daamky.api.mixin.accessor.ClientPlayerEntityAccessor;
import klodovka.daamky.api.mixin.accessor.KeyBindingAccessor;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.AttackEntityEvent;
import klodovka.daamky.client.event.impl.SprintEvent;
import klodovka.daamky.client.event.impl.SprintResetEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.util.player.InventoryUtil;
import klodovka.daamky.client.util.player.SprintUtil;

@FeatureInfo(
    name = "Sprint",
    description = "feature.impl.movement.sprint",
    displayName = "feature.impl.movement.sprint",
    category = Category.MOVEMENT,
    subcategory = Subcategory.SPEED
)
public class Sprint extends Feature {
    private final BooleanSetting allowHungry = new BooleanSetting("sprint.allowHungry", false);
    private final BooleanSetting keepSprint = new BooleanSetting("sprint.keepSprint", false);
    private final BooleanSetting anticheatBypass = new BooleanSetting("sprint.anticheatBypass", false);
    private final ModeSetting keepSprintMode = new ModeSetting("sprint.keepSprintMode", new String[]{"default", "grim", "grim_hard"}).setVisibleWhen(this.keepSprint::getValue);
    private boolean needsKeyRestore;

    public static Sprint getInstance() {
        return (Sprint)Daamky.getInstance().getFeatureManager().get(Sprint.class);
    }

    public boolean isKeepSprint() {
        return this.keepSprint.getValue();
    }

    public boolean isGrimMode() {
        return this.keepSprintMode.is("grim");
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        LocalPlayer clientPlayerEntity = mc.player;
        BooleanSetting booleanSetting = this.anticheatBypass;
        if (clientPlayerEntity != null) {
            boolean flag = booleanSetting.getValue();
            boolean flag2 = this.needsKeyRestore;
            if (flag) {
                mc.options.keySprint.setDown(true);
                this.needsKeyRestore = true;
                return;
            }

            if (flag2) {
                this.restoreSprintKey();
                return;
            }
        }
    }

    @EventHandler
    public void onMotion(AttackEntityEvent attackEntityEvent) {
        AttackEntityEvent.Stage stage = attackEntityEvent.getStage();
        AttackEntityEvent.Stage stage2 = AttackEntityEvent.Stage.PRE;
        if (stage == stage2) {
            LocalPlayer clientPlayerEntity = mc.player;
            BooleanSetting booleanSetting = this.keepSprint;
            if (clientPlayerEntity != null) {
                boolean flag = booleanSetting.getValue();
                ModeSetting modeSetting = this.keepSprintMode;
                if (flag && modeSetting.is("grim_hard")) {
                    int i = InventoryUtil.getSelectedSlot();
                    ClientPacketListener clientPlayNetworkHandler = mc.player.connection;
                    int i2 = (i < 0 ? i + 7 : i) & -8;
                    int i3 = 0 - i2 + i + 1;
                    ServerboundSetCarriedItemPacket updateSelectedSlotC2SPacket = new ServerboundSetCarriedItemPacket(i3);
                    clientPlayNetworkHandler.send(updateSelectedSlotC2SPacket);
                    ClientPacketListener clientPlayNetworkHandler2 = mc.player.connection;
                    ServerboundSetCarriedItemPacket updateSelectedSlotC2SPacket2 = new ServerboundSetCarriedItemPacket(i);
                    clientPlayNetworkHandler2.send(updateSelectedSlotC2SPacket2);
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onSprint(SprintEvent sprintEvent) {
        SprintEvent.Stage stage = sprintEvent.getStage();
        SprintEvent.Stage stage2 = SprintEvent.Stage.AFSPRINT;
        if (stage == stage2) {
            LocalPlayer clientPlayerEntity = mc.player;
            BooleanSetting booleanSetting = this.anticheatBypass;
            if (clientPlayerEntity != null && !booleanSetting.getValue()) {
                ClientPlayerEntityAccessor clientPlayerEntityAccessor = (ClientPlayerEntityAccessor)mc.player;
                if (clientPlayerEntityAccessor.daamky$invokeCanStartSprinting() && SprintUtil.canSprint(mc.player)) {
                    if (!clientPlayerEntityAccessor.daamky$invokeShouldStopSprinting() && !SprintUtil.shouldStopSprint(mc.player)) {
                        mc.player.isSprinting();
                        sprintEvent.setSprinting(true);
                        return;
                    }
                } else if (!clientPlayerEntityAccessor.daamky$invokeShouldStopSprinting() && !SprintUtil.shouldStopSprint(mc.player) && mc.player.isSprinting()) {
                    sprintEvent.setSprinting(true);
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onSprintReset(SprintResetEvent sprintResetEvent) {
        SprintResetEvent.Reason reason = sprintResetEvent.getReason();
        SprintResetEvent.Reason reason2 = SprintResetEvent.Reason.ATTACK;
        BooleanSetting booleanSetting = this.keepSprint;
        if (reason == reason2 && booleanSetting.getValue()) {
            sprintResetEvent.cancel();
        }

        SprintResetEvent.Reason reason3 = sprintResetEvent.getReason();
        SprintResetEvent.Reason reason4 = SprintResetEvent.Reason.HUNGER;
        BooleanSetting booleanSetting2 = this.allowHungry;
        if (reason3 == reason4 && booleanSetting2.getValue()) {
            sprintResetEvent.cancel();
        }
    }

    @Override
    public void onEnable() {
        if (this.needsKeyRestore) {
            this.restoreSprintKey();
        }

        super.onEnable();
    }

    private void restoreSprintKey() {
        Key key = ((KeyBindingAccessor)mc.options.keySprint).daamky$getBoundKey();

        boolean flag = switch (key.getType()) {
            case KEYBOARD -> InputConstants.isKeyDown(key.getValue());
            case MOUSE -> Glfw.glfwGetMouseButton(mc.getWindow().handle(), key.getValue() - 1) == 1;
            default -> false;
        };
        mc.options.keySprint.setDown(flag);
        this.needsKeyRestore = false;
    }
}

package klodovka.daamky.client.feature.impl.misc;

import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.GameJoinEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.TextSetting;
import klodovka.daamky.client.util.math.StopWatch;
import klodovka.daamky.client.util.player.InventoryUtil;

@FeatureInfo(
    name = "Joiner",
    description = "feature.impl.misc.joiner",
    displayName = "feature.impl.misc.joiner",
    category = Category.MISC,
    subcategory = Subcategory.MISC_SERVER
)
public class Joiner extends Feature {
    private final ModeSetting type = new ModeSetting("joiner.type", new String[]{"st_duels", "anarchy"});
    private final TextSetting anarchyNumber = new TextSetting("joiner.anarchyNumber", "102", "напр. 102").setVisibleWhen(() -> this.type.is("anarchy"));
    private final StopWatch actionTimer = new StopWatch();
    private final StopWatch joinTimer = new StopWatch();

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (!ServerManager.isNullWorld()) {
            if (this.joinTimer.hasPassed(1000.0)) {
                if (this.type.is("st_duels")) {
                    this.joinDuels();
                } else {
                    if (this.type.is("anarchy")) {
                        this.joinAnarchy();
                    }
                }
            }
        }
    }

    @EventHandler
    public void onWorldChange(GameJoinEvent gameJoinEvent) {
        this.joinTimer.reset();
        this.actionTimer.reset();
    }

    private void joinDuels() {
        if (this.isInLobby()) {
            Slot slot = InventoryUtil.findSlotReverse(Items.COMPASS);
            if (slot != null) {
                if (this.actionTimer.hasPassed(200.0)) {
                    if (mc.gui.screen() instanceof ContainerScreen genericContainerScreen) {
                        if (genericContainerScreen.getTitle().getString().toLowerCase().contains("выберите режим")) {
                            ChestMenu genericContainerScreenHandler = genericContainerScreen.getMenu();

                            for (int i = 0; i < genericContainerScreenHandler.slots.size(); i++) {
                                if (genericContainerScreenHandler.slots.get(i).getItem().is(Items.NETHERITE_SWORD)) {
                                    mc.gameMode.handleContainerInput(genericContainerScreenHandler.containerId, i, 0, ContainerInput.PICKUP, mc.player);
                                    this.actionTimer.reset();
                                    return;
                                }
                            }
                        }
                    } else {
                        InventoryUtil.swapToHand(slot, InteractionHand.MAIN_HAND);
                        this.actionTimer.reset();
                    }
                }
            }
        }
    }

    private void joinAnarchy() {
        if (ServerManager.isFunTime() || ServerManager.isSpookyTime()) {
            if (ServerManager.getAnarchyNumber() == -1) {
                if (this.actionTimer.hasPassed(200.0)) {
                    String string = this.anarchyNumber.getValue().trim();
                    if (!string.isEmpty()) {
                        mc.getConnection().sendCommand("an" + string);
                        this.actionTimer.reset();
                    }
                }
            }
        }
    }

    private boolean isInLobby() {
        return !ServerManager.isFunTime() && !ServerManager.isSpookyTime() && !ServerManager.isHolyWorld() && !ServerManager.isReallyWorld()
            ? false
            : ServerManager.getAnarchyNumber() == -1;
    }

    public static Joiner getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(Joiner.class);
    }

    public ModeSetting getType() {
        return this.type;
    }

    public TextSetting getAnarchyNumber() {
        return this.anarchyNumber;
    }

    public StopWatch getActionTimer() {
        return this.actionTimer;
    }

    public StopWatch getJoinTimer() {
        return this.joinTimer;
    }
}

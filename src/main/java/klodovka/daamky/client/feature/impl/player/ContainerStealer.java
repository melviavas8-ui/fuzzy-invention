package klodovka.daamky.client.feature.impl.player;

import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.EntityRaycastEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.impl.render.AuctionHelper;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.math.TimerUtil;

@FeatureInfo(
    name = "ContainerStealer",
    description = "feature.impl.misc.containerstealer",
    displayName = "feature.impl.misc.containerstealer",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_INVENTORY
)
public final class ContainerStealer extends Feature {
    TimerUtil stopWatch = new TimerUtil();
    Random random = new Random();
    private final ModeSetting technology = new ModeSetting("containerstealer.technology", new String[]{"from_start", "from_end", "random"});
    private final ModeSetting stealMode = new ModeSetting("containerstealer.stealMode", new String[]{"normal", "FunTime"});
    private final NumberSetting delay = new NumberSetting("containerstealer.delay", 67.0F, 0.0F, 200.0F, 1.0F)
        .setVisibleWhen(() -> !this.stealMode.is("FunTime") ? true : false);
    private final BooleanSetting closeIfEmpty = new BooleanSetting("containerstealer.closeIfEmpty", true);
    private final BooleanSetting ignoreEntity = new BooleanSetting("containerstealer.ignoreEntity", false);

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (mc.gui.screen() instanceof ContainerScreen genericContainerScreen) {
            ComponentContents textContent = genericContainerScreen.getTitle().getContents();
            boolean flag;
            if (textContent instanceof TranslatableContents) {
                flag = ((TranslatableContents)textContent).getKey().startsWith("container.");
            } else {
                flag = false;
            }

            if (flag) {
                if (AuctionHelper.isAuctionScreen(genericContainerScreen)) {
                    return;
                }

                ChestMenu genericContainerScreenHandler = genericContainerScreen.getMenu();
                List list = IntStream.range(0, genericContainerScreenHandler.slots.size()).filter(i -> {
                    Slot slot = genericContainerScreenHandler.slots.get(i);
                    return slot != null && slot.hasItem() && slot.container != mc.player.getInventory();
                }).boxed().collect(Collectors.toList());
                if (!list.isEmpty()) {
                    label39: {
                        boolean flag2;
                        if (this.stealMode.is("FunTime")) {
                            if (!mc.player.getCooldowns().isOnCooldown(Items.GUNPOWDER.getDefaultInstance())) {
                                break label39;
                            }

                            flag2 = false;
                        } else {
                            flag2 = this.stopWatch.hasPassed(this.delay.getValue().longValue());
                        }

                        boolean flag3 = flag2;
                        if (!flag3) {
                            return;
                        }
                    }

                    int i2 = this.technology.is("random")
                        ? (Integer)list.get(this.random.nextInt(list.size()))
                        : (this.technology.is("from_end") ? (Integer)list.get(list.size() - 1) : (Integer)list.get(0));
                    mc.gameMode.handleContainerInput(genericContainerScreenHandler.containerId, i2, 0, ContainerInput.QUICK_MOVE, mc.player);
                    this.stopWatch.reset();
                    return;
                }

                if (this.closeIfEmpty.getValue()) {
                    mc.player.closeContainer();
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onEntityInteract(EntityRaycastEvent entityRaycastEvent) {
        if (entityRaycastEvent.getEntity() instanceof LivingEntity) {
            if (this.ignoreEntity.getValue() || mc.options.keyUse.isDown()) {
                entityRaycastEvent.cancel();
            }
        }
    }
}

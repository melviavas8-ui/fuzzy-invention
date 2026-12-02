package klodovka.daamky.client.server;





import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.ComponentManager;
import klodovka.daamky.client.feature.impl.misc.AutoSell;
import klodovka.daamky.client.feature.impl.movement.Baritone;
import klodovka.daamky.client.feature.impl.render.AuctionHelper;
import klodovka.daamky.client.server.auction.AuctionLoreUtil;
import klodovka.daamky.client.server.autobuy.AutoBuyPriceScanner;
import klodovka.daamky.client.server.autobuy.ItemPurchaser;
import klodovka.daamky.client.server.autobuy.ShulkerStash;
import klodovka.daamky.client.util.IMinecraft;

public final class AuctionUtil implements IMinecraft {
    public static final int AUCTION_ITEM_SLOTS = 45;
    public static final int REFRESH_SLOT = 49;
    public static final int NEXT_PAGE_SLOT = 51;
    private static final int PRICE_SAMPLE_SIZE = 3;

    public static boolean isAuctionOpen() {
        Screen screen = mc.gui.screen();
        return screen instanceof ContainerScreen && AuctionHelper.isAuctionScreen((ContainerScreen)screen);
    }

    public static boolean isHandledScreenOpen() {
        return mc.gui.screen() instanceof AbstractContainerScreen;
    }

    public static boolean isContainerOpen() {
        boolean flag;
        if (!(mc.gui.screen() instanceof ContainerScreen)) {
            flag = mc.gui.screen() instanceof ShulkerBoxScreen;
        } else {
            flag = true;
        }

        return flag && !isAuctionOpen();
    }

    public static boolean isFirstTagItem(ItemStack itemStack) {
        return itemStack != null && !itemStack.isEmpty() && itemStack.is(ItemTags.SHULKER_BOXES);
    }

    public static boolean isSecondTagItem(ItemStack itemStack) {
        return itemStack != null && !itemStack.isEmpty() && itemStack.is(ItemTags.BUNDLES);
    }

    public static void closeScreen() {
        if (mc.player != null && mc.gui.screen() != null) {
            mc.player.closeContainer();
        }
    }

    public static void searchAuction(String string) {
        if (mc.getConnection() != null) {
            mc.getConnection().sendCommand("ah search " + AuctionLoreUtil.stripSymbols(string));
        }
    }

    public static void leftClickSlot(int i) {
        clickSlot(i, ContainerInput.PICKUP, 0);
    }

    public static void quickMoveSlot(int i) {
        clickSlot(i, ContainerInput.QUICK_MOVE, 0);
    }

    public static void rightClickSlot(int i) {
        clickSlot(i, ContainerInput.PICKUP, 1);
    }

    public static int getNextPageSlot() {
        if (mc.player == null) {
            return -1;
        } else {
            AbstractContainerMenu screenHandler = mc.player.containerMenu;
            if (screenHandler == null || screenHandler.slots.size() <= 51) {
                return -1;
            } else {
                return screenHandler.getSlot(51).getItem().isEmpty() ? -1 : 51;
            }
        }
    }

    private static void clickSlot(int i, ContainerInput slotActionType, int i2) {
        if (mc.player != null) {
            AbstractContainerMenu screenHandler = mc.player.containerMenu;
            if (screenHandler != null && mc.gameMode != null && i >= 0) {
                if (i < screenHandler.slots.size()) {
                    ItemStack itemStack = screenHandler.getSlot(i).getItem().copy();
                    ItemStack itemStack2 = screenHandler.getCarried().copy();
                    mc.gameMode.handleContainerInput(screenHandler.containerId, i, i2, slotActionType, mc.player);
                    if (slotActionType == ContainerInput.PICKUP) {
                        screenHandler.getSlot(i).set(itemStack);
                        screenHandler.setCarried(itemStack2);
                    }
                }
            }
        }
    }

    public static int averageLowestPrices(List<Integer> integers) {
        if (integers.isEmpty()) {
            return 0;
        }

        ArrayList arrayList = new ArrayList(integers);
        Collections.sort(arrayList);
        int i = Math.min(3, arrayList.size());
        long l = 0L;

        for (int i2 = 0; i2 < i; i2++) {
            l += ((Integer)arrayList.get(i2)).intValue();
        }

        return (int)(l / i);
    }

    public static boolean wanderFar() {
        if (mc.player == null) {
            return false;
        }

        ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
        return pathTo((int)mc.player.getX() + randomSign(threadLocalRandom) * threadLocalRandom.nextInt(14, 41), (int)mc.player.getZ() + randomSign(threadLocalRandom) * threadLocalRandom.nextInt(14, 41));
    }

    public static boolean wanderNear() {
        if (mc.player == null) {
            return false;
        }

        ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
        return pathTo((int)mc.player.getX() + randomSign(threadLocalRandom) * threadLocalRandom.nextInt(4, 8), (int)mc.player.getZ() + randomSign(threadLocalRandom) * threadLocalRandom.nextInt(4, 8));
    }

    public static boolean pathTo(int i, int i2) {
        return false;
    }

    public static boolean isPathing() {
        return false;
    }

    public static void stopPathing() {
    }

    private static int randomSign(ThreadLocalRandom threadLocalRandom) {
        return threadLocalRandom.nextBoolean() ? 1 : -1;
    }

    public static boolean isAutoBuyBusy() {
        ComponentManager componentManager = Daamky.getInstance().getComponentManager();
        if (componentManager != null) {
            AutoBuyPriceScanner autoBuyPriceScanner = componentManager.getComponent(AutoBuyPriceScanner.class);
            if (autoBuyPriceScanner != null && autoBuyPriceScanner.isRunning()) {
                return true;
            }

            ItemPurchaser itemPurchaser = componentManager.getComponent(ItemPurchaser.class);
            if (itemPurchaser != null && itemPurchaser.isBusy()) {
                return true;
            }

            ShulkerStash shulkerStash = componentManager.getComponent(ShulkerStash.class);
            if (shulkerStash != null && shulkerStash.isActive()) {
                return true;
            }
        }

        AutoSell autoSell = AutoSell.getInstance();
        return autoSell != null && autoSell.isBusy();
    }

    public static void buy(AutoBuyItem autoBuyItem) {
        buy(autoBuyItem, 0);
    }

    public static void buy(AutoBuyItem autoBuyItem, int i) {
        buy(autoBuyItem, i, 0);
    }

    public static void buy(AutoBuyItem autoBuyItem, int i, int i2) {
        buy(autoBuyItem, i, i2, null);
    }

    public static void buy(AutoBuyItem autoBuyItem, int i, int i2, IntSupplier intSupplier) {
        ComponentManager componentManager = Daamky.getInstance().getComponentManager();
        if (componentManager != null) {
            ItemPurchaser itemPurchaser = componentManager.getComponent(ItemPurchaser.class);
            if (itemPurchaser != null) {
                itemPurchaser.buy(autoBuyItem, i, i2, intSupplier);
            }
        }
    }

    private AuctionUtil() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}

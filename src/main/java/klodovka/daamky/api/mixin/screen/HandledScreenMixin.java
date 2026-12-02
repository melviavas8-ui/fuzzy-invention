package klodovka.daamky.api.mixin.screen;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import klodovka.daamky.client.util.Glfw;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.api.mixin.accessor.KeyBindingAccessor;
import klodovka.daamky.client.event.impl.HandledScreenRenderEvent;
import klodovka.daamky.client.event.impl.SlotTooltipEvent;
import klodovka.daamky.client.feature.component.GuiMoveComponent;
import klodovka.daamky.client.feature.impl.misc.ItemScroller;
import klodovka.daamky.client.feature.impl.movement.Spider;
import klodovka.daamky.client.feature.impl.render.AuctionHelper;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.server.auction.AuctionLoreUtil;
import klodovka.daamky.client.server.auction.AuctionPriceParser;
import klodovka.daamky.client.server.auction.SafeBuyLimitWidget;

@Mixin(AbstractContainerScreen.class)
public abstract class HandledScreenMixin {
    @Unique
    private static final AuctionPriceParser daamky$auctionPriceParser = new AuctionPriceParser();
    @Unique
    private static final Pattern daamky$auctionPriceLine = Pattern.compile("Цен[аa](?!\\s+за).*?([0-9][0-9, ]*)", 2);
    @Unique
    private static final Pattern daamky$auctionPriceLabel = Pattern.compile("Цен[аa]", 2);
    @Unique
    private static final Pattern daamky$auctionPriceValue = Pattern.compile("[0-9][0-9, ]*");
    @Shadow
    protected int imageWidth;
    @Shadow
    protected int imageHeight;
    @Shadow
    protected int leftPos;
    @Shadow
    protected int topPos;
    @Shadow
    protected Slot hoveredSlot;
    @Shadow
    @Final
    protected AbstractContainerMenu menu;

    @Inject(
        method = "extractContents",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractSlots(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V")
    )
    private void daamky$handledScreenEvent(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        new HandledScreenRenderEvent(drawContext, this.hoveredSlot, this.imageWidth, this.imageHeight).post();
    }

    @Inject(
        method = "extractContents",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractSlots(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V")
    )
    private void daamky$spiderItemSelectionRender(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        Spider spider = Spider.getInstance();
        if (spider != null) {
            spider.renderSlotHighlights(drawContext);
        }
    }

    @Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true)
    private void daamky$screenTooltipEvent(GuiGraphicsExtractor drawContext, int i, int i2, CallbackInfo callbackInfo) {
        SlotTooltipEvent slotTooltipEvent = new SlotTooltipEvent(drawContext, this.hoveredSlot, i, i2);
        slotTooltipEvent.post();
        if (slotTooltipEvent.isCancelled()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "getTooltipFromContainerItem", at = @At("RETURN"), cancellable = true)
    private void daamky$appendAuctionUnitPrice(ItemStack itemStack, CallbackInfoReturnable<List<Component>> callbackInfoReturnable) {
        if (AuctionHelper.getInstance().isEnabled()) {
            if (ServerManager.isSpookyTime() || ServerManager.isFunTime()) {
                if ((Object)this instanceof ContainerScreen && AuctionHelper.isAuctionScreen((ContainerScreen)(Object)this) && itemStack != null && !itemStack.isEmpty()) {
                    if (itemStack.getCount() <= 2) {
                        return;
                    }

                    int i = daamky$auctionPriceParser.getPrice(itemStack);
                    if (i < 0) {
                        return;
                    }

                    List list = (List)callbackInfoReturnable.getReturnValue();
                    if (list != null) {
                        if (list.isEmpty()) {
                            return;
                        }

                        int i2 = list.size();

                        for (int i3 = 0; i3 < i2; i3++) {
                            String string = ((Component)list.get(i3)).getString();
                            if (string.contains("Цена за 1")) {
                                return;
                            }
                        }

                        for (int i4 = 0; i4 < i2; i4++) {
                            Component text = (Component)list.get(i4);
                            if (daamky$auctionPriceLine.matcher(text.getString()).find()) {
                                ArrayList arrayList = new ArrayList(list);
                                arrayList.add(i4 + 1, this.daamky$unitPriceLine(text, i / itemStack.getCount()));
                                callbackInfoReturnable.setReturnValue(arrayList);
                                return;
                            }
                        }
                    }
                }
            }
        }
    }

    @Unique
    private Component daamky$unitPriceLine(Component text2, int i) {
        String string = AuctionLoreUtil.formatNumber(i);
        String string2 = Matcher.quoteReplacement(Language.translate("auctionhelper.unitPrice", "Цена за 1 шт"));
        MutableComponent mutableText = Component.empty().setStyle(text2.getStyle());
        boolean[] booleans = new boolean[]{false};
        boolean[] booleans2 = new boolean[]{false};
        text2.visit((style, string3) -> {
            String string4 = string3;
            Matcher matcher2 = daamky$auctionPriceLabel.matcher(string3);
            boolean flag;
            if (!booleans[0]) {
                flag = matcher2.find();
            } else {
                flag = false;
            }

            if (!booleans2[0] && (booleans[0] || flag)) {
                Matcher matcher3 = daamky$auctionPriceValue.matcher(string3);
                if (matcher3.find(flag ? matcher2.end() : 0)) {
                    string4 = string3.substring(0, matcher3.start()) + string + string3.substring(matcher3.end());
                    booleans2[0] = true;
                }
            }

            if (flag) {
                string4 = daamky$auctionPriceLabel.matcher(string4).replaceFirst(string2);
                booleans[0] = true;
            }

            mutableText.append(Component.literal(string4).setStyle(style));
            return Optional.empty();
        }, text2.getStyle());
        return mutableText;
    }

    @Inject(method = "extractContents", at = @At("TAIL"))
    private void daamky$renderSafeBuy(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        SafeBuyLimitWidget safeBuyLimitWidget = this.daamky$safeBuy();
        if (safeBuyLimitWidget != null) {
            safeBuyLimitWidget.render(drawContext, this.menu.slots, this.leftPos, this.topPos, i, i2);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void daamky$safeBuyClicked(MouseButtonEvent click, boolean flag, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        SafeBuyLimitWidget safeBuyLimitWidget = this.daamky$safeBuy();
        if (safeBuyLimitWidget != null && safeBuyLimitWidget.mouseClicked(click.x(), click.y(), click.button(), this.leftPos, this.topPos)) {
            callbackInfoReturnable.setReturnValue(true);
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void daamky$safeBuyDragged(MouseButtonEvent click, double d, double d2, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        SafeBuyLimitWidget safeBuyLimitWidget = this.daamky$safeBuy();
        if (safeBuyLimitWidget != null && safeBuyLimitWidget.mouseDragged(click.x(), this.leftPos, this.topPos)) {
            callbackInfoReturnable.setReturnValue(true);
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void daamky$safeBuyReleased(MouseButtonEvent click, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        SafeBuyLimitWidget safeBuyLimitWidget = this.daamky$safeBuy();
        if (safeBuyLimitWidget != null && safeBuyLimitWidget.mouseReleased()) {
            callbackInfoReturnable.setReturnValue(true);
        }
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void daamky$safeBuyScrolled(double d, double d2, double d3, double d4, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        SafeBuyLimitWidget safeBuyLimitWidget = this.daamky$safeBuy();
        if (safeBuyLimitWidget != null && safeBuyLimitWidget.mouseScrolled(d, d2, d4, this.leftPos, this.topPos)) {
            callbackInfoReturnable.setReturnValue(true);
        }
    }

    @Unique
    private SafeBuyLimitWidget daamky$safeBuy() {
        return AuctionHelper.getInstance().getSafeBuyOverlay((AbstractContainerScreen<?>)(Object)this);
    }

    @Inject(method = "extractContents", at = @At("TAIL"))
    private void daamky$itemScrollerHandledScreen(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        ItemScroller itemScroller = ItemScroller.getInstance();
        Slot slot = this.hoveredSlot;
        if (itemScroller != null && itemScroller.isEnabled() && minecraftClient.player != null && minecraftClient.gameMode != null && slot != null && slot.hasItem()) {
            long l = minecraftClient.getWindow().handle();
            boolean flag = InputConstants.isKeyDown(minecraftClient.options.keyShift.getDefaultKey().getValue());
            boolean flag2 = InputConstants.isKeyDown(minecraftClient.options.keySprint.getDefaultKey().getValue());
            boolean flag3 = InputConstants.isKeyDown(((KeyBindingAccessor)minecraftClient.options.keyDrop).daamky$getBoundKey().getValue());
            boolean flag4 = Glfw.glfwGetMouseButton(l, 0) == 1;
            ContainerInput slotActionType = flag3 ? ContainerInput.THROW : (flag4 ? ContainerInput.QUICK_MOVE : null);
            AbstractContainerMenu screenHandler = minecraftClient.player.containerMenu;
            boolean flag5;
            if (slot.index < screenHandler.slots.size()) {
                flag5 = screenHandler.getSlot(slot.index).hasItem();
            } else {
                flag5 = false;
            }

            boolean flag6;
            if (slotActionType == ContainerInput.QUICK_MOVE) {
                flag6 = (Object)this instanceof InventoryScreen;
            } else {
                flag6 = false;
            }

            boolean flag7;
            if (flag6) {
                flag7 = itemScroller.canQuickMove(screenHandler, screenHandler.getSlot(slot.index));
            } else {
                flag7 = true;
            }

            if (flag5
                && flag7
                && !GuiMoveComponent.isActive()
                && flag
                && !flag2
                && slotActionType != null
                && itemScroller.stopWatch.hasPassedAndReset(itemScroller.delay.getValue().floatValue())) {
                if (slotActionType == ContainerInput.THROW) {
                    minecraftClient.gameMode.handleContainerInput(minecraftClient.player.containerMenu.containerId, slot.index, 1, slotActionType, minecraftClient.player);
                    return;
                }

                minecraftClient.gameMode.handleContainerInput(minecraftClient.player.containerMenu.containerId, slot.index, 0, slotActionType, minecraftClient.player);
            }
        }
    }

    @Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"))
    private void daamky$itemScrollerClickSlot(Slot slot, int i, int i2, ContainerInput slotActionType, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        ItemScroller itemScroller = ItemScroller.getInstance();
        if (itemScroller != null
            && itemScroller.isEnabled()
            && minecraftClient.player != null
            && minecraftClient.gameMode != null
            && i >= 0
            && i < minecraftClient.player.containerMenu.slots.size()) {
            Slot slot2 = minecraftClient.player.containerMenu.getSlot(i);
            if (!slot2.hasItem()) {
                return;
            }

            Item item = slot2.getItem().getItem();
            boolean flag = InputConstants.isKeyDown(minecraftClient.options.keyShift.getDefaultKey().getValue());
            boolean flag2 = InputConstants.isKeyDown(minecraftClient.options.keySprint.getDefaultKey().getValue());
            boolean flag3;
            if (slotActionType == ContainerInput.QUICK_MOVE) {
                flag3 = (Object)this instanceof InventoryScreen;
            } else {
                flag3 = false;
            }

            if (item != null && flag && flag2 && itemScroller.stopWatch.hasPassedAndReset(50.0)) {
                for (Slot slot3 : minecraftClient.player.containerMenu.slots) {
                    if (slot3.hasItem()
                        && slot3.getItem().getItem().equals(item)
                        && slot3.container.equals(slot2.container)
                        && (!flag3 || itemScroller.canQuickMove(minecraftClient.player.containerMenu, slot3))) {
                        minecraftClient.gameMode.handleContainerInput(minecraftClient.player.containerMenu.containerId, slot3.index, 1, slotActionType, minecraftClient.player);
                    }
                }
            }
        }
    }
}

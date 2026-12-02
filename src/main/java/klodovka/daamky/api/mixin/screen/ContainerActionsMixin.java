package klodovka.daamky.api.mixin.screen;

import java.util.Locale;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.server.FunTimeOnlineApi;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.server.autobuy.AutoBuyController;
import klodovka.daamky.client.server.autobuy.AutoBuyPriceScanner;
import klodovka.daamky.client.server.autobuy.KitCollector;

@Mixin(AbstractContainerScreen.class)
public abstract class ContainerActionsMixin extends Screen {
    @Shadow
    protected int imageWidth;
    @Shadow
    protected int imageHeight;
    @Shadow
    protected int leftPos;
    @Shadow
    protected int topPos;
    @Shadow
    protected int titleLabelY;
    @Shadow
    @Final
    protected AbstractContainerMenu menu;
    @Unique
    private final Minecraft mc = Minecraft.getInstance();
    @Unique
    private Button daamky$autoBuyButton;
    @Unique
    private Button daamky$collectorButton;
    @Unique
    private Button daamky$scanButton;
    @Unique
    private Button daamky$takeAllButton;
    @Unique
    private Button daamky$putAllButton;
    @Unique
    private Button daamky$dropAllButton;
    @Unique
    private Button daamky$inventoryDropAllButton;

    protected ContainerActionsMixin(Component text) {
        super(text);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void daamky$addContainerActions(CallbackInfo callbackInfo) {
        if ((Object)this instanceof ContainerScreen
            && ServerManager.isFunTime()
            && this.getTitle().getString().toLowerCase(Locale.ROOT).contains("выберите режим")) {
            this.addRenderableWidget(
                Button.builder(Component.literal("F"), buttonWidget -> FunTimeOnlineApi.joinLeastPopulatedAnarchy())
                    .tooltip(Tooltip.create(Component.literal("Зайти на анархию с меньшим онлайном")))
                    .bounds(this.leftPos + this.imageWidth - 10 - 4, this.topPos + 4, 10, 10)
                    .build()
            );
        }

        AutoBuyPriceScanner autoBuyPriceScanner = AutoBuyPriceScanner.getInstance();
        AutoBuyController autoBuyController = AutoBuyController.getInstance();
        boolean flag;
        if (autoBuyController != null) {
            flag = autoBuyController.isAuctionOpen();
        } else {
            flag = false;
        }

        if (autoBuyPriceScanner != null && autoBuyPriceScanner.isRunning() && !flag) {
            this.daamky$scanButton = this.addRenderableWidget(
                Button.builder(this.daamky$scanLabel(autoBuyPriceScanner), buttonWidget2 -> autoBuyPriceScanner.toggle())
                    .bounds(this.leftPos + this.imageWidth - 80, this.topPos - 22, 80, 20)
                    .build()
            );
        }

        if ((Object)this instanceof InventoryScreen) {
            int i = this.topPos - 20 - 2;
            this.daamky$inventoryDropAllButton = this.addRenderableWidget(
                Button.builder(Component.literal("Выбросить всё"), buttonWidget3 -> this.dropAllInventory())
                    .bounds(this.leftPos, i, this.imageWidth, 20)
                    .build()
            );
            this.daamky$collectorButton = this.addRenderableWidget(
                Button.builder(KitCollector.getRunButtonText(), buttonWidget4 -> this.daamky$toggleCollector())
                    .bounds(this.leftPos, i - 20 - 2, this.imageWidth, 20)
                    .build()
            );
            this.daamky$updateButtonsState();
        } else if ((Object)this instanceof ContainerScreen || (Object)this instanceof ShulkerBoxScreen) {
            int i2 = this.leftPos + this.imageWidth + 4;
            int i3 = this.topPos + 10;
            if (flag) {
                this.daamky$collectorButton = this.addRenderableWidget(
                    Button.builder(KitCollector.getRunButtonText(), buttonWidget5 -> this.daamky$toggleCollector()).bounds(i2, i3, 80, 20).build()
                );
                int i4 = i3 + 22;
                this.daamky$autoBuyButton = this.addRenderableWidget(
                    Button.builder(this.daamky$autoBuyLabel(autoBuyController), buttonWidget6 -> autoBuyController.toggle()).bounds(i2, i4, 80, 20).build()
                );
                if (autoBuyPriceScanner != null) {
                    this.daamky$scanButton = this.addRenderableWidget(
                        Button.builder(this.daamky$scanLabel(autoBuyPriceScanner), buttonWidget7 -> autoBuyPriceScanner.toggle())
                            .tooltip(Tooltip.create(Component.literal("Собрать рыночные цены включённых предметов")))
                            .bounds(i2, i4 + 20 + 2, 80, 20)
                            .build()
                    );
                }
            } else {
                this.daamky$takeAllButton = this.addRenderableWidget(
                    Button.builder(Component.literal("Взять всё"), buttonWidget8 -> this.takeAll()).bounds(i2, i3, 80, 20).build()
                );
                this.daamky$putAllButton = this.addRenderableWidget(
                    Button.builder(Component.literal("Положить всё"), buttonWidget9 -> this.putAll()).bounds(i2, i3 + 20 + 2, 80, 20).build()
                );
                this.daamky$dropAllButton = this.addRenderableWidget(
                    Button.builder(Component.literal("Выбросить всё"), buttonWidget10 -> this.dropAll()).bounds(i2, i3 + 44, 80, 20).build()
                );
                this.daamky$updateButtonsState();
            }
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void daamky$updateActionsState(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        this.daamky$updateButtonsState();
    }

    @Inject(method = "containerTick", at = @At("TAIL"))
    private void daamky$updateActionsTick(CallbackInfo callbackInfo) {
        this.daamky$updateButtonsState();
    }

    private void takeAll() {
        if (this.mc.player != null && this.mc.gameMode != null) {
            int i = this.menu.slots.size();
            int i2 = i - 36;
            if (i2 <= 0) {
                return;
            }

            for (int i3 = 0; i3 < i2; i3++) {
                Slot slot = this.menu.slots.get(i3);
                if (slot.hasItem()) {
                    this.mc.gameMode.handleContainerInput(this.menu.containerId, slot.index, 0, ContainerInput.QUICK_MOVE, this.mc.player);
                }
            }
        }
    }

    private void putAll() {
        if (this.mc.player != null && this.mc.gameMode != null) {
            int i = this.menu.slots.size();
            int i2 = i - 36;
            if (i2 <= 0) {
                return;
            }

            Inventory playerInventory = this.mc.player.getInventory();

            for (int i3 = i2; i3 < i; i3++) {
                Slot slot = this.menu.slots.get(i3);
                if (slot.hasItem() && (slot.container != playerInventory || slot.getContainerSlot() < 36)) {
                    this.mc.gameMode.handleContainerInput(this.menu.containerId, slot.index, 0, ContainerInput.QUICK_MOVE, this.mc.player);
                }
            }
        }
    }

    private void dropAll() {
        if (this.mc.player != null && this.mc.gameMode != null) {
            int i = this.menu.slots.size();
            int i2 = i - 36;
            if (i2 <= 0) {
                return;
            }

            for (int i3 = 0; i3 < i2; i3++) {
                Slot slot = this.menu.slots.get(i3);
                if (slot.hasItem()) {
                    this.mc.gameMode.handleContainerInput(this.menu.containerId, slot.index, 1, ContainerInput.THROW, this.mc.player);
                }
            }
        }
    }

    @Unique
    private void dropAllInventory() {
        if (this.mc.player != null && this.mc.gameMode != null) {
            int i = this.menu.slots.size();

            for (int i2 = 0; i2 < i; i2++) {
                Slot slot = this.menu.slots.get(i2);
                if (slot != null && slot.hasItem()) {
                    this.mc.gameMode.handleContainerInput(this.menu.containerId, slot.index, 1, ContainerInput.THROW, this.mc.player);
                }
            }
        }
    }

    @Unique
    private Component daamky$autoBuyLabel(AutoBuyController autoBuyController) {
        if (!autoBuyController.isRunning()) {
            return Component.literal("Автобай");
        }

        long l = autoBuyController.getLastResponseTime();
        return l > 0L ? Component.literal("Стоп · " + l + " мс") : Component.literal("Стоп");
    }

    @Unique
    private Component daamky$scanLabel(AutoBuyPriceScanner autoBuyPriceScanner) {
        return !autoBuyPriceScanner.isRunning() ? Component.literal("Цены") : Component.literal("Стоп " + autoBuyPriceScanner.getProcessedItems() + "/" + autoBuyPriceScanner.getTotalItems());
    }

    @Unique
    private void daamky$toggleCollector() {
        KitCollector kitCollector = KitCollector.getInstance();
        if (kitCollector != null) {
            kitCollector.toggle();
        }
    }

    @Unique
    private void daamky$updateButtonsState() {
        if (this.daamky$collectorButton != null) {
            this.daamky$collectorButton.setMessage(KitCollector.getRunButtonText());
        }

        if (this.daamky$autoBuyButton != null) {
            AutoBuyController autoBuyController = AutoBuyController.getInstance();
            if (autoBuyController != null) {
                this.daamky$autoBuyButton.setMessage(this.daamky$autoBuyLabel(autoBuyController));
            }
        }

        if (this.daamky$scanButton != null) {
            AutoBuyPriceScanner autoBuyPriceScanner = AutoBuyPriceScanner.getInstance();
            if (autoBuyPriceScanner != null) {
                this.daamky$scanButton.setMessage(this.daamky$scanLabel(autoBuyPriceScanner));
            }
        }

        if (this.daamky$takeAllButton != null) {
            this.daamky$takeAllButton.active = this.daamky$hasContainerItems();
        }

        if (this.daamky$dropAllButton != null) {
            this.daamky$dropAllButton.active = this.daamky$hasContainerItems();
        }

        if (this.daamky$putAllButton != null) {
            this.daamky$putAllButton.active = this.daamky$hasTransferItems();
        }

        if (this.daamky$inventoryDropAllButton != null) {
            this.daamky$inventoryDropAllButton.active = this.menu.slots.stream().filter(Objects::nonNull).anyMatch(Slot::hasItem);
        }
    }

    @Unique
    private boolean daamky$hasContainerItems() {
        int i = this.menu.slots.size();
        int i2 = i - 36;
        if (i2 <= 0) {
            return false;
        }

        for (int i3 = 0; i3 < i2; i3++) {
            Slot slot = this.menu.slots.get(i3);
            if (slot != null && slot.hasItem()) {
                return true;
            }
        }

        return false;
    }

    @Unique
    private boolean daamky$hasTransferItems() {
        if (this.mc.player == null) {
            return false;
        }

        int i = this.menu.slots.size();
        int i2 = i - 36;
        if (i2 <= 0) {
            return false;
        }

        Inventory playerInventory = this.mc.player.getInventory();

        for (int i3 = i2; i3 < i; i3++) {
            Slot slot = this.menu.slots.get(i3);
            if (slot != null && slot.hasItem() && (slot.container != playerInventory || slot.getContainerSlot() < 36)) {
                return true;
            }
        }

        return false;
    }
}

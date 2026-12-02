package klodovka.daamky.client.feature.impl.hud;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlot.Type;
import net.minecraft.world.item.ItemStack;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.HudFeature;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.render.GuiRenderUtil;
import klodovka.daamky.client.render.MatrixUtil;
import klodovka.daamky.client.render.RenderUtil;
import klodovka.daamky.client.render.texture.Icon;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.ui.hud.HudEntry;
import klodovka.daamky.client.util.color.Theme;
import klodovka.daamky.client.util.math.MathUtil;

@FeatureInfo(
    name = "Armor",
    description = "feature.impl.hud.armor",
    displayName = "feature.impl.hud.armor",
    category = Category.INTERFACE,
    subcategory = Subcategory.HUD_INVENTORY
)
public class Armor extends HudFeature<Armor.ArmorEntry> {
    private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };
    private static final float ICON_SIZE = 8.0F;
    private final ModeSetting orientation = new ModeSetting("armor.orientation", new String[]{"vertical", "horizontal"});
    private final BooleanSetting percent = new BooleanSetting("armor.percent", false);
    private final BooleanSetting chipsOnly = new BooleanSetting("armor.chipsOnly", false).setVisibleWhen(() -> this.orientation.is("vertical"));
    private final BooleanSetting hands = new BooleanSetting("armor.hands", true);
    private final Map<EquipmentSlot, Armor.ArmorEntry> entryMap = new EnumMap<>(EquipmentSlot.class);

    public Armor() {
        super(10.0F, 130.0F);
    }

    @Override
    public boolean isCompact() {
        return this.orientation.is("horizontal");
    }

    @Override
    public float getEntryHeight() {
        return Float.MAX_VALUE;
    }

    @Override
    public String getTitle() {
        return "Armor";
    }

    @Override
    public Icon getIcon() {
        return Icon.SHIELD;
    }

    @Override
    public void collectEntries(List<Armor.ArmorEntry> armorEntries) {
        this.entryMap.values().forEach(armorEntry -> armorEntry.active = false);
        if (mc.player != null) {
            for (int i = 0; i < SLOTS.length; i++) {
                int i2 = i;
                EquipmentSlot equipmentSlot = SLOTS[i];
                if (equipmentSlot.getType() != Type.HAND || this.hands.getValue()) {
                    ItemStack itemStack = mc.player.getItemBySlot(equipmentSlot);
                    if (!itemStack.isEmpty()) {
                        this.updateEntry(this.entryMap.computeIfAbsent(equipmentSlot, equipmentSlot2 -> new Armor.ArmorEntry(i2)), itemStack);
                    }
                }
            }
        }

        for (Armor.ArmorEntry armorEntry2 : this.entryMap.values()) {
            if (armorEntry2.active || armorEntry2.animation.get() > 0.001) {
                armorEntries.add(armorEntry2);
            }
        }

        this.entryMap
            .entrySet()
            .removeIf(entry -> !entry.getValue().active && entry.getValue().animation.get() <= 0.001 && entry.getValue().animation.isFinished());
    }

    @Override
    public void sortEntries(List<Armor.ArmorEntry> armorEntries) {
        armorEntries.sort(Comparator.comparingInt(armorEntry -> armorEntry.order));
    }

    @Override
    protected float getEntryWidth(Armor.ArmorEntry armorEntry) {
        return 8.0F;
    }

    @Override
    protected float getEntryValueWidth(Armor.ArmorEntry armorEntry) {
        return BODY_FONT.getWidth(armorEntry.durability, 6.0F);
    }

    @Override
    protected void renderEntryIcon(GuiGraphicsExtractor drawContext, float f, float f2, float f3, float f4, Armor.ArmorEntry armorEntry) {
        if (!armorEntry.stack.isEmpty()) {
            float f5 = MathUtil.roundToStep(f, 0.5F);
            float f6 = MathUtil.roundToStep(f2 + f3 / 2.0F - 4.0F, 0.5F);
            MatrixUtil.push(drawContext);
            MatrixUtil.scale(drawContext, f5, f6, 0.5F);
            GuiRenderUtil.drawCachedItem(drawContext, armorEntry, armorEntry.stack, f5, f6, f4);
            MatrixUtil.pop(drawContext);
        }
    }

    @Override
    protected void renderEntryContent(GuiGraphicsExtractor drawContext, float f, float f2, float f3, float f4, Armor.ArmorEntry armorEntry) {
        float f5 = BODY_FONT.getWidth(armorEntry.durability, 6.0F);
        new RenderUtil(drawContext, f, f2, f5, f3).textMiddleLeft(BODY_FONT, armorEntry.durability, 0.0F, 0.0F, this.applyAlpha(Theme.getTextColor(), f4), 6.0F);
    }

    @Override
    protected String getEntryText(Armor.ArmorEntry armorEntry) {
        return armorEntry.name;
    }

    @Override
    protected Component getEntryLabel(Armor.ArmorEntry armorEntry) {
        return armorEntry.nameText;
    }

    @Override
    public boolean isVisible() {
        return !this.chipsOnly.getValue();
    }

    private void updateEntry(Armor.ArmorEntry armorEntry, ItemStack itemStack) {
        if (armorEntry.stack != itemStack) {
            armorEntry.stack = itemStack;
            armorEntry.nameText = stripItalic(itemStack.getHoverName());
            armorEntry.name = armorEntry.nameText.getString();
        }

        armorEntry.durability = this.getDurabilityText(itemStack);
        armorEntry.active = true;
    }

    private static Component stripItalic(Component text) {
        MutableComponent mutableText = text.plainCopy().setStyle(text.getStyle().withObfuscated(false));

        for (Component text2 : text.getSiblings()) {
            mutableText.append(stripItalic(text2));
        }

        return mutableText;
    }

    private String getDurabilityText(ItemStack itemStack) {
        if (!itemStack.isDamageableItem()) {
            return "";
        }

        int i = itemStack.getMaxDamage();
        int i2 = i - itemStack.getDamageValue();
        return this.percent.getValue() ? Math.round(i2 * 100.0F / i) + "%" : Integer.toString(i2);
    }

    public static Armor getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(Armor.class);
    }

    public static class ArmorEntry extends HudEntry {
        public final int order;
        public ItemStack stack = ItemStack.EMPTY;
        public Component nameText;
        public String name = "";
        public String durability = "";

        public ArmorEntry(int i) {
            this.order = i;
        }
    }
}

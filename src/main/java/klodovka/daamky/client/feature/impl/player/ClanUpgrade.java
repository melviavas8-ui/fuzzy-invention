package klodovka.daamky.client.feature.impl.player;

import it.unimi.dsi.fastutil.ints.IntPredicate;
import java.util.stream.IntStream;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.api.mixin.accessor.ClientPlayerInteractionManagerAccessor;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.ui.notification.NotificationType;
import klodovka.daamky.client.util.chat.NotificationUtil;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.network.PacketSender;
import klodovka.daamky.client.util.rotation.RotationUtil;

@FeatureInfo(
    name = "ClanUpgrade",
    description = "feature.impl.player.clanupgrade",
    displayName = "feature.impl.player.clanupgrade",
    category = Category.MISC,
    subcategory = Subcategory.MISC_SOCIAL
)
public final class ClanUpgrade extends Feature {
    int previousSlot = -1;

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        int i = mc.player.tickCount;
        NotificationType notificationType;
        String string;
        ItemStack itemStack;
        String string2;
        if (ServerManager.getDimension().equals("lobby")) {
            int i2 = mc.player.tickCount;
            int i3 = this.previousSlot;
            int i4 = i2 * -1030792151 + 85899344;
            int i5 = i4 >>> 1;
            int i6 = i4 << 31;
            if (Integer.compareUnsigned(i5 | i6, 85899344) > 0) {
                this.previousSlot = i3;
                return;
            }

            this.previousSlot = i3;
            notificationType = NotificationType.INFO;
            string = this.getDisplayName();
            int i7 = i & 1;
            if ((byte)(i & 0xFF & 1) != 0 ? i7 == 0 : i7 == 0) {
                Item item = Items.TORCH;
                itemStack = new ItemStack(item);
                string2 = Language.translate("clanupgrade.worldissue", "Р’ СЌС‚РѕРј РјРёСЂРµ РЅРµР»СЊР·СЏ РїСЂРѕРєР°С‡РёРІР°С‚СЊ РєР»Р°РЅ!");
            } else {
                Item item2 = Items.REDSTONE;
                itemStack = new ItemStack(item2);
                string2 = Language.translate("clanupgrade.worldissue", "Р’ СЌС‚РѕРј РјРёСЂРµ РЅРµР»СЊР·СЏ РїСЂРѕРєР°С‡РёРІР°С‚СЊ РєР»Р°РЅ!");
            }
        } else {
            IntPredicate intPredicate = i8 -> mc.player.getInventory().getItem(i8).getItem().equals(Items.TORCH)
                || mc.player.getInventory().getItem(i8).getItem().equals(Items.REDSTONE);
            int i9 = this.findHotbarSlot(intPredicate);
            if (i9 != -1) {
                ClientLevel clientWorld = mc.level;
                BlockPos blockPos = mc.player.blockPosition().below();
                if (clientWorld.getBlockState(blockPos).isSolid()) {
                    Vec2 vec2f = RotationUtil.getRotationsTo(Vec3.atCenterOf(mc.player.blockPosition().below()));
                    float f = vec2f.x;
                    float f2 = vec2f.y;
                    RotationComponent.rotate(new Rotation(f, f2), 999.0F, 999.0F, 999.0F, 999.0F, 2, 5, false);
                    int i10 = mc.player.getInventory().getSelectedSlot();
                    if (i9 != i10) {
                        int i11 = mc.player.getInventory().getSelectedSlot();
                        this.previousSlot = i11;
                        mc.player.getInventory().setSelectedSlot(i9);
                    }

                    PacketSender.sendSequenced(
                        i12 -> new ServerboundUseItemOnPacket(
                            InteractionHand.MAIN_HAND, new BlockHitResult(mc.player.position(), Direction.UP, mc.player.blockPosition().below(), false), i12
                        )
                    );
                    PacketSender.sendSequenced(
                        i13 -> new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, mc.player.blockPosition().below().above(), Direction.UP, i13)
                    );
                    return;
                }

                return;
            }

            int i14 = mc.player.tickCount;
            int i15 = this.previousSlot;
            int i16 = i14 * -1030792151 + 85899344;
            int i17 = i16 >>> 1;
            int i18 = i16 << 31;
            if (Integer.compareUnsigned(i17 | i18, 85899344) > 0) {
                this.previousSlot = i15;
                return;
            }

            this.previousSlot = i15;
            notificationType = NotificationType.INFO;
            string = this.getDisplayName();
            int i19 = i & 1;
            if ((byte)(i & 0xFF & 1) != 0 ? i19 == 0 : i19 == 0) {
                Item item3 = Items.TORCH;
                itemStack = new ItemStack(item3);
                string2 = Language.translate("clanupgrade.noitem", "РџРѕР»РѕР¶Рё РІ С…РѕС‚Р±Р°СЂ С„Р°РєРµР» РёР»Рё СЂРµРґСЃС‚РѕСѓРЅРѕРІСѓСЋ РїС‹Р»СЊ!");
            } else {
                Item item4 = Items.REDSTONE;
                itemStack = new ItemStack(item4);
                string2 = Language.translate("clanupgrade.noitem", "РџРѕР»РѕР¶Рё РІ С…РѕС‚Р±Р°СЂ С„Р°РєРµР» РёР»Рё СЂРµРґСЃС‚РѕСѓРЅРѕРІСѓСЋ РїС‹Р»СЊ!");
            }
        }

        NotificationUtil.notify(notificationType, string, itemStack, string2);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        IntPredicate intPredicate = i -> mc.player.getInventory().getItem(i).getItem().equals(Items.TORCH)
            || mc.player.getInventory().getItem(i).getItem().equals(Items.REDSTONE);
        int i2 = this.findHotbarSlot(intPredicate);
        if (i2 != -1) {
            int i3 = mc.player.getInventory().getSelectedSlot();
            if (i2 != i3) {
                int i4 = mc.player.getInventory().getSelectedSlot();
                this.previousSlot = i4;
                mc.player.getInventory().setSelectedSlot(i2);
            }
        } else {
            NotificationType notificationType = NotificationType.INFO;
            String string = this.getDisplayName();
            ItemStack itemStack;
            if ((byte)(mc.player.tickCount & 0xFF & 1) != 0) {
                Item item = Items.REDSTONE;
                itemStack = new ItemStack(item);
            } else {
                Item item2 = Items.TORCH;
                itemStack = new ItemStack(item2);
            }

            String string2 = Language.translate("clanupgrade.noitem", "РџРѕР»РѕР¶Рё РІ С…РѕС‚Р±Р°СЂ С„Р°РєРµР» РёР»Рё СЂРµРґСЃС‚РѕСѓРЅРѕРІСѓСЋ РїС‹Р»СЊ!");
            NotificationUtil.notify(notificationType, string, itemStack, string2);
            this.setEnabled(false);
        }
    }

    @Override
    public void onEnable() {
        super.onEnable();
        if (this.previousSlot != -1) {
            Inventory playerInventory = mc.player.getInventory();
            int i = this.previousSlot;
            playerInventory.setSelectedSlot(i);
            ((ClientPlayerInteractionManagerAccessor)mc.gameMode).daamky$invokeSyncSelectedSlot();
        }

        this.previousSlot = -1;
    }

    public int findHotbarSlot(IntPredicate intPredicate) {
        return IntStream.range(0, 9).filter(intPredicate).findFirst().orElse(-1);
    }
}

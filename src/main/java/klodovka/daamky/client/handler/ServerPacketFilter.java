package klodovka.daamky.client.handler;

import net.minecraft.core.Holder;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.sounds.SoundEvents;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.feature.impl.movement.Flight;
import klodovka.daamky.client.util.IMinecraft;

public class ServerPacketFilter {
    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (IMinecraft.mc.player != null && IMinecraft.mc.level != null) {
            if (packetEvent.getPacket() instanceof ClientboundSystemChatPacket gameMessageS2CPacket) {
                String string = gameMessageS2CPacket.content().getString();
                String string2 = IMinecraft.mc.player.getName().getString();
                if (string.contains("Grim") && !string.contains(string2)) {
                    packetEvent.cancel();
                }
            }

            Packet packet = packetEvent.getPacket();
            if (packet instanceof ServerboundContainerClickPacket) {
                ;
            }

            if (packetEvent.getPacket() instanceof ClientboundSoundPacket playSoundS2CPacket
                && Flight.getInstance().isEnabled()
                && Flight.getInstance().getFlightMode().is("Funtime Elytra")) {
                Holder registryEntry = playSoundS2CPacket.getSound();
                if (registryEntry == SoundEvents.ARMOR_EQUIP_ELYTRA
                    || registryEntry == SoundEvents.ARMOR_EQUIP_GENERIC
                    || registryEntry == SoundEvents.ARMOR_EQUIP_LEATHER
                    || registryEntry == SoundEvents.ARMOR_EQUIP_CHAIN
                    || registryEntry == SoundEvents.ARMOR_EQUIP_IRON
                    || registryEntry == SoundEvents.ARMOR_EQUIP_GOLD
                    || registryEntry == SoundEvents.ARMOR_EQUIP_DIAMOND
                    || registryEntry == SoundEvents.ARMOR_EQUIP_NETHERITE) {
                    packetEvent.cancel();
                }
            }
        }
    }
}

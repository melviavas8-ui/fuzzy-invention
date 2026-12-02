package klodovka.daamky.client.script.api;

import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import klodovka.daamky.client.script.ScriptValues;
import tech.sadnes.libs.rhino.NativeObject;
import tech.sadnes.libs.rhino.ScriptableObject;

public final class ScriptContainerApi {
    private ScriptContainerApi() {
    }

    public static void install(ScriptableObject scriptableObject) {
        NativeObject nativeObject = ScriptValues.newObject();
        ScriptValues.putFunction(nativeObject, "open", objects -> {
            LocalPlayer clientPlayerEntity = Minecraft.getInstance().player;
            return clientPlayerEntity != null && clientPlayerEntity.containerMenu != clientPlayerEntity.inventoryMenu ? true : false;
        });
        ScriptValues.putFunction(nativeObject, "title", objects2 -> {
            Minecraft minecraftClient = Minecraft.getInstance();
            return minecraftClient.gui.screen() == null ? "" : minecraftClient.gui.screen().getTitle().getString();
        });
        ScriptValues.putFunction(nativeObject, "syncId", objects3 -> {
            LocalPlayer clientPlayerEntity2 = Minecraft.getInstance().player;
            return clientPlayerEntity2 == null ? -1 : clientPlayerEntity2.containerMenu.containerId;
        });
        ScriptValues.putFunction(nativeObject, "size", objects4 -> {
            LocalPlayer clientPlayerEntity3 = Minecraft.getInstance().player;
            if (clientPlayerEntity3 == null) {
                return 0;
            }

            int i = 0;

            for (Slot slot : clientPlayerEntity3.containerMenu.slots) {
                if (!(slot.container instanceof Inventory)) {
                    i++;
                }
            }

            return i;
        });
        ScriptValues.putFunction(nativeObject, "slots", objects5 -> {
            ArrayList arrayList = new ArrayList();
            LocalPlayer clientPlayerEntity4 = Minecraft.getInstance().player;
            if (clientPlayerEntity4 == null) {
                return ScriptValues.toArray(arrayList);
            }

            for (Slot slot2 : clientPlayerEntity4.containerMenu.slots) {
                NativeObject nativeObject2 = ScriptConvertUtil.wrapStack(slot2.getItem());
                ScriptValues.putValue(nativeObject2, "slot", slot2.index);
                ScriptValues.putValue(nativeObject2, "playerInventory", slot2.container instanceof Inventory);
                arrayList.add(nativeObject2);
            }

            return ScriptValues.toArray(arrayList);
        });
        ScriptValues.putFunction(
            nativeObject,
            "slot",
            objects6 -> {
                LocalPlayer clientPlayerEntity5 = Minecraft.getInstance().player;
                int i2 = ScriptValues.argInt(objects6, 0, -1);
                return clientPlayerEntity5 != null && i2 >= 0 && i2 < clientPlayerEntity5.containerMenu.slots.size()
                    ? ScriptConvertUtil.wrapStack(clientPlayerEntity5.containerMenu.getSlot(i2).getItem())
                    : null;
            }
        );
        scriptableObject.put("container", scriptableObject, nativeObject);
    }
}

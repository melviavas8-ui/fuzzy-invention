package klodovka.daamky.client.script.api;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import klodovka.daamky.client.util.Glfw;
import klodovka.daamky.api.mixin.accessor.KeyBindingAccessor;
import klodovka.daamky.client.script.Script;
import klodovka.daamky.client.script.ScriptValues;
import tech.sadnes.libs.rhino.Context;
import tech.sadnes.libs.rhino.NativeObject;
import tech.sadnes.libs.rhino.ScriptableObject;

public final class ScriptInputApi {
    private static final Map<KeyMapping, ScriptInputApi.PressedKey> PRESSED_KEYS = new HashMap<>();

    private ScriptInputApi() {
    }

    public static void install(ScriptableObject scriptableObject, Script script) {
        NativeObject nativeObject = ScriptValues.newObject();
        ScriptValues.putFunction(nativeObject, "press", objects -> {
            KeyMapping keyBinding = getKeyBinding(ScriptValues.argString(objects, 0));
            if (keyBinding == null) {
                throw Context.reportRuntimeError("input.press: unknown key " + ScriptValues.argString(objects, 0));
            }

            KeyBindingAccessor keyBindingAccessor = (KeyBindingAccessor)keyBinding;
            keyBindingAccessor.daamky$setTimesPressed(keyBindingAccessor.daamky$getTimesPressed() + 1);
            keyBinding.setDown(true);
            PRESSED_KEYS.put(keyBinding, new ScriptInputApi.PressedKey(script, Math.max(1, ScriptValues.argInt(objects, 1, 1))));
            return null;
        });
        ScriptValues.putFunction(nativeObject, "hold", objects2 -> {
            KeyMapping keyBinding2 = getKeyBinding(ScriptValues.argString(objects2, 0));
            if (keyBinding2 == null) {
                throw Context.reportRuntimeError("input.hold: unknown key " + ScriptValues.argString(objects2, 0));
            }

            keyBinding2.setDown(true);
            PRESSED_KEYS.put(keyBinding2, new ScriptInputApi.PressedKey(script, Math.max(1, ScriptValues.argInt(objects2, 1, 1)) + 1));
            return null;
        });
        ScriptValues.putFunction(nativeObject, "release", objects3 -> {
            KeyMapping keyBinding3 = getKeyBinding(ScriptValues.argString(objects3, 0));
            if (keyBinding3 != null && PRESSED_KEYS.remove(keyBinding3) != null) {
                restoreKey(keyBinding3);
            }

            return null;
        });
        ScriptValues.putFunction(nativeObject, "physical", objects4 -> {
            KeyMapping keyBinding4 = getKeyBinding(ScriptValues.argString(objects4, 0));
            if (keyBinding4 == null) {
                throw Context.reportRuntimeError("input.physical: unknown key " + ScriptValues.argString(objects4, 0));
            } else {
                return isPhysicallyDown(keyBinding4);
            }
        });
        ScriptValues.putFunction(nativeObject, "isDown", objects5 -> {
            KeyMapping keyBinding5 = getKeyBinding(ScriptValues.argString(objects5, 0));
            return keyBinding5 != null && keyBinding5.isDown() ? true : false;
        });
        ScriptValues.putFunction(nativeObject, "keyDown", objects6 -> Glfw.glfwGetKey(Minecraft.getInstance().getWindow().handle(), ScriptValues.argInt(objects6, 0, -1)) == 1);
        ScriptValues.putFunction(
            nativeObject,
            "mouseDown",
            objects7 -> Glfw.glfwGetMouseButton(Minecraft.getInstance().getWindow().handle(), ScriptValues.argInt(objects7, 0, 0)) == 1 ? true : false
        );
        scriptableObject.put("input", scriptableObject, nativeObject);
    }

    public static void tick() {
        Iterator iterator2 = PRESSED_KEYS.entrySet().iterator();

        while (iterator2.hasNext()) {
            Entry entry = (Entry)iterator2.next();
            if (--((ScriptInputApi.PressedKey)entry.getValue()).ticksLeft <= 0) {
                iterator2.remove();
                restoreKey((KeyMapping)entry.getKey());
            }
        }
    }

    public static void releaseAll(Script script2) {
        Iterator iterator2 = PRESSED_KEYS.entrySet().iterator();

        while (iterator2.hasNext()) {
            Entry entry = (Entry)iterator2.next();
            if (((ScriptInputApi.PressedKey)entry.getValue()).script == script2) {
                iterator2.remove();
                restoreKey((KeyMapping)entry.getKey());
            }
        }
    }

    private static void restoreKey(KeyMapping keyBinding) {
        keyBinding.setDown(isPhysicallyDown(keyBinding));
    }

    private static boolean isPhysicallyDown(KeyMapping keyBinding) {
        Key key = ((KeyBindingAccessor)keyBinding).daamky$getBoundKey();
        long l = Minecraft.getInstance().getWindow().handle();
        switch (key.getType()) {
            case KEYBOARD:
                return InputConstants.isKeyDown(key.getValue());
            case MOUSE:
                if (Glfw.glfwGetMouseButton(l, key.getValue() - 1) == 1) {
                    return true;
                }

                return false;
            default:
                return false;
        }
    }

    private static KeyMapping getKeyBinding(String string) {
        Options gameOptions = Minecraft.getInstance().options;
        String string2 = string.toLowerCase(Locale.ROOT);
        byte b = -1;
        switch (string2.hashCode()) {
            case -2020599460:
                if (string2.equals("inventory")) {
                    return gameOptions.keyInventory;
                }
                break;
            case -1407259064:
                if (string2.equals("attack")) {
                    return gameOptions.keyAttack;
                }
                break;
            case -895679974:
                if (string2.equals("sprint")) {
                    return gameOptions.keySprint;
                }
                break;
            case -677145915:
                if (string2.equals("forward")) {
                    return gameOptions.keyUp;
                }
                break;
            case 116103:
                if (string2.equals("use")) {
                    return gameOptions.keyUse;
                }
                break;
            case 3015911:
                if (string2.equals("back")) {
                    return gameOptions.keyDown;
                }
                break;
            case 3092207:
                if (string2.equals("drop")) {
                    return gameOptions.keyDrop;
                }
                break;
            case 3273774:
                if (string2.equals("jump")) {
                    return gameOptions.keyJump;
                }
                break;
            case 3317767:
                if (string2.equals("left")) {
                    return gameOptions.keyLeft;
                }
                break;
            case 3440673:
                if (string2.equals("pick")) {
                    b = 12;
                }
                break;
            case 3543443:
                if (string2.equals("swap")) {
                    return gameOptions.keySwapOffhand;
                }
                break;
            case 108511772:
                if (string2.equals("right")) {
                    return gameOptions.keyRight;
                }
                break;
            case 109582100:
                if (string2.equals("sneak")) {
                    return gameOptions.keyShift;
                }
        }

        switch (b) {
            case 0:
                return gameOptions.keyUp;
            case 1:
                return gameOptions.keyDown;
            case 2:
                return gameOptions.keyLeft;
            case 3:
                return gameOptions.keyRight;
            case 4:
                return gameOptions.keyJump;
            case 5:
                return gameOptions.keyShift;
            case 6:
                return gameOptions.keySprint;
            case 7:
                return gameOptions.keyAttack;
            case 8:
                return gameOptions.keyUse;
            case 9:
                return gameOptions.keyDrop;
            case 10:
                return gameOptions.keySwapOffhand;
            case 11:
                return gameOptions.keyInventory;
            case 12:
                return gameOptions.keyPickItem;
            default:
                return null;
        }
    }

    static final class PressedKey {
        final Script script;
        int ticksLeft;

        PressedKey(Script script2, int i) {
            this.script = script2;
            this.ticksLeft = i;
        }
    }
}

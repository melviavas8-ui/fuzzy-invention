package klodovka.daamky.api.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftClientAccessor {
    @Accessor("rightClickDelay")
    void daamky$setItemUseCooldown(int i);

    @Invoker("startUseItem")
    void daamky$invokeDoItemUse();

    @Invoker("startAttack")
    boolean daamky$invokeDoAttack();

    @Accessor("user")
    User daamky$getSession();

    @Mutable
    @Accessor("user")
    void daamky$setSession(User session);
}

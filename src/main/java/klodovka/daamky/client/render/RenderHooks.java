package klodovka.daamky.client.render;

import com.mojang.blaze3d.platform.Window;
import java.util.ArrayDeque;
import java.util.Deque;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.impl.HudPostRenderEvent;
import klodovka.daamky.client.event.impl.MenuTickEvent;
import klodovka.daamky.client.event.impl.Render2DEvent;
import klodovka.daamky.client.event.impl.Render3DEvent;
import klodovka.daamky.client.event.impl.RenderEvent;
import klodovka.daamky.client.event.impl.WorldTickEvent;
import klodovka.daamky.client.render.shader.AmbiencePostUniformStorage;
import klodovka.daamky.client.render.shader.BlurRectUniformStorage;
import klodovka.daamky.client.render.shader.ChamsUniformStorage;
import klodovka.daamky.client.render.shader.FlameUniformStorage;
import klodovka.daamky.client.render.shader.FogUniformStorage;
import klodovka.daamky.client.render.shader.FrameBufferPool;
import klodovka.daamky.client.render.shader.GridBgUniformStorage;
import klodovka.daamky.client.render.shader.MotionBlurUniformStorage;
import klodovka.daamky.client.render.shader.RoundedUniformStorage;
import klodovka.daamky.client.render.shader.ScriptFxUniformStorage;
import klodovka.daamky.client.render.shader.ShapeBlur;
import klodovka.daamky.client.render.shader.SkyUniformStorage;
import klodovka.daamky.client.render.shader.WeatherUniformStorage;
import klodovka.daamky.client.util.math.FixedRateLimiter;
import klodovka.daamky.client.util.player.MovementSimulator;

public final class RenderHooks {
    private static boolean initialized;
    private static boolean screenRendering;
    private static boolean overlayRendering;
    private static GuiGraphicsExtractor screenContext;
    private static final Deque<RenderHooks.DeferredTask> deferredTasks = new ArrayDeque<>();
    private static final FixedRateLimiter tickThrottle = new FixedRateLimiter();

    private RenderHooks() {
    }

    public static void init() {
        if (!initialized) {
            initialized = true;
            LevelRenderEvents.END_MAIN.register(RenderHooks::onWorldRenderEnd);
        }
    }

    public static void onWorldRenderEnd(LevelRenderContext worldRenderContext) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (initialized && minecraftClient != null && minecraftClient.player != null && minecraftClient.level != null && worldRenderContext != null) {
            Camera camera = minecraftClient.gameRenderer.mainCamera();
            float f = minecraftClient.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            new Render3DEvent(worldRenderContext, worldRenderContext.poseStack(), camera, f).post();
            RenderEvent.ofWorld(worldRenderContext, worldRenderContext.poseStack(), camera, f).post();
        }
    }

    public static void onClientTick(Minecraft minecraftClient) {
        if (initialized && minecraftClient != null) {
            if (minecraftClient.player != null && minecraftClient.level != null) {
                MovementSimulator.incrementTicks();
                new WorldTickEvent().post();
            } else {
                new MenuTickEvent().post();
            }
        }
    }

    public static void beginScreenRender(GuiGraphicsExtractor drawContext) {
        if (initialized) {
            Daamky.getInstance().saveAll();
            ScissorStack.clear(null);
            deferredTasks.clear();
            screenContext = drawContext;
            screenRendering = true;
            GuiScale.push(drawContext);
        }
    }

    public static void endScreenRender() {
        if (screenContext != null) {
            GuiScale.pop(screenContext);
        }

        ScissorStack.clear(null);
        screenRendering = false;
    }

    public static boolean isRendering() {
        return screenRendering || overlayRendering;
    }

    public static void defer(Runnable runnable) {
        defer(runnable, false);
    }

    public static void defer(Runnable runnable, boolean flag) {
        if (initialized && runnable != null) {
            RenderHooks.DeferredTask deferredTask = new RenderHooks.DeferredTask(runnable, ScissorStack.current(), flag);
            if (screenRendering) {
                deferredTasks.addLast(deferredTask);
            }
        }
    }

    public static void clearDeferred() {
        deferredTasks.clear();
    }

    public static void reset() {
        ScissorStack.clear(null);
        deferredTasks.clear();
        screenContext = null;
        screenRendering = false;
        overlayRendering = false;
        GuiScale.reset();
        RoundedUniformStorage.clear();
        ChamsUniformStorage.clear();
        FlameUniformStorage.clear();
        ScriptFxUniformStorage.clear();
        MotionBlurUniformStorage.clear();
        AmbiencePostUniformStorage.clear();
        WeatherUniformStorage.clear();
        FogUniformStorage.clear();
        BlurRectUniformStorage.clear();
        GridBgUniformStorage.clear();
        SkyUniformStorage.clear();
        FrameBufferPool.endFrame();
    }

    public static void renderPreOverlay(GuiGraphicsExtractor drawContext, DeltaTracker renderTickCounter) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (initialized && minecraftClient != null && minecraftClient.player != null && minecraftClient.level != null && drawContext != null && renderTickCounter != null) {
            Window window = minecraftClient.getWindow();
            double d = window.getScreenWidth() == 0 ? 0.0 : minecraftClient.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
            double d2 = window.getScreenHeight() == 0 ? 0.0 : minecraftClient.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
            double d3 = GuiScale.toScaled(d);
            double d4 = GuiScale.toScaled(d2);
            float f = renderTickCounter.getGameTimeDeltaPartialTick(false);
            ScissorStack.clear(null);
            overlayRendering = true;
            GuiScale.push(drawContext);

            try {
                Daamky.getInstance().saveAll();
                RenderEvent.ofHudPre(drawContext, renderTickCounter, f, d3, d4).post();
            } finally {
                GuiScale.pop(drawContext);
                ScissorStack.clear(null);
                overlayRendering = false;
            }
        }
    }

    public static void renderOverlay(GuiGraphicsExtractor drawContext, DeltaTracker renderTickCounter) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (initialized && minecraftClient != null && minecraftClient.player != null && minecraftClient.level != null && drawContext != null && renderTickCounter != null) {
            Window window = minecraftClient.getWindow();
            double d = window.getScreenWidth() == 0 ? 0.0 : minecraftClient.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
            double d2 = window.getScreenHeight() == 0 ? 0.0 : minecraftClient.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
            double d3 = GuiScale.toScaled(d);
            double d4 = GuiScale.toScaled(d2);
            float f = renderTickCounter.getGameTimeDeltaPartialTick(false);
            tickThrottle.run(60, () -> new HudPostRenderEvent().post());
            ScissorStack.clear(null);
            overlayRendering = true;
            GuiScale.push(drawContext);

            try {
                Daamky.getInstance().saveAll();
                RenderEvent.ofHudPost(drawContext, renderTickCounter, f, d3, d4).post();
                new Render2DEvent(drawContext, renderTickCounter, f, d3, d4).post();
            } finally {
                GuiScale.pop(drawContext);
                ScissorStack.clear(null);
                overlayRendering = false;
            }
        }
    }

    public static void flushFrame() {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (initialized && minecraftClient != null && minecraftClient.player != null && minecraftClient.level != null) {
            Daamky.getInstance().saveAll();
            ShapeBlur.INSTANCE.update();
            ShapeBlur.INSTANCE.beginFrame();
        } else {
            ShapeBlur.INSTANCE.beginFrame();
        }
    }

    record DeferredTask(Runnable runnable, ScissorStack.Bounds scissorSnapshot, boolean shapeBlurTask) {
    }
}

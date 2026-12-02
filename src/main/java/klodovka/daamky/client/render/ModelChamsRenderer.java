package klodovka.daamky.client.render;

import com.mojang.renderpearl.api.GpuFormat;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.vertex.VertexFormatElement;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectSortedMaps;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Optional;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState.ShadowPiece;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import java.util.Map.Entry;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import klodovka.daamky.client.ClientInfo;
import klodovka.daamky.client.render.shader.BlurRectUniformStorage;
import klodovka.daamky.client.render.shader.BlurRectUniforms;
import klodovka.daamky.client.render.shader.ChamsUniformStorage;
import klodovka.daamky.client.render.shader.ChamsUniforms;
import klodovka.daamky.client.render.shader.FrameBufferPool;
import klodovka.daamky.client.render.shader.FullscreenPass;
import klodovka.daamky.client.render.shader.GlStateSnapshot;
import klodovka.daamky.client.render.shader.Pipelines;
import klodovka.daamky.client.render.shader.ScriptFxUniformStorage;
import klodovka.daamky.client.render.shader.ScriptFxUniforms;
import klodovka.daamky.client.render.shader.ScriptShader;
import klodovka.daamky.client.render.texture.ChamsNoiseTexture;
import klodovka.daamky.client.util.color.ColorUtil;

public enum ModelChamsRenderer {
    INSTANCE;

    private static final long START_TIME = System.nanoTime();
    static final Identifier WHITE_TEXTURE = Identifier.fromNamespaceAndPath(ClientInfo.MOD_ID, "textures/misc/white.png");
    private ModelChamsRenderer.RenderContext worldContext;
    private ModelChamsRenderer.RenderContext previewContext;
    private TextureTarget preSceneTarget;
    private TextureTarget previewScratch;
    private boolean preSceneRequested;
    private boolean preSceneCaptured;
    private final CameraRenderState cameraState = new CameraRenderState();
    private final List<ShadowPiece> savedFeatures = new ArrayList<>();

    public void render(PoseStack matrixStack, Camera camera, float f, List<ModelChamsRenderer.Request> requests) {
        boolean flag = false;
        boolean flag2 = false;
        boolean flag3 = false;
        int i = requests.size();

        for (int i2 = 0; i2 < i; i2++) {
            ModelChamsRenderer.Request request = (ModelChamsRenderer.Request)requests.get(i2);
            if (request.isVisible()) {
                flag = true;
                if (request.needsScene()) {
                    flag2 = true;
                    if (!request.renderModel()) {
                        flag3 = true;
                    }
                }
            }
        }

        if (flag) {
            Minecraft minecraftClient = Minecraft.getInstance();
            if (this.worldContext == null) {
                this.worldContext = new ModelChamsRenderer.RenderContext();
            }

            EntityRenderDispatcher entityRenderManager = minecraftClient.getEntityRenderDispatcher();
            Vec3 vec3d = camera.position();
            this.cameraState.orientation = camera.rotation();

            for (int i3 = 0; i3 < i; i3++) {
                ModelChamsRenderer.Request request2 = (ModelChamsRenderer.Request)requests.get(i3);
                if (request2.isVisible()) {
                    for (Entity entity : request2.entities()) {
                        EntityRenderer entityRenderer = entityRenderManager.getRenderer(entity);
                        if (entityRenderer != null) {
                            EntityRenderState entityRenderState = entityRenderer.createRenderState(entity, f);
                            this.savedFeatures.clear();
                            this.savedFeatures.addAll(entityRenderState.shadowPieces);
                            Component text = entityRenderState.nameTag;
                            List list = entityRenderState.leashStates;
                            int i4 = entityRenderState.outlineColor;
                            boolean flag4 = entityRenderState.displayFireAnimation;
                            entityRenderState.nameTag = null;
                            entityRenderState.outlineColor = 0;
                            entityRenderState.displayFireAnimation = false;
                            entityRenderState.leashStates = null;
                            entityRenderState.shadowPieces.clear();
                            Vec3 vec3d2 = ProjectionUtil.getInterpolatedPos(entity, f);
                            this.worldContext
                                .consumers
                                .pushTransform(i3)
                                .translation((float)(vec3d.x - vec3d2.x), (float)(vec3d.y - vec3d2.y), (float)(vec3d.z - vec3d2.z));
                            entityRenderManager.submit(entityRenderState, this.cameraState, vec3d2.x - vec3d.x, vec3d2.y - vec3d.y, vec3d2.z - vec3d.z, matrixStack, this.worldContext.consumers);
                            entityRenderState.shadowPieces.addAll(this.savedFeatures);
                            entityRenderState.nameTag = text;
                            entityRenderState.outlineColor = i4;
                            entityRenderState.displayFireAnimation = flag4;
                            entityRenderState.leashStates = list;
                        }
                    }
                }
            }

            this.savedFeatures.clear();
            RenderTarget framebuffer = minecraftClient.gameRenderer.mainRenderTarget();
            int i5 = Math.max(1, framebuffer.width);
            int i6 = Math.max(1, framebuffer.height);
            GpuTexture gpuTexture = null;
            GpuTextureView gpuTextureView = null;
            this.preSceneRequested = flag2;
            if (flag2) {
                boolean flag5 = flag3
                    && this.preSceneCaptured
                    && this.preSceneTarget != null
                    && this.preSceneTarget.width == i5
                    && this.preSceneTarget.height == i6;
                if (flag5) {
                    gpuTextureView = this.preSceneTarget.getColorTextureView();
                } else {
                    gpuTexture = framebuffer.getColorTexture();
                }
            }

            this.preSceneCaptured = false;
            this.worldContext.consumers.draw(framebuffer.getColorTextureView(), i5, i6, gpuTexture, null, gpuTextureView, requests);
        }
    }

    public void renderPreview(
        EntityRenderState entityRenderState, CameraRenderState cameraRenderState, PoseStack matrixStack, GpuTexture gpuTexture, GpuTextureView gpuTextureView, int i, int i2, float f, float f2
    ) {
        if (i >>> 24 != 0 && gpuTexture != null && gpuTextureView != null) {
            Minecraft minecraftClient = Minecraft.getInstance();
            if (this.previewContext == null) {
                this.previewContext = new ModelChamsRenderer.RenderContext();
            }

            List list = entityRenderState.leashStates;
            boolean flag = entityRenderState.displayFireAnimation;
            entityRenderState.displayFireAnimation = false;
            entityRenderState.leashStates = null;
            this.previewContext.consumers.pushTransform(0).set(matrixStack.last().pose()).invert();
            minecraftClient.getEntityRenderDispatcher().submit(entityRenderState, cameraRenderState, 0.0, 0.0, 0.0, matrixStack, this.previewContext.consumers);
            entityRenderState.displayFireAnimation = flag;
            entityRenderState.leashStates = list;
            int i3 = gpuTexture.getWidth(0);
            int i4 = gpuTexture.getHeight(0);
            if (GlStateSnapshot.isOpenGl()) {
                this.previewContext
                    .consumers
                    .draw(gpuTextureView, i3, i4, null, gpuTextureView, null, List.of(new ModelChamsRenderer.Request(List.of(), i, i2, f, f2)));
            } else {
                if (this.previewScratch == null) {
                    this.previewScratch = new TextureTarget("daamky_chams_preview_scratch", i3, i4, GpuFormat.RGBA8_UNORM, null);
                } else if (this.previewScratch.width != i3 || this.previewScratch.height != i4) {
                    this.previewScratch.resize(i3, i4);
                }

                RenderSystem.getDevice().createCommandEncoder().clearColorTexture(this.previewScratch.getColorTexture(), new Vector4f(0, 0, 0, 0));
                this.previewContext
                    .consumers
                    .draw(
                        this.previewScratch.getColorTextureView(),
                        i3,
                        i4,
                        null,
                        gpuTextureView,
                        null,
                        List.of(new ModelChamsRenderer.Request(List.of(), i, i2, f, f2))
                    );
                FullscreenPass.composite(
                    Pipelines.CHAMS_PREVIEW_BLIT,
                    gpuTextureView,
                    this.previewScratch.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST),
                    ColorUtil.WHITE
                );
            }
        }
    }

    public void capturePreScene() {
        if (this.preSceneRequested) {
            this.preSceneRequested = false;
            RenderTarget framebuffer = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            int i = Math.max(1, framebuffer.width);
            int i2 = Math.max(1, framebuffer.height);
            if (this.preSceneTarget == null) {
                this.preSceneTarget = new TextureTarget("daamky_chams_prescene", i, i2, GpuFormat.RGBA8_UNORM, null);
            } else if (this.preSceneTarget.width != i || this.preSceneTarget.height != i2) {
                this.preSceneTarget.resize(i, i2);
            }

            RenderSystem.getDevice()
                .createCommandEncoder()
                .copyTextureToTexture(framebuffer.getColorTexture(), this.preSceneTarget.getColorTexture(), 0, 0, 0, 0, 0, i, i2);
            this.preSceneCaptured = true;
        }
    }

    static float getTime() {
        return (float)(System.nanoTime() - START_TIME) / 1.0E9F;
    }

    static final class CapturingConsumers implements SubmitNodeCollector {
        private static final VertexConsumer NOOP_CONSUMER = new VertexConsumer() {
            @Override
            public VertexConsumer addVertex(float f, float f2, float f3) {
                return this;
            }

            @Override
            public VertexConsumer setColor(int i, int i2, int i3, int i4) {
                return this;
            }

            @Override
            public VertexConsumer setColor(int i5) {
                return this;
            }

            @Override
            public VertexConsumer setUv(float f4, float f5) {
                return this;
            }

            @Override
            public VertexConsumer setUv1(int i6, int i7) {
                return this;
            }

            @Override
            public VertexConsumer setUv2(int i8, int i9) {
                return this;
            }

            @Override
            public VertexConsumer setUv3(float f, float f2) {
                return this;
            }

            @Override
            public VertexConsumer setNormal(float f6, float f7, float f8) {
                return this;
            }

            @Override
            public VertexConsumer setLineWidth(float f9) {
                return this;
            }
        };
        private final Map<ModelChamsRenderer.CapturingConsumers.BatchKey, BufferBuilder> builders = new LinkedHashMap<>();
        private final List<ByteBufferBuilder> allocators = new ArrayList<>();
        private int allocatorCount = 0;
        private final List<Matrix4f> transforms = new ArrayList<>();
        private int transformCount = 0;
        private final IntArrayList transformRequests = new IntArrayList();
        private int currentTransform = -1;
        private final List<ModelChamsRenderer.CapturingConsumers.DrawCall> drawCalls = new ArrayList<>();
        private final Vector4f colorModulator = new Vector4f();
        private final Vector3f modelOffset = new Vector3f();
        private TextureTarget sceneTarget;
        private final List<TextureTarget> frostTargets = new ArrayList<>();
        private TextureTarget frostScratch;
        private ByteBuffer outlineBuffer;

        CapturingConsumers() {
        }

        @Override
        public OrderedSubmitNodeCollector order(int order) {
            return this;
        }

        @Override
        public void submitShadow(PoseStack poseStack, float radius, List<ShadowPiece> pieces) {
        }

        @Override
        public void submitNameTag(PoseStack poseStack, @Nullable Vec3 nameTagAttachment, int offset, Component name, boolean seeThrough, int lightCoords, CameraRenderState camera) {
        }

        @Override
        public void submitText(PoseStack poseStack, float x, float y, net.minecraft.util.FormattedCharSequence string, boolean dropShadow, net.minecraft.client.gui.Font.DisplayMode displayMode, int lightCoords, int color, int backgroundColor, int outlineColor) {
        }

        @Override
        public void submitTextBackground(PoseStack poseStack, float x0, float y0, float x1, float y1, int color, net.minecraft.client.gui.Font.DisplayMode displayMode, int lightCoords) {
        }

        @Override
        public void submitFlame(PoseStack poseStack, EntityRenderState renderState, org.joml.Quaternionf rotation) {
        }

        @Override
        public void submitLeash(PoseStack poseStack, EntityRenderState.LeashState leashState) {
        }

        @Override
        public <S> void submitModel(Model<? super S> model, S state, PoseStack poseStack, RenderType renderType, int lightCoords, int overlayCoords, int tintedColor, @Nullable UvMapping uvMapping, int outlineColor) {
            VertexConsumer buffer = this.getBuffer(renderType);
            if (uvMapping != null) {
                buffer = uvMapping.wrap(buffer);
            }
            model.setupAnim(state);
            model.renderToBuffer(poseStack, buffer, lightCoords, overlayCoords, tintedColor);
        }

        @Override
        public <S> void submitCrumblingOverlay(Model<? super S> model, S state, PoseStack poseStack, RenderType renderType, int lightCoords, int overlayCoords, int tintedColor, net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        }

        @Override
        public void submitMovingBlock(PoseStack poseStack, net.minecraft.client.renderer.block.MovingBlockRenderState movingBlockRenderState, int outlineColor) {
        }

        @Override
        public void submitBlockModel(PoseStack poseStack, RenderType renderType, List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> parts, int[] tintLayers, int lightCoords, int overlayCoords, int outlineColor) {
        }

        @Override
        public void submitBreakingBlockModel(PoseStack poseStack, List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> parts, int progress, boolean isBlockTranslucent) {
        }

        @Override
        public void submitShapeOutline(PoseStack poseStack, net.minecraft.world.phys.shapes.VoxelShape shape, RenderType renderType, int color, float width, boolean afterTerrain) {
        }

        @Override
        public void submitItem(PoseStack poseStack, net.minecraft.world.item.ItemDisplayContext displayContext, int lightCoords, int overlayCoords, int outlineColor, int[] tintLayers, net.minecraft.client.resources.model.geometry.ItemQuads quads, net.minecraft.client.renderer.item.ItemStackRenderState.FoilType foilType) {
        }

        @Override
        public void submitCustomGeometry(PoseStack poseStack, RenderType renderType, SubmitNodeCollector.CustomGeometryRenderer customGeometryRenderer) {
            VertexConsumer buffer = this.getBuffer(renderType);
            customGeometryRenderer.render(poseStack.last(), buffer);
        }

        @Override
        public void submitQuadParticleGroup(net.minecraft.client.renderer.state.level.QuadParticleRenderState particles) {
        }

        @Override
        public void submitGizmoPrimitives(net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives.Group group, CameraRenderState camera, boolean onTop) {
        }

        Matrix4f pushTransform(int i) {
            Matrix4f matrix4f;
            if (this.transformCount < this.transforms.size()) {
                matrix4f = this.transforms.get(this.transformCount);
            } else {
                matrix4f = new Matrix4f();
                this.transforms.add(matrix4f);
            }

            this.transformCount++;
            this.transformRequests.add(i);
            this.currentTransform = this.transformCount - 1;
            return matrix4f;
        }

        public VertexConsumer getBuffer(RenderType renderLayer) {
            if (this.currentTransform < 0) {
                return NOOP_CONSUMER;
            }

            if (!DefaultVertexFormat.ENTITY.equals(renderLayer.format())) {
                return NOOP_CONSUMER;
            }

            PreparedRenderType.Texture texture = null;

            for (PreparedRenderType.Texture texture2 : renderLayer.prepare().textures()) {
                if ("Sampler0".equals(texture2.name())) {
                    texture = texture2;
                    break;
                }
            }

            ModelChamsRenderer.CapturingConsumers.BatchKey batchKey = new ModelChamsRenderer.CapturingConsumers.BatchKey(
                texture != null ? texture : getWhiteSampler(), this.currentTransform
            );
            return this.builders.computeIfAbsent(batchKey, batchKey2 -> {
                ByteBufferBuilder bufferAllocator;
                if (this.allocatorCount < this.allocators.size()) {
                    bufferAllocator = this.allocators.get(this.allocatorCount);
                } else {
                    bufferAllocator = new ByteBufferBuilder(65536);
                    this.allocators.add(bufferAllocator);
                }

                this.allocatorCount++;
                return new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.ENTITY);
            });
        }

        private static PreparedRenderType.Texture getWhiteSampler() {
            AbstractTexture abstractTexture = Minecraft.getInstance().getTextureManager().getTexture(ModelChamsRenderer.WHITE_TEXTURE);
            return new PreparedRenderType.Texture("Sampler0", abstractTexture.getTextureView(), abstractTexture.getSampler());
        }

        void draw(GpuTextureView gpuTextureView, int i, int i2, GpuTexture gpuTexture, GpuTextureView gpuTextureView2, GpuTextureView gpuTextureView3, List<ModelChamsRenderer.Request> requests) {
            if (this.builders.isEmpty()) {
                this.reset();
            } else {
                if (this.sceneTarget == null) {
                    this.sceneTarget = new TextureTarget("daamky_chams_scene", i, i2, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
                } else if (this.sceneTarget.width != i || this.sceneTarget.height != i2) {
                    this.sceneTarget.resize(i, i2);
                }

                CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                commandEncoder.clearDepthTexture(this.sceneTarget.getDepthTexture(), 1.0);
                GpuTextureView gpuTextureView4 = gpuTextureView3;
                if (gpuTextureView3 == null && gpuTexture != null) {
                    commandEncoder.copyTextureToTexture(gpuTexture, this.sceneTarget.getColorTexture(), 0, 0, 0, 0, 0, i, i2);
                    gpuTextureView4 = this.sceneTarget.getColorTextureView();
                }

                float f = ModelChamsRenderer.getTime();
                int i3 = requests.size();
                GpuBufferSlice[] gpuBufferSlices = new GpuBufferSlice[i3];

                for (int i4 = 0; i4 < i3; i4++) {
                    ModelChamsRenderer.Request request = (ModelChamsRenderer.Request)requests.get(i4);
                    gpuBufferSlices[i4] = request.shader() != null
                        ? ScriptFxUniformStorage.write(request.fx())
                        : ChamsUniformStorage.write(new ChamsUniforms(f, request.speed(), request.scale(), request.style()));
                }

                Matrix4f matrix4f = RenderSystem.getModelViewMatrixCopy();
                int i5 = this.transformCount;
                GpuBufferSlice[] gpuBufferSlices2 = new GpuBufferSlice[i5];

                for (int i6 = 0; i6 < i5; i6++) {
                    int i7 = ((ModelChamsRenderer.Request)requests.get(this.transformRequests.getInt(i6))).tint();
                    this.colorModulator.set(ColorUtil.redf(i7), ColorUtil.greenf(i7), ColorUtil.bluef(i7), ColorUtil.alphaf(i7));
                    gpuBufferSlices2[i6] = RenderSystem.getDynamicUniforms().writeTransform(matrix4f, this.colorModulator, this.modelOffset, this.transforms.get(i6));
                }

                boolean flag = false;

                for (Entry entry : this.builders.entrySet()) {
                    MeshData builtBuffer = ((BufferBuilder)entry.getValue()).build();
                    if (builtBuffer != null) {
                        GpuBuffer gpuBuffer = null;
                        ModelChamsRenderer.Request request2 = (ModelChamsRenderer.Request)requests.get(
                            this.transformRequests.getInt(((ModelChamsRenderer.CapturingConsumers.BatchKey)entry.getKey()).entity())
                        );
                        if (request2.style() == 5) {
                            gpuBuffer = this.buildOutlineBuffer(builtBuffer);
                            flag = true;
                        }

                        GpuBuffer gpuBuffer2 = FrameBufferPool.createBuffer(() -> "daamky model chams vbo", builtBuffer.vertexBuffer());
                        this.drawCalls
                            .add(
                                new ModelChamsRenderer.CapturingConsumers.DrawCall(
                                    (ModelChamsRenderer.CapturingConsumers.BatchKey)entry.getKey(), builtBuffer, gpuBuffer2, gpuBuffer, builtBuffer.drawState().indexCount()
                                )
                            );
                    }
                }

                GpuTextureView gpuTextureView5 = this.sceneTarget.getDepthTextureView();
                GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);

                try (FullscreenPass.RenderStateGuard renderStateGuard = FullscreenPass.guardState()) {
                    if (gpuTextureView4 == null && gpuTextureView2 != null) {
                        FullscreenPass.blitWithUniformsUnflipped(
                            Pipelines.CLAMP_COPY,
                            this.sceneTarget,
                            gpuTextureView2,
                            gpuSampler,
                            BlurRectUniformStorage.write(new BlurRectUniforms(0.0F, 0.0F, 1.0F, 1.0F, 0.0F))
                        );
                        gpuTextureView4 = this.sceneTarget.getColorTextureView();
                    }

                    if (gpuTextureView4 == null) {
                        gpuTextureView4 = this.sceneTarget.getColorTextureView();
                    }

                    GpuTextureView[] gpuTextureViews = new GpuTextureView[i3];
                    boolean[] booleans = new boolean[i3];
                    int i8 = this.drawCalls.size();

                    for (int i9 = 0; i9 < i8; i9++) {
                        booleans[this.transformRequests.getInt(this.drawCalls.get(i9).key().entity())] = true;
                    }

                    int i10 = 0;

                    for (int i11 = 0; i11 < i3; i11++) {
                        if (booleans[i11]) {
                            gpuTextureViews[i11] = ((ModelChamsRenderer.Request)requests.get(i11)).style() == 2
                                ? this.blurFrost(gpuTextureView4, i, i2, ((ModelChamsRenderer.Request)requests.get(i11)).scale(), gpuSampler, i10++)
                                : gpuTextureView4;
                        }
                    }

                    this.renderChamsPass(Pipelines.ENTITY_CHAMS_DEPTH, gpuTextureView, gpuTextureView5, gpuTextureView4, gpuSampler, false, shapeIndexBuffer, requests, gpuBufferSlices, gpuTextureViews, gpuBufferSlices2);
                    this.renderChamsPass(Pipelines.ENTITY_CHAMS, gpuTextureView, gpuTextureView5, gpuTextureView4, gpuSampler, true, shapeIndexBuffer, requests, gpuBufferSlices, gpuTextureViews, gpuBufferSlices2);
                    if (flag) {
                        this.renderOutlinePass(gpuTextureView, gpuTextureView5, shapeIndexBuffer, gpuBufferSlices, gpuBufferSlices2);
                    }
                } finally {
                    int i12 = this.drawCalls.size();

                    for (int i13 = 0; i13 < i12; i13++) {
                        this.drawCalls.get(i13).built().close();
                    }

                    this.reset();
                }
            }
        }

        private void reset() {
            this.drawCalls.clear();
            this.builders.clear();
            this.allocatorCount = 0;
            this.transformCount = 0;
            this.transformRequests.clear();
            this.currentTransform = -1;
        }

        private GpuTextureView blurFrost(GpuTextureView gpuTextureView, int i, int i2, float f, GpuSampler gpuSampler, int i3) {
            int i4 = Math.max(1, i / 4);
            int i5 = Math.max(1, i2 / 4);

            while (this.frostTargets.size() <= i3) {
                this.frostTargets.add(null);
            }

            TextureTarget simpleFramebuffer = ensureTarget(this.frostTargets.get(i3), "daamky_chams_frost_" + i3, i4, i5);
            this.frostTargets.set(i3, simpleFramebuffer);
            this.frostScratch = ensureTarget(this.frostScratch, "daamky_chams_frost_scratch", i4, i5);
            float f2 = 2.0F * f;
            GpuTextureView gpuTextureView2 = gpuTextureView;

            for (int i6 = 0; i6 < 2; i6++) {
                FullscreenPass.blitUnflipped(Pipelines.BLUR_DOWN, this.frostScratch, gpuTextureView2, gpuSampler, i6 == 0 ? f2 : f2 / 4.0F);
                FullscreenPass.blitUnflipped(Pipelines.BLUR_UP, simpleFramebuffer, this.frostScratch.getColorTextureView(), gpuSampler, f2 / 4.0F);
                gpuTextureView2 = simpleFramebuffer.getColorTextureView();
            }

            return simpleFramebuffer.getColorTextureView();
        }

        private static TextureTarget ensureTarget(TextureTarget simpleFramebuffer, String string, int i, int i2) {
            if (simpleFramebuffer == null) {
                return new TextureTarget(string, i, i2, GpuFormat.RGBA8_UNORM, null);
            }

            if (simpleFramebuffer.width != i || simpleFramebuffer.height != i2) {
                simpleFramebuffer.resize(i, i2);
            }

            return simpleFramebuffer;
        }

        private void renderOutlinePass(GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, AutoStorageIndexBuffer shapeIndexBuffer, GpuBufferSlice[] gpuBufferSlices, GpuBufferSlice[] gpuBufferSlices2) {
            int i = this.drawCalls.size();
            int i2 = 0;

            for (int i3 = 0; i3 < i; i3++) {
                ModelChamsRenderer.CapturingConsumers.DrawCall drawCall = this.drawCalls.get(i3);
                if (drawCall.outlineVbo() != null) {
                    i2 = Math.max(i2, drawCall.indexCount());
                }
            }

            GpuBuffer gpuBuffer = shapeIndexBuffer.getBuffer(i2);

            try (RenderPass renderPass = RenderSystem.getDevice()
                    .createCommandEncoder()
                    .createRenderPass(() -> "daamky model chams outline", gpuTextureView, Optional.empty(), gpuTextureView2, OptionalDouble.empty())) {
                renderPass.setPipeline(RenderSystem.getCompiledPipeline(Pipelines.ENTITY_CHAMS_OUTLINE));
                RenderSystem.bindDefaultUniforms(renderPass);
                renderPass.setIndexBuffer(gpuBuffer, shapeIndexBuffer.type());
                int i4 = -1;

                for (int i5 = 0; i5 < i; i5++) {
                    ModelChamsRenderer.CapturingConsumers.DrawCall drawCall2 = this.drawCalls.get(i5);
                    if (drawCall2.outlineVbo() != null) {
                        int i6 = this.transformRequests.getInt(drawCall2.key().entity());
                        if (i6 != i4) {
                            renderPass.setUniform("SadnesChams", gpuBufferSlices[i6]);
                            i4 = i6;
                        }

                        renderPass.setUniform("DynamicTransforms", gpuBufferSlices2[drawCall2.key().entity()]);
                        renderPass.setUniform("Sampler0", drawCall2.key().texture().textureView(), drawCall2.key().texture().sampler());
                        renderPass.setVertexBuffer(0, drawCall2.outlineVbo().slice());
                        renderPass.drawIndexed(drawCall2.indexCount(), 1, 0, 0, 0);
                    }
                }
            }
        }

        private GpuBuffer buildOutlineBuffer(MeshData builtBuffer) {
            ByteBuffer byteBuffer = builtBuffer.vertexBuffer().duplicate().order(ByteOrder.nativeOrder());
            byteBuffer.rewind();
            int i = byteBuffer.remaining();
            if (this.outlineBuffer == null || this.outlineBuffer.capacity() < i) {
                this.outlineBuffer = ByteBuffer.allocateDirect(Integer.highestOneBit(Math.max(i - 1, 1)) * 2).order(ByteOrder.nativeOrder());
            }

            this.outlineBuffer.clear();
            this.outlineBuffer.put(byteBuffer);
            this.outlineBuffer.flip();
            int i2 = DefaultVertexFormat.ENTITY.getVertexSize();
            int i3 = DefaultVertexFormat.ENTITY.getElement(DefaultVertexFormat.UV2_SEMANTIC_NAME).offset();

            for (int i4 = 0; i4 + i2 * 4 <= i; i4 += i2 * 4) {
                for (int i5 = 0; i5 < 4; i5++) {
                    int i6 = i4 + i5 * i2 + i3;
                    this.outlineBuffer.putShort(i6, (short)(i5 != 1 && i5 != 2 ? 0 : 1));
                    this.outlineBuffer.putShort(i6 + 2, (short)(i5 >= 2 ? 1 : 0));
                }
            }

            return FrameBufferPool.createBuffer(() -> "daamky chams outline vbo", this.outlineBuffer);
        }

        private void renderChamsPass(
            RenderPipeline renderPipeline,
            GpuTextureView gpuTextureView,
            GpuTextureView gpuTextureView2,
            GpuTextureView gpuTextureView3,
            GpuSampler gpuSampler,
            boolean flag,
            AutoStorageIndexBuffer shapeIndexBuffer,
            List<ModelChamsRenderer.Request> requests,
            GpuBufferSlice[] gpuBufferSlices,
            GpuTextureView[] gpuTextureViews,
            GpuBufferSlice[] gpuBufferSlices2
        ) {
            int i = this.drawCalls.size();
            int i2 = 0;

            for (int i3 = 0; i3 < i; i3++) {
                i2 = Math.max(i2, this.drawCalls.get(i3).indexCount());
            }

            GpuBuffer gpuBuffer = shapeIndexBuffer.getBuffer(i2);

            try (RenderPass renderPass = RenderSystem.getDevice()
                    .createCommandEncoder()
                    .createRenderPass(() -> "daamky model chams", gpuTextureView, Optional.empty(), gpuTextureView2, OptionalDouble.empty())) {
                renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                RenderSystem.bindDefaultUniforms(renderPass);
                renderPass.setIndexBuffer(gpuBuffer, shapeIndexBuffer.type());
                if (flag) {
                    renderPass.setUniform("Sampler1", gpuTextureView3, gpuSampler);
                    GpuTextureView gpuTextureView4 = ChamsNoiseTexture.getTexture();
                    renderPass.setUniform("Sampler3", gpuTextureView4 != null ? gpuTextureView4 : gpuTextureView3, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
                }

                int i4 = -1;

                for (int i5 = 0; i5 < i; i5++) {
                    ModelChamsRenderer.CapturingConsumers.DrawCall drawCall = this.drawCalls.get(i5);
                    int i6 = this.transformRequests.getInt(drawCall.key().entity());
                    if (flag && i6 != i4) {
                        ScriptShader scriptShader = ((ModelChamsRenderer.Request)requests.get(i6)).shader();
                        renderPass.setPipeline(RenderSystem.getCompiledPipeline(scriptShader != null ? scriptShader.pipeline() : renderPipeline));
                        renderPass.setUniform(scriptShader != null ? "SadnesScriptFx" : "SadnesChams", gpuBufferSlices[i6]);
                        renderPass.setUniform("Sampler2", gpuTextureViews[i6], gpuSampler);
                        i4 = i6;
                    }

                    renderPass.setUniform("DynamicTransforms", gpuBufferSlices2[drawCall.key().entity()]);
                    renderPass.setUniform("Sampler0", drawCall.key().texture().textureView(), drawCall.key().texture().sampler());
                    renderPass.setVertexBuffer(0, drawCall.vbo().slice());
                    renderPass.drawIndexed(drawCall.indexCount(), 1, 0, 0, 0);
                }
            }
        }

        record BatchKey(PreparedRenderType.Texture texture, int entity) {
        }

        record DrawCall(ModelChamsRenderer.CapturingConsumers.BatchKey key, MeshData built, GpuBuffer vbo, GpuBuffer outlineVbo, int indexCount) {
        }
    }

    static final class RenderContext {
        final ModelChamsRenderer.CapturingConsumers consumers = new ModelChamsRenderer.CapturingConsumers();

        RenderContext() {
        }
    }

    public record Request(List<Entity> entities, int tint, int style, float speed, float scale, boolean renderModel, ScriptShader shader, ScriptFxUniforms fx) {
        public Request(List<Entity> entities2, int i, int i2, float f, float f2, boolean flag) {
            this(entities2, i, i2, f, f2, flag, null, null);
        }

        public Request(List<Entity> entities2, int i, int i2, float f, float f2) {
            this(entities2, i, i2, f, f2, false);
        }

        public static ModelChamsRenderer.Request script(List<Entity> entities2, int i, boolean flag, ScriptShader scriptShader, ScriptFxUniforms scriptFxUniforms) {
            return new ModelChamsRenderer.Request(entities2, i, 0, 0.0F, 1.0F, flag, scriptShader, scriptFxUniforms);
        }

        boolean needsScene() {
            return this.shader != null
                ? this.shader.needsScene()
                : this.style == 1 || this.style == 2 || this.style == 4 || this.style == 5 || this.tint >>> 24 < 255;
        }

        boolean isVisible() {
            return !this.entities.isEmpty() && (this.shader != null || this.tint >>> 24 != 0);
        }
    }
}

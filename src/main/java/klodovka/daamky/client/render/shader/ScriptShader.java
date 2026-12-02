package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;

public record ScriptShader(RenderPipeline pipeline, boolean needsScene) {
}

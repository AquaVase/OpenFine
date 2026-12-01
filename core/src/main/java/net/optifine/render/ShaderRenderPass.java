package net.optifine.render;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.Map;

/** Keeps shader-pack bindings alongside RenderPearl's compiled, indexed bindings. */
public interface ShaderRenderPass {
    void setShaderPipeline(RenderPipeline pipeline, Map<String, Integer> uniformIndices);

    void setShaderUniform(String name, Object value);

    void drawMultiTexture(RenderPass.Draw<?> draw);

    void drawRegion(RegionRenderData region);
}

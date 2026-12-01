package net.optifine.util;

import net.optifine.shaders.backend.ShaderRenderState;
import net.optifine.render.GlBlendState;
import net.optifine.render.GlCullState;
import net.optifine.render.GlDepthState;

public class GlUtils {
    private static GlBlendState blendState = new GlBlendState();
    private static GlDepthState depthState = new GlDepthState();
    private static GlCullState cullState = new GlCullState();

    public static GlBlendState getBlendState() {
        ShaderRenderState.getBlendState(blendState);
        return blendState;
    }

    public static GlDepthState getDepthState() {
        ShaderRenderState.getDepthState(depthState);
        return depthState;
    }

    public static GlCullState getCullState() {
        ShaderRenderState.getCullState(cullState);
        return cullState;
    }
}

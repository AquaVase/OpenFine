package net.optifine.shaders.backend;

import net.optifine.shaders.DrawBuffers;
import net.optifine.util.DynamicDimension;

public record ShaderFramebufferConfig(
        String name,
        int width,
        int height,
        int colorCount,
        int depthCount,
        int maxDrawBuffers,
        boolean[] depthFilterNearest,
        boolean[] depthFilterHardware,
        boolean[] colorFilterNearest,
        DynamicDimension[] colorBufferSizes,
        int[] buffersFormat,
        int[] colorTextureUnits,
        int[] depthTextureUnits,
        int[] colorImageUnits,
        boolean separateDepthTarget,
        DrawBuffers drawBuffers) {}

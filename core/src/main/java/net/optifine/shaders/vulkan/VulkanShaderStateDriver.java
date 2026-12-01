package net.optifine.shaders.vulkan;

import net.optifine.shaders.backend.ShaderStateDriver;

/**
 * Native Vulkan state is applied when a scene/composite pipeline is selected. No GL context is
 * used.
 */
final class VulkanShaderStateDriver implements ShaderStateDriver {
    @Override
    public void enable(int capability, boolean enabled) {}

    @Override
    public void blendEnabled(int attachment, boolean enabled) {}

    @Override
    public void blendFactors(int attachment, int s, int d, int sa, int da) {}

    @Override
    public void blendEquation(int attachment, int color, int alpha) {}

    @Override
    public void colorMask(int attachment, int mask) {}

    @Override
    public void depthFunction(int function) {}

    @Override
    public void depthMask(boolean enabled) {}

    @Override
    public void scissor(int x, int y, int width, int height) {}
}

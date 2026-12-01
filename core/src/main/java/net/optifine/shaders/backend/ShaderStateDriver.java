package net.optifine.shaders.backend;

/**
 * Native effects of the shared legacy render state. Vulkan consumes state in pipeline construction.
 */
public interface ShaderStateDriver {
    void enable(int capability, boolean enabled);

    void blendEnabled(int attachment, boolean enabled);

    void blendFactors(
            int attachment, int source, int destination, int sourceAlpha, int destinationAlpha);

    void blendEquation(int attachment, int color, int alpha);

    void colorMask(int attachment, int mask);

    void depthFunction(int function);

    void depthMask(boolean enabled);

    void scissor(int x, int y, int width, int height);
}

package net.optifine.shaders;

import net.optifine.shaders.backend.ShaderBackends;

public class GlState {
    private static IShadersFramebuffer activeFramebuffer;

    public static void bindFramebuffer(IShadersFramebuffer framebufferIn) {
        activeFramebuffer = framebufferIn;
        ShaderBackends.get().bindFramebuffer(framebufferIn);
    }

    public static void unbindFramebuffer() {
        activeFramebuffer = null;
        ShaderBackends.get().bindFramebuffer(null);
    }

    public static IShadersFramebuffer getFramebuffer() {
        return activeFramebuffer;
    }

    public static void setDrawBuffers(DrawBuffers drawBuffers) {
        activeFramebuffer.setDrawBuffers(drawBuffers);
    }

    public static DrawBuffers getDrawBuffers() {
        return activeFramebuffer.getDrawBuffers();
    }
}

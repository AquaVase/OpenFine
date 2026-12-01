package net.optifine.shaders.opengl;

import net.optifine.shaders.backend.ShaderStateDriver;

import org.lwjgl.opengl.ARBDrawBuffersBlend;
import org.lwjgl.opengl.GL33C;

final class OpenGlShaderStateDriver implements ShaderStateDriver {
    @Override
    public void enable(int capability, boolean enabled) {
        if (enabled) GL33C.glEnable(capability);
        else GL33C.glDisable(capability);
    }

    @Override
    public void blendEnabled(int attachment, boolean enabled) {
        if (attachment < 0) this.enable(3042, enabled);
        else if (enabled) GL33C.glEnablei(3042, attachment);
        else GL33C.glDisablei(3042, attachment);
    }

    @Override
    public void blendFactors(int attachment, int s, int d, int sa, int da) {
        if (attachment < 0) GL33C.glBlendFuncSeparate(s, d, sa, da);
        else ARBDrawBuffersBlend.glBlendFuncSeparateiARB(attachment, s, d, sa, da);
    }

    @Override
    public void blendEquation(int attachment, int color, int alpha) {
        if (attachment < 0) GL33C.glBlendEquationSeparate(color, alpha);
        else ARBDrawBuffersBlend.glBlendEquationSeparateiARB(attachment, color, alpha);
    }

    @Override
    public void colorMask(int i, int mask) {
        GL33C.glColorMaski(i, (mask & 1) != 0, (mask & 2) != 0, (mask & 4) != 0, (mask & 8) != 0);
    }

    @Override
    public void depthFunction(int function) {
        GL33C.glDepthFunc(function);
    }

    @Override
    public void depthMask(boolean enabled) {
        GL33C.glDepthMask(enabled);
    }

    @Override
    public void scissor(int x, int y, int width, int height) {
        GL33C.glScissor(x, y, width, height);
    }
}

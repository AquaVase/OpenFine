package net.optifine.shaders.opengl;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.opengl.OptiFineGlStateManager;
import com.mojang.renderpearl.backend.opengl.GlTextureView;
import java.nio.IntBuffer;
import java.util.Arrays;
import net.optifine.shaders.*;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL30;

/** Borrows color views from the owning shader framebuffer and owns only its depth attachment. */
public final class FixedFramebuffer implements IShadersFramebuffer {
    private final String name;
    private final int width, height;
    private final GpuTextureView[] colors;
    private final int[] colorAttachments;
    private final boolean depthFilterNearest, depthFilterHardware;
    private int glFramebuffer;
    private OpenGlFramebuffer.Texture depth;
    private IntBuffer glDrawBuffers;

    public FixedFramebuffer(String name, int width, int height, GpuTextureView[] colors, int[] colorAttachments,
            boolean depthFilterNearest, boolean depthFilterHardware) {
        this.name = name; this.width = width; this.height = height;
        this.colors = colors.clone(); this.colorAttachments = colorAttachments.clone();
        this.depthFilterNearest = depthFilterNearest; this.depthFilterHardware = depthFilterHardware;
    }

    public void setup() {
        this.delete();
        try {
            this.depth = OpenGlFramebuffer.createTexture(RenderSystem.getDevice(), this.name + " depth", GpuFormat.D32_FLOAT, this.width, this.height, false);
            OptiFineGlStateManager._bindTexture(((GlTextureView) this.depth.sampled()).glId());
            GL30.glTexParameteri(3553, 10242, 33071);
            GL30.glTexParameteri(3553, 10243, 33071);
            int filter = this.depthFilterNearest ? 9728 : 9729;
            GL30.glTexParameteri(3553, 10241, filter); GL30.glTexParameteri(3553, 10240, filter);
            GL30.glTexParameteri(3553, 34892, this.depthFilterHardware ? 34894 : 0);
            this.glFramebuffer = GL30.glGenFramebuffers();
            RenderSystem.getGlDevice().debugLabels().applyLabelFramebuffer(this.glFramebuffer, this.name);
            this.bindFramebuffer();
            GL30.glDrawBuffers(0); GL30.glReadBuffer(0);
            GL30.glFramebufferTexture2D(36160, 36096, 3553, ((GlTextureView) this.depth.attachment()).glId(), 0);
            this.glDrawBuffers = BufferUtils.createIntBuffer(this.colorAttachments.length);
            for (int i = 0; i < this.colors.length; i++) {
                var view = this.colors[i];
                if (view != null) GL30.glFramebufferTexture2D(36160, this.colorAttachments[i], 3553,
                        ((GlTextureView) view).glId(), view.baseMipLevel());
                this.glDrawBuffers.put(i, this.colorAttachments[i]);
            }
            if (this.colors.length != 0) GL30.glDrawBuffers(this.glDrawBuffers);
            OptiFineGlStateManager._bindTexture(0);
            int status = GL30.glCheckFramebufferStatus(36160);
            if (status != 36053) throw new IllegalStateException("Error creating fixed framebuffer " + this.name + ": " + status);
            SMCLog.info("Framebuffer created: " + this.name);
        } catch (RuntimeException | Error e) { this.delete(); throw e; }
    }

    public OpenGlFramebuffer.Texture depth() { return this.depth; }
    public void bindFramebuffer() { GlState.bindFramebuffer(this); }
    public boolean exists() { return this.glFramebuffer != 0; }
    public int getGlFramebuffer() { return this.glFramebuffer; }

    public void delete() {
        if (this.glFramebuffer != 0) { OptiFineGlStateManager._glDeleteFramebuffers(this.glFramebuffer); this.glFramebuffer = 0; }
        if (this.depth != null) { this.depth.close(); this.depth = null; }
        this.glDrawBuffers = null;
        // Color views remain owned by OpenGlFramebuffer.
    }

    @Override public DrawBuffers getDrawBuffers() { throw new UnsupportedOperationException("Fixed attachment mapping"); }
    @Override public void setDrawBuffers(DrawBuffers buffers) { throw new UnsupportedOperationException("Fixed attachment mapping"); }
    @Override public String toString() { return this.name + ", colors: " + Arrays.toString(this.colors); }
}

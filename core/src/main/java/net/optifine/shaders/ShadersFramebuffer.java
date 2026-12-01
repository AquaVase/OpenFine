package net.optifine.shaders;

import net.optifine.shaders.backend.*;
import net.optifine.util.DynamicDimension;

import org.joml.Vector4f;

/**
 * Common framebuffer description. Native resources are owned exclusively by its selected backend.
 */
public final class ShadersFramebuffer implements IShadersFramebuffer {
    private final ShaderFramebufferBackend backend;

    public ShadersFramebuffer(
            String name,
            int width,
            int height,
            int usedColorBuffers,
            int usedDepthBuffers,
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
            DrawBuffers drawBuffers) {
        this.backend =
                ShaderBackends.get()
                        .createFramebuffer(
                                this,
                                new ShaderFramebufferConfig(
                                        name,
                                        width,
                                        height,
                                        usedColorBuffers,
                                        usedDepthBuffers,
                                        maxDrawBuffers,
                                        depthFilterNearest,
                                        depthFilterHardware,
                                        colorFilterNearest,
                                        colorBufferSizes,
                                        buffersFormat,
                                        colorTextureUnits,
                                        depthTextureUnits,
                                        colorImageUnits,
                                        separateDepthTarget,
                                        drawBuffers));
    }

    public <T extends ShaderFramebufferBackend> T backend(Class<T> type) {
        return type.cast(this.backend);
    }

    public void bindFramebuffer() {
        GlState.bindFramebuffer(this);
    }

    public static void invalidateAttachments(int framebuffer) {
        ShaderBackends.get().invalidateAttachments(framebuffer);
    }

    public void invalidateAttachments() {
        this.backend.invalidateAttachmentCache();
    }

    public void setup() {
        this.backend.setup();
    }

    public void delete() {
        this.backend.delete();
    }

    public String getName() {
        return this.backend.getName();
    }

    public int getWidth() {
        return this.backend.getWidth();
    }

    public int getHeight() {
        return this.backend.getHeight();
    }





    public int getColorCount() {
        return this.backend.getColorCount();
    }

    public boolean exists() {
        return this.backend.exists();
    }

    public void setColorTextures(boolean main) {
        this.backend.setColorTextures(main);
    }

    public void setDepthTexture() {
        this.backend.setDepthTexture();
    }

    public void unbindDepthTexture() {
        this.backend.unbindDepthTexture();
    }



    public void flipDepthTextures(int index, int index2) {
        this.backend.flipDepthTextures(index, index2);
    }

    public void flipDepthTarget() {
        this.backend.flipDepthTarget();
    }

    public boolean isSeparateDepthTarget() {
        return this.backend.isSeparateDepthTarget();
    }

    public void setColorBuffersFiltering(int minFilter, int magFilter) {
        this.backend.setColorBuffersFiltering(minFilter, magFilter);
    }



    public boolean isColorBufferIndex(int index) {
        return this.backend.isColorBufferIndex(index);
    }

    public boolean isColorExtendedIndex(int index) {
        return this.backend.isColorExtendedIndex(index);
    }

    public boolean isDrawBufferIndex(int index) {
        return this.backend.isDrawBufferIndex(index);
    }

    public void setDrawBuffers(DrawBuffers drawBuffersIn) {
        this.backend.setDrawBuffers(drawBuffersIn);
    }

    public void setDrawBuffers() {
        this.backend.setDrawBuffers();
    }

    public DrawBuffers getDrawBuffers() {
        return this.backend.getDrawBuffers();
    }

    public void bindDepthTextures(int[] depthTextureImageUnits) {
        this.backend.bindDepthTextures(depthTextureImageUnits);
    }

    public void bindColorTextures(int startColorBuffer) {
        this.backend.bindColorTextures(startColorBuffer);
    }

    public void bindColorImages(boolean main) {
        this.backend.bindColorImages(main);
    }

    public void bindColorImage(int index, boolean main) {
        this.backend.bindColorImage(index, main);
    }

    public void copyDepthTexture(int unit, int width, int height) {
        this.backend.copyDepthTexture(unit, width, height);
    }

    public void generateDepthMipmaps(boolean[] depthMipmapEnabled) {
        this.backend.generateDepthMipmaps(depthMipmapEnabled);
    }

    public void generateColorMipmaps(boolean main, boolean[] colorMipmapEnabled) {
        this.backend.generateColorMipmaps(main, colorMipmapEnabled);
    }

    public void genCompositeMipmap(int compositeMipmapSetting) {
        this.backend.genCompositeMipmap(compositeMipmapSetting);
    }

    public void flipColorTextures(boolean[] toggleColorTextures) {
        this.backend.flipColorTextures(toggleColorTextures);
    }

    public void flipColorTexture(int index) {
        this.backend.flipColorTexture(index);
    }

    public void clearColorBuffers(boolean[] buffersClear, Vector4f[] clearColors) {
        this.backend.clearColorBuffers(buffersClear, clearColors);
    }

    public void clearDepthBuffer(Vector4f col) {
        this.backend.clearDepthBuffer(col);
    }

    @Override
    public String toString() {
        return this.backend.toString();
    }
}

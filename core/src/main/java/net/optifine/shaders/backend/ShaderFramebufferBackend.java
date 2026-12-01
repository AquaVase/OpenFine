package net.optifine.shaders.backend;

import net.optifine.shaders.*;

import org.joml.Vector4f;

public interface ShaderFramebufferBackend {
    default void invalidateAttachmentCache() {}

    void setup();

    void delete();

    String getName();

    int getWidth();

    int getHeight();





    int getColorCount();

    boolean exists();

    void setColorTextures(boolean main);

    void setDepthTexture();

    void unbindDepthTexture();



    void flipDepthTextures(int index, int index2);

    void flipDepthTarget();

    boolean isSeparateDepthTarget();

    void setColorBuffersFiltering(int minFilter, int magFilter);



    boolean isColorBufferIndex(int index);

    boolean isColorExtendedIndex(int index);

    boolean isDrawBufferIndex(int index);

    void setDrawBuffers(DrawBuffers drawBuffersIn);

    void setDrawBuffers();

    DrawBuffers getDrawBuffers();

    void bindDepthTextures(int[] depthTextureImageUnits);

    void bindColorTextures(int startColorBuffer);

    void bindColorImages(boolean main);

    void bindColorImage(int index, boolean main);

    void copyDepthTexture(int unit, int width, int height);

    void generateDepthMipmaps(boolean[] depthMipmapEnabled);

    void generateColorMipmaps(boolean main, boolean[] colorMipmapEnabled);

    void genCompositeMipmap(int compositeMipmapSetting);

    void flipColorTextures(boolean[] toggleColorTextures);

    void flipColorTexture(int index);

    void clearColorBuffers(boolean[] buffersClear, Vector4f[] clearColors);

    void clearDepthBuffer(Vector4f col);
}

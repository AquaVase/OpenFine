package net.optifine.shaders.backend;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.optifine.shaders.*;
import net.optifine.texture.InternalFormat;
import net.optifine.texture.PixelFormat;
import net.optifine.texture.PixelType;
import net.optifine.texture.TextureType;

import java.nio.ByteBuffer;

public interface ShaderTextureBackend {
    void restoreAtlasTexture(GpuTexture texture);

    boolean isTextureBound(GpuTexture texture);

    void configureSpriteTexture(boolean blend, boolean mipmaps);

    void downloadFramebufferImage(NativeImage image);

    void uploadNativeImage(
            NativeImage image,
            int level,
            int x,
            int y,
            int skipPixels,
            int skipRows,
            int width,
            int height);

    void setMinMagFilters(boolean linear, boolean mipmap);

    void setClamp(boolean clamp);

    void pixelAlignment(boolean unpack, int components);

    default boolean uploadAnimation(
            net.minecraft.resources.Identifier location,
            int x,
            int y,
            int width,
            int height,
            ByteBuffer data) {
        var texture = net.optifine.util.TextureUtils.getTexture(location);
        if (texture == null || texture.getTexture().isClosed()) return false;
        ShaderTextureUploads.uploadAnimation(texture.getTexture(), x, y, width, height, data);
        return true;
    }

    void allocateMipmapTextures(int width, int height, String name);

    void applyAnisotropicLevel();

    void bindTexture(int glTexId);

    void saveGlTexture(String name, int textureId, int mipmapLevels, int width, int height);

    int getGLMaximumTextureSize();

    void resetDataUnpacking();

    int generateTextureId();

    void releaseTextureId(int textureId);

    void prepareImage(
            NativeImage.Format pixelFormat, int textureId, int mipmapLevel, int width, int height);

    ShaderTextureResource createRawTexture(
            TextureType type,
            InternalFormat internalFormat,
            int width,
            int height,
            int depth,
            PixelFormat pixelFormat,
            PixelType pixelType,
            ByteBuffer data,
            boolean blur,
            boolean clamp);

    default ShaderTextureResource createNoiseTexture(int width, int height, byte[] image) {
        return GpuShaderTexture.noise(this, width, height, image);
    }

    void bindTextureView(int unit, GpuTextureView view, GpuSampler sampler);

    void bindTextureUnit(int unit, GpuTexture texture, GpuSampler sampler);

    void releaseCustomTexture(net.minecraft.client.renderer.texture.AbstractTexture texture);

    int legacyId(GpuTexture texture);

    void deleteTextures(GpuTexture atex, int texid);

    void bindNSTextures(
            int normTex, int specTex, boolean normalBlend, boolean specularBlend, boolean mipmaps);

    void bindNSTextures(MultiTexID multiTex);

    void bindTextures(int baseTex, int normTex, int specTex);

    void bindTextures(
            MultiTexID multiTex, boolean normalBlend, boolean specularBlend, boolean mipmaps);

    void bindTexture(GpuTexture texture);

    void bindTexture(AbstractTexture texture);

    default void initTextureNS(MultiTexID multiTex, int width, int height) {
        ShaderTextureUploads.initializeMaterial(multiTex, width, height);
    }

    void updateDynTexSubImage1(int[] src, int width, int height, int posX, int posY, int page);

    void allocateTextureMapNS(int mipmapLevels, int width, int height, TextureAtlas tex);

    void uploadTexSub1(int[][] src, int width, int height, int posX, int posY, int page);

    void updateSubTex1(int[] src, int width, int height, int posX, int posY);

    void updateSubImage(
            MultiTexID multiTex,
            int[] src,
            int width,
            int height,
            int posX,
            int posY,
            boolean linear,
            boolean clamp);

    void loadSimpleTextureNS(
            int textureID,
            NativeImage nativeImage,
            boolean blur,
            boolean clamp,
            ResourceManager resourceManager,
            Identifier location,
            MultiTexID multiTex);

    void updateTextureMinMagFilter();

    default void copyTexture(int targetIndex, int width, int height) {
        if (!(GlState.getFramebuffer() instanceof ShadersFramebuffer framebuffer))
            throw new IllegalStateException("Depth copy requires an active shader framebuffer");
        framebuffer.copyDepthTexture(targetIndex, width, height);
    }
}

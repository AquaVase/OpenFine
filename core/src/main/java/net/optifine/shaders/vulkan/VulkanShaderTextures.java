package net.optifine.shaders.vulkan;

import static net.optifine.shaders.ShadersTex.*;
import static net.optifine.util.TextureUtils.*;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuSampler;

import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.optifine.shaders.*;
import net.optifine.shaders.backend.*;
import net.optifine.util.TextureUtils;

import java.nio.ByteBuffer;

public final class VulkanShaderTextures implements ShaderTextureBackend {
    @Override
    public void restoreAtlasTexture(GpuTexture texture) {}

    @Override
    public boolean isTextureBound(GpuTexture texture) {
        return true;
    }

    @Override
    public void configureSpriteTexture(boolean blend, boolean mipmaps) {}

    @Override
    public void downloadFramebufferImage(NativeImage image) {
        throw new UnsupportedOperationException(
                "Framebuffer reads require an explicit GPU texture");
    }

    @Override
    public void uploadNativeImage(
            NativeImage image,
            int level,
            int x,
            int y,
            int skipPixels,
            int skipRows,
            int width,
            int height) {
        throw new UnsupportedOperationException(
                "Image transfer requires an explicit GPU texture destination");
    }

    @Override
    public void setMinMagFilters(boolean linear, boolean mipmap) {}

    @Override
    public void setClamp(boolean clamp) {}

    @Override
    public void pixelAlignment(boolean unpack, int components) {}

    @Override
    public void allocateMipmapTextures(int width, int height, String name) {
        throw new UnsupportedOperationException(
                "Vulkan mip levels are allocated with their GpuTexture");
    }

    @Override
    public void applyAnisotropicLevel() {

        return;
    }

    @Override
    public void bindTexture(int glTexId) {

        throw new UnsupportedOperationException(
                "OpenGL texture handles are unavailable on Vulkan; use GpuTexture");
    }

    @Override
    public void saveGlTexture(String name, int textureId, int mipmapLevels, int width, int height) {
        throw new UnsupportedOperationException(
                "Legacy texture operation is unavailable on this backend");
    }

    @Override
    public int getGLMaximumTextureSize() {

        return RenderSystem.getDevice().getDeviceInfo().limits().maxTextureSize();
    }

    @Override
    public void resetDataUnpacking() {

        return;
    }

    @Override
    public int generateTextureId() {

        throw new UnsupportedOperationException(
                "OpenGL texture handles are unavailable on Vulkan; use GpuTexture");
    }

    @Override
    public void releaseTextureId(int textureId) {

        if (textureId > 0) {
            throw new UnsupportedOperationException(
                    "OpenGL texture handles are unavailable on Vulkan; close GpuTexture instead");
        }
        return;
    }

    @Override
    public void prepareImage(
            NativeImage.Format pixelFormat, int textureId, int mipmapLevel, int width, int height) {

        throw new UnsupportedOperationException(
                "OpenGL texture handles are unavailable on Vulkan; use GpuTexture");
    }

    @Override
    public ShaderTextureResource createRawTexture(
            net.optifine.texture.TextureType type,
            net.optifine.texture.InternalFormat internalFormat,
            int width,
            int height,
            int depth,
            net.optifine.texture.PixelFormat pixelFormat,
            net.optifine.texture.PixelType pixelType,
            java.nio.ByteBuffer data,
            boolean blur,
            boolean clamp) {
        return new VulkanRawTexture(
                type,
                internalFormat,
                width,
                height,
                depth,
                pixelFormat,
                pixelType,
                data,
                blur,
                clamp);
    }

    @Override
    public void bindTextureView(int unit, GpuTextureView view, GpuSampler sampler) {
        VulkanShaderRuntime.getInstance().bindTexture(unit, view, ((VulkanGpuSampler) sampler).vkSampler());
    }

    @Override
    public void bindTextureUnit(int unit, GpuTexture texture, GpuSampler sampler) {
        var runtime = VulkanShaderRuntime.getInstance();
        runtime.bindTexture(
                unit, runtime.getTextureView(texture), ((VulkanGpuSampler) sampler).vkSampler());
    }

    @Override
    public void releaseCustomTexture(AbstractTexture texture) {
        texture.close();
    }

    @Override
    public int legacyId(GpuTexture texture) {
        return 0;
    }

    @Override
    public void deleteTextures(GpuTexture atex, int texid) {
        throw new UnsupportedOperationException("OpenGL handle operation is unavailable on Vulkan");
    }

    @Override
    public void bindNSTextures(
            int normTex, int specTex, boolean normalBlend, boolean specularBlend, boolean mipmaps) {

        throw new UnsupportedOperationException(
                "OpenGL texture handles cannot be used by the Vulkan backend");
    }

    @Override
    public void bindNSTextures(MultiTexID multiTex) {

        bindTexturesInternal(multiTex, true, true, false, false);
        return;
    }

    @Override
    public void bindTextures(int baseTex, int normTex, int specTex) {

        throw new UnsupportedOperationException(
                "OpenGL texture handles cannot be used by the Vulkan backend");
    }

    @Override
    public void bindTextures(
            MultiTexID multiTex, boolean normalBlend, boolean specularBlend, boolean mipmaps) {

        bindTexturesInternal(multiTex, normalBlend, specularBlend, mipmaps, true);
        return;
    }

    @Override
    public void bindTexture(GpuTexture texture) {
        bindTexturesInternal(getMultiTexID(texture), true, true, texture.getMipLevels() > 1, true);
    }

    @Override
    public void bindTexture(AbstractTexture texture) {

        MultiTexID multiTex = texture.getMultiTexID();
        boolean normalBlend = !(texture instanceof TextureAtlas atlas) || atlas.isNormalBlend();
        boolean specularBlend = !(texture instanceof TextureAtlas atlas) || atlas.isSpecularBlend();
        boolean mipmaps = texture instanceof TextureAtlas atlas && atlas.isMipmaps();
        bindTexturesInternal(multiTex, normalBlend, specularBlend, mipmaps, true);
        Shaders.atlasSizeX = texture instanceof TextureAtlas atlas ? atlas.atlasWidth : 0;
        Shaders.atlasSizeY = texture instanceof TextureAtlas atlas ? atlas.atlasHeight : 0;
        return;
    }

    private void bindTexturesInternal(
            MultiTexID textures,
            boolean normalBlend,
            boolean specularBlend,
            boolean mipmaps,
            boolean base) {
        VulkanShaderRuntime runtime = VulkanShaderRuntime.getInstance();
        if (base) {
            var sampler =
                    RenderSystem.getSamplerCache()
                            .getSampler(
                                    AddressMode.REPEAT,
                                    AddressMode.REPEAT,
                                    FilterMode.NEAREST,
                                    FilterMode.NEAREST,
                                    mipmaps);
            sampler = runtime.getMaterialSampler(textures.baseTex, sampler, true, false);
            runtime.bindTexture(
                    0,
                    runtime.getTextureView(textures.baseTex),
                    ((VulkanGpuSampler) sampler).vkSampler());
        }
        if (Shaders.isRenderingWorld) {
            var normalSampler = RenderSystem.getSamplerCache().getSampler(
                    AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.NEAREST, FilterMode.NEAREST, mipmaps);
            FilterMode specularFilter = specularBlend ? FilterMode.LINEAR : FilterMode.NEAREST;
            var specularSampler = RenderSystem.getSamplerCache().getSampler(
                    AddressMode.REPEAT, AddressMode.REPEAT, specularFilter, specularFilter, mipmaps);
            bindMaterialTextures(runtime, textures.baseTex, textures.normTex, textures.specTex,
                    normalSampler, specularSampler, specularBlend);
        }
    }

    public static void bindMaterialTextures(VulkanShaderRuntime runtime, GpuTexture base,
            GpuTexture normal, GpuTexture specular, GpuSampler normalSampler, GpuSampler specularSampler,
            boolean specularBlend) {
        if (!Shaders.configNormalMap || normal == null) {
            normal = Shaders.defaultTexture.getMultiTexID().normTex;
            normalSampler = Shaders.defaultTexture.getSampler();
        } else {
            normalSampler = runtime.getMaterialSampler(base, normalSampler, false, true);
        }
        if (!Shaders.configSpecularMap || specular == null) {
            specular = Shaders.defaultTexture.getMultiTexID().specTex;
            specularSampler = Shaders.defaultTexture.getSampler();
        } else {
            specularSampler = runtime.getMaterialSampler(base, specularSampler, specularBlend, true);
        }
        runtime.bindTexture(1, runtime.getTextureView(normal), ((VulkanGpuSampler) normalSampler).vkSampler());
        runtime.bindTexture(3, runtime.getTextureView(specular), ((VulkanGpuSampler) specularSampler).vkSampler());
    }

    @Override
    public void updateDynTexSubImage1(
            int[] src, int width, int height, int posX, int posY, int page) {

        throw new UnsupportedOperationException(
                "OpenGL texture handles cannot be used by the Vulkan backend");
    }

    @Override
    public void allocateTextureMapNS(int mipmapLevels, int width, int height, TextureAtlas tex) {
        MultiTexID multiTex = getMultiTexID(tex.getTexture());

        return;
    }

    @Override
    public void uploadTexSub1(int[][] src, int width, int height, int posX, int posY, int page) {

        throw new UnsupportedOperationException(
                "Implicit OpenGL texture destinations are unavailable on Vulkan; use GpuTexture");
    }

    @Override
    public void updateSubTex1(int[] src, int width, int height, int posX, int posY) {

        throw new UnsupportedOperationException(
                "Implicit OpenGL texture destinations are unavailable on Vulkan; use GpuTexture");
    }

    @Override
    public void updateSubImage(
            MultiTexID multiTex,
            int[] src,
            int width,
            int height,
            int posX,
            int posY,
            boolean linear,
            boolean clamp) {
        ShaderTextureUploads.updateMaterial(multiTex, src, width, height, posX, posY);
    }

    @Override
    public void loadSimpleTextureNS(
            int textureID,
            NativeImage nativeImage,
            boolean blur,
            boolean clamp,
            ResourceManager resourceManager,
            Identifier location,
            MultiTexID multiTex) {
        ShaderTextureUploads.loadMaterial(resourceManager, location, multiTex, nativeImage.getWidth(), nativeImage.getHeight());
    }

    @Override
    public void updateTextureMinMagFilter() {

        return;
    }

}

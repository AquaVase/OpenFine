package net.optifine.shaders.opengl;

import static net.optifine.shaders.ShadersTex.*;
import static net.optifine.util.TextureUtils.*;

import com.mojang.renderpearl.backend.opengl.OptiFineGlStateManager;
import com.mojang.renderpearl.backend.opengl.GlTexture;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.optifine.Config;
import net.optifine.render.GLConst;
import net.optifine.shaders.*;
import net.optifine.shaders.backend.*;
import net.optifine.util.StrUtils;
import net.optifine.util.TextureUtils;

import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;

import java.awt.Dimension;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;

public final class OpenGlShaderTextures implements ShaderTextureBackend {
    @Override
    public void restoreAtlasTexture(GpuTexture texture) {
        OptiFineGlStateManager._bindTexture(texture.getGlTextureId());
    }

    @Override
    public boolean isTextureBound(GpuTexture texture) {
        return OptiFineGlStateManager.getBoundTexture() == texture.getGlTextureId();
    }

    @Override
    public void configureSpriteTexture(boolean blend, boolean mipmaps) {
        this.setMinMagFilters(false, mipmaps);
        this.setClamp(true);
        if (blend) this.applyAnisotropicLevel();
        else {
            OptiFineGlStateManager.texParameter(3553, 34046, 1.0F);
            OptiFineGlStateManager.texParameter(3553, 10241, mipmaps ? 9984 : 9728);
            OptiFineGlStateManager.texParameter(3553, 10240, 9728.0F);
        }
    }

    @Override
    public void downloadFramebufferImage(NativeImage image) {
        this.pixelAlignment(false, image.format().components());
        OptiFineGlStateManager._readPixels(
                0,
                0,
                image.getWidth(),
                image.getHeight(),
                GLConst.toGl(image.format()),
                5121,
                org.lwjgl.system.MemoryUtil.memAddress(image.getPixelBytes()));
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
        OptiFineGlStateManager._pixelStore(3314, width == image.getWidth() ? 0 : image.getWidth());
        OptiFineGlStateManager._pixelStore(3316, skipPixels);
        OptiFineGlStateManager._pixelStore(3315, skipRows);
        this.pixelAlignment(true, image.format().components());
        OptiFineGlStateManager._texSubImage2D(
                3553,
                level,
                x,
                y,
                width,
                height,
                GLConst.toGl(image.format()),
                5121,
                org.lwjgl.system.MemoryUtil.memAddress(image.getPixelBytes()));
    }

    @Override
    public void setMinMagFilters(boolean linear, boolean mipmap) {
        OptiFineGlStateManager.texParameter(
                3553,
                10241,
                linear
                        ? (mipmap ? 9987.0F : 9729.0F)
                        : (mipmap ? Config.getMipmapType() : 9728.0F));
        OptiFineGlStateManager.texParameter(3553, 10240, linear ? 9729.0F : 9728.0F);
    }

    @Override
    public void setClamp(boolean clamp) {
        OptiFineGlStateManager.texParameter(3553, 10242, clamp ? 33071.0F : 10497.0F);
        OptiFineGlStateManager.texParameter(3553, 10243, clamp ? 33071.0F : 10497.0F);
    }

    @Override
    public void pixelAlignment(boolean unpack, int components) {
        OptiFineGlStateManager._pixelStore(unpack ? 3317 : 3333, components);
    }

    @Override
    public void allocateMipmapTextures(int width, int height, String name) {
        Dimension[] dims = net.optifine.Mipmaps.makeMipmapDimensions(width, height, name);

        for (int i = 0; i < dims.length; i++) {
            Dimension dim = dims[i];
            int mipWidth = dim.width;
            int mipHeight = dim.height;
            int level = i + 1;
            GL11.glTexImage2D(
                    3553, level, 6408, mipWidth, mipHeight, 0, 32993, 33639, (IntBuffer) null);
        }
    }

    private static int glMaximumTextureSize = -1;

    @Override
    public void applyAnisotropicLevel() {

        if (GL.getCapabilities().GL_EXT_texture_filter_anisotropic) {
            float maxLevel = GL11.glGetFloat(34047);
            float level = Config.getAnisotropicFilterLevel();
            level = Math.min(level, maxLevel);
            GL11.glTexParameterf(3553, 34046, level);
        }
    }

    @Override
    public void bindTexture(int glTexId) {

        OptiFineGlStateManager._bindTexture(glTexId);
    }

    @Override
    public void saveGlTexture(String name, int textureId, int mipmapLevels, int width, int height) {
        bindTexture(textureId);
        GL11.glPixelStorei(3333, 1);
        GL11.glPixelStorei(3317, 1);
        name = StrUtils.removeSuffix(name, ".png");
        File fileBase = new File(name);
        File dir = fileBase.getParentFile();
        if (dir != null) {
            dir.mkdirs();
        }

        for (int i = 0; i < 16; i++) {
            String namePng = name + "_" + i + ".png";
            File filePng = new File(namePng);
            filePng.delete();
        }

        for (int level = 0; level <= mipmapLevels; level++) {
            File filePng = new File(name + "_" + level + ".png");
            int widthLevel = width >> level;
            int heightLevel = height >> level;
            try (NativeImage image = new NativeImage(widthLevel, heightLevel, false)) {
                GL11.glGetTexImage(3553, level, 6408, 5121, image.getPixelBytes());
                image.writeToFile(filePng);
                Config.dbg("Exported: " + filePng);
            } catch (Exception e) {
                Config.warn("Error writing: " + filePng);
                Config.warn(e.getClass().getName() + ": " + e.getMessage());
            }
        }
    }

    public static int probeMaximumTextureSize() {
        if (glMaximumTextureSize < 0) glMaximumTextureSize = detectGLMaximumTextureSize();
        return glMaximumTextureSize;
    }

    @Override
    public int getGLMaximumTextureSize() {
        return RenderSystem.getDevice().getDeviceInfo().limits().maxTextureSize();
    }

    private static int detectGLMaximumTextureSize() {
        for (int i = 65536; i > 0; i >>= 1) {
            OptiFineGlStateManager._texImage2D(32868, 0, 6408, i, i, 0, 6408, 5121, (ByteBuffer) null);
            int err = GL11.glGetError();
            int width = OptiFineGlStateManager._getTexLevelParameter(32868, 0, 4096);
            if (width != 0) {
                return i;
            }
        }

        return 0;
    }

    @Override
    public void resetDataUnpacking() {

        OptiFineGlStateManager._pixelStore(3314, 0);
        OptiFineGlStateManager._pixelStore(3316, 0);
        OptiFineGlStateManager._pixelStore(3315, 0);
        // Buffer-to-texture copies also change the slice stride used by 3D uploads.
        OptiFineGlStateManager._pixelStore(32878, 0);
        OptiFineGlStateManager._pixelStore(32877, 0);
        OptiFineGlStateManager._pixelStore(3312, 0);
        OptiFineGlStateManager._pixelStore(3313, 0);
        OptiFineGlStateManager._pixelStore(3317, 4);
    }

    @Override
    public int generateTextureId() {

        RenderSystem.assertOnRenderThread();
        return OptiFineGlStateManager._genTexture();
    }

    @Override
    public void releaseTextureId(int textureId) {

        RenderSystem.assertOnRenderThread();
        OptiFineGlStateManager._deleteTexture(textureId);
    }

    @Override
    public void prepareImage(
            NativeImage.Format pixelFormat, int textureId, int mipmapLevel, int width, int height) {

        RenderSystem.assertOnRenderThread();
        bindTexture(textureId);
        if (mipmapLevel >= 0) {
            OptiFineGlStateManager.texParameter(3553, 33085, mipmapLevel);
            OptiFineGlStateManager.texParameter(3553, 33082, 0.0F);
            OptiFineGlStateManager.texParameter(3553, 33083, mipmapLevel);
            OptiFineGlStateManager.texParameter(3553, 34049, 0.0F);
        }

        for (int i = 0; i <= mipmapLevel; i++) {
            OptiFineGlStateManager._texImage2D(
                    3553,
                    i,
                    GLConst.toGl(pixelFormat),
                    width >> i,
                    height >> i,
                    0,
                    6408,
                    5121,
                    null);
        }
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
        if (type == net.optifine.texture.TextureType.TEXTURE_2D
                && internalFormat != net.optifine.texture.InternalFormat.R3_G3_B2
                && internalFormat != net.optifine.texture.InternalFormat.RGB5_A1
                && internalFormat != net.optifine.texture.InternalFormat.RGB9_E5) {
            return GpuShaderTexture.raw2D(this, internalFormat, width, height, pixelFormat, pixelType, data, blur, clamp);
        }
        return new OpenGlRawShaderTexture(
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
        if (view.isClosed()) throw new IllegalStateException("Shader texture is closed");
        this.bindTextureUnit(unit, view.texture(), sampler);
    }

    @Override
    public void bindTextureUnit(int unit, GpuTexture texture, GpuSampler sampler) {
        OptiFineGlStateManager._activeTexture(33984 + unit);
        OptiFineGlStateManager._bindTexture(texture.getGlTextureId());
        ((GlTexture) texture).applySampler(sampler);
        OptiFineGlStateManager.bindSampler(unit, 0);
    }

    @Override
    public void releaseCustomTexture(TextureHandle texture) {
        texture.close();
    }

    @Override
    public int legacyId(GpuTexture texture) {
        return texture.getGlTextureId();
    }

    @Override
    public void deleteTextures(GpuTexture atex, int texid) {
        MultiTexID multiTex = atex.getMultiTex();
        if (multiTex != null) {
            atex.setMultiTex(null);
            multiTexMap.remove(multiTex.base);
            multiTex.normTex.close();
            multiTex.specTex.close();
            if (multiTex.base != texid) {
                SMCLog.warning(
                        "Error : MultiTexID.base mismatch: " + multiTex.base + ", texid: " + texid);
                OptiFineGlStateManager._deleteTexture(multiTex.base);
            }
        }
    }

    @Override
    public void bindNSTextures(
            int normTex, int specTex, boolean normalBlend, boolean specularBlend, boolean mipmaps) {

        if (Shaders.isRenderingWorld && OptiFineGlStateManager.getActiveTextureUnit() == 33984) {
            MultiTexID defaults = Shaders.defaultTexture.getMultiTexID();
            boolean useNormalMap = Shaders.configNormalMap && normTex != 0;
            boolean useSpecularMap = Shaders.configSpecularMap && specTex != 0;
            OptiFineGlStateManager._activeTexture(33985);
            OptiFineGlStateManager._bindTexture(useNormalMap ? normTex : defaults.norm);
            if (useNormalMap && !normalBlend) {
                OptiFineGlStateManager.texParameter(3553, 10241, mipmaps ? 9984 : 9728);
                OptiFineGlStateManager.texParameter(3553, 10240, 9728.0F);
            }

            OptiFineGlStateManager._activeTexture(33987);
            OptiFineGlStateManager._bindTexture(useSpecularMap ? specTex : defaults.spec);
            if (useSpecularMap && !specularBlend) {
                OptiFineGlStateManager.texParameter(3553, 10241, mipmaps ? 9984 : 9728);
                OptiFineGlStateManager.texParameter(3553, 10240, 9728.0F);
            }

            OptiFineGlStateManager._activeTexture(33984);
        }
    }

    @Override
    public void bindNSTextures(MultiTexID multiTex) {

        bindNSTextures(multiTex.norm, multiTex.spec, true, true, false);
    }

    @Override
    public void bindTextures(int baseTex, int normTex, int specTex) {
        bindNSTextures(normTex, specTex, true, true, false);
        OptiFineGlStateManager._bindTexture(baseTex);
    }

    @Override
    public void bindTextures(
            MultiTexID multiTex, boolean normalBlend, boolean specularBlend, boolean mipmaps) {
        bindNSTextures(multiTex.norm, multiTex.spec, normalBlend, specularBlend, mipmaps);
        OptiFineGlStateManager._bindTexture(multiTex.base);
    }

    @Override
    public void bindTexture(GpuTexture texture) {
        bindTexture((GlTexture) texture, ((GlTexture) texture).getParentTexture());
    }

    @Override
    public void bindTexture(TextureHandle texture) {

        GlTexture glTexture = texture.getGlTexture();
        if (glTexture != null) {
            bindTexture(glTexture, texture);
        }
    }

    private void bindTexture(GlTexture glTexture, TextureHandle parentTexture) {
        int texId = glTexture.getGlTextureId();
        boolean normalBlend = true;
        boolean specularBlend = true;
        boolean mipmaps = false;
        if (parentTexture instanceof TextureAtlas at) {
            normalBlend = at.isNormalBlend();
            specularBlend = at.isSpecularBlend();
            mipmaps = at.isMipmaps();
        }

        MultiTexID multiTex = glTexture.getMultiTexID();
        if (multiTex != null) {
            bindTextures(multiTex, normalBlend, specularBlend, mipmaps);
        } else {
            OptiFineGlStateManager._bindTexture(texId);
        }

        if (OptiFineGlStateManager.getActiveTextureUnit() == 33984) {
            int prevSizeX = Shaders.atlasSizeX;
            int prevSizeY = Shaders.atlasSizeY;
            if (parentTexture instanceof TextureAtlas) {
                Shaders.atlasSizeX = ((TextureAtlas) parentTexture).atlasWidth;
                Shaders.atlasSizeY = ((TextureAtlas) parentTexture).atlasHeight;
            } else {
                Shaders.atlasSizeX = 0;
                Shaders.atlasSizeY = 0;
            }
        }
    }

    @Override
    public void initTextureNS(MultiTexID multiTex, int width, int height) {
        ShaderTextureUploads.initializeMaterial(multiTex, width, height);
        this.materialSampler(multiTex.normTex, false, false);
        this.materialSampler(multiTex.specTex, false, false);
        OptiFineGlStateManager._bindTexture(multiTex.base);
    }

    @Override
    public void updateDynTexSubImage1(
            int[] src, int width, int height, int posX, int posY, int page) {

        int size = width * height;
        IntBuffer intBuf = getIntBuffer(size);
        intBuf.clear();
        int offset = page * size;
        if (src.length >= offset + size) {
            intBuf.put(src, offset, size).position(0).limit(size);
            TextureUtils.resetDataUnpacking();
            GL11.glTexSubImage2D(3553, 0, posX, posY, width, height, 32993, 33639, intBuf);
            intBuf.clear();
        }
    }

    @Override
    public void allocateTextureMapNS(int mipmapLevels, int width, int height, TextureAtlas tex) {
        MultiTexID multiTex = getMultiTexID(tex.gpuTexture());
        if (multiTex.normTex.getWidth() != width || multiTex.normTex.getHeight() != height
                || multiTex.specTex.getWidth() != width || multiTex.specTex.getHeight() != height
                || multiTex.normTex.getMipLevels() != mipmapLevels + 1 || multiTex.specTex.getMipLevels() != mipmapLevels + 1)
            throw new IllegalStateException("Material atlas storage must match its Minecraft-managed base atlas");

        if (Shaders.configNormalMap) {
            SMCLog.info(
                    "Allocate texture map normal: "
                            + width
                            + "x"
                            + height
                            + ", mipmaps: "
                            + mipmapLevels);
            OptiFineGlStateManager._bindTexture(multiTex.normTex.getGlTextureId());
            NativeImage.setMinMagFilters(false, mipmapLevels > 0);
            NativeImage.setClamp(false);
        }

        if (Shaders.configSpecularMap) {
            SMCLog.info(
                    "Allocate texture map specular: "
                            + width
                            + "x"
                            + height
                            + ", mipmaps: "
                            + mipmapLevels);
            OptiFineGlStateManager._bindTexture(multiTex.specTex.getGlTextureId());
            NativeImage.setMinMagFilters(false, mipmapLevels > 0);
            NativeImage.setClamp(false);
        }

        OptiFineGlStateManager._bindTexture(multiTex.base);
    }

    @Override
    public void uploadTexSub1(int[][] src, int width, int height, int posX, int posY, int page) {

        TextureUtils.resetDataUnpacking();
        int size = width * height;
        IntBuffer intBuf = getIntBuffer(size);
        int numLevel = src.length;
        int level = 0;
        int lw = width;
        int lh = height;
        int px = posX;
        int py = posY;

        while (lw > 0 && lh > 0 && level < numLevel) {
            int lsize = lw * lh;
            int[] aint = src[level];
            intBuf.clear();
            if (aint.length >= lsize * (page + 1)) {
                intBuf.put(aint, lsize * page, lsize).position(0).limit(lsize);
                GL11.glTexSubImage2D(3553, level, px, py, lw, lh, 32993, 33639, intBuf);
            }

            lw >>= 1;
            lh >>= 1;
            px >>= 1;
            py >>= 1;
            level++;
        }

        intBuf.clear();
    }

    @Override
    public void updateSubTex1(int[] src, int width, int height, int posX, int posY) {

        int level = 0;
        int cw = width;
        int ch = height;
        int cx = posX;

        for (int cy = posY; cw > 0 && ch > 0; cy /= 2) {
            GL11.glCopyTexSubImage2D(3553, level, cx, cy, 0, 0, cw, ch);
            level++;
            cw /= 2;
            ch /= 2;
            cx /= 2;
        }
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
        this.materialSampler(multiTex.baseTex, false, false);
        this.materialSampler(multiTex.normTex, false, false);
        this.materialSampler(multiTex.specTex, false, false);
        OptiFineGlStateManager._bindTexture(multiTex.base);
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
        this.materialSampler(multiTex.normTex, blur, clamp);
        this.materialSampler(multiTex.specTex, blur, clamp);
        OptiFineGlStateManager._bindTexture(multiTex.base);
    }

    private void materialSampler(GpuTexture texture, boolean blur, boolean clamp) {
        var address = clamp ? com.mojang.renderpearl.api.textures.AddressMode.CLAMP_TO_EDGE : com.mojang.renderpearl.api.textures.AddressMode.REPEAT;
        var filter = blur ? com.mojang.renderpearl.api.textures.FilterMode.LINEAR : com.mojang.renderpearl.api.textures.FilterMode.NEAREST;
        var sampler = RenderSystem.getSamplerCache().getSampler(address, address, filter, filter, false);
        ((GlTexture) texture).applySampler(sampler);
    }

    @Override
    public void updateTextureMinMagFilter() {

        TextureManager texman = Minecraft.getInstance().getTextureManager();
        TextureHandle texObj = texman.getTexture(TextureAtlas.LOCATION_BLOCKS);
        if (texObj != null) {
            MultiTexID multiTex = texObj.getMultiTexID();
            OptiFineGlStateManager._bindTexture(multiTex.base);
            GL11.glTexParameteri(3553, 10241, Shaders.texMinFilValue[Shaders.configTexMinFilB]);
            GL11.glTexParameteri(3553, 10240, Shaders.texMagFilValue[Shaders.configTexMagFilB]);
            OptiFineGlStateManager._bindTexture(multiTex.norm);
            GL11.glTexParameteri(3553, 10241, Shaders.texMinFilValue[Shaders.configTexMinFilN]);
            GL11.glTexParameteri(3553, 10240, Shaders.texMagFilValue[Shaders.configTexMagFilN]);
            OptiFineGlStateManager._bindTexture(multiTex.spec);
            GL11.glTexParameteri(3553, 10241, Shaders.texMinFilValue[Shaders.configTexMinFilS]);
            GL11.glTexParameteri(3553, 10240, Shaders.texMagFilValue[Shaders.configTexMagFilS]);
            OptiFineGlStateManager._bindTexture(0);
        }
    }

}

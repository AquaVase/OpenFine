package net.optifine.shaders;

import net.optifine.shaders.backend.ShaderBackends;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.optifine.Config;
import net.optifine.util.SamplerUtils;
import org.lwjgl.BufferUtils;

public class ShadersTex {
    public static final int initialBufferSize = 1048576;
    public static ByteBuffer byteBuffer = BufferUtils.createByteBuffer(4194304);
    public static IntBuffer intBuffer = byteBuffer.asIntBuffer();
    public static int[] intArray = new int[1048576];
    public static final int defBaseTexColor = 0;
    public static final int defNormTexColor = -8421377;
    public static final int defSpecTexColor = 0;
    public static Map<Integer, MultiTexID> multiTexMap = new HashMap<>();

    public static IntBuffer getIntBuffer(int size) {
        if (intBuffer.capacity() < size) {
            int bufferSize = roundUpPOT(size);
            byteBuffer = BufferUtils.createByteBuffer(bufferSize * 4);
            intBuffer = byteBuffer.asIntBuffer();
        }

        return intBuffer;
    }

    public static int[] getIntArray(int size) {
        if (intArray == null) {
            intArray = new int[1048576];
        }

        if (intArray.length < size) {
            intArray = new int[roundUpPOT(size)];
        }

        return intArray;
    }

    public static int roundUpPOT(int x) {
        int i = x - 1;
        i |= i >> 1;
        i |= i >> 2;
        i |= i >> 4;
        i |= i >> 8;
        i |= i >> 16;
        return i + 1;
    }

    public static int log2(int x) {
        int log = 0;
        if ((x & -65536) != 0) {
            log += 16;
            x >>= 16;
        }

        if ((x & 0xFF00) != 0) {
            log += 8;
            x >>= 8;
        }

        if ((x & 240) != 0) {
            log += 4;
            x >>= 4;
        }

        if ((x & 6) != 0) {
            log += 2;
            x >>= 2;
        }

        if ((x & 2) != 0) {
            log++;
        }

        return log;
    }

    public static IntBuffer fillIntBuffer(int size, int value) {
        int[] aint = getIntArray(size);
        IntBuffer intBuf = getIntBuffer(size);
        Arrays.fill(intArray, 0, size, value);
        intBuffer.put(intArray, 0, size);
        return intBuffer;
    }

    public static MultiTexID getMultiTexID(GpuTexture tex) {
        MultiTexID multiTex = tex.getMultiTex();
        if (multiTex == null) {
            if (RenderSystem.getDevice().createCommandEncoder() instanceof com.mojang.renderpearl.frontend.FrontendCommandEncoder encoder
                    && encoder.isInRenderPass())
                return net.optifine.shaders.backend.ShaderTextureUploads.deferMaterial(tex);
            int baseTex = ShaderBackends.get().textures().legacyId(tex);
            multiTex = baseTex > 0 ? multiTexMap.get(baseTex) : null;
            if (multiTex == null) {
                GpuTexture normTex = RenderSystem.getDevice()
                    .createTexture(
                        tex.getLabel() + ".norm", tex.usage(), tex.getFormat(), tex.getWidth(), tex.getHeight(), tex.getDepthOrLayers(), tex.getMipLevels()
                    );
                GpuTexture specTex = null;
                try {
                    specTex = RenderSystem.getDevice()
                        .createTexture(
                            tex.getLabel() + ".spec", tex.usage(), tex.getFormat(), tex.getWidth(), tex.getHeight(), tex.getDepthOrLayers(), tex.getMipLevels()
                        );
                    multiTex = new MultiTexID(tex, normTex, specTex);
                    initTextureNS(multiTex, tex.getWidth(), tex.getHeight());
                } catch (RuntimeException | Error e) {
                    normTex.close();
                    if (specTex != null) {
                        specTex.close();
                    }
                    throw e;
                }
                if (baseTex > 0) {
                    multiTexMap.put(baseTex, multiTex);
                }
            }

            tex.setMultiTex(multiTex);
        }

        return multiTex;
    }

    public static void deleteTextures(GpuTexture atex, int texid) { ShaderBackends.get().textures().deleteTextures(atex, texid); }

    public static void bindNSTextures(int normTex, int specTex, boolean normalBlend, boolean specularBlend, boolean mipmaps) { ShaderBackends.get().textures().bindNSTextures(normTex, specTex, normalBlend, specularBlend, mipmaps); }

    public static void bindNSTextures(MultiTexID multiTex) { ShaderBackends.get().textures().bindNSTextures(multiTex); }

    public static void bindTextures(int baseTex, int normTex, int specTex) { ShaderBackends.get().textures().bindTextures(baseTex, normTex, specTex); }

    public static void bindTextures(MultiTexID multiTex, boolean normalBlend, boolean specularBlend, boolean mipmaps) { ShaderBackends.get().textures().bindTextures(multiTex, normalBlend, specularBlend, mipmaps); }

    public static void bindTexture(GpuTexture texture) { ShaderBackends.get().textures().bindTexture(texture); }

    public static void bindTexture(AbstractTexture texture) { ShaderBackends.get().textures().bindTexture(texture); }

    public static void initDynamicTextureNS(DynamicTexture tex) {
        MultiTexID multiTex = tex.getMultiTexID();
        NativeImage nativeImage = tex.getPixels();
        int width = nativeImage.getWidth();
        int height = nativeImage.getHeight();
        initTextureNS(multiTex, width, height);
    }

    public static void initTextureNS(MultiTexID multiTex, int width, int height) { ShaderBackends.get().textures().initTextureNS(multiTex, width, height); }

    public static void updateDynTexSubImage1(int[] src, int width, int height, int posX, int posY, int page) { ShaderBackends.get().textures().updateDynTexSubImage1(src, width, height, posX, posY, page); }

    public static AbstractTexture createDefaultTexture() {
        DynamicTexture tex = new DynamicTexture("Shaders.defaultTexture", 1, 1, true);
        tex.getPixels().setPixelABGR(0, 0, -1);
        tex.upload();
        return tex;
    }

    public static void allocateTextureMapNS(int mipmapLevels, int width, int height, TextureAtlas tex) { ShaderBackends.get().textures().allocateTextureMapNS(mipmapLevels, width, height, tex); }

    private static NativeImage[] generateMipmaps(NativeImage image, int levels) {
        if (levels < 0) {
            levels = 0;
        }

        NativeImage[] mipmapImages = new NativeImage[levels + 1];
        mipmapImages[0] = image;
        if (levels > 0) {
            for (int level = 1; level <= levels; level++) {
                NativeImage imageParent = mipmapImages[level - 1];
                NativeImage imageChild = new NativeImage(imageParent.getWidth() >> 1, imageParent.getHeight() >> 1, false);
                int k = imageChild.getWidth();
                int l = imageChild.getHeight();

                for (int x = 0; x < k; x++) {
                    for (int y = 0; y < l; y++) {
                        imageChild.setPixelABGR(
                            x,
                            y,
                            blend4Simple(
                                imageParent.getPixelABGR(x * 2 + 0, y * 2 + 0),
                                imageParent.getPixelABGR(x * 2 + 1, y * 2 + 0),
                                imageParent.getPixelABGR(x * 2 + 0, y * 2 + 1),
                                imageParent.getPixelABGR(x * 2 + 1, y * 2 + 1)
                            )
                        );
                    }
                }

                mipmapImages[level] = imageChild;
            }
        }

        return mipmapImages;
    }

    public static NativeImage readImage(Identifier resLoc) {
        try {
            if (!Config.hasResource(resLoc)) {
                return null;
            }

            InputStream istr = Config.getResourceStream(resLoc);
            if (istr == null) {
                return null;
            }

            return NativeImage.read(istr);
        } catch (IOException e) {
            return null;
        }
    }

    public static int[][] genMipmapsSimple(int maxLevel, int width, int[][] data) {
        for (int level = 1; level <= maxLevel; level++) {
            if (data[level] == null) {
                int cw = width >> level;
                int pw = cw * 2;
                int[] aintp = data[level - 1];
                int[] aintc = data[level] = new int[cw * cw];

                for (int y = 0; y < cw; y++) {
                    for (int x = 0; x < cw; x++) {
                        int ppos = y * 2 * pw + x * 2;
                        aintc[y * cw + x] = blend4Simple(aintp[ppos], aintp[ppos + 1], aintp[ppos + pw], aintp[ppos + pw + 1]);
                    }
                }
            }
        }

        return data;
    }

    public static void uploadTexSub1(int[][] src, int width, int height, int posX, int posY, int page) { ShaderBackends.get().textures().uploadTexSub1(src, width, height, posX, posY, page); }

    public static int blend4Alpha(int c0, int c1, int c2, int c3) {
        int a0 = c0 >>> 24 & 0xFF;
        int a1 = c1 >>> 24 & 0xFF;
        int a2 = c2 >>> 24 & 0xFF;
        int a3 = c3 >>> 24 & 0xFF;
        int as = a0 + a1 + a2 + a3;
        int an = (as + 2) / 4;
        int dv;
        if (as != 0) {
            dv = as;
        } else {
            dv = 4;
            a0 = 1;
            a1 = 1;
            a2 = 1;
            a3 = 1;
        }

        int frac = (dv + 1) / 2;
        return an << 24
            | ((c0 >>> 16 & 0xFF) * a0 + (c1 >>> 16 & 0xFF) * a1 + (c2 >>> 16 & 0xFF) * a2 + (c3 >>> 16 & 0xFF) * a3 + frac) / dv << 16
            | ((c0 >>> 8 & 0xFF) * a0 + (c1 >>> 8 & 0xFF) * a1 + (c2 >>> 8 & 0xFF) * a2 + (c3 >>> 8 & 0xFF) * a3 + frac) / dv << 8
            | ((c0 >>> 0 & 0xFF) * a0 + (c1 >>> 0 & 0xFF) * a1 + (c2 >>> 0 & 0xFF) * a2 + (c3 >>> 0 & 0xFF) * a3 + frac) / dv << 0;
    }

    public static int blend4Simple(int c0, int c1, int c2, int c3) {
        return ((c0 >>> 24 & 0xFF) + (c1 >>> 24 & 0xFF) + (c2 >>> 24 & 0xFF) + (c3 >>> 24 & 0xFF) + 2) / 4 << 24
            | ((c0 >>> 16 & 0xFF) + (c1 >>> 16 & 0xFF) + (c2 >>> 16 & 0xFF) + (c3 >>> 16 & 0xFF) + 2) / 4 << 16
            | ((c0 >>> 8 & 0xFF) + (c1 >>> 8 & 0xFF) + (c2 >>> 8 & 0xFF) + (c3 >>> 8 & 0xFF) + 2) / 4 << 8
            | ((c0 >>> 0 & 0xFF) + (c1 >>> 0 & 0xFF) + (c2 >>> 0 & 0xFF) + (c3 >>> 0 & 0xFF) + 2) / 4 << 0;
    }

    public static void genMipmapAlpha(int[] aint, int offset, int width, int height) {
        int minwh = Math.min(width, height);
        int o2 = offset;
        int w2 = width;
        int h2 = height;
        int o1 = 0;
        int w1 = 0;
        int h1 = 0;
        int level = 0;

        while (w2 > 1 && h2 > 1) {
            o1 = o2 + w2 * h2;
            w1 = w2 / 2;
            h1 = h2 / 2;

            for (int y = 0; y < h1; y++) {
                int p1 = o1 + y * w1;
                int p2 = o2 + y * 2 * w2;

                for (int x = 0; x < w1; x++) {
                    aint[p1 + x] = blend4Alpha(aint[p2 + x * 2], aint[p2 + x * 2 + 1], aint[p2 + w2 + x * 2], aint[p2 + w2 + x * 2 + 1]);
                }
            }

            level++;
            w2 = w1;
            h2 = h1;
            o2 = o1;
        }

        while (level > 0) {
            w2 = width >> --level;
            h2 = height >> level;
            o2 = o1 - w2 * h2;
            int p2 = o2;

            for (int y = 0; y < h2; y++) {
                for (int x = 0; x < w2; x++) {
                    if (aint[p2] == 0) {
                        aint[p2] = aint[o1 + y / 2 * w1 + x / 2] & 16777215;
                    }

                    p2++;
                }
            }

            o1 = o2;
            w1 = w2;
        }
    }

    public static void genMipmapSimple(int[] aint, int offset, int width, int height) {
        int minwh = Math.min(width, height);
        int o2 = offset;
        int w2 = width;
        int h2 = height;
        int o1 = 0;
        int w1 = 0;
        int h1 = 0;
        int level = 0;

        while (w2 > 1 && h2 > 1) {
            o1 = o2 + w2 * h2;
            w1 = w2 / 2;
            h1 = h2 / 2;

            for (int y = 0; y < h1; y++) {
                int p1 = o1 + y * w1;
                int p2 = o2 + y * 2 * w2;

                for (int x = 0; x < w1; x++) {
                    aint[p1 + x] = blend4Simple(aint[p2 + x * 2], aint[p2 + x * 2 + 1], aint[p2 + w2 + x * 2], aint[p2 + w2 + x * 2 + 1]);
                }
            }

            level++;
            w2 = w1;
            h2 = h1;
            o2 = o1;
        }

        while (level > 0) {
            w2 = width >> --level;
            h2 = height >> level;
            o2 = o1 - w2 * h2;
            int p2 = o2;

            for (int y = 0; y < h2; y++) {
                for (int x = 0; x < w2; x++) {
                    if (aint[p2] == 0) {
                        aint[p2] = aint[o1 + y / 2 * w1 + x / 2] & 16777215;
                    }

                    p2++;
                }
            }

            o1 = o2;
            w1 = w2;
        }
    }

    public static boolean isSemiTransparent(int[] aint, int width, int height) {
        int size = width * height;
        if (aint[0] >>> 24 == 255 && aint[size - 1] == 0) {
            return true;
        }

        for (int i = 0; i < size; i++) {
            int alpha = aint[i] >>> 24;
            if (alpha != 0 && alpha != 255) {
                return true;
            }
        }

        return false;
    }

    public static void updateSubTex1(int[] src, int width, int height, int posX, int posY) { ShaderBackends.get().textures().updateSubTex1(src, width, height, posX, posY); }

    public static void updateSubImage(MultiTexID multiTex, int[] src, int width, int height, int posX, int posY, boolean linear, boolean clamp) { ShaderBackends.get().textures().updateSubImage(multiTex, src, width, height, posX, posY, linear, clamp); }

    public static Identifier getNSMapLocation(Identifier location, String mapName) {
        if (location == null) {
            return null;
        }

        String basename = location.getPath();
        String[] basenameParts = basename.split(".png");
        String basenameNoFileType = basenameParts[0];
        return new Identifier(location.getNamespace(), basenameNoFileType + "_" + mapName + ".png");
    }

    public static NativeImage loadNSMapImage(ResourceManager manager, Identifier location, int width, int height, int defaultColor) {
        NativeImage image = loadNSMapFile(manager, location, width, height);
        if (image == null) {
            image = makeImageColor(width, height, defaultColor);
        }

        return image;
    }

    public static NativeImage makeImageColor(int width, int height, int defaultColor) {
        NativeImage image = new NativeImage(width, height, false);
        image.fillRect(0, 0, width, height, defaultColor);
        return image;
    }

    private static NativeImage loadNSMapFile(ResourceManager manager, Identifier location, int width, int height) {
        if (location == null) {
            return null;
        }

        try {
            Resource res = manager.getResourceOrThrow(location);
            NativeImage image = NativeImage.read(res.open());
            if (image == null) {
                return null;
            }

            if (image.getWidth() == width && image.getHeight() == height) {
                return image;
            }

            image.close();
            return null;
        } catch (IOException ex) {
            return null;
        }
    }

    public static void loadSimpleTextureNS(
        int textureID, NativeImage nativeImage, GpuSampler sampler, ResourceManager resourceManager, Identifier location, MultiTexID multiTex
    ) {
        boolean blur = SamplerUtils.isBlur(sampler);
        boolean clamp = SamplerUtils.isClamp(sampler);
        loadSimpleTextureNS(textureID, nativeImage, blur, clamp, resourceManager, location, multiTex);
    }

    public static void loadSimpleTextureNS(
        int textureID, NativeImage nativeImage, boolean blur, boolean clamp, ResourceManager resourceManager, Identifier location, MultiTexID multiTex
    ) { ShaderBackends.get().textures().loadSimpleTextureNS(textureID, nativeImage, blur, clamp, resourceManager, location, multiTex); }

    public static void mergeImage(int[] aint, int dstoff, int srcoff, int size) {
    }

    public static int blendColor(int color1, int color2, int factor1) {
        int factor2 = 255 - factor1;
        return ((color1 >>> 24 & 0xFF) * factor1 + (color2 >>> 24 & 0xFF) * factor2) / 255 << 24
            | ((color1 >>> 16 & 0xFF) * factor1 + (color2 >>> 16 & 0xFF) * factor2) / 255 << 16
            | ((color1 >>> 8 & 0xFF) * factor1 + (color2 >>> 8 & 0xFF) * factor2) / 255 << 8
            | ((color1 >>> 0 & 0xFF) * factor1 + (color2 >>> 0 & 0xFF) * factor2) / 255 << 0;
    }

    public static void updateTextureMinMagFilter() { ShaderBackends.get().textures().updateTextureMinMagFilter(); }

    public static int[][] getFrameTexData(int[][] src, int width, int height, int frameIndex) {
        int numLevel = src.length;
        int[][] dst = new int[numLevel][];

        for (int level = 0; level < numLevel; level++) {
            int[] sr1 = src[level];
            if (sr1 != null) {
                int frameSize = (width >> level) * (height >> level);
                int[] ds1 = new int[frameSize * 3];
                dst[level] = ds1;
                int srcSize = sr1.length / 3;
                int srcPos = frameSize * frameIndex;
                int dstPos = 0;
                System.arraycopy(sr1, srcPos, ds1, dstPos, frameSize);
                srcPos += srcSize;
                dstPos += frameSize;
                System.arraycopy(sr1, srcPos, ds1, dstPos, frameSize);
                srcPos += srcSize;
                dstPos += frameSize;
                System.arraycopy(sr1, srcPos, ds1, dstPos, frameSize);
            }
        }

        return dst;
    }

    public static int[][] prepareAF(TextureAtlasSprite tas, int[][] src, int width, int height) {
        boolean skip = true;
        return src;
    }

    public static void fixTransparentColor(TextureAtlasSprite tas, int[] aint) {
    }

    public static void copyTexture(int targetIndex, int width, int height) { ShaderBackends.get().textures().copyTexture(targetIndex, width, height); }
}

package net.optifine.shaders.vulkan;

import com.mojang.blaze3d.systems.RenderSystem;

import net.optifine.shaders.*;
import net.optifine.shaders.backend.*;
import net.optifine.util.DynamicDimension;

import org.joml.Vector4f;

/** Vulkan-only framebuffer lifecycle and binding operations. */
public final class VulkanShaderFramebuffer implements ShaderFramebufferBackend {
    private final ShadersFramebuffer owner;
    private final ShaderFramebufferConfig config;
    private VulkanFramebuffer vulkanFramebuffer;
    private DrawBuffers activeDrawBuffers;
    private final String name;
    private final int width;
    private final int height;
    private final int usedColorBuffers;
    private final int usedDepthBuffers;
    private final int maxDrawBuffers;
    private final boolean[] depthFilterNearest;
    private final boolean[] depthFilterHardware;
    private final boolean[] colorFilterNearest;
    private final DynamicDimension[] colorBufferSizes;
    private final int[] buffersFormat;
    private final int[] colorTextureUnits;
    private final int[] depthTextureUnits;
    private final int[] colorImageUnits;
    private final boolean separateDepthTarget;
    private final DrawBuffers drawBuffers;

    public VulkanShaderFramebuffer(ShadersFramebuffer owner, ShaderFramebufferConfig config) {
        this.owner = owner;
        this.config = config;
        this.name = config.name();
        this.width = config.width();
        this.height = config.height();
        this.usedColorBuffers = config.colorCount();
        this.usedDepthBuffers = config.depthCount();
        this.maxDrawBuffers = config.maxDrawBuffers();
        this.depthFilterNearest = config.depthFilterNearest();
        this.depthFilterHardware = config.depthFilterHardware();
        this.colorFilterNearest = config.colorFilterNearest();
        this.colorBufferSizes = config.colorBufferSizes();
        this.buffersFormat = config.buffersFormat();
        this.colorTextureUnits = config.colorTextureUnits();
        this.depthTextureUnits = config.depthTextureUnits();
        this.colorImageUnits = config.colorImageUnits();
        this.separateDepthTarget = config.separateDepthTarget();
        this.drawBuffers = config.drawBuffers();
    }

    public VulkanFramebuffer target() {
        return this.vulkanFramebuffer;
    }

    @Override
    public void setup() {
        if (this.exists()) this.delete();
        this.vulkanFramebuffer =
                new VulkanFramebuffer(
                        RenderSystem.getDevice(),
                        this.name,
                        this.width,
                        this.height,
                        this.buffersFormat,
                        this.usedColorBuffers,
                        this.usedDepthBuffers,
                        this.colorBufferSizes,
                        this.separateDepthTarget,
                        this.depthFilterNearest,
                        this.depthFilterHardware,
                        this.colorFilterNearest);
        for (int i = 0; i < this.drawBuffers.limit(); i++) this.drawBuffers.put(i, 36064 + i);
        this.activeDrawBuffers = this.drawBuffers;
        this.owner.bindFramebuffer();
        SMCLog.info("Vulkan framebuffer created: " + this.name);
    }

    @Override
    public void delete() {
        if (this.vulkanFramebuffer != null) {
            this.vulkanFramebuffer.close();
            this.vulkanFramebuffer = null;
        }
        this.drawBuffers.position(0).fill(0);
    }

    @Override
    public boolean exists() {
        return this.vulkanFramebuffer != null;
    }

    public String getName() {
        return this.name;
    }

    public int getWidth() {
        return this.width;
    }

    public int getHeight() {
        return this.height;
    }

    public int getColorCount() {
        return this.usedColorBuffers;
    }

    public void setColorTextures(boolean main) {
        this.vulkanFramebuffer.setDrawMain(main);
        return;
    }

    public void setDepthTexture() {
        this.vulkanFramebuffer.setDepthAttached(true);
        return;
    }

    public void unbindDepthTexture() {
        this.vulkanFramebuffer.setDepthAttached(false);
        return;
    }

    public void flipDepthTextures(int index, int index2) {
        this.vulkanFramebuffer.flipDepth(index, index2);
        return;
    }

    public void flipDepthTarget() {
        this.vulkanFramebuffer.flipDepthTarget();
        return;
    }

    public boolean isSeparateDepthTarget() {
        return this.separateDepthTarget;
    }

    public void setColorBuffersFiltering(int minFilter, int magFilter) {
        this.vulkanFramebuffer.setColorFiltering(minFilter, magFilter);
        return;
    }

    public boolean isColorBufferIndex(int index) {
        return index >= 0 && index < this.usedColorBuffers;
    }

    public boolean isColorExtendedIndex(int index) {
        return index >= this.maxDrawBuffers && index < this.usedColorBuffers;
    }

    public boolean isDrawBufferIndex(int index) {
        return index >= 0 && index < this.maxDrawBuffers;
    }

    public void setDrawBuffers(DrawBuffers drawBuffersIn) {
        if (drawBuffersIn == null) drawBuffersIn = Shaders.emptyDrawBuffers();
        this.activeDrawBuffers = drawBuffersIn;
        return;
    }

    public void setDrawBuffers() {
        this.setDrawBuffers(this.drawBuffers);
    }

    public DrawBuffers getDrawBuffers() {
        return this.activeDrawBuffers;
    }

    public void bindDepthTextures(int[] depthTextureImageUnits) {
        for (int i = 0; i < this.usedDepthBuffers; i++) {
            this.vulkanFramebuffer.bindDepth(i, depthTextureImageUnits[i]);
        }
        return;
    }

    public void bindColorTextures(int startColorBuffer) {
        for (int i = startColorBuffer; i < this.usedColorBuffers; i++) {
            this.vulkanFramebuffer.bindColor(i, this.colorTextureUnits[i]);
            this.bindColorImage(i, true);
        }
        return;
    }

    public void bindColorImages(boolean main) {
        if (this.colorImageUnits != null) {
            for (int i = 0; i < this.usedColorBuffers; i++) {
                this.bindColorImage(i, main);
            }
        }
    }

    public void bindColorImage(int index, boolean main) {
        if (this.colorImageUnits != null && index >= 0 && index < this.colorImageUnits.length) {
            this.vulkanFramebuffer.bindImage(index, main, this.colorImageUnits[index]);
        }
        return;
    }

    public void copyDepthTexture(int unit, int width, int height) {
        for (int i = 0; i < this.usedDepthBuffers; i++) {
            if (this.depthTextureUnits[i] == unit) {
                RenderSystem.getDevice()
                        .createCommandEncoder()
                        .copyTextureToTexture(
                                this.vulkanFramebuffer.getDepthTarget().texture(),
                                this.vulkanFramebuffer.getDepth(i).texture(),
                                0,
                                0,
                                0,
                                0,
                                0,
                                width,
                                height);
                return;
            }
        }
        throw new IllegalArgumentException("Unknown shader depth texture unit: " + unit);
    }

    public void generateDepthMipmaps(boolean[] depthMipmapEnabled) {
        for (int i = 0; i < this.usedDepthBuffers; i++) {
            if (depthMipmapEnabled[i]) {
                this.vulkanFramebuffer.generateDepthMipmaps(i);
                this.vulkanFramebuffer.bindDepth(i, this.depthTextureUnits[i]);
            }
        }
        return;
    }

    public void generateColorMipmaps(boolean main, boolean[] colorMipmapEnabled) {
        for (int i = 0; i < this.usedColorBuffers; i++) {
            if (colorMipmapEnabled[i]) {
                this.vulkanFramebuffer.generateColorMipmaps(
                        main, i, this.colorFilterNearest[i] ? 9984 : 9987);
                if (main) {
                    this.vulkanFramebuffer.bindColor(i, this.colorTextureUnits[i]);
                }
            }
        }
        return;
    }

    public void genCompositeMipmap(int compositeMipmapSetting) {
        for (int i = 0; i < this.usedColorBuffers; i++) {
            if ((compositeMipmapSetting & 1 << i) != 0) {
                this.vulkanFramebuffer.generateColorMipmaps(true, i, 9987);
                this.vulkanFramebuffer.bindColor(i, this.colorTextureUnits[i]);
            }
        }
        return;
    }

    public void flipColorTextures(boolean[] toggleColorTextures) {
        for (int i = 0; i < this.usedColorBuffers; i++) {
            if (toggleColorTextures[i]) {
                this.flipColorTexture(i);
            }
        }
        return;
    }

    public void flipColorTexture(int index) {
        this.vulkanFramebuffer.flipColor(index);
        this.vulkanFramebuffer.bindColor(index, this.colorTextureUnits[index]);
        this.bindColorImage(index, true);
        this.vulkanFramebuffer.setDrawMain(false);
        return;
    }

    public void clearColorBuffers(boolean[] buffersClear, Vector4f[] clearColors) {
        this.vulkanFramebuffer.clearColors(buffersClear, clearColors);
        return;
    }

    public void clearDepthBuffer(Vector4f col) {
        this.vulkanFramebuffer.setDepthAttached(true);
        this.vulkanFramebuffer.clearDepth(Shaders.isShadowPass ? 1.0 : 0.0);
        return;
    }
}

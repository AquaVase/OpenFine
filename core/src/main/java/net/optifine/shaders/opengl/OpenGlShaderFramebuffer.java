package net.optifine.shaders.opengl;

import com.mojang.renderpearl.backend.opengl.OptiFineGlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.opengl.GlTextureView;
import com.mojang.renderpearl.backend.opengl.GlConst;

import net.optifine.shaders.*;
import net.optifine.shaders.backend.*;
import net.optifine.shaders.backend.ShaderRenderState;
import net.optifine.util.CompoundIntKey;
import net.optifine.util.CompoundKey;
import net.optifine.util.DynamicDimension;

import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.awt.Dimension;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class OpenGlShaderFramebuffer implements ShaderFramebufferBackend {
    public static int handleOf(IShadersFramebuffer framebuffer) {
        if (framebuffer == null) return 0;
        if (framebuffer instanceof ShadersFramebuffer shared)
            return shared.backend(OpenGlShaderFramebuffer.class).getGlFramebuffer();
        if (framebuffer instanceof FixedFramebuffer fixed) return fixed.getGlFramebuffer();
        throw new IllegalArgumentException(
                "Unknown OpenGL shader framebuffer: " + framebuffer.getClass().getName());
    }

    private static final Map<Integer, OpenGlShaderFramebuffer> FRAMEBUFFERS = new HashMap<>();
    private String name;
    private int width;
    private int height;
    private int usedColorBuffers;
    private int usedDepthBuffers;
    private int maxDrawBuffers;
    private boolean[] depthFilterNearest;
    private boolean[] depthFilterHardware;
    private boolean[] colorFilterNearest;
    private DynamicDimension[] colorBufferSizes;
    private int[] buffersFormat;
    private int[] colorTextureUnits;
    private int[] depthTextureUnits;
    private int[] colorImageUnits;
    private boolean separateDepthTarget;
    private int glFramebuffer;
    private OpenGlFramebuffer framebuffer;
    private final Vector4f inheritedClearColor = new Vector4f();
    private final DrawBuffers drawBuffers;
    private DrawBuffers activeDrawBuffers;
    private GpuTextureView[] drawColorTextures;
    private int[] drawColorTexturesMap;
    private boolean[] dirtyColorTextures;
    private final GpuTextureView[] attachedTextures;
    private final boolean[] attachmentsKnown;
    private Map<CompoundKey, FixedFramebuffer> fixedFramebuffers = new HashMap<>();

    private final ShadersFramebuffer owner;
    private final ShaderFramebufferConfig config;

    public OpenGlShaderFramebuffer(ShadersFramebuffer owner, ShaderFramebufferConfig config) {
        this.owner = owner;
        this.config = config;
        var name = config.name();
        var width = config.width();
        var height = config.height();
        var usedColorBuffers = config.colorCount();
        var usedDepthBuffers = config.depthCount();
        var maxDrawBuffers = config.maxDrawBuffers();
        var depthFilterNearest = config.depthFilterNearest();
        var depthFilterHardware = config.depthFilterHardware();
        var colorFilterNearest = config.colorFilterNearest();
        var colorBufferSizes = config.colorBufferSizes();
        var buffersFormat = config.buffersFormat();
        var colorTextureUnits = config.colorTextureUnits();
        var depthTextureUnits = config.depthTextureUnits();
        var colorImageUnits = config.colorImageUnits();
        var separateDepthTarget = config.separateDepthTarget();
        var drawBuffers = config.drawBuffers();
        this.name = name;
        this.width = width;
        this.height = height;
        this.usedColorBuffers = usedColorBuffers;
        this.usedDepthBuffers = usedDepthBuffers;
        this.maxDrawBuffers = maxDrawBuffers;
        this.attachedTextures = new GpuTextureView[maxDrawBuffers + 1];
        this.attachmentsKnown = new boolean[maxDrawBuffers + 1];
        this.invalidateAttachmentCache();
        this.depthFilterNearest = depthFilterNearest;
        this.depthFilterHardware = depthFilterHardware;
        this.colorFilterNearest = colorFilterNearest;
        this.colorBufferSizes = colorBufferSizes;
        this.buffersFormat = buffersFormat;
        this.colorTextureUnits = colorTextureUnits;
        this.depthTextureUnits = depthTextureUnits;
        this.colorImageUnits = colorImageUnits;
        this.drawBuffers = drawBuffers;
        this.separateDepthTarget = separateDepthTarget;
    }

    public OpenGlFramebuffer target() { return this.framebuffer; }

    private GpuTextureView depthTargetView() {
        var target = this.framebuffer.getDepthTarget();
        return target == null ? null : target.attachment();
    }

    private static int id(GpuTextureView view) {
        return view == null ? 0 : ((GlTextureView) view).glId();
    }

    private void configureDepth(OpenGlFramebuffer.Texture depth, int index) {
        OptiFineGlStateManager._bindTexture(id(depth.sampled()));
        GL30.glTexParameteri(3553, 10242, 33071);
        GL30.glTexParameteri(3553, 10243, 33071);
        int filter = index < this.depthFilterNearest.length && this.depthFilterNearest[index] ? 9728 : 9729;
        GL30.glTexParameteri(3553, 10241, filter);
        GL30.glTexParameteri(3553, 10240, filter);
        GL30.glTexParameteri(3553, 34892, index < this.depthFilterHardware.length && this.depthFilterHardware[index] ? 34894 : 0);
        GL30.glTexParameteriv(3553, 36422, new int[]{6403, 6403, 6403, 1});
    }

    private void configureColor(OpenGlFramebuffer.Texture color, int index) {
        OptiFineGlStateManager._bindTexture(id(color.sampled()));
        int format = this.buffersFormat[index];
        if (format == 10768 || format == 32855 || format == 35901) {
            // Preserve exact legacy storage when GpuFormat has no matching enum.
            for (int level = 0; level < color.texture().getMipLevels(); level++)
                GL30.glTexImage2D(3553, level, format, color.texture().getWidth(level), color.texture().getHeight(level),
                        0, GlConst.toGlExternalId(color.texture().getFormat()), GlConst.toGlType(color.texture().getFormat()), (ByteBuffer) null);
        }
        GL30.glTexParameteri(3553, 10242, 33071);
        GL30.glTexParameteri(3553, 10243, 33071);
        int filter = this.colorFilterNearest[index] ? 9728 : 9729;
        GL30.glTexParameteri(3553, 10241, filter);
        GL30.glTexParameteri(3553, 10240, filter);
    }

    public void setup() {
        this.delete();
        try {
            this.framebuffer = new OpenGlFramebuffer(RenderSystem.getDevice(), this.config);
            this.drawColorTextures = new GpuTextureView[this.usedColorBuffers];
            this.drawColorTexturesMap = new int[this.usedColorBuffers];
            this.dirtyColorTextures = new boolean[this.maxDrawBuffers];
            Arrays.fill(this.drawColorTexturesMap, -1);
            for (int i = 0; i < this.drawBuffers.limit(); i++) this.drawBuffers.put(i, 36064 + i);
            this.glFramebuffer = GL30.glGenFramebuffers();
            FRAMEBUFFERS.put(this.glFramebuffer, this);
            RenderSystem.getGlDevice().debugLabels().applyLabelFramebuffer(this.glFramebuffer, this.name);
            for (int i = 0; i < this.usedDepthBuffers; i++) this.configureDepth(this.framebuffer.getDepth(i), i);
            if (this.separateDepthTarget) this.configureDepth(this.framebuffer.getDepthTarget(), 0);
            for (int i = 0; i < this.usedColorBuffers; i++) {
                this.configureColor(this.framebuffer.getColor(true, i), i);
                this.configureColor(this.framebuffer.getColor(false, i), i);
            }
            this.bindFramebuffer();
            GL30.glDrawBuffers(0);
            GL30.glReadBuffer(0);
            this.setDepthTexture();
            this.setColorTextures(true);
            OptiFineGlStateManager._bindTexture(0);
            if (this.usedColorBuffers > 0) this.setDrawBuffers(this.drawBuffers);
            int status = GL30.glCheckFramebufferStatus(36160);
            if (status != 36053) throw new IllegalStateException("Error creating framebuffer " + this.name + ": " + status);
            SMCLog.info("Framebuffer created: " + this.name);
        } catch (RuntimeException | Error e) {
            this.delete();
            throw e;
        }
    }

    public void delete() {
        this.invalidateAttachmentCache();
        for (FixedFramebuffer fixed : this.fixedFramebuffers.values()) fixed.delete();
        this.fixedFramebuffers.clear();
        if (this.glFramebuffer != 0) {
            FRAMEBUFFERS.remove(this.glFramebuffer);
            OptiFineGlStateManager._glDeleteFramebuffers(this.glFramebuffer);
            this.glFramebuffer = 0;
        }
        if (this.framebuffer != null) { this.framebuffer.close(); this.framebuffer = null; }
        if (this.drawColorTextures != null) Arrays.fill(this.drawColorTextures, null);
        this.drawBuffers.position(0).fill(0);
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

    public GpuTexture getColorTexture(boolean main, int index) {
        return this.framebuffer.getColor(main, index).texture();
    }

    public GpuTexture getDepthTexture(int index) {
        var depth = index < 0 ? this.framebuffer.getDepthTarget() : this.framebuffer.getDepth(index);
        return depth == null ? null : depth.texture();
    }

    public int getColorCount() {
        return this.usedColorBuffers;
    }

    public int getGlFramebuffer() {
        return this.glFramebuffer;
    }

    public boolean exists() {
        return this.glFramebuffer != 0;
    }

    public void bindFramebuffer() {
        GlState.bindFramebuffer(this.owner);
    }

    public void setColorTextures(boolean main) {

        for (int i = 0; i < this.usedColorBuffers; i++) {
            this.setFramebufferTexture2D(
                    36160, 36064 + i, 3553, this.framebuffer.getColor(main, i).attachment(), 0);
        }
    }

    public void setDepthTexture() {

        this.setDepthTexture(this.depthTargetView());
    }

    public void unbindDepthTexture() {

        this.setDepthTexture(null);
    }

    public void setDepthTexture(GpuTextureView depthTex) {
        this.setFramebufferTexture2D(36160, 36096, 3553, depthTex, 0);
    }

    public void flipDepthTextures(int index, int index2) {

        this.framebuffer.flipDepth(index, index2);
    }

    public void flipDepthTarget() {

        this.framebuffer.flipDepthTarget();
    }

    public boolean isSeparateDepthTarget() {
        return this.separateDepthTarget;
    }

    public void setColorBuffersFiltering(int minFilter, int magFilter) {

        OptiFineGlStateManager._activeTexture(33984);

        for (int i = 0; i < this.usedColorBuffers; i++) {
            OptiFineGlStateManager._bindTexture(id(this.framebuffer.getColor(true, i).sampled()));
            GL11.glTexParameteri(3553, 10241, minFilter);
            GL11.glTexParameteri(3553, 10240, magFilter);
            OptiFineGlStateManager._bindTexture(id(this.framebuffer.getColor(false, i).sampled()));
            GL11.glTexParameteri(3553, 10241, minFilter);
            GL11.glTexParameteri(3553, 10240, magFilter);
        }

        OptiFineGlStateManager._bindTexture(0);
    }

    public void setFramebufferTexture2D(
            int target, int attachment, int texTarget, GpuTextureView texture, int level) {

        int colorIndex = attachment - 36064;
        if (this.isColorBufferIndex(colorIndex)) {
            if (this.colorBufferSizes[colorIndex] != null) {
                if (this.isColorExtendedIndex(colorIndex)) {
                    return;
                }

                texture = null;
            }

            this.drawColorTextures[colorIndex] = texture;
            if (colorIndex >= this.maxDrawBuffers) {
                int indexMapped = this.drawColorTexturesMap[colorIndex];
                if (!this.isDrawBufferIndex(indexMapped)) {
                    return;
                }

                attachment = 36064 + indexMapped;
            }
        }

        this.bindFramebuffer();
        this.attachTexture(target, attachment, texTarget, texture, level);
    }

    public static void invalidateAttachments(int framebuffer) {
        OpenGlShaderFramebuffer target = FRAMEBUFFERS.get(framebuffer);
        if (target != null) {
            target.invalidateAttachmentCache();
        }
    }

    public void invalidateAttachmentCache() {
        Arrays.fill(this.attachmentsKnown, false);
        Arrays.fill(this.attachedTextures, null);
    }

    private void attachTexture(int target, int attachment, int texTarget, GpuTextureView texture, int level) {
        if (texTarget != 3553 || level != 0) throw new IllegalArgumentException("Expected a managed level-zero 2D attachment view");
        int colorIndex = attachment - 36064;
        int index = attachment == 36096 ? this.maxDrawBuffers : colorIndex < this.maxDrawBuffers ? colorIndex : -1;
        if (index >= 0 && index < this.attachedTextures.length) {
            if (this.attachmentsKnown[index] && this.attachedTextures[index] == texture) return;
            GL30.glFramebufferTexture2D(target, attachment, 3553, id(texture), texture == null ? 0 : texture.baseMipLevel());
            this.attachedTextures[index] = texture;
            this.attachmentsKnown[index] = true;
        } else GL30.glFramebufferTexture2D(target, attachment, 3553, id(texture), texture == null ? 0 : texture.baseMipLevel());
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

    private void setDrawColorTexturesMap(int[] newColorTexturesMap) {
        this.bindFramebuffer();

        for (int i = 0; i < this.maxDrawBuffers; i++) {
            if (this.dirtyColorTextures[i]) {
                GpuTextureView texture = this.drawColorTextures[i];
                this.attachTexture(36160, 36064 + i, 3553, texture, 0);
                this.dirtyColorTextures[i] = false;
            }
        }

        this.drawColorTexturesMap = newColorTexturesMap;

        for (int i = this.maxDrawBuffers; i < this.drawColorTexturesMap.length; i++) {
            int ai = this.drawColorTexturesMap[i];
            if (ai >= 0) {
                GpuTextureView texture = this.drawColorTextures[i];
                this.attachTexture(36160, 36064 + ai, 3553, texture, 0);
                this.dirtyColorTextures[ai] = true;
            }
        }
    }

    @Override
    public void setDrawBuffers(DrawBuffers drawBuffersIn) {
        if (drawBuffersIn == null) {
            drawBuffersIn = Shaders.emptyDrawBuffers();
        }

        this.setDrawColorTexturesMap(drawBuffersIn.getAttachmentMappings());
        this.activeDrawBuffers = drawBuffersIn;
        this.bindFramebuffer();
        GL30.glDrawBuffers(drawBuffersIn.getGlDrawBuffers());
        Shaders.checkGLError("setDrawBuffers");
    }

    public void setDrawBuffers() {
        this.setDrawBuffers(this.drawBuffers);
    }

    @Override
    public DrawBuffers getDrawBuffers() {
        return this.activeDrawBuffers;
    }

    public void bindDepthTextures(int[] depthTextureImageUnits) {

        for (int i = 0; i < this.usedDepthBuffers; i++) {
            OptiFineGlStateManager._activeTexture(33984 + depthTextureImageUnits[i]);
              OptiFineGlStateManager.bindSampler(depthTextureImageUnits[i], 0);
            OptiFineGlStateManager._bindTexture(id(this.framebuffer.getDepth(i).sampled()));
        }

        OptiFineGlStateManager._activeTexture(33984);
    }

    public void bindColorTextures(int startColorBuffer) {

        for (int i = startColorBuffer; i < this.usedColorBuffers; i++) {
            OptiFineGlStateManager._activeTexture(33984 + this.colorTextureUnits[i]);
              OptiFineGlStateManager.bindSampler(this.colorTextureUnits[i], 0);
            OptiFineGlStateManager._bindTexture(id(this.framebuffer.getColor(true, i).sampled()));
            this.bindColorImage(i, true);
        }
    }

    public void bindColorImages(boolean main) {
        if (this.colorImageUnits != null) {
            for (int i = 0; i < this.usedColorBuffers; i++) {
                this.bindColorImage(i, main);
            }
        }
    }

    public void bindColorImage(int index, boolean main) {

        if (this.colorImageUnits != null) {
            if (index >= 0 && index < this.colorImageUnits.length) {
                int imageFormat = Shaders.getImageFormat(this.buffersFormat[index]);
                OptiFineGlStateManager.bindImageTexture(
                        this.colorImageUnits[index],
                        id(this.framebuffer.getColor(main, index).sampled()),
                        0,
                        false,
                        0,
                        35002,
                        imageFormat);
            }

            OptiFineGlStateManager._activeTexture(33984);
        }
    }

    @Override
    public void copyDepthTexture(int unit, int width, int height) {
        for (int i = 0; i < this.usedDepthBuffers; i++) {
            if (this.depthTextureUnits[i] == unit) {
                var source = this.framebuffer.getDepthTarget();
                var destination = this.framebuffer.getDepth(i);
                if (source != destination) RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
                        source.texture(), destination.texture(), 0, 0, 0, 0, 0, width, height);
                this.bindFramebuffer();
                return;
            }
        }
        throw new IllegalArgumentException("Unknown shader depth texture unit: " + unit);
    }

    public void generateDepthMipmaps(boolean[] depthMipmapEnabled) {

        for (int i = 0; i < this.usedDepthBuffers; i++) {
            if (depthMipmapEnabled[i]) {
                OptiFineGlStateManager._activeTexture(33984 + this.depthTextureUnits[i]);
                OptiFineGlStateManager._bindTexture(id(this.framebuffer.getDepth(i).sampled()));
                GL30.glGenerateMipmap(3553);
                GL30.glTexParameteri(3553, 10241, this.depthFilterNearest[i] ? 9984 : 9987);
            }
        }

        OptiFineGlStateManager._activeTexture(33984);
    }

    public void generateColorMipmaps(boolean main, boolean[] colorMipmapEnabled) {

        for (int i = 0; i < this.usedColorBuffers; i++) {
            if (colorMipmapEnabled[i]) {
                OptiFineGlStateManager._activeTexture(33984 + this.colorTextureUnits[i]);
                OptiFineGlStateManager._bindTexture(id(this.framebuffer.getColor(main, i).sampled()));
                GL30.glGenerateMipmap(3553);
                GL30.glTexParameteri(3553, 10241, this.colorFilterNearest[i] ? 9984 : 9987);
            }
        }

        OptiFineGlStateManager._activeTexture(33984);
    }

    public void genCompositeMipmap(int compositeMipmapSetting) {

        if (Shaders.hasGlGenMipmap) {
            for (int i = 0; i < this.usedColorBuffers; i++) {
                if ((compositeMipmapSetting & 1 << i) != 0) {
                    OptiFineGlStateManager._activeTexture(33984 + this.colorTextureUnits[i]);
                    OptiFineGlStateManager._bindTexture(id(this.framebuffer.getColor(true, i).sampled()));
                    GL30.glTexParameteri(3553, 10241, 9987);
                    GL30.glGenerateMipmap(3553);
                }
            }

            OptiFineGlStateManager._activeTexture(33984);
        }
    }

    public void flipColorTextures(boolean[] toggleColorTextures) {

        for (int i = 0; i < this.usedColorBuffers; i++) {
            if (toggleColorTextures[i]) {
                this.flipColorTexture(i);
            }
        }
    }

    public void flipColorTexture(int index) {

        this.framebuffer.flipColor(index);
        OptiFineGlStateManager._activeTexture(33984 + this.colorTextureUnits[index]);
        OptiFineGlStateManager._bindTexture(id(this.framebuffer.getColor(true, index).sampled()));
        this.bindColorImage(index, true);
        this.setFramebufferTexture2D(
                36160, 36064 + index, 3553, this.framebuffer.getColor(false, index).attachment(), 0);
        OptiFineGlStateManager._activeTexture(33984);
    }

    public void clearColorBuffers(boolean[] buffersClear, Vector4f[] clearColors) {
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        for (int i = 0; i < this.usedColorBuffers; i++) if (buffersClear[i]) {
            if (clearColors[i] != null) this.inheritedClearColor.set(clearColors[i]);
            encoder.clearColorTexture(this.framebuffer.getColor(true, i).texture(), this.inheritedClearColor);
            if (this.framebuffer.isColorChanged(i)) encoder.clearColorTexture(this.framebuffer.getColor(false, i).texture(), this.inheritedClearColor);
            this.setFramebufferTexture2D(36160, 36064 + i, 3553, this.framebuffer.getColor(true, i).attachment(), 0);
        }
        this.bindFramebuffer();
    }

    public void clearDepthBuffer(Vector4f col) {
        this.inheritedClearColor.set(col);
        var depth = this.framebuffer.getDepthTarget();
        if (depth != null) RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(depth.texture(), Shaders.isShadowPass ? 1.0 : 0.0);
        this.setDepthTexture();
    }

    @Override
    public String toString() {
        return this.name
                + ", width: "
                + this.width
                + ", height: "
                + this.height
                + ", usedColorBuffers: "
                + this.usedColorBuffers
                + ", usedDepthBuffers: "
                + this.usedDepthBuffers
                + ", maxDrawBuffers: "
                + this.maxDrawBuffers
                + ", glFramebuffer: "
                + this.glFramebuffer;
    }

    public FixedFramebuffer getFixedFramebuffer(
            int width, int height, DrawBuffers dbs, boolean main) {
        IntBuffer glDbs = dbs.getGlDrawBuffers();
        int dbsLen = dbs.limit();
        GpuTextureView[] views = new GpuTextureView[dbsLen];
        int[] glAtts = new int[dbsLen];

        for (int i = 0; i < views.length; i++) {
            int att = dbs.get(i);
            int ix = att - 36064;
            if (this.isColorBufferIndex(ix)) {
                views[i] = this.framebuffer.getColor(main, ix).attachment();
                glAtts[i] = glDbs.get(i);
            }
        }

        CompoundKey key = new CompoundKey(width, height, new CompoundKey(views), new CompoundIntKey(glAtts));
        FixedFramebuffer ff = this.fixedFramebuffers.get(key);
        if (ff == null) {
            String fixedName = this.name + "/" + width + "x" + height;
            ff =
                    new FixedFramebuffer(
                            fixedName,
                            width,
                            height,
                            views,
                            glAtts,
                            this.depthFilterNearest.length != 0 && this.depthFilterNearest[0],
                            this.depthFilterHardware.length != 0 && this.depthFilterHardware[0]);
            ff.setup();
            this.fixedFramebuffers.put(key, ff);
        }

        return ff;
    }
}

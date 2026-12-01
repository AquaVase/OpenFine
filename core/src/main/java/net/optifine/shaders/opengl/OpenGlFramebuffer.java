package net.optifine.shaders.opengl;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import net.optifine.shaders.backend.LegacyTextureFormats;
import net.optifine.shaders.backend.ShaderFramebufferConfig;

/** Owns attachment objects; flips change references, never resource ownership. */
public final class OpenGlFramebuffer implements AutoCloseable {
    private final Texture[][] colors;
    private final Texture[] depths;
    private Texture depthTarget;
    private final boolean separateDepthTarget;
    private final boolean[] flipped;
    private final boolean[] changed;
    private final List<Texture> owned = new ArrayList<>();
    private boolean closed;

    public OpenGlFramebuffer(GpuDevice device, ShaderFramebufferConfig config) {
        this.colors = new Texture[2][config.colorCount()];
        this.depths = new Texture[config.depthCount()];
        this.flipped = new boolean[config.colorCount()];
        this.changed = new boolean[config.colorCount()];
        this.separateDepthTarget = config.separateDepthTarget();
        try {
            for (int i = 0; i < config.colorCount(); i++) {
                Dimension size = config.colorBufferSizes()[i] == null
                        ? new Dimension(config.width(), config.height())
                        : config.colorBufferSizes()[i].getDimension(config.width(), config.height());
                GpuFormat format = colorFormat(config.buffersFormat()[i]);
                this.colors[0][i] = this.create(device, config.name() + " color" + i + "/A", format, size.width, size.height);
                this.colors[1][i] = this.create(device, config.name() + " color" + i + "/B", format, size.width, size.height);
            }
            for (int i = 0; i < config.depthCount(); i++)
                this.depths[i] = this.create(device, config.name() + " depth" + i, GpuFormat.D32_FLOAT, config.width(), config.height());
            if (config.separateDepthTarget())
                this.depthTarget = this.create(device, config.name() + " depthTarget", GpuFormat.D32_FLOAT, config.width(), config.height());
            else if (this.depths.length != 0) this.depthTarget = this.depths[0];
        } catch (RuntimeException | Error e) {
            this.close();
            throw e;
        }
    }

    static GpuFormat colorFormat(int legacyFormat) {
        // Legacy packed storage is configured by the GL adapter after creating the
        // managed object. These formats describe its transfer/sampling components.
        return switch (legacyFormat) {
            case 10768 -> GpuFormat.RGB8_UNORM;
            case 32855 -> GpuFormat.RGBA8_UNORM;
            case 35901 -> GpuFormat.RGB32_FLOAT;
            default -> LegacyTextureFormats.decode(legacyFormat);
        };
    }

    private Texture create(GpuDevice device, String label, GpuFormat format, int width, int height) {
        Texture result = createTexture(device, label, format, width, height, true);
        this.owned.add(result);
        return result;
    }

    public static Texture createTexture(GpuDevice device, String label, GpuFormat format, int width, int height, boolean mipmaps) {
        if (width < 1 || height < 1) throw new IllegalArgumentException("Invalid shader attachment size: " + width + "x" + height);
        int levels = mipmaps ? 32 - Integer.numberOfLeadingZeros(Math.max(width, height)) : 1;
        int usage = GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT;
        GpuTexture texture = device.createTexture(label, usage, format, width, height, 1, levels);
        GpuTextureView sampled = null, attachment = null;
        try {
            sampled = device.createTextureView(texture);
            attachment = device.createTextureView(texture, 0, 1);
            return new Texture(texture, sampled, attachment);
        } catch (RuntimeException | Error e) {
            if (attachment != null) attachment.close();
            if (sampled != null) sampled.close();
            texture.close();
            throw e;
        }
    }

    public Texture getColor(boolean main, int index) { this.checkOpen(); return this.colors[main != this.flipped[index] ? 0 : 1][index]; }
    public Texture getDepth(int index) { this.checkOpen(); return this.depths[index]; }
    public Texture getDepthTarget() { this.checkOpen(); return this.depthTarget; }
    public boolean isColorChanged(int index) { this.checkOpen(); return this.changed[index]; }
    public void flipColor(int index) { this.checkOpen(); this.flipped[index] = !this.flipped[index]; this.changed[index] = true; }

    public void flipDepth(int first, int second) {
        this.checkOpen();
        Texture temp = this.depths[first]; this.depths[first] = this.depths[second]; this.depths[second] = temp;
        if (!this.separateDepthTarget) this.depthTarget = this.depths[0];
    }

    public void flipDepthTarget() {
        this.checkOpen();
        if (this.separateDepthTarget) {
            Texture temp = this.depthTarget; this.depthTarget = this.depths[0]; this.depths[0] = temp;
        }
    }

    private void checkOpen() { if (this.closed) throw new IllegalStateException("Shader framebuffer attachments are closed"); }

    @Override public void close() {
        if (!this.closed) {
            this.closed = true;
            for (Texture texture : this.owned) texture.close();
            this.owned.clear();
        }
    }

    public record Texture(GpuTexture texture, GpuTextureView sampled, GpuTextureView attachment) implements AutoCloseable {
        @Override public void close() {
            attachment.close();
            sampled.close();
            texture.close();
        }
    }
}

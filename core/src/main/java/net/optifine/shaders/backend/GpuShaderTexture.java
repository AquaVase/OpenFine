package net.optifine.shaders.backend;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import net.optifine.texture.InternalFormat;
import net.optifine.texture.PixelFormat;
import net.optifine.texture.PixelType;
import org.lwjgl.system.MemoryUtil;

/** Common texture ownership and uploads; only the final legacy shader binding is native. */
public final class GpuShaderTexture implements ShaderTextureResource {
    private final ShaderTextureBackend bindings;
    private final GpuSampler sampler;
    private GpuTexture texture;
    private GpuTextureView view;

    public GpuShaderTexture(GpuDevice device, ShaderTextureBackend bindings, String label,
            GpuFormat format, int width, int height, GpuSampler sampler) {
        this.bindings = bindings;
        this.sampler = sampler;
        this.texture = device.createTexture(label,
                GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_COPY_DST,
                format, width, height, 1, 1);
        try {
            this.view = device.createTextureView(this.texture);
        } catch (RuntimeException | Error e) {
            this.close();
            throw e;
        }
    }

    public static GpuShaderTexture noise(ShaderTextureBackend bindings, int width, int height, byte[] rgb) {
        if (width < 1 || height < 1 || rgb.length != Math.multiplyExact(Math.multiplyExact(width, height), 3))
            throw new IllegalArgumentException("Invalid noise texture extent or RGB data");
        var device = RenderSystem.getDevice();
        var sampler = RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.REPEAT,
                FilterMode.LINEAR, FilterMode.LINEAR, false);
        var resource = new GpuShaderTexture(device, bindings, "HFNoise", GpuFormat.RGBA8_UNORM, width, height, sampler);
        try (var pixels = new NativeImage(width, height, false)) {
            int index = 0;
            for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
                int red = rgb[index++] & 255, green = rgb[index++] & 255, blue = rgb[index++] & 255;
                pixels.setPixelABGR(x, y, 0xFF000000 | blue << 16 | green << 8 | red);
            }
            device.createCommandEncoder().writeToTexture(resource.texture(), pixels);
            return resource;
        } catch (RuntimeException | Error e) {
            resource.close();
            throw e;
        }
    }

    public static GpuShaderTexture raw2D(ShaderTextureBackend bindings, InternalFormat storage,
            int width, int height, PixelFormat pixelFormat, PixelType pixelType, ByteBuffer data, boolean blur, boolean clamp) {
        var device = RenderSystem.getDevice();
        var format = LegacyTextureFormats.decode(storage.getId());
        var address = clamp ? AddressMode.CLAMP_TO_EDGE : AddressMode.REPEAT;
        var filter = blur ? FilterMode.LINEAR : FilterMode.NEAREST;
        var sampler = RenderSystem.getSamplerCache().getSampler(address, address, filter, filter, false);
        ByteBuffer pixels = ShaderTextureData.convert(format, storage, pixelFormat, pixelType, data, width, height, 1);
        GpuShaderTexture resource = null;
        try {
            resource = new GpuShaderTexture(device, bindings, "OptiFine raw TEXTURE_2D", format, width, height, sampler);
            device.createCommandEncoder().writeToTexture(resource.texture(), pixels, 0, 0, 0, 0, width, height);
            return resource;
        } catch (RuntimeException | Error e) {
            if (resource != null) resource.close();
            throw e;
        } finally {
            MemoryUtil.memFree(pixels);
        }
    }

    public GpuTexture texture() {
        if (this.texture == null) throw new IllegalStateException("Shader texture is closed");
        return this.texture;
    }

    @Override public int legacyId() { return this.texture == null ? 0 : this.bindings.legacyId(this.texture); }

    @Override public void bind(int unit) {
        this.texture();
        this.bindings.bindTextureView(unit, this.view, this.sampler);
    }

    @Override public void close() {
        if (this.view != null) { this.view.close(); this.view = null; }
        if (this.texture != null) { this.texture.close(); this.texture = null; }
        // Samplers are borrowed from Minecraft's device-owned cache.
    }
}

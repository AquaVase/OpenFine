package net.optifine.shaders.backend;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.GpuFence;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import java.nio.ByteOrder;

/** Reusable one-pixel depth transfers using only Minecraft's device API. */
public final class ShaderDepthReadback implements AutoCloseable {
    private final GpuDevice device;
    private GpuBuffer buffer;
    private GpuFence pending;
    private float lastValue = 0.5F;
    private boolean closed;

    public ShaderDepthReadback(GpuDevice device) { this.device = device; }

    public float read(GpuTexture texture, int x, int y, boolean asynchronous) {
        if (this.closed) throw new IllegalStateException("Shader depth readback is closed");
        if (texture.getFormat() != com.mojang.renderpearl.api.GpuFormat.D32_FLOAT)
            throw new IllegalArgumentException("Shader depth readback requires a 32-bit depth texture");
        if (this.pending != null) {
            if (!this.pending.awaitCompletion(asynchronous ? 0L : 5_000_000_000L)) {
                if (asynchronous) return this.lastValue;
                throw new IllegalStateException("Center depth readback timed out");
            }
            this.consume();
        }
        if (this.buffer == null) this.buffer = this.device.createBuffer(() -> "OptiFine center depth readback",
                GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ, Float.BYTES);
        var encoder = this.device.createCommandEncoder();
        encoder.copyTextureToBuffer(texture, this.buffer, 0, () -> {}, 0, x, y, 1, 1);
        this.pending = encoder.createFence();
        if (!asynchronous) {
            encoder.submit();
            if (!this.pending.awaitCompletion(5_000_000_000L)) throw new IllegalStateException("Center depth readback timed out");
            this.consume();
        }
        return this.lastValue;
    }

    private void consume() {
        try (var mapping = this.buffer.map(true, false)) {
            this.lastValue = mapping.data().order(ByteOrder.nativeOrder()).getFloat(0);
        } finally {
            this.pending.close();
            this.pending = null;
        }
    }

    @Override public void close() {
        if (!this.closed) {
            this.closed = true;
            if (this.pending != null) { this.pending.close(); this.pending = null; }
            if (this.buffer != null) { this.buffer.close(); this.buffer = null; }
        }
    }
}

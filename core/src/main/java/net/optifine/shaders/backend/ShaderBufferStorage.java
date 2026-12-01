package net.optifine.shaders.backend;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.device.GpuDevice;
import java.nio.ByteBuffer;

/** Device-owned storage shared by the native region draw adapters. */
public final class ShaderBufferStorage implements AutoCloseable {
    private final GpuDevice device;
    private final String label;
    private GpuBuffer buffer;

    public ShaderBufferStorage(GpuDevice device, String label, long bytes) {
        this.device = device;
        this.label = label;
        this.buffer = this.allocate(bytes);
    }

    private GpuBuffer allocate(long bytes) {
        return this.device.createBuffer(() -> this.label,
                GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_SRC | GpuBuffer.USAGE_COPY_DST, bytes);
    }

    public GpuBuffer buffer() {
        if (this.buffer == null) throw new IllegalStateException("Shader buffer is closed: " + this.label);
        return this.buffer;
    }

    public void upload(long offset, ByteBuffer data) {
        this.device.createCommandEncoder().writeToBuffer(this.buffer().slice(offset, data.remaining()), data);
    }

    public void copy(long source, long destination, long bytes) {
        this.device.createCommandEncoder().copyToBuffer(this.buffer().slice(source, bytes), this.buffer().slice(destination, bytes));
    }

    public void resize(long preservedBytes, long bytes) {
        GpuBuffer previous = this.buffer();
        if (preservedBytes < 0 || preservedBytes > previous.size() || preservedBytes > bytes)
            throw new IllegalArgumentException("Invalid preserved shader buffer range");
        GpuBuffer replacement = this.allocate(bytes);
        try {
            if (preservedBytes != 0) this.device.createCommandEncoder().copyToBuffer(
                    previous.slice(0, preservedBytes), replacement.slice(0, preservedBytes));
        } catch (RuntimeException | Error e) {
            replacement.close();
            throw e;
        }
        this.buffer = replacement;
        previous.close();
    }

    @Override public void close() {
        if (this.buffer != null) {
            this.buffer.close();
            this.buffer = null;
        }
    }
}

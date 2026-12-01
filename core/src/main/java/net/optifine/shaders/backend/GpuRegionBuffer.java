package net.optifine.shaders.backend;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.backend.api.RenderPassBackend;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;

/** Region transfers and draws use Minecraft's device and render-pass contracts on both APIs. */
public final class GpuRegionBuffer implements RegionBuffer {
    private final ShaderBufferStorage storage;

    public GpuRegionBuffer(String label, long bytes, int vertices, PrimitiveTopology topology) {
        this.storage = new ShaderBufferStorage(RenderSystem.getDevice(), label, bytes);
        try {
            // VboRegion's offsets are byte offsets for 32-bit sequential indices.
            RenderSystem.getSequentialBuffer(topology).ensureStorage(Math.max(topology.indexCount(vertices), 65536));
        } catch (RuntimeException | Error e) {
            this.storage.close();
            throw e;
        }
    }

    @Override public boolean requiresRenderPass() { return true; }
    @Override public void bindVertexArray() {}
    @Override public void bindBuffer() {}
    @Override public void unbindBuffer() {}
    @Override public void upload(long offset, ByteBuffer data) { this.storage.upload(offset, data); }
    @Override public void copy(long source, long destination, long size) { this.storage.copy(source, destination, size); }
    @Override public void resize(long oldSize, long newSize, int vertices, PrimitiveTopology topology) {
        RenderSystem.getSequentialBuffer(topology).ensureStorage(Math.max(topology.indexCount(vertices), 65536));
        this.storage.resize(oldSize, newSize);
    }

    @Override public IntBuffer draw(RenderPassBackend pass, ChunkSectionLayer layer, PrimitiveTopology topology,
            int positionTop, PointerBuffer indices, IntBuffer counts, IntBuffer parameters) {
        if (pass == null) throw new IllegalStateException("Region drawing requires an active render pass");
        var sequential = RenderSystem.getSequentialBuffer(topology);
        int indexCount = topology.indexCount(positionTop);
        if (!sequential.hasStorage(indexCount)) throw new IllegalStateException("Region indices must be uploaded before the render pass");
        pass.setVertexBuffer(0, this.storage.buffer().slice());
        pass.setIndexBuffer(sequential.getBuffer(indexCount), sequential.type());
        var info = RenderSystem.getDevice().getDeviceInfo();
        int drawCount = counts.remaining();
        if (info.features().multiDrawDirectSeparate() && drawCount > 1) {
            if (parameters == null || parameters.capacity() < drawCount) {
                IntBuffer replacement = MemoryUtil.memAllocInt(drawCount);
                MemoryUtil.memFree(parameters);
                parameters = replacement;
            }
            parameters.clear();
            for (int i = 0; i < drawCount; i++) parameters.put(0);
            parameters.flip();
            pass.multiDrawIndexed(indices, counts, parameters, drawCount);
        } else if (info.features().multiDrawDirectInterleaved() && drawCount > 1) {
            int batch = Math.min(drawCount, info.limits().maxMultiDrawDirectInterleavedDrawCount());
            if (parameters == null || parameters.capacity() < batch * 3) {
                IntBuffer replacement = MemoryUtil.memAllocInt(batch * 3);
                MemoryUtil.memFree(parameters);
                parameters = replacement;
            }
            for (int start = 0; start < drawCount; start += batch) {
                parameters.clear();
                int end = Math.min(start + batch, drawCount);
                for (int i = start; i < end; i++) parameters.put(Math.toIntExact(indices.get(i) / 4L)).put(counts.get(i)).put(0);
                parameters.flip();
                pass.multiDrawIndexed(parameters, 1, 0, end - start);
            }
        } else {
            for (int i = 0; i < drawCount; i++) pass.drawIndexed(counts.get(i), 1, Math.toIntExact(indices.get(i) / 4L), 0, 0);
        }
        return parameters;
    }

    @Override public void close() { this.storage.close(); }
}

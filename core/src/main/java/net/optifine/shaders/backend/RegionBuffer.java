package net.optifine.shaders.backend;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.backend.api.RenderPassBackend;

import net.minecraft.client.renderer.chunk.ChunkSectionLayer;

import org.lwjgl.PointerBuffer;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

/** Native storage for the common region allocator; transfer/draw restrictions are explicit. */
public interface RegionBuffer extends AutoCloseable {
    boolean requiresRenderPass();

    void upload(long offset, ByteBuffer data);

    void copy(long source, long destination, long size);

    void resize(long oldSize, long newSize, int vertexCapacity, PrimitiveTopology topology);

    void bindVertexArray();

    void bindBuffer();

    void unbindBuffer();

    IntBuffer draw(
            RenderPassBackend pass,
            ChunkSectionLayer layer,
            PrimitiveTopology topology,
            int positionTop,
            PointerBuffer indices,
            IntBuffer counts,
            IntBuffer parameters);

    @Override
    void close();
}

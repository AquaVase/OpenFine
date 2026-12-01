package net.optifine.render;

import net.optifine.shaders.backend.ShaderBackends;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.api.RenderPassBackend;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.ChunkPos;
import net.optifine.util.GpuMemory;
import net.optifine.util.LinkedList;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;

public class VboRegion {
    private ChunkPos chunkPos;
    private ChunkSectionLayer layer;
    private net.optifine.shaders.backend.RegionBuffer storage;
    private boolean closed;
    private int capacity = 4096;
    private int positionTop = 0;
    private int sizeUsed;
    private LinkedList<VboRange> rangeList = new LinkedList<>();
    private VboRange compactRangeLast;
    private final ConcurrentLinkedQueue<VboRange> pendingReleases = new ConcurrentLinkedQueue<>();
    private PointerBuffer bufferIndexVertex;
    private IntBuffer bufferCountVertex;
    private IntBuffer bufferDrawParameters;
    private final int vertexBytes = DefaultVertexFormat.BLOCK.getVertexSize();
    private PrimitiveTopology drawMode = PrimitiveTopology.QUADS;

    public VboRegion(ChunkPos chunkPos, ChunkSectionLayer layer) {
        this.chunkPos = chunkPos; this.layer = layer;
        this.storage = ShaderBackends.get().createRegionBuffer(
            "VboRegion " + this, this.toBytes(this.capacity), this.capacity, this.drawMode);
        GpuMemory.bufferAllocated(this.toBytes(this.capacity));
    }

    public void bufferData(ByteBuffer data, VboRange range) {
        if (!this.closed) {
            int posOld = range.getPosition();
            int sizeOld = range.getSize();
            int sizeNew = this.toVertex(data.limit());
            if (sizeNew <= 0) {
                if (posOld >= 0) {
                    range.setPosition(-1);
                    range.setSize(0);
                    this.rangeList.remove(range.getNode());
                    this.sizeUsed -= sizeOld;
                    if (this.rangeList.isEmpty()) {
                        this.positionTop = 0;
                        this.compactRangeLast = null;
                    }
                }
            } else {
                if (sizeNew > sizeOld) {
                    range.setPosition(this.positionTop);
                    range.setSize(sizeNew);
                    this.positionTop += sizeNew;
                    if (posOld >= 0) {
                        this.rangeList.remove(range.getNode());
                    }

                    this.rangeList.addLast(range.getNode());
                }

                range.setSize(sizeNew);
                this.sizeUsed += sizeNew - sizeOld;
                this.checkVboSize(range.getPositionNext());
                long positionBytes = this.toBytes(range.getPosition());
                this.storage.upload(positionBytes, data);
                if (this.positionTop > this.sizeUsed * 11 / 10) {
                    this.compactRanges(1);
                }
            }
        }
    }

    private void compactRanges(int countMax) {
        if (!this.rangeList.isEmpty()) {
            VboRange range = this.compactRangeLast;
            if (range == null || !this.rangeList.contains(range.getNode())) {
                range = this.rangeList.getFirst().getItem();
            }

            int posCompact = range.getPosition();
            VboRange rangePrev = range.getPrev();
            if (rangePrev == null) {
                posCompact = 0;
            } else {
                posCompact = rangePrev.getPositionNext();
            }

            int count = 0;

            while (range != null && count < countMax) {
                count++;
                if (range.getPosition() == posCompact) {
                    posCompact += range.getSize();
                    range = range.getNext();
                } else {
                    int sizeFree = range.getPosition() - posCompact;
                    if (range.getSize() <= sizeFree) {
                        this.copyVboData(range.getPosition(), posCompact, range.getSize());
                        range.setPosition(posCompact);
                        posCompact += range.getSize();
                        range = range.getNext();
                    } else {
                        this.checkVboSize(this.positionTop + range.getSize());
                        this.copyVboData(range.getPosition(), this.positionTop, range.getSize());
                        range.setPosition(this.positionTop);
                        this.positionTop = this.positionTop + range.getSize();
                        VboRange rangeNext = range.getNext();
                        this.rangeList.remove(range.getNode());
                        this.rangeList.addLast(range.getNode());
                        range = rangeNext;
                    }
                }
            }

            if (range == null) {
                this.positionTop = this.rangeList.getLast().getItem().getPositionNext();
            }

            this.compactRangeLast = range;
        }
    }

    private void checkRanges() {
        int count = 0;
        int size = 0;

        for (VboRange range = this.rangeList.getFirst().getItem(); range != null; range = range.getNext()) {
            count++;
            size += range.getSize();
            if (range.getPosition() < 0 || range.getSize() <= 0 || range.getPositionNext() > this.positionTop) {
                throw new RuntimeException("Invalid range: " + range);
            }

            VboRange rangePrev = range.getPrev();
            if (rangePrev != null && range.getPosition() < rangePrev.getPositionNext()) {
                throw new RuntimeException("Invalid range: " + range);
            }

            VboRange rangeNext = range.getNext();
            if (rangeNext != null && range.getPositionNext() > rangeNext.getPosition()) {
                throw new RuntimeException("Invalid range: " + range);
            }
        }

        if (count != this.rangeList.getSize()) {
            throw new RuntimeException("Invalid count: " + count + " <> " + this.rangeList.getSize());
        }

        if (size != this.sizeUsed) {
            throw new RuntimeException("Invalid size: " + size + " <> " + this.sizeUsed);
        }
    }

    private void checkVboSize(int sizeMin) {
        if (this.capacity < sizeMin) {
            this.expandVbo(sizeMin);
        }
    }

    private void copyVboData(int from, int to, int size) { this.storage.copy(this.toBytes(from),this.toBytes(to),this.toBytes(size)); }

    private void expandVbo(int sizeMin) {
        int next = this.capacity * 6 / 4;
        while (next < sizeMin) next = next * 6 / 4;
        long previous = this.toBytes(this.capacity), bytes = this.toBytes(next);
        this.storage.resize(previous,bytes,next,this.drawMode);
        GpuMemory.bufferAllocated(bytes); GpuMemory.bufferFreed(previous);
        this.capacity = next;
    }

    public void bindVertexArray() { this.storage.bindVertexArray(); }

    public void bindBuffer() { this.storage.bindBuffer(); }

    public void drawArrays(PrimitiveTopology drawMode, VboRange range) {
        if (this.isClosed()) {
            return;
        }
        if (this.drawMode != drawMode) {
            if (this.bufferIndexVertex != null && this.bufferIndexVertex.position() > 0) {
                throw new IllegalArgumentException("Mixed region draw modes: " + this.drawMode + " != " + drawMode);
            }

            this.drawMode = drawMode;
        }

        this.ensureDrawCapacity();
        int indexSize = 4;
        int pos = drawMode.indexCount(range.getPosition()) * indexSize;
        this.bufferIndexVertex.put(pos);
        int count = drawMode.indexCount(range.getSize());
        this.bufferCountVertex.put(count);
    }

    private void ensureDrawCapacity() {
        if (this.bufferIndexVertex != null && this.bufferIndexVertex.hasRemaining()) {
            return;
        }
        int capacity = this.bufferIndexVertex == null ? 64 : Math.multiplyExact(this.bufferIndexVertex.capacity(), 2);
        PointerBuffer indices = MemoryUtil.memAllocPointer(capacity);
        IntBuffer counts;
        try {
            counts = MemoryUtil.memAllocInt(capacity);
        } catch (Throwable throwable) {
            MemoryUtil.memFree(indices);
            throw throwable;
        }
        if (this.bufferIndexVertex != null) {
            indices.put(this.bufferIndexVertex.duplicate().flip());
            counts.put(this.bufferCountVertex.duplicate().flip());
            MemoryUtil.memFree(this.bufferIndexVertex);
            MemoryUtil.memFree(this.bufferCountVertex);
        }
        this.bufferIndexVertex = indices;
        this.bufferCountVertex = counts;
    }

    public void prepareDraw() {
        if (this.isClosed()) {
            return;
        }
        VboRange range;
        while ((range = this.pendingReleases.poll()) != null) {
            this.bufferData(SectionDrawData.emptyBuffer, range);
        }

        if (this.storage.requiresRenderPass() && this.positionTop > this.sizeUsed * 11 / 10) {
            this.compactRanges(1);
        }
    }

    public void releaseRange(VboRange range) {
        if (!this.isClosed()) {
            this.pendingReleases.add(range);
        }
    }

    public boolean isClosed() { return this.closed; }

    public void finishDraw() { this.finishDraw(null); }

    public void finishDraw(RenderPassBackend pass) {
        this.bufferIndexVertex.flip(); this.bufferCountVertex.flip();
        if (this.storage.requiresRenderPass()) {
            var info = RenderSystem.getDevice().getDeviceInfo();
            int count = this.bufferCountVertex.remaining();
            if (info.features().multiDrawDirectInterleaved() && count > 1) {
                int ints = Math.min(count, info.limits().maxMultiDrawDirectInterleavedDrawCount()) * 3;
                if (this.bufferDrawParameters == null || this.bufferDrawParameters.capacity() < ints) {
                    IntBuffer replacement = MemoryUtil.memAllocInt(ints);
                    MemoryUtil.memFree(this.bufferDrawParameters);
                    this.bufferDrawParameters = replacement;
                }
            }
        }
        try {
            this.bufferDrawParameters = this.storage.draw(pass,this.layer,this.drawMode,this.positionTop,
                this.bufferIndexVertex,this.bufferCountVertex,this.bufferDrawParameters);
        } finally { this.bufferIndexVertex.clear(); this.bufferCountVertex.clear(); }
        if (!this.storage.requiresRenderPass() && this.positionTop > this.sizeUsed * 11 / 10) this.compactRanges(1);
    }

    public void unbindBuffer() { this.storage.unbindBuffer(); }

    public static void unbindVertexArray() { ShaderBackends.get().draw().unbindVertexArray(); }

    public void deleteGlBuffers() {
        if (this.closed) return;
        this.closed = true;
        this.pendingReleases.clear();
        MemoryUtil.memFree(this.bufferIndexVertex); MemoryUtil.memFree(this.bufferCountVertex); MemoryUtil.memFree(this.bufferDrawParameters);
        this.bufferIndexVertex = null; this.bufferCountVertex = null; this.bufferDrawParameters = null;
        if (this.storage != null) { this.storage.close(); this.storage = null; GpuMemory.bufferFreed(this.toBytes(this.capacity)); }
    }

    private long toBytes(int vertex) {
        return (long)vertex * this.vertexBytes;
    }

    private int toVertex(long bytes) {
        return (int)(bytes / this.vertexBytes);
    }

    public int getPositionTop() {
        return this.positionTop;
    }

    @Override
    public String toString() {
        return this.chunkPos + ", " + this.layer;
    }
}

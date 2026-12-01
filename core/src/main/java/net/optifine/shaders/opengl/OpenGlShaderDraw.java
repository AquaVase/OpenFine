package net.optifine.shaders.opengl;

import static net.optifine.shaders.Shaders.*;

import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import com.mojang.renderpearl.backend.opengl.GlConst;
import com.mojang.renderpearl.backend.opengl.OptiFineGlStateManager;
import com.mojang.blaze3d.systems.*;
import com.mojang.renderpearl.api.commands.*;
import com.mojang.renderpearl.api.device.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.optifine.render.*;
import net.optifine.render.BufferUploader;
import net.optifine.render.GlCullState;
import net.optifine.render.GlDepthState;
import net.optifine.render.GlScissorState;
import net.optifine.render.Tesselator;
import net.optifine.shaders.*;
import net.optifine.shaders.backend.*;
import net.optifine.shaders.config.*;
import net.optifine.shaders.config.RenderScale;

import org.joml.Vector4f;
import org.lwjgl.opengl.*;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL43;

import java.awt.Dimension;

public final class OpenGlShaderDraw implements ShaderDrawBackend {
    private ShaderDepthReadback depthReadback;

    @Override public void close() {
        if (this.depthReadback != null) { this.depthReadback.close(); this.depthReadback = null; }
    }

    @Override
    public void textureEnabled(boolean enabled) {
        if (enabled) OptiFineGlStateManager.enableTexture();
        else OptiFineGlStateManager.disableTexture();
    }

    @Override
    public void drawLegacyMesh(MeshData meshData, MeshData.DrawState drawState) {
        VertexFormat vertexFormat = drawState.format();
        int indexCount = drawState.indexCount();
        PrimitiveTopology drawMode = drawState.primitiveTopology();
        GlBuffer vertexBuffer =
                (GlBuffer)
                        net.optifine.render.BufferUploader.uploadImmediateVertexBuffer(
                                meshData.vertexBuffer());
        VertexFormat[] vertexFormats = new VertexFormat[] {vertexFormat};
        GpuBufferSlice[] vertexBuffers = new GpuBufferSlice[] {vertexBuffer.slice()};
        RenderSystem.getGlDevice()
                .vertexArrayCache()
                .bindVertexArray(vertexFormats, vertexBuffers, null);
        RenderSystem.AutoStorageIndexBuffer autoIndexBuffer =
                RenderSystem.getSequentialBuffer(drawMode);
        GlBuffer indexBuffer = (GlBuffer) autoIndexBuffer.getBuffer(indexCount);
        IndexType indexType = autoIndexBuffer.type();
        OptiFineGlStateManager._glBindBuffer(34963, indexBuffer.getHandle());
        OptiFineGlStateManager._drawElements(
                GlConst.toGl(drawMode), indexCount, GlConst.toGl(indexType), 0L);
    }

    @Override
    public void unbindVertexArray() {
        OptiFineGlStateManager._glBindVertexArray(0);
    }

    @Override
    public void postDrawArrays() {
        GL20.glDisableVertexAttribArray(Shaders.midTexCoordAttrib);
        GL20.glDisableVertexAttribArray(Shaders.tangentAttrib);
        GL20.glDisableVertexAttribArray(Shaders.entityAttrib);
        GL20.glDisableVertexAttribArray(Shaders.velocityAttrib);
    }

    @Override
    public boolean preDrawArrays(VertexFormat vf) {
        int vertexSizeByte = vf.getVertexSize();
        if (vertexSizeByte != 72) {
            return false;
        }

        GL20.glVertexAttribPointer(Shaders.midTexCoordAttrib, 2, 5126, false, vertexSizeByte, 36L);
        GL20.glVertexAttribPointer(Shaders.tangentAttrib, 4, 5122, false, vertexSizeByte, 44L);
        GL20.glVertexAttribPointer(Shaders.entityAttrib, 3, 5122, false, vertexSizeByte, 52L);
        GL20.glVertexAttribPointer(Shaders.velocityAttrib, 3, 5126, false, vertexSizeByte, 60L);
        GL20.glEnableVertexAttribArray(Shaders.midTexCoordAttrib);
        GL20.glEnableVertexAttribArray(Shaders.tangentAttrib);
        GL20.glEnableVertexAttribArray(Shaders.entityAttrib);
        GL20.glEnableVertexAttribArray(Shaders.velocityAttrib);
        return true;
    }


    @Override
    public void beginComposites(ShadersFramebuffer framebuffer) {

        OptiFineGlStateManager.enableTexture();
        ShaderRenderState._disableDepthTest();
        ShaderRenderState._depthFunc(519);
        ShaderRenderState._depthMask(false);
    }

    @Override
    public void endComposites() {

        OptiFineGlStateManager.enableTexture();
        ShaderRenderState._depthFunc(515);
        ShaderRenderState._depthMask(true);
    }

    @Override
    public void beginDepthComposite(ShadersFramebuffer framebuffer) {

        ShaderRenderState._enableDepthTest();
        ShaderRenderState._depthFunc(519);
        ShaderRenderState._depthMask(true);
    }

    @Override
    public void beginSky() {

        ShaderRenderState._depthMask(false);
    }

    @Override
    public void endSky() {

        ShaderRenderState._depthMask(true);
    }

    @Override
    public void beginHandDepth() {

        ShaderRenderState.lockDepth(new GlDepthState(true, true, 518));
    }

    @Override
    public void endHandDepth() {

        ShaderRenderState.unlockDepth();
    }

    @Override
    public void prepareFinal(Minecraft mc, org.joml.Vector4fc clearColor) {

        net.optifine.shaders.backend.ShaderRenderTargets.clearFinal(mc, clearColor);
        RenderSystem.getGlCommandEncoder().bindFramebuffer(mc.gameRenderer.mainRenderTarget());
        GL43.glViewport(0, 0, mc.getWindow().getWidth(), mc.getWindow().getHeight());
        ShaderRenderState._depthMask(true);
        OptiFineGlStateManager.enableTexture();
        ShaderRenderState._enableDepthTest();
        ShaderRenderState._depthFunc(519);
        ShaderRenderState._depthMask(false);
    }

    @Override
    public void bindWorldTextures(Minecraft mc) {

        OptiFineGlStateManager._activeTexture(33986);
        mc.getTextureManager().bindTexture(Lightmap.LIGHTMAP_LOCATION);
        OptiFineGlStateManager._activeTexture(33984);
        mc.getTextureManager().bindTexture(TextureAtlas.LOCATION_BLOCKS);
    }

    @Override
    public void drawCompositeQuad(
            Program activeProgram, int activeProgramID, IShadersFramebuffer current, Minecraft mc) {

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferbuilder =
                tesselator.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX);
        bufferbuilder.addVertex(0.0F, 0.0F, 0.0F).setUv(0.0F, 0.0F);
        bufferbuilder.addVertex(1.0F, 0.0F, 0.0F).setUv(1.0F, 0.0F);
        bufferbuilder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, 1.0F);
        bufferbuilder.addVertex(0.0F, 1.0F, 0.0F).setUv(0.0F, 1.0F);
        BufferUploader.draw(bufferbuilder.build());
    }

    @Override
    public void preDrawComposite(ShadersFramebuffer framebuffer, Program program) {

        int drawWidth = framebuffer.getWidth();
        int drawHeight = framebuffer.getHeight();
        if (program.getDrawSize() != null) {
            Dimension dim = program.getDrawSize().getDimension(drawWidth, drawHeight);
            drawWidth = dim.width;
            drawHeight = dim.height;
            FixedFramebuffer ff =
                    framebuffer
                            .backend(OpenGlShaderFramebuffer.class)
                            .getFixedFramebuffer(
                                    drawWidth, drawHeight, program.getDrawBuffers(), false);
            ff.bindFramebuffer();
            GL43.glViewport(0, 0, drawWidth, drawHeight);
        }

        RenderScale rs = program.getRenderScale();
        if (rs != null) {
            int x = (int) (drawWidth * rs.getOffsetX());
            int y = (int) (drawHeight * rs.getOffsetY());
            int w = (int) (drawWidth * rs.getScale());
            int h = (int) (drawHeight * rs.getScale());
            GL43.glViewport(x, y, w, h);
        }
    }

    @Override
    public void postDrawComposite(ShadersFramebuffer framebuffer, Program program) {

        if (program.getDrawSize() != null) {
            framebuffer.bindFramebuffer();
            GL43.glViewport(0, 0, framebuffer.getWidth(), framebuffer.getHeight());
        }

        RenderScale rs = program.getRenderScale();
        if (rs != null) {
            GL43.glViewport(0, 0, framebuffer.getWidth(), framebuffer.getHeight());
        }
    }

    @Override
    public void viewport(int x, int y, int width, int height) {
        GL11.glViewport(x, y, width, height);
    }

    @Override
    public void dispatchCompute(int id, int x, int y, int z) {

        GL43.glMemoryBarrier(40);
        GL43.glDispatchCompute(x, y, z);
        GL43.glMemoryBarrier(40);
    }

    @Override
    public float readCenterDepth(ShadersFramebuffer framebuffer, int x, int y) {
        if (this.depthReadback == null) this.depthReadback = new ShaderDepthReadback(RenderSystem.getDevice());
        return this.depthReadback.read(framebuffer.backend(OpenGlShaderFramebuffer.class).getDepthTexture(-1), x, y, false);
    }

    @Override
    public void defaultColor(float r, float g, float b, float a) {

        GL30.glVertexAttrib4f(SVertexFormat.COLOR_ATTRIBUTE_INDEX, r, g, b, a);
    }

    @Override
    public void defaultLightmap(short su, short sv) {

        GL30.glVertexAttrib2s(SVertexFormat.UV2_ATTRIBUTE_INDEX, su, sv);
    }

    @Override
    public void defaultNormal(float x, float y, float z) {

        GL30.glVertexAttrib3f(SVertexFormat.NORMAL_ATTRIBUTE_INDEX, x, y, z);
    }

    @Override
    public void beginFrame() {}

    @Override
    public void activateBaseTexture() {
        OptiFineGlStateManager._activeTexture(33984);
    }

    @Override
    public void unbindImage(int unit) {

        OptiFineGlStateManager.bindImageTexture(unit, 0, 0, false, 0, 35000, 32856);
    }

    @Override
    public void resetSamplers() {

        int maxTextureUnits = GL43.glGetInteger(34930);
        for (int i = 0; i < maxTextureUnits; i++) {
            OptiFineGlStateManager.bindSampler(i, 0);
        }
    }

    @Override
    public void beginShadowScissor() {

        ShaderRenderState.lockScissor(new GlScissorState(false));
    }

    @Override
    public void shadowReadBuffer() {

        GL30.glReadBuffer(0);
    }

    @Override
    public void clearShadow(
            ShadersFramebuffer shadow, int count, boolean[] clear, Vector4f[] colors) {

        ShaderRenderState._depthMask(true);
        OptiFineGlStateManager.clearDepth(1.0);
        OptiFineGlStateManager._clear(256);

        for (int i = 0; i < count; i++) {
            if (clear[i]) {
                Vector4f col = colors[i];
                if (col != null) {
                    OptiFineGlStateManager.clearColor(col.x(), col.y(), col.z(), col.w());
                } else {
                    OptiFineGlStateManager.clearColor(1.0F, 1.0F, 1.0F, 1.0F);
                }

                GlState.setDrawBuffers(Shaders.colorAttachmentDrawBuffers(i));
                OptiFineGlStateManager._clear(16384);
            }
        }
    }

    @Override
    public void beginShadowTerrain() {

        ShaderRenderState.lockDepth(new GlDepthState(true, true, 515));
        ShaderRenderState.lockCull(new GlCullState(false));
    }

    @Override
    public void endShadowTerrain() {

        ShaderRenderState._depthMask(true);
        ShaderRenderState.unlockCull();
        ShaderRenderState._enableCull();
    }

    @Override
    public void shadowTranslucentDepth() {

        ShaderRenderState._depthMask(true);
    }

    @Override
    public void endShadowState() {

        ShaderRenderState.unlockDepth();
        ShaderRenderState._depthMask(true);
        ShaderRenderState._enableCull();
        GL30.glFlush();
    }

    @Override
    public void restoreShadowViewport(int width, int height) {

        OptiFineGlStateManager._viewport(0, 0, width, height);
        ShaderRenderState.unlockScissor();
    }

    @Override
    public void beginBackfaceLayer() {

        ShaderRenderState._disableCull();
    }

    @Override
    public void endBackfaceLayer() {

        ShaderRenderState._enableCull();
    }

    @Override
    public void enableArrayPointerVbo() {

        GL20.glEnableVertexAttribArray(Shaders.midBlockAttrib);
        GL20.glEnableVertexAttribArray(Shaders.midTexCoordAttrib);
        GL20.glEnableVertexAttribArray(Shaders.tangentAttrib);
        GL20.glEnableVertexAttribArray(Shaders.entityAttrib);
        GL20.glEnableVertexAttribArray(Shaders.velocityAttrib);
    }

    @Override
    public void setupArrayPointersVbo(boolean enableArrayIn) {

        int vertexSizeI = 18;
        if (enableArrayIn) {
            this.enableArrayPointerVbo();
        }

        GL20.glVertexAttribPointer(Shaders.midBlockAttrib, 3, 5120, false, 72, 32L);
        GL20.glVertexAttribPointer(Shaders.midTexCoordAttrib, 2, 5126, false, 72, 36L);
        GL20.glVertexAttribPointer(Shaders.tangentAttrib, 4, 5122, false, 72, 44L);
        GL20.glVertexAttribPointer(Shaders.entityAttrib, 3, 5122, false, 72, 52L);
        GL20.glVertexAttribPointer(Shaders.velocityAttrib, 3, 5126, false, 72, 60L);
    }
}

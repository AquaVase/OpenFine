package net.optifine.shaders.backend;

import net.minecraft.client.Minecraft;
import net.optifine.render.*;
import net.optifine.shaders.*;
import net.optifine.shaders.config.*;

import org.joml.Vector4f;

public interface ShaderDrawBackend {
    default void close() {}
    default void waitForGpu() {
        var encoder = com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder();
        try (var fence = encoder.createFence()) {
            encoder.submit();
            if (!fence.awaitCompletion(5_000_000_000L))
                throw new IllegalStateException("Timed out waiting for shader rendering");
        }
    }

    void drawLegacyMesh(
            com.mojang.blaze3d.vertex.MeshData meshData,
            com.mojang.blaze3d.vertex.MeshData.DrawState drawState);

    void textureEnabled(boolean enabled);

    default void clearOverlayDepth(Minecraft mc) {
        var depth = mc.gameRenderer.mainRenderTarget().getDepthTexture();
        if (depth != null) com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(depth, 0.0);
    }

    default String debugMatrix(boolean projection) {
        var matrix = projection ? com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix()
                : com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix();
        return matrix == null ? "Projection matrix is not initialized" : net.optifine.util.DebugUtils.getMatrix4(new org.joml.Matrix4f(matrix));
    }

    void unbindVertexArray();

    void postDrawArrays();

    boolean preDrawArrays(com.mojang.renderpearl.api.vertex.VertexFormat vf);

    void beginComposites(ShadersFramebuffer framebuffer);

    void endComposites();

    void beginDepthComposite(ShadersFramebuffer framebuffer);

    void beginSky();

    void endSky();

    void beginHandDepth();

    void endHandDepth();

    void prepareFinal(Minecraft mc, org.joml.Vector4fc clearColor);

    void bindWorldTextures(Minecraft mc);

    void drawCompositeQuad(
            Program activeProgram, int activeProgramID, IShadersFramebuffer current, Minecraft mc);

    void preDrawComposite(ShadersFramebuffer framebuffer, Program program);

    void postDrawComposite(ShadersFramebuffer framebuffer, Program program);

    void viewport(int x, int y, int width, int height);

    void dispatchCompute(int id, int x, int y, int z);

    float readCenterDepth(ShadersFramebuffer framebuffer, int x, int y);

    void defaultColor(float r, float g, float b, float a);

    void defaultLightmap(short su, short sv);

    void defaultNormal(float x, float y, float z);

    void beginFrame();

    default void bindCustomTexture(ICustomTexture texture) { texture.bind(); }

    void activateBaseTexture();

    void unbindImage(int unit);

    void resetSamplers();

    void beginShadowScissor();

    void shadowReadBuffer();

    void clearShadow(ShadersFramebuffer shadow, int count, boolean[] clear, Vector4f[] colors);

    void beginShadowTerrain();

    void endShadowTerrain();

    void shadowTranslucentDepth();

    void endShadowState();

    void restoreShadowViewport(int width, int height);

    void beginBackfaceLayer();

    void endBackfaceLayer();

    void enableArrayPointerVbo();

    void setupArrayPointersVbo(boolean enableArrayIn);
}

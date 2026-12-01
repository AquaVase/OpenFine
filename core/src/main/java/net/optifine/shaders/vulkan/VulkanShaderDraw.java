package net.optifine.shaders.vulkan;

import static net.optifine.shaders.Shaders.*;

import com.mojang.blaze3d.systems.*;
import com.mojang.renderpearl.api.commands.*;
import com.mojang.renderpearl.api.device.*;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.renderpearl.api.vertex.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.optifine.render.*;
import net.optifine.shaders.*;
import net.optifine.shaders.backend.*;
import net.optifine.shaders.config.*;
import net.optifine.shaders.config.RenderScale;

import org.joml.Vector4f;

import java.awt.Dimension;

public final class VulkanShaderDraw implements ShaderDrawBackend {
    @Override
    public void textureEnabled(boolean enabled) {}

    @Override
    public void drawLegacyMesh(
            com.mojang.blaze3d.vertex.MeshData meshData,
            com.mojang.blaze3d.vertex.MeshData.DrawState drawState) {
        throw new UnsupportedOperationException("Legacy immediate draws require a render pipeline");
    }

    @Override
    public void unbindVertexArray() {}

    @Override
    public void postDrawArrays() {}

    @Override
    public boolean preDrawArrays(VertexFormat vf) {
        return false;
    }

    @Override
    public void beginComposites(ShadersFramebuffer framebuffer) {

        framebuffer.bindFramebuffer();
    }

    @Override
    public void endComposites() {}

    @Override
    public void beginDepthComposite(ShadersFramebuffer framebuffer) {

        framebuffer.bindFramebuffer();
    }

    @Override
    public void beginSky() {

        VulkanShaderRuntime.getInstance().setSceneDepthWrite(false);
    }

    @Override
    public void endSky() {

        VulkanShaderRuntime.getInstance().setSceneDepthWrite(null);
    }

    @Override
    public void beginHandDepth() {

        VulkanShaderRuntime.getInstance().setSceneDepthWrite(true);
    }

    @Override
    public void endHandDepth() {

        VulkanShaderRuntime.getInstance().setSceneDepthWrite(null);
    }

    @Override
    public void prepareFinal(Minecraft mc, org.joml.Vector4fc clearColor) {
        net.optifine.shaders.backend.ShaderRenderTargets.clearFinal(mc, clearColor);
    }

    @Override
    public void bindWorldTextures(Minecraft mc) {

        var sampler =
                RenderSystem.getSamplerCache()
                        .getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.LINEAR);
        VulkanShaderRuntime.getInstance()
                .bindTexture(
                        2,
                        mc.gameRenderer.lightmap(),
                        ((com.mojang.renderpearl.backend.vulkan.VulkanGpuSampler) sampler).vkSampler());
        ShadersTex.bindTexture(mc.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS));
    }

    @Override
    public void drawCompositeQuad(
            Program activeProgram, int activeProgramID, IShadersFramebuffer current, Minecraft mc) {

        RenderPassDescriptor target;
        IShadersFramebuffer framebuffer = current;
        if (framebuffer instanceof ShadersFramebuffer shadersFramebuffer) {
            var nativeFramebuffer =
                    shadersFramebuffer
                            .backend(net.optifine.shaders.vulkan.VulkanShaderFramebuffer.class)
                            .target();
            if (activeProgram == ProgramInvertDepth) {
                target =
                        RenderPassDescriptor.builder(() -> "OptiFine depth conversion")
                                .withDepthAttachment(
                                        nativeFramebuffer.getDepthTarget().attachment())
                                .withRenderArea(
                                        new RenderPass.RenderArea(
                                                0,
                                                0,
                                                shadersFramebuffer.getWidth(),
                                                shadersFramebuffer.getHeight())).build();
            } else {
                target =
                        nativeFramebuffer.createRenderPassDescriptor(
                                shadersFramebuffer.getDrawBuffers());
                int width = target.renderArea().width();
                int height = target.renderArea().height();
                if (activeProgram.getDrawSize() != null) {
                    Dimension size =
                            activeProgram
                                    .getDrawSize()
                                    .getDimension(
                                            shadersFramebuffer.getWidth(),
                                            shadersFramebuffer.getHeight());
                    width = size.width;
                    height = size.height;
                }
                RenderScale scale = activeProgram.getRenderScale();
                target = target.withRenderArea(
                        scale == null
                                ? new RenderPass.RenderArea(0, 0, width, height)
                                : new RenderPass.RenderArea(
                                        (int) (width * scale.getOffsetX()),
                                        (int) (height * scale.getOffsetY()),
                                        (int) (width * scale.getScale()),
                                        (int) (height * scale.getScale())));
            }
        } else if (framebuffer == null) {
            var output = mc.gameRenderer.mainRenderTarget().getColorTextureView();
            target =
                    RenderPassDescriptor.builder(() -> "OptiFine final")
                            .withColorAttachment(output)
                            .withRenderArea(
                                    new RenderPass.RenderArea(
                                            0, 0, output.getWidth(0), output.getHeight(0))).build();
        } else {
            throw new UnsupportedOperationException(
                    "Native composite framebuffer is not implemented: "
                            + framebuffer.getClass().getName());
        }
        VulkanShaderRuntime.getInstance()
                .drawComposite(activeProgramID, target, activeProgram == ProgramInvertDepth);
    }

    @Override
    public void preDrawComposite(ShadersFramebuffer framebuffer, Program program) {}

    @Override
    public void postDrawComposite(ShadersFramebuffer framebuffer, Program program) {}

    @Override
    public void viewport(int x, int y, int width, int height) {}

    @Override
    public void dispatchCompute(int id, int x, int y, int z) {

        VulkanShaderRuntime.getInstance().dispatchCompute(id, x, y, z);
    }

    @Override
    public float readCenterDepth(ShadersFramebuffer framebuffer, int x, int y) {

        return VulkanShaderRuntime.getInstance()
                .readDepth(
                        framebuffer
                                .backend(net.optifine.shaders.vulkan.VulkanShaderFramebuffer.class)
                                .target()
                                .getDepthTarget()
                                .texture(),
                        x,
                        y);
    }

    @Override
    public void defaultColor(float r, float g, float b, float a) {

        VulkanShaderRuntime.getInstance().setDefaultAttribute("Color", r, g, b, a);
    }

    @Override
    public void defaultLightmap(short su, short sv) {

        VulkanShaderRuntime.getInstance().setDefaultAttribute("UV2", su, sv, 0, 1);
    }

    @Override
    public void defaultNormal(float x, float y, float z) {

        VulkanShaderRuntime.getInstance().setDefaultAttribute("Normal", x, y, z, 1);
    }

    @Override
    public void beginFrame() {
        VulkanShaderRuntime.getInstance().prepareRayTracingScene();
    }

    @Override
    public void activateBaseTexture() {}

    @Override
    public void unbindImage(int unit) {

        VulkanShaderRuntime.getInstance().unbindImage(unit);
    }

    @Override
    public void resetSamplers() {}

    @Override
    public void beginShadowScissor() {}

    @Override
    public void shadowReadBuffer() {}

    @Override
    public void clearShadow(
            ShadersFramebuffer shadow, int count, boolean[] clear, Vector4f[] colors) {

        shadow.clearDepthBuffer(new Vector4f(1.0F));
        Vector4f[] defaults = new Vector4f[count];
        for (int i = 0; i < defaults.length; i++) {
            defaults[i] = colors[i] != null ? colors[i] : new Vector4f(1.0F);
        }
        shadow.clearColorBuffers(clear, defaults);
    }

    @Override
    public void beginShadowTerrain() {

        VulkanShaderRuntime.getInstance().setShadowCull(false);
    }

    @Override
    public void endShadowTerrain() {

        VulkanShaderRuntime.getInstance().setShadowCull(true);
    }

    @Override
    public void shadowTranslucentDepth() {}

    @Override
    public void endShadowState() {}

    @Override
    public void restoreShadowViewport(int width, int height) {}

    @Override
    public void beginBackfaceLayer() {

        VulkanShaderRuntime.getInstance().setSceneCull(false);
    }

    @Override
    public void endBackfaceLayer() {

        VulkanShaderRuntime.getInstance().setSceneCull(null);
    }

    @Override
    public void enableArrayPointerVbo() {}

    @Override
    public void setupArrayPointersVbo(boolean enableArrayIn) {}
}

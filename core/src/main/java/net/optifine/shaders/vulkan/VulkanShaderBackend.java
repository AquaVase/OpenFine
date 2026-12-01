package net.optifine.shaders.vulkan;

import net.optifine.shaders.backend.*;

public final class VulkanShaderBackend implements ShaderBackend {
    @Override
    public boolean requiresExplicitChunkSampler() {
        return true;
    }

    @Override
    public net.optifine.config.GlVersion getGlVersion() {
        return new net.optifine.config.GlVersion(4, 5);
    }

    @Override
    public net.optifine.config.GlVersion getGlslVersion() {
        return new net.optifine.config.GlVersion(4, 50);
    }

    @Override
    public String[] getOpenGlExtensions() {
        return VulkanShaderFeatures.getDeviceLanguageExtensions();
    }

    @Override
    public boolean regionRenderingSupported() {
        return true;
    }

    @Override
    public boolean rayQuerySupported() {
        return VulkanRayTracingFeatures.isEnabled(
                ((com.mojang.renderpearl.backend.vulkan.VulkanDevice)
                                com.mojang.blaze3d.systems.RenderSystem.getDevice().getBackend())
                        .vkDevice());
    }

    @Override
    public ShaderDeviceInfo deviceInfo() {
        var info = com.mojang.blaze3d.systems.RenderSystem.getDevice().getDeviceInfo();
        return new ShaderDeviceInfo(info.driverInfo(), info.vendorName(), info.name(), true);
    }

    @Override
    public ShaderDeviceInfo startup() {
        var device = (com.mojang.renderpearl.backend.vulkan.VulkanDevice)
                com.mojang.blaze3d.systems.RenderSystem.getDevice().getBackend();
        if (!device.vkDevice().getCapabilities().VK_KHR_dynamic_rendering) {
            throw new IllegalStateException("Vulkan shader packs require VK_KHR_dynamic_rendering");
        }
        return this.deviceInfo();
    }

    @Override
    public ShaderDebugLabels debugLabels() {
        return ShaderDebugLabels.NONE;
    }

    @Override
    public boolean timerQueriesSupported() {
        return true;
    }

    @Override
    public int maxDrawBuffers() {
        var device = (com.mojang.renderpearl.backend.vulkan.VulkanDevice)
                com.mojang.blaze3d.systems.RenderSystem.getDevice().getBackend();
        try (var stack = org.lwjgl.system.MemoryStack.stackPush()) {
            var properties = org.lwjgl.vulkan.VkPhysicalDeviceProperties.malloc(stack);
            org.lwjgl.vulkan.VK10.vkGetPhysicalDeviceProperties(device.vkDevice().getPhysicalDevice(), properties);
            return properties.limits().maxColorAttachments();
        }
    }

    @Override
    public int framebufferStatus() {
        return 36053;
    }

    @Override
    public int getError() {
        return 0;
    }

    @Override
    public boolean canRenderQuads(boolean geometryShader) {
        return false;
    }

    @Override
    public boolean recoverInitializationFailure(RuntimeException error) {
        return true;
    }

    @Override
    public void close(com.mojang.renderpearl.backend.api.GpuDeviceBackend device) {
        VulkanShaderRuntime.releaseDevice(device);
    }

    @Override
    public ShaderFramebufferBackend createFramebuffer(
            net.optifine.shaders.ShadersFramebuffer owner, ShaderFramebufferConfig config) {
        return new VulkanShaderFramebuffer(owner, config);
    }

    @Override
    public void bindFramebuffer(net.optifine.shaders.IShadersFramebuffer framebuffer) {}

    @Override
    public void invalidateAttachments(int framebuffer) {}

    @Override
    public RegionBuffer createRegionBuffer(
            String label, long bytes, int vertices, com.mojang.renderpearl.api.pipeline.PrimitiveTopology topology) {
        return new GpuRegionBuffer(label, bytes, vertices, topology);
    }

    private final ShaderTextureBackend textures = new VulkanShaderTextures();

    @Override
    public ShaderTextureBackend textures() {
        return this.textures;
    }

    private final ShaderDrawBackend draw = new VulkanShaderDraw();

    @Override
    public ShaderDrawBackend draw() {
        return this.draw;
    }

    private final ShaderPrograms programs = new VulkanShaderPrograms();

    @Override
    public ShaderPrograms programs() {
        return this.programs;
    }

    private final ShaderStateDriver state = new VulkanShaderStateDriver();

    @Override
    public ShaderStateDriver state() {
        return this.state;
    }

    @Override
    public ShaderUniformBackend uniforms(int program) {
        return program == 0
                ? null
                : VulkanShaderRuntime.getInstance().getProgram(program).uniforms();
    }
}

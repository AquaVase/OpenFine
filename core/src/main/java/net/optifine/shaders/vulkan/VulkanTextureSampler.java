package net.optifine.shaders.vulkan;

import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuSampler;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.LongBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkSamplerCreateInfo;

public class VulkanTextureSampler implements AutoCloseable {
    private final VulkanDevice device;
    private final long handle;
    private final GpuSampler managed;
    private boolean closed;

    public VulkanTextureSampler(VulkanDevice device, int minFilter, int magFilter, boolean compareDepth) {
        this(device, minFilter, magFilter, compareDepth, true, true);
    }

    public VulkanTextureSampler(VulkanDevice device, int minFilter, int magFilter, boolean compareDepth, boolean clamp) {
        this(device, minFilter, magFilter, compareDepth, clamp, false);
    }

    static boolean canUseMinecraftSampler(int minFilter, int magFilter, boolean compareDepth, boolean texture2D) {
        return texture2D && !compareDepth && (magFilter == 9728 || magFilter == 9729)
                && (minFilter == 9728 || minFilter == 9729 || minFilter == 9986 || minFilter == 9987);
    }

    private VulkanTextureSampler(VulkanDevice device, int minFilter, int magFilter, boolean compareDepth, boolean clamp, boolean texture2D) {
        this.device = device;
        if (canUseMinecraftSampler(minFilter, magFilter, compareDepth, texture2D)) {
            var address = clamp ? AddressMode.CLAMP_TO_EDGE : AddressMode.REPEAT;
            var min = minFilter == 9728 || minFilter == 9986 ? FilterMode.NEAREST : FilterMode.LINEAR;
            var mag = magFilter == 9728 ? FilterMode.NEAREST : FilterMode.LINEAR;
            this.managed = RenderSystem.getSamplerCache().getSampler(address, address, min, mag, minFilter >= 9984);
            this.handle = ((VulkanGpuSampler) this.managed).vkSampler();
            return;
        }
        this.managed = null;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkSamplerCreateInfo info = VkSamplerCreateInfo.calloc(stack).sType$Default()
                .minFilter(minFilter == 9728 || minFilter == 9984 || minFilter == 9986 ? VK12.VK_FILTER_NEAREST : VK12.VK_FILTER_LINEAR)
                .magFilter(magFilter == 9728 ? VK12.VK_FILTER_NEAREST : VK12.VK_FILTER_LINEAR)
                .mipmapMode(minFilter == 9984 || minFilter == 9985 ? VK12.VK_SAMPLER_MIPMAP_MODE_NEAREST : VK12.VK_SAMPLER_MIPMAP_MODE_LINEAR)
                .addressModeU(clamp ? VK12.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE : VK12.VK_SAMPLER_ADDRESS_MODE_REPEAT)
                .addressModeV(clamp ? VK12.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE : VK12.VK_SAMPLER_ADDRESS_MODE_REPEAT)
                .addressModeW(clamp ? VK12.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE : VK12.VK_SAMPLER_ADDRESS_MODE_REPEAT).minLod(0.0F)
                .maxLod(minFilter >= 9984 && minFilter <= 9987 ? VK12.VK_LOD_CLAMP_NONE : 0.0F)
                .compareEnable(compareDepth).compareOp(VK12.VK_COMPARE_OP_LESS_OR_EQUAL);
            LongBuffer pointer = stack.callocLong(1);
            VulkanDeviceProgram.check(VK12.vkCreateSampler(device.vkDevice(), info, null, pointer), "create shader texture sampler");
            this.handle = pointer.get(0);
        }
    }

    public long getHandle() {
        if (this.closed) {
            throw new IllegalStateException("Shader texture sampler is closed");
        }
        return this.handle;
    }

    @Override
    public void close() {
        if (!this.closed) {
            this.closed = true;
            // Minecraft's sampler cache owns managed samplers; this adapter only borrows them.
            if (this.managed == null)
                this.device.createCommandEncoder().queueForDestroy(() -> VK12.vkDestroySampler(this.device.vkDevice(), this.handle, null));
        }
    }
}

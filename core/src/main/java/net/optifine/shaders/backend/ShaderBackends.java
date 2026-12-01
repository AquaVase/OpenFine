package net.optifine.shaders.backend;

import com.mojang.renderpearl.backend.opengl.GlDevice;
import com.mojang.renderpearl.backend.api.GpuDeviceBackend;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;

import net.optifine.shaders.opengl.OpenGlShaderBackend;
import net.optifine.shaders.vulkan.VulkanShaderBackend;

/** The only device selection point. Backend implementations are constructed lazily. */
public final class ShaderBackends {
    private static GpuDeviceBackend device;
    private static ShaderBackend backend;
    private static volatile boolean regionRendering;

    /** Capability snapshot for chunk compiler workers; never touches the device or native state. */
    public static boolean supportsRegionRendering() {
        return regionRendering;
    }

    public static ShaderBackend get() {
        RenderSystem.assertOnRenderThread();
        GpuDeviceBackend current = RenderSystem.getDevice().getBackend();
        if (current != device) {
            if (current instanceof VulkanDevice) backend = new VulkanShaderBackend();
            else if (current instanceof GlDevice) backend = new OpenGlShaderBackend();
            else
                throw new UnsupportedOperationException(
                        "Unsupported OptiFine graphics device: " + current.getClass().getName());
            regionRendering = backend.regionRenderingSupported();
            device = current;
        }
        return backend;
    }

    public static void release(GpuDeviceBackend closing) {
        if (device == closing) {
            ShaderTextureUploads.releasePendingMaterials();
            backend.close(closing);
            ShaderRenderState.resetDeviceState();
            device = null;
            backend = null;
            regionRendering = false;
        } else if (closing instanceof VulkanDevice) new VulkanShaderBackend().close(closing);
    }

    private ShaderBackends() {}
}

package net.optifine.shaders.backend;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.backend.api.GpuDeviceBackend;

import net.optifine.config.GlVersion;
import net.optifine.shaders.IShadersFramebuffer;
import net.optifine.shaders.ShadersFramebuffer;

/** Device-owned OptiFine operations; implementations never call another graphics backend. */
public interface ShaderBackend {
    boolean rayQuerySupported();

    GlVersion getGlVersion();

    GlVersion getGlslVersion();

    String[] getOpenGlExtensions();

    boolean regionRenderingSupported();

    boolean requiresExplicitChunkSampler();

    ShaderDeviceInfo deviceInfo();

    ShaderDebugLabels debugLabels();

    boolean timerQueriesSupported();

    ShaderDeviceInfo startup();

    int maxDrawBuffers();

    int framebufferStatus();

    int getError();

    boolean canRenderQuads(boolean geometryShader);

    boolean recoverInitializationFailure(RuntimeException error);

    void close(GpuDeviceBackend device);

    ShaderFramebufferBackend createFramebuffer(
            ShadersFramebuffer owner, ShaderFramebufferConfig config);

    void bindFramebuffer(IShadersFramebuffer framebuffer);

    void invalidateAttachments(int framebuffer);

    ShaderTextureBackend textures();

    RegionBuffer createRegionBuffer(
            String label, long bytes, int vertices, PrimitiveTopology topology);

    ShaderDrawBackend draw();

    ShaderPrograms programs();

    ShaderStateDriver state();

    ShaderUniformBackend uniforms(int program);
}

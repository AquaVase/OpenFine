package net.optifine.shaders.opengl;

import net.optifine.Config;
import net.optifine.config.GlVersion;
import net.optifine.shaders.SMCLog;
import net.optifine.shaders.backend.*;

import org.lwjgl.opengl.*;

public final class OpenGlShaderBackend implements ShaderBackend {
    @Override
    public boolean requiresExplicitChunkSampler() {
        return false;
    }

    private GlVersion glVersion;
    private GlVersion glslVersion;
    private String[] openGlExtensions;

    @Override
    public boolean regionRenderingSupported() {
        return true;
    }

    private GlVersion getGlVersionLwjgl() {
        GLCapabilities glCapabilities = GL.getCapabilities();
        if (glCapabilities.OpenGL44) {
            return new GlVersion(4, 4);
        } else if (glCapabilities.OpenGL43) {
            return new GlVersion(4, 3);
        } else if (glCapabilities.OpenGL42) {
            return new GlVersion(4, 2);
        } else if (glCapabilities.OpenGL41) {
            return new GlVersion(4, 1);
        } else if (glCapabilities.OpenGL40) {
            return new GlVersion(4, 0);
        } else if (glCapabilities.OpenGL33) {
            return new GlVersion(3, 3);
        } else if (glCapabilities.OpenGL32) {
            return new GlVersion(3, 2);
        } else if (glCapabilities.OpenGL31) {
            return new GlVersion(3, 1);
        } else if (glCapabilities.OpenGL30) {
            return new GlVersion(3, 0);
        } else if (glCapabilities.OpenGL21) {
            return new GlVersion(2, 1);
        } else if (glCapabilities.OpenGL20) {
            return new GlVersion(2, 0);
        } else if (glCapabilities.OpenGL15) {
            return new GlVersion(1, 5);
        } else if (glCapabilities.OpenGL14) {
            return new GlVersion(1, 4);
        } else if (glCapabilities.OpenGL13) {
            return new GlVersion(1, 3);
        } else if (glCapabilities.OpenGL12) {
            return new GlVersion(1, 2);
        } else {
            return glCapabilities.OpenGL11 ? new GlVersion(1, 1) : new GlVersion(1, 0);
        }
    }

    public GlVersion getGlVersion() {

        if (glVersion == null) {
            String verStr = GL11.glGetString(7938);
            glVersion = Config.parseGlVersion(verStr, null);
            if (glVersion == null) {
                glVersion = getGlVersionLwjgl();
            }

            if (glVersion == null) {
                glVersion = new GlVersion(1, 0);
            }
        }

        return glVersion;
    }

    public GlVersion getGlslVersion() {

        if (glslVersion == null) {
            String verStr = GL11.glGetString(35724);
            glslVersion = Config.parseGlVersion(verStr, null);
            if (glslVersion == null) {
                glslVersion = new GlVersion(1, 10);
            }
        }

        return glslVersion;
    }

    public String[] getOpenGlExtensions() {

        if (openGlExtensions == null) {
            openGlExtensions = detectOpenGlExtensions();
        }

        return openGlExtensions;
    }

    private String[] detectOpenGlExtensions() {
        try {
            GlVersion ver = getGlVersion();
            if (ver.getMajor() >= 3) {
                int countExt = GL11.glGetInteger(33309);
                if (countExt > 0) {
                    String[] exts = new String[countExt];

                    for (int i = 0; i < countExt; i++) {
                        exts[i] = GL30.glGetStringi(7939, i);
                    }

                    return exts;
                }
            }
        } catch (Exception e) {
            Config.error("", e);
        }

        try {
            String extStr = GL11.glGetString(7939);
            return extStr.split(" ");
        } catch (Exception e) {
            Config.error("", e);
            return new String[0];
        }
    }

    @Override
    public ShaderDeviceInfo deviceInfo() {
        return new ShaderDeviceInfo(
                GL11.glGetString(7938),
                GL11.glGetString(7936),
                GL11.glGetString(7937),
                GL.getCapabilities().OpenGL30);
    }

    private final ShaderDebugLabels labels =
            new ShaderDebugLabels() {
                @Override
                public void pushDebugGroup(java.util.function.Supplier<String> label) {
                    com.mojang.blaze3d.systems.RenderSystem.getGlDevice()
                            .debugLabels()
                            .pushDebugGroup(label);
                }

                @Override
                public void popDebugGroup() {
                    com.mojang.blaze3d.systems.RenderSystem.getGlDevice()
                            .debugLabels()
                            .popDebugGroup();
                }
            };

    @Override
    public ShaderDebugLabels debugLabels() {
        return this.labels;
    }

    @Override
    public boolean timerQueriesSupported() {
        return GL.getCapabilities().GL_ARB_timer_query;
    }

    @Override
    public boolean rayQuerySupported() {
        return false;
    }

    @Override
    public ShaderDeviceInfo startup() {
        var capabilities = GL.getCapabilities();
        var info = this.deviceInfo();
        SMCLog.info("OpenGL Version: " + info.version());
        SMCLog.info("Vendor: " + info.vendor());
        SMCLog.info("Renderer: " + info.renderer());
        SMCLog.info(
                "Capabilities: "
                        + (capabilities.OpenGL20 ? " 2.0 " : " - ")
                        + (capabilities.OpenGL21 ? " 2.1 " : " - ")
                        + (capabilities.OpenGL30 ? " 3.0 " : " - ")
                        + (capabilities.OpenGL32 ? " 3.2 " : " - ")
                        + (capabilities.OpenGL40 ? " 4.0 " : " - "));
        SMCLog.info("GL_MAX_DRAW_BUFFERS: " + GL43.glGetInteger(34852));
        SMCLog.info("GL_MAX_COLOR_ATTACHMENTS: " + GL43.glGetInteger(36063));
        SMCLog.info("GL_MAX_TEXTURE_IMAGE_UNITS: " + GL43.glGetInteger(34930));
        return info;
    }

    @Override
    public int maxDrawBuffers() {
        return GL43.glGetInteger(34852);
    }

    @Override
    public int framebufferStatus() {
        return GL43.glCheckFramebufferStatus(36160);
    }

    @Override
    public int getError() {
        return GL11.glGetError();
    }

    @Override
    public boolean canRenderQuads(boolean geometryShader) {
        return !geometryShader || GL.getCapabilities().GL_NV_geometry_shader4;
    }

    @Override
    public boolean recoverInitializationFailure(RuntimeException error) {
        return Config.normalize(error.getMessage()).equals("Function is not supported");
    }

    @Override
    public void close(com.mojang.renderpearl.backend.api.GpuDeviceBackend device) { this.draw.close(); }

    @Override
    public ShaderFramebufferBackend createFramebuffer(
            net.optifine.shaders.ShadersFramebuffer owner, ShaderFramebufferConfig config) {
        return new OpenGlShaderFramebuffer(owner, config);
    }

    @Override
    public void bindFramebuffer(net.optifine.shaders.IShadersFramebuffer framebuffer) {
        com.mojang.renderpearl.backend.opengl.OptiFineGlStateManager._glBindFramebuffer(
                36160, OpenGlShaderFramebuffer.handleOf(framebuffer));
    }

    @Override
    public void invalidateAttachments(int framebuffer) {
        OpenGlShaderFramebuffer.invalidateAttachments(framebuffer);
    }

    @Override
    public RegionBuffer createRegionBuffer(
            String label, long bytes, int vertices, com.mojang.renderpearl.api.pipeline.PrimitiveTopology topology) {
        return new GpuRegionBuffer(label, bytes, vertices, topology);
    }

    private final ShaderTextureBackend textures = new OpenGlShaderTextures();

    @Override
    public ShaderTextureBackend textures() {
        return this.textures;
    }

    private final ShaderDrawBackend draw = new OpenGlShaderDraw();

    @Override
    public ShaderDrawBackend draw() {
        return this.draw;
    }

    private final java.util.Map<Integer, ShaderUniformBackend> uniforms = new java.util.HashMap<>();
    private final ShaderPrograms programs = new OpenGlShaderPrograms(this.uniforms::remove);

    @Override
    public ShaderPrograms programs() {
        return this.programs;
    }

    private final ShaderStateDriver state = new OpenGlShaderStateDriver();

    @Override
    public ShaderStateDriver state() {
        return this.state;
    }

    @Override
    public ShaderUniformBackend uniforms(int program) {
        return this.uniforms.computeIfAbsent(program, id -> new OpenGlShaderUniforms());
    }
}

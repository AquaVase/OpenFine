package net.optifine.shaders.opengl;

import static net.optifine.shaders.Shaders.*;

import com.mojang.renderpearl.backend.opengl.OptiFineGlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import net.optifine.Config;
import net.optifine.shaders.*;
import net.optifine.shaders.backend.*;
import net.optifine.shaders.config.ShaderType;
import net.optifine.util.StrUtils;

import org.lwjgl.BufferUtils;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.ARBGeometryShader4;
import org.lwjgl.opengl.EXTGeometryShader4;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL43;
import org.lwjgl.opengl.KHRDebug;
import org.lwjgl.system.APIUtil;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class OpenGlShaderPrograms implements ShaderPrograms {
    private final java.util.function.IntConsumer onProgramDeleted;

    public OpenGlShaderPrograms() {
        this(id -> {});
    }

    public OpenGlShaderPrograms(java.util.function.IntConsumer onProgramDeleted) {
        this.onProgramDeleted = onProgramDeleted;
    }
    private OpenGlCompilationBatch shaderCompilation;
    private int previousVao;
    private int compilationVao;
    private boolean programGroup;

    @Override
    public void beginCompilation() {
        this.previousVao = GL43.glGetInteger(34229);
        this.compilationVao = OptiFineGlStateManager._glGenVertexArrays();
        OptiFineGlStateManager._glBindVertexArray(this.compilationVao);
        this.shaderCompilation = new OpenGlCompilationBatch();
    }

    @Override
    public void finishCompilation() {
        this.shaderCompilation.finish();
    }

    @Override
    public void endCompilation() {
        if (this.shaderCompilation != null) {
            this.shaderCompilation.close();
            this.shaderCompilation = null;
        }
        OptiFineGlStateManager._glBindVertexArray(this.previousVao);
        OptiFineGlStateManager.deleteVertexArrays(this.compilationVao);
    }

    private void completeCompilation(Runnable completion) {
        if (this.shaderCompilation != null) this.shaderCompilation.defer(completion);
        else completion.run();
    }

    @Override
    public int createShader(ShaderType type, String path) {
        int id =
                GL43.glCreateShader(
                        switch (type) {
                            case VERTEX -> 35633;
                            case GEOMETRY -> 36313;
                            case FRAGMENT -> 35632;
                            case COMPUTE -> 37305;
                        });
        if (id != 0) RenderSystem.getGlDevice().debugLabels().applyLabelShader(id, path);
        return id;
    }

    @Override
    public void compileShader(
            int id, String source, ShaderType type, String path, List<String> files) {
        shaderSource(id, net.optifine.shaders.ShaderSourceCompatibility.removeDiscardedMainTail(source));
        GL43.glCompileShader(id);
        this.completeCompilation(
                () -> {
                    if (GL43.glGetShaderi(id, 35713) != 1)
                        SMCLog.severe(
                                "Error compiling "
                                        + type.name().toLowerCase(java.util.Locale.ROOT)
                                        + " shader: "
                                        + path);
                    printShaderLogInfo(id, path, files);
                });
    }

    @Override
    public void deleteShader(int id) {
        GL43.glDeleteShader(id);
    }

    @Override
    public void deleteProgram(int id) {
        this.onProgramDeleted.accept(id);
        GL43.glDeleteProgram(id);
    }

    @Override
    public boolean bind(int id, String name) {
        boolean debug = Boolean.getBoolean("gl.debug.groups") && GL.getCapabilities().GL_KHR_debug;
        if (debug) {
            if (this.programGroup) KHRDebug.glPopDebugGroup();
            KHRDebug.glPushDebugGroup(33354, 0, "Prog: " + name);
            this.programGroup = true;
        }
        OptiFineGlStateManager._glUseProgram(id);
        return Shaders.checkGLError("useProgram") == 0;
    }

    @Override
    public void restoreVanilla() {
        RenderSystem.getGlCommandEncoder().useVanillaProgram();
    }

    private void finishProgram(
            Program program, int programid, int vShader, int gShader, int fShader) {
        if (GL43.glGetProgrami(programid, 35714) != 1) {
            SMCLog.severe("Error linking program: " + programid + " (" + program.getName() + ")");
        }

        printProgramLogInfo(programid, program.getName());
        if (vShader != 0) {
            GL43.glDetachShader(programid, vShader);
            deleteShader(vShader);
        }

        if (gShader != 0) {
            GL43.glDetachShader(programid, gShader);
            deleteShader(gShader);
        }

        if (fShader != 0) {
            GL43.glDetachShader(programid, fShader);
            deleteShader(fShader);
        }

        RenderSystem.getGlDevice()
                .debugLabels()
                .applyLabelProgram(
                        programid, program.getName().equals("") ? "none" : program.getName());
        useProgram(program);
        GL43.glValidateProgram(programid);
        useProgram(ProgramNone);
        printProgramLogInfo(programid, program.getName());
        int valid = GL43.glGetProgrami(programid, 35715);
        if (valid != 1) {
            String Q = "\"";
            printChatAndLogError("[Shaders] Error: Invalid program " + Q + program.getName() + Q);
            GL43.glDeleteProgram(programid);
            int var14 = 0;
            program.resetId();
        }
    }

    private void finishComputeProgram(ComputeProgram program, int programid, int cShader) {
        if (GL43.glGetProgrami(programid, 35714) != 1) {
            SMCLog.severe("Error linking program: " + programid + " (" + program.getName() + ")");
        }

        printProgramLogInfo(programid, program.getName());
        if (cShader != 0) {
            GL43.glDetachShader(programid, cShader);
            deleteShader(cShader);
        }

        useComputeProgram(program);
        GL43.glValidateProgram(programid);
        OptiFineGlStateManager._glUseProgram(0);
        printProgramLogInfo(programid, program.getName());
        int valid = GL43.glGetProgrami(programid, 35715);
        if (valid != 1) {
            String Q = "\"";
            printChatAndLogError("[Shaders] Error: Invalid program " + Q + program.getName() + Q);
            GL43.glDeleteProgram(programid);
            int var6 = 0;
            program.resetId();
        }
    }

    private static void shaderSource(int shader, String code) {

        MemoryStack stack = MemoryStack.stackGet();
        int stackPointer = stack.getPointer();

        try {
            ByteBuffer sourceBuffer = MemoryUtil.memUTF8(code, true);
            PointerBuffer pointers = stack.mallocPointer(1);
            pointers.put(sourceBuffer);
            GL43.nglShaderSource(shader, 1, pointers.address0(), 0L);
            APIUtil.apiArrayFree(pointers.address0(), 1);
        } finally {
            stack.setPointer(stackPointer);
        }
    }

    private static boolean printProgramLogInfo(int obj, String name) {
        IntBuffer iVal = BufferUtils.createIntBuffer(1);
        GL43.glGetProgramiv(obj, 35716, iVal);
        int length = iVal.get();
        if (length > 1) {
            ByteBuffer infoLog = BufferUtils.createByteBuffer(length);
            iVal.flip();
            GL43.glGetProgramInfoLog(obj, iVal, infoLog);
            byte[] infoBytes = new byte[length];
            infoLog.get(infoBytes);
            if (infoBytes[length - 1] == 0) {
                infoBytes[length - 1] = 10;
            }

            String out = new String(infoBytes, StandardCharsets.US_ASCII);
            out = StrUtils.trim(out, " \n\r\t");
            SMCLog.info("Program info log: " + name + "\n" + out);
            return false;
        } else {
            return true;
        }
    }

    private static boolean printShaderLogInfo(int shader, String name, List<String> listFiles) {
        IntBuffer iVal = BufferUtils.createIntBuffer(1);
        int length = GL43.glGetShaderi(shader, 35716);
        if (length <= 1) {
            return true;
        }

        for (int i = 0; i < listFiles.size(); i++) {
            String path = listFiles.get(i);
            SMCLog.info("File: " + (i + 1) + " = " + path);
        }

        String log = GL43.glGetShaderInfoLog(shader, length);
        log = StrUtils.trim(log, " \n\r\t");
        SMCLog.info("Shader info log: " + name + "\n" + log);
        return false;
    }

    @Override
    public void linkGraphics(
            Program program, int vShader, int gShader, int fShader, ShaderLinkOptions options) {

        if (vShader != 0 || gShader != 0 || fShader != 0) {
            Config.sleep(1L);
            checkGLError("create");
            int programid = GL43.glCreateProgram();
            checkGLError("create");
            if (vShader != 0) {
                GL43.glAttachShader(programid, vShader);
                checkGLError("attach");
            }

            if (gShader != 0) {
                GL43.glAttachShader(programid, gShader);
                checkGLError("attach");
                if (options.arbGeometry()) {
                    ARBGeometryShader4.glProgramParameteriARB(programid, 36315, 4);
                    ARBGeometryShader4.glProgramParameteriARB(programid, 36316, 5);
                    ARBGeometryShader4.glProgramParameteriARB(
                            programid, 36314, options.maxVertices());
                    checkGLError("arbGeometryShader4");
                }

                if (options.extGeometry()) {
                    EXTGeometryShader4.glProgramParameteriEXT(programid, 36315, 4);
                    EXTGeometryShader4.glProgramParameteriEXT(programid, 36316, 5);
                    EXTGeometryShader4.glProgramParameteriEXT(
                            programid, 36314, options.maxVertices());
                    checkGLError("extGeometryShader4");
                }
            }

            if (fShader != 0) {
                GL43.glAttachShader(programid, fShader);
                checkGLError("attach");

                for (int i = 0; i < 8; i++) {
                    GL43.glBindFragDataLocation(programid, i, "outColor" + i);
                }

                checkGLError("bindDataLocation");
            }

            VertexFormat vertexFormat = DefaultVertexFormat.ENTITY_VANILLA;
            List<VertexFormatElement> elements = vertexFormat.getElements();

            for (int i = 0; i < elements.size(); i++) {
                VertexFormatElement element = elements.get(i);
                int attributeIndex = element.attributeIndex();
                if (attributeIndex >= 0) {
                    String nameOf = "va" + element.name();
                    GL43.glBindAttribLocation(programid, attributeIndex, nameOf);
                }
            }

            if (options.entity()) {
                GL43.glBindAttribLocation(programid, entityAttrib, "mc_Entity");
                checkGLError("mc_Entity");
            }

            if (options.midTexCoord()) {
                GL43.glBindAttribLocation(programid, midTexCoordAttrib, "mc_midTexCoord");
                checkGLError("mc_midTexCoord");
            }

            if (options.tangent()) {
                GL43.glBindAttribLocation(programid, tangentAttrib, "at_tangent");
                checkGLError("at_tangent");
            }

            if (options.velocity()) {
                GL43.glBindAttribLocation(programid, velocityAttrib, "at_velocity");
                checkGLError("at_velocity");
            }

            if (options.midBlock()) {
                GL43.glBindAttribLocation(programid, midBlockAttrib, "at_midBlock");
                checkGLError("at_midBlock");
            }

            GL43.glLinkProgram(programid);
            program.setId(programid);
            program.setRef(programid);
            completeCompilation(() -> finishProgram(program, programid, vShader, gShader, fShader));
        }
    }

    @Override
    public void linkCompute(ComputeProgram program, int cShader) {

        if (cShader != 0) {
            int programid = GL43.glCreateProgram();
            checkGLError("create");
            if (cShader != 0) {
                GL43.glAttachShader(programid, cShader);
                checkGLError("attach");
            }

            GL43.glLinkProgram(programid);
            program.setId(programid);
            program.setRef(programid);
            completeCompilation(() -> finishComputeProgram(program, programid, cShader));
        }
    }
}

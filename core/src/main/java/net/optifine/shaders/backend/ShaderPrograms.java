package net.optifine.shaders.backend;

import net.optifine.shaders.ComputeProgram;
import net.optifine.shaders.Program;
import net.optifine.shaders.config.ShaderType;

import java.util.List;

public interface ShaderPrograms {
    void beginCompilation();

    void finishCompilation();

    void endCompilation();

    int createShader(ShaderType type, String path);

    void compileShader(int shader, String source, ShaderType type, String path, List<String> files);

    void linkGraphics(
            Program program, int vertex, int geometry, int fragment, ShaderLinkOptions options);

    void linkCompute(ComputeProgram program, int shader);

    void deleteShader(int shader);

    void deleteProgram(int program);

    boolean bind(int program, String debugName);

    void restoreVanilla();
}

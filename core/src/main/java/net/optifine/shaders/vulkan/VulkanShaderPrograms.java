package net.optifine.shaders.vulkan;

import net.optifine.shaders.ComputeProgram;
import net.optifine.shaders.Program;
import net.optifine.shaders.backend.*;
import net.optifine.shaders.config.ShaderType;

import java.util.List;

public final class VulkanShaderPrograms implements ShaderPrograms {
    private VulkanShaderRuntime runtime() {
        return VulkanShaderRuntime.getInstance();
    }

    @Override
    public void beginCompilation() {
        this.runtime().beginCompilation();
    }

    @Override
    public void finishCompilation() {
        this.runtime().finishCompilation();
    }

    @Override
    public void endCompilation() {
        this.runtime().cancelCompilation();
    }

    @Override
    public int createShader(ShaderType type, String path) {
        return this.runtime().createShader(type, path);
    }

    @Override
    public void compileShader(
            int id, String source, ShaderType type, String path, List<String> files) {
        this.runtime().setShaderSource(id, source);
    }

    @Override
    public void linkGraphics(
            Program program, int vertex, int geometry, int fragment, ShaderLinkOptions options) {
        try {
            if (vertex != 0 || geometry != 0 || fragment != 0) {
                int id = this.runtime().linkProgram(program.getName(), vertex, geometry, fragment);
                program.setId(id);
                program.setRef(id);
            }
        } finally {
            this.deleteShader(vertex);
            this.deleteShader(geometry);
            this.deleteShader(fragment);
        }
    }

    @Override
    public void linkCompute(ComputeProgram program, int shader) {
        try {
            if (shader != 0) {
                int id = this.runtime().linkProgram(program.getName(), shader);
                program.setId(id);
                program.setRef(id);
            }
        } finally {
            this.deleteShader(shader);
        }
    }

    @Override
    public void deleteShader(int id) {
        this.runtime().deleteShader(id);
    }

    @Override
    public void deleteProgram(int id) {
        this.runtime().deleteProgram(id);
    }

    @Override
    public boolean bind(int id, String debugName) {
        return true;
    }

    @Override
    public void restoreVanilla() {}
}

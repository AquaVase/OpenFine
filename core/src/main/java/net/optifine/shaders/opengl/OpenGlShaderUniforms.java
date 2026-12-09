package net.optifine.shaders.opengl;

import net.optifine.shaders.Shaders;
import net.optifine.shaders.backend.ShaderUniformBackend;

import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL31;

import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

final class OpenGlShaderUniforms implements ShaderUniformBackend {
    private final Map<Integer, Integer> types = new HashMap<>();

    @Override
    public int location(int program, String name) {
        int location = GL20.glGetUniformLocation(program, name);
        if (location >= 0 && (name.equals("heldBlockLightValue") || name.equals("heldBlockLightValue2"))) {
            int index = GL31.glGetUniformIndices(program, name);
            if (index != -1) {
                this.types.put(location, GL31.glGetActiveUniformsi(program, index, GL31.GL_UNIFORM_TYPE));
            }
        }
        return location;
    }

    @Override
    public void flush() {
        Shaders.flushRenderBuffers();
    }

    @Override
    public int checkError(String name) {
        return Shaders.checkGLError(name);
    }

    @Override
    public void uploadFloat(String name, int location, float[] v) {
        switch (v.length) {
            case 1 -> GL20.glUniform1f(location, v[0]);
            case 2 -> GL20.glUniform2f(location, v[0], v[1]);
            case 3 -> GL20.glUniform3f(location, v[0], v[1], v[2]);
            case 4 -> GL20.glUniform4f(location, v[0], v[1], v[2], v[3]);
            default -> throw new IllegalArgumentException("Invalid float vector size: " + v.length);
        }
    }

    @Override
    public void uploadInt(String name, int location, int[] v) {
        int type = this.types.getOrDefault(location, 0);
        int floatComponents = switch (type) {
            case GL20.GL_FLOAT -> 1;
            case GL20.GL_FLOAT_VEC2 -> 2;
            case GL20.GL_FLOAT_VEC3 -> 3;
            case GL20.GL_FLOAT_VEC4 -> 4;
            default -> 0;
        };
        if (floatComponents != 0) {
            if (v.length != floatComponents) {
                throw new IllegalArgumentException("Uniform component count does not match: " + name);
            }
            switch (v.length) {
                case 1 -> GL20.glUniform1f(location, v[0]);
                case 2 -> GL20.glUniform2f(location, v[0], v[1]);
                case 3 -> GL20.glUniform3f(location, v[0], v[1], v[2]);
                case 4 -> GL20.glUniform4f(location, v[0], v[1], v[2], v[3]);
            }
            return;
        }
        switch (v.length) {
            case 1 -> GL20.glUniform1i(location, v[0]);
            case 2 -> GL20.glUniform2i(location, v[0], v[1]);
            case 3 -> GL20.glUniform3i(location, v[0], v[1], v[2]);
            case 4 -> GL20.glUniform4i(location, v[0], v[1], v[2], v[3]);
            default ->
                    throw new IllegalArgumentException("Invalid integer vector size: " + v.length);
        }
    }

    @Override
    public void uploadMatrix(
            String name, int location, int size, boolean transpose, FloatBuffer matrix) {
        if (size == 3) GL20.glUniformMatrix3fv(location, transpose, matrix);
        else if (size == 4) GL20.glUniformMatrix4fv(location, transpose, matrix);
        else throw new IllegalArgumentException("Invalid matrix size: " + size);
    }
}

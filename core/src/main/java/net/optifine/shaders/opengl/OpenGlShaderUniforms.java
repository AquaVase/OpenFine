package net.optifine.shaders.opengl;

import net.optifine.shaders.Shaders;
import net.optifine.shaders.backend.ShaderUniformBackend;

import org.lwjgl.opengl.GL20;

import java.nio.FloatBuffer;

final class OpenGlShaderUniforms implements ShaderUniformBackend {
    @Override
    public int location(int program, String name) {
        return GL20.glGetUniformLocation(program, name);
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

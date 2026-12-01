package net.optifine.shaders.backend;

import java.nio.FloatBuffer;

/** Uploads values immediately; implementations must not retain the caller's scratch arrays. */
public interface ShaderUniformBackend {
    int location(int program, String name);

    void uploadFloat(String name, int location, float[] values);

    void uploadInt(String name, int location, int[] values);

    void uploadMatrix(String name, int location, int size, boolean transpose, FloatBuffer matrix);

    void flush();

    int checkError(String name);
}

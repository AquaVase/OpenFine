package net.optifine.shaders.backend;

/** Backend-owned custom texture. Binding and destruction always use its owning implementation. */
public interface ShaderTextureResource extends AutoCloseable {
    int legacyId();

    void bind(int unit);

    @Override
    void close();
}

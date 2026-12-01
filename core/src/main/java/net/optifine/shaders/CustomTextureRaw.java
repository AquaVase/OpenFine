package net.optifine.shaders;

import net.optifine.shaders.backend.*;
import net.optifine.texture.*;

import java.nio.ByteBuffer;

public final class CustomTextureRaw implements ICustomTexture {
    private final TextureType type;
    private final int textureUnit;
    private final ShaderTextureResource resource;

    public CustomTextureRaw(
            TextureType type,
            InternalFormat internalFormat,
            int width,
            int height,
            int depth,
            PixelFormat pixelFormat,
            PixelType pixelType,
            ByteBuffer data,
            int textureUnit,
            boolean blur,
            boolean clamp) {
        this.type = type;
        this.textureUnit = textureUnit;
        this.resource =
                ShaderBackends.get()
                        .textures()
                        .createRawTexture(
                                type,
                                internalFormat,
                                width,
                                height,
                                depth,
                                pixelFormat,
                                pixelType,
                                data,
                                blur,
                                clamp);
    }

    @Override
    public int getTarget() {
        return this.type.getId();
    }

    @Override
    public int getTextureId() {
        return this.resource.legacyId();
    }

    @Override
    public int getTextureUnit() {
        return this.textureUnit;
    }

    @Override
    public void bind() {
        this.resource.bind(this.textureUnit);
    }

    @Override
    public void deleteTexture() {
        this.resource.close();
    }
}

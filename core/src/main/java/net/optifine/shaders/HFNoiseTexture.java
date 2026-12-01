package net.optifine.shaders;

import net.optifine.shaders.backend.*;

public final class HFNoiseTexture implements ICustomTexture {
    private final ShaderTextureResource resource;
    private int textureUnit = 15;

    public HFNoiseTexture(int width, int height) {
        this.resource =
                ShaderBackends.get()
                        .textures()
                        .createNoiseTexture(width, height, this.genHFNoiseImage(width, height));
    }

    public int getID() {
        return this.resource.legacyId();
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

    private int random(int seed) {
        seed ^= seed << 13;
        seed ^= seed >> 17;
        return seed ^ seed << 5;
    }

    private byte random(int x, int y, int z) {
        int seed = (this.random(x) + this.random(y * 19)) * this.random(z * 23) - z;
        return (byte) (this.random(seed) % 128);
    }

    private byte[] genHFNoiseImage(int width, int height) {
        byte[] image = new byte[width * height * 3];
        int index = 0;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                for (int z = 1; z < 4; z++) {
                    image[index++] = this.random(x, y, z);
                }
            }
        }

        return image;
    }
}

package net.optifine.shaders;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.optifine.shaders.backend.ShaderBackends;

public class CustomTextureLocation implements ICustomTexture {
    private int textureUnit = -1;
    private Identifier location;
    private int variant = 0;
    private TextureHandle texture;
    public static final int VARIANT_BASE = 0;
    public static final int VARIANT_NORMAL = 1;
    public static final int VARIANT_SPECULAR = 2;

    public CustomTextureLocation(int textureUnit, Identifier location, int variant) {
        this.textureUnit = textureUnit;
        this.location = location;
        this.variant = variant;
    }

    public TextureHandle getTexture() {
        if (this.texture == null) {
            TextureManager textureManager = Minecraft.getInstance().getTextureManager();
            this.texture = textureManager.getTexture(this.location);
            if (this.texture == null) {
                this.texture = new SimpleTexture(this.location);
                textureManager.register(this.location, this.texture);
                this.texture = textureManager.getTexture(this.location);
            }
        }

        return this.texture;
    }

    public void reloadTexture() {
        this.texture = null;
    }

    @Override
    public void bind() {
        TextureHandle texture = this.getTexture();
        var selected = texture.gpuTexture();
        if (this.variant == VARIANT_NORMAL || this.variant == VARIANT_SPECULAR) {
            MultiTexID multiTex = texture.getMultiTexID();
            selected = this.variant == VARIANT_NORMAL ? multiTex.normTex : multiTex.specTex;
        }
        ShaderBackends.get().textures().bindTextureUnit(this.textureUnit, selected, texture.getSampler());
    }

    @Override
    public int getTextureId() {
        TextureHandle tex = this.getTexture();
        if (this.variant != 0) {
            MultiTexID mtid = tex.getMultiTexID();
            if (mtid != null) {
                if (this.variant == 1) {
                    return mtid.norm;
                }

                if (this.variant == 2) {
                    return mtid.spec;
                }
            }
        }

        return tex.getGlTextureId();
    }

    @Override
    public int getTextureUnit() {
        return this.textureUnit;
    }

    @Override
    public void deleteTexture() {
    }

    @Override
    public String toString() {
        return "textureUnit: "
            + this.textureUnit
            + ", location: "
            + this.location
            + ", glTextureId: "
            + (this.texture != null ? this.texture.getGlTextureId() : "");
    }
}

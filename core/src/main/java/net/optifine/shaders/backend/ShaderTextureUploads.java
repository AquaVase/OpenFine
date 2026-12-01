package net.optifine.shaders.backend;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.optifine.shaders.MultiTexID;
import net.optifine.shaders.ShadersTex;
import net.optifine.shaders.Shaders;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** Explicit material texture transfers shared by OpenGL and Vulkan. */
public final class ShaderTextureUploads {
    public static void uploadAnimation(GpuTexture texture, int x, int y, int width, int height, java.nio.ByteBuffer data) {
        int bytes = Math.multiplyExact(Math.multiplyExact(width, height), 4);
        if (width < 1 || height < 1 || data.remaining() < bytes)
            throw new IllegalArgumentException("Invalid animation pixels or extent");
        var pixels = data.slice();
        pixels.limit(bytes);
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, pixels, 0, 0, x, y, width, height);
    }
    private static final Set<GpuTexture> pendingMaterials = Collections.newSetFromMap(new IdentityHashMap<>());

    /** A draw may bind existing resources, but Minecraft forbids transfer commands inside a pass. */
    public static MultiTexID deferMaterial(GpuTexture base) {
        MultiTexID defaults = Shaders.defaultTexture == null ? null : Shaders.defaultTexture.getTexture().getMultiTex();
        if (defaults == null) throw new IllegalStateException("Shader fallback materials must be prepared before drawing");
        pendingMaterials.add(base);
        // Borrow the shared fallback maps for this draw; do not attach them to the base's ownership.
        return new MultiTexID(base, defaults.normTex, defaults.specTex);
    }

    public static void prepareMaterials() {
        if (pendingMaterials.isEmpty()) return;
        GpuTexture[] pending = pendingMaterials.toArray(GpuTexture[]::new);
        pendingMaterials.clear();
        for (GpuTexture texture : pending) if (!texture.isClosed()) ShadersTex.getMultiTexID(texture);
    }

    public static void releasePendingMaterials() { pendingMaterials.clear(); }

    public static void initializeMaterial(MultiTexID textures, int width, int height) {
        try (var normal = ShadersTex.makeImageColor(width, height, ShadersTex.defNormTexColor);
             var specular = ShadersTex.makeImageColor(width, height, ShadersTex.defSpecTexColor)) {
            var encoder = RenderSystem.getDevice().createCommandEncoder();
            encoder.writeToTexture(textures.normTex, normal);
            encoder.writeToTexture(textures.specTex, specular);
        }
    }

    public static void loadMaterial(ResourceManager resources, Identifier location, MultiTexID textures, int width, int height) {
        try (var normal = ShadersTex.loadNSMapImage(resources, ShadersTex.getNSMapLocation(location, "n"), width, height, ShadersTex.defNormTexColor);
             var specular = ShadersTex.loadNSMapImage(resources, ShadersTex.getNSMapLocation(location, "s"), width, height, ShadersTex.defSpecTexColor)) {
            var encoder = RenderSystem.getDevice().createCommandEncoder();
            encoder.writeToTexture(textures.normTex, normal);
            encoder.writeToTexture(textures.specTex, specular);
        }
    }

    public static void updateMaterial(MultiTexID textures, int[] argb, int width, int height, int x, int y) {
        int size = Math.multiplyExact(width, height);
        if (width < 1 || height < 1 || argb.length < size) throw new IllegalArgumentException("Invalid material texture pixels");
        GpuTexture[] pages = {textures.baseTex, textures.normTex, textures.specTex};
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        try (var pixels = new NativeImage(width, height, false)) {
            for (int page = 0; page < pages.length; page++) {
                int offset = argb.length == Math.multiplyExact(size, 3) ? page * size : 0;
                for (int row = 0; row < height; row++) for (int col = 0; col < width; col++) {
                    int color = argb[offset + row * width + col];
                    pixels.setPixelABGR(col, row, (color & 0xFF00FF00) | (color & 255) << 16 | (color >>> 16 & 255));
                }
                encoder.writeToTexture(pages[page], pixels, 0, 0, x, y);
            }
        }
    }

    private ShaderTextureUploads() {}
}

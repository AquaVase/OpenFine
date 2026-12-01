package net.optifine.shaders.backend;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import org.joml.Vector4f;
import org.joml.Vector4fc;

/** Shared main-target operations with Minecraft's reversed depth convention. */
public final class ShaderRenderTargets {
    public static void clearFinal(Minecraft minecraft, Vector4fc color) {
        var target = minecraft.gameRenderer.mainRenderTarget();
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        var opaque = new Vector4f(color.x(), color.y(), color.z(), 1.0F);
        if (target.getDepthTexture() != null) {
            encoder.clearColorAndDepthTextures(target.getColorTexture(), opaque, target.getDepthTexture(), 0.0);
        } else encoder.clearColorTexture(target.getColorTexture(), opaque);
    }

    private ShaderRenderTargets() {}
}

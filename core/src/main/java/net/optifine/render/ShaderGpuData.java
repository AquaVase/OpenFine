package net.optifine.render;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.Map;
import net.minecraft.client.renderer.DynamicGpuData;
import net.minecraft.client.renderer.DynamicUniforms;
import net.optifine.Config;
import net.optifine.shaders.Shaders;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Captures the values represented by an uploaded UBO for shader-pack uniforms. */
public final class ShaderGpuData {
    public static int samplerUnit(String name) {
        if (name == null || name.length() <= 7 || !name.startsWith("Sampler")) return -1;
        int unit = 0;
        for (int i = 7; i < name.length(); i++) {
            int digit = name.charAt(i) - '0';
            if (digit < 0 || digit > 9 || unit > (Integer.MAX_VALUE - digit) / 10) return -1;
            unit = unit * 10 + digit;
        }
        return unit;
    }

    public static Object snapshot(Object data) {
        if (data instanceof DynamicGpuData.Transform transform) {
            return new DynamicGpuData.Transform(new Matrix4f(transform.modelView()),
                    new Vector4f(transform.colorModulator()), new Vector3f(transform.modelOffset()),
                    new Matrix4f(transform.textureMatrix()));
        }
        if (data instanceof DynamicGpuData.TerrainTransform terrain) {
            return new DynamicGpuData.TerrainTransform(new Matrix4f(terrain.modelView()),
                    terrain.textureAtlasWidth(), terrain.textureAtlasHeight());
        }
        return data;
    }

    public static void apply(RenderPipeline pipeline, Map<String, ?> uniforms) {
        boolean terrain = BindGroupLayout.flattenUniforms(pipeline.getBindGroupLayouts()).stream()
                .anyMatch(uniform -> uniform.name().equals("TerrainUniform"));
        apply(pipeline, uniforms, terrain);
    }

    public static void apply(RenderPipeline pipeline, Map<String, ?> uniforms, boolean terrain) {
        if (terrain) {
            if (uniforms.get("TerrainUniform") instanceof GpuBufferSlice slice
                    && slice.getData() instanceof DynamicGpuData.TerrainTransform transform) {
                Shaders.setModelViewMatrix(new Matrix4f(transform.modelView()));
                Shaders.atlasSizeX = transform.textureAtlasWidth();
                Shaders.atlasSizeY = transform.textureAtlasHeight();
                Shaders.uniform_atlasSize.setValue(Shaders.atlasSizeX, Shaders.atlasSizeY);
            }
            if (uniforms.get("ChunkSection") instanceof GpuBufferSlice slice) {
                if (slice.getData() instanceof DynamicGpuData.ChunkSectionInfo section) {
                    var camera = Config.getGameRenderer().gameRenderState().levelRenderState.cameraRenderState.pos;
                    Shaders.uniform_modelOffset.setValue((float) (section.x() - camera.x),
                            (float) (section.y() - camera.y), (float) (section.z() - camera.z));
                } else Shaders.setChunkSectionInfo(slice);
            }
        } else if (uniforms.get("DynamicTransforms") instanceof GpuBufferSlice slice) {
            if (slice.getData() instanceof DynamicGpuData.Transform transform) {
                Shaders.setDynamicTransforms(new DynamicUniforms.Transform(transform.modelView(),
                        transform.colorModulator(), transform.modelOffset(), transform.textureMatrix()));
            } else Shaders.setDynamicTransforms(slice);
        }
    }

    private ShaderGpuData() {}
}

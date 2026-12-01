package net.optifine.util;

import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;

public class SamplerUtils {
    public static boolean isBlur(GpuSampler sampler) {
        return sampler.getMagFilter() == FilterMode.LINEAR;
    }

    public static boolean isClamp(GpuSampler sampler) {
        return sampler.getAddressModeU() == AddressMode.CLAMP_TO_EDGE;
    }
}

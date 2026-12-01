package net.optifine.shaders.vulkan;

import net.optifine.shaders.backend.ShaderRenderState;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkPipelineColorBlendAttachmentState;

/** Immutable effective GL color state, including inherited MRT masks and blend equations. */
public record VulkanColorState(VulkanBlendState blend, int colorEquation, int alphaEquation, int writeMask) {
    private static final CaptureCache[] CACHES = new CaptureCache[18];

    public static List<VulkanColorState> capture(int count, boolean shadow) {
        int slot = count * 2 + (shadow ? 1 : 0);
        long version = ShaderRenderState.getColorStateVersion();
        CaptureCache cached = CACHES[slot];
        if (cached != null && cached.version == version) return cached.states;
        List<VulkanColorState> states = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            var state = ShaderRenderState.getBlendState(i);
            states.add(new VulkanColorState(new VulkanBlendState(true, !shadow && state.isEnabled(),
                state.getSrcFactor(), state.getDstFactor(), state.getSrcFactorAlpha(), state.getDstFactorAlpha()),
                ShaderRenderState.getBlendEquation(i, false), ShaderRenderState.getBlendEquation(i, true), ShaderRenderState.getColorMask(i)));
        }
        List<VulkanColorState> snapshot = List.copyOf(states);
        CACHES[slot] = new CaptureCache(version, snapshot);
        return snapshot;
    }

    private record CaptureCache(long version, List<VulkanColorState> states) {}

    public void apply(VkPipelineColorBlendAttachmentState attachment, int format) {
        this.blend.apply(attachment);
        attachment.colorBlendOp(equation(this.colorEquation)).alphaBlendOp(equation(this.alphaEquation))
            .colorWriteMask(format == VK12.VK_FORMAT_UNDEFINED ? 0 : this.writeMask);
        VulkanBlendState.finish(attachment, format);
    }

    private static int equation(int value) {
        return switch (value) {
            case 32774 -> VK12.VK_BLEND_OP_ADD;
            case 32778 -> VK12.VK_BLEND_OP_SUBTRACT;
            case 32779 -> VK12.VK_BLEND_OP_REVERSE_SUBTRACT;
            case 32775 -> VK12.VK_BLEND_OP_MIN;
            case 32776 -> VK12.VK_BLEND_OP_MAX;
            default -> throw new IllegalArgumentException("Unknown GL blend equation: " + value);
        };
    }
}

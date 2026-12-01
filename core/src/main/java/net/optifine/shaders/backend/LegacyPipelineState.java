package net.optifine.shaders.backend;

import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendOp;

/** Legacy shader state values, independent of the native API. */
public final class LegacyPipelineState {
    public static int encode(final BlendFactor blendFactor) {
        return switch (blendFactor) {
            case CONSTANT_ALPHA -> 32771;
            case CONSTANT_COLOR -> 32769;
            case DST_ALPHA -> 772;
            case DST_COLOR -> 774;
            case ONE -> 1;
            case ONE_MINUS_CONSTANT_ALPHA -> 32772;
            case ONE_MINUS_CONSTANT_COLOR -> 32770;
            case ONE_MINUS_DST_ALPHA -> 773;
            case ONE_MINUS_DST_COLOR -> 775;
            case ONE_MINUS_SRC_ALPHA -> 771;
            case ONE_MINUS_SRC_COLOR -> 769;
            case SRC_ALPHA -> 770;
            case SRC_ALPHA_SATURATE -> 776;
            case SRC_COLOR -> 768;
            case ZERO -> 0;
        };
    }

    public static int encode(final BlendOp blendOp) {
        return switch (blendOp) {
            case ADD -> 32774;
            case SUBTRACT -> 32778;
            case REVERSE_SUBTRACT -> 32779;
            case MIN -> 32775;
            case MAX -> 32776;
        };
    }
}

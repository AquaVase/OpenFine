package net.optifine.shaders.backend;

import com.mojang.renderpearl.api.GpuFormat;

/** Numeric format identifiers used in shader-pack declarations. */
public final class LegacyTextureFormats {
    public static GpuFormat decode(int internalFormat) {
        // Unsized legacy formats use their sized equivalents, as with glTexImage2D.
        int sizedFormat = switch (internalFormat) {
            case 6403 -> 33321;
            case 33319 -> 33323;
            case 6407 -> 32849;
            case 6408 -> 32856;
            default -> internalFormat;
        };
        GpuFormat rgbFormat = switch (sizedFormat) {
            case 32849 -> GpuFormat.RGB8_UNORM;
            case 32852 -> GpuFormat.RGB16_UNORM;
            case 36758 -> GpuFormat.RGB8_SNORM;
            case 36762 -> GpuFormat.RGB16_SNORM;
            case 34843 -> GpuFormat.RGB16_FLOAT;
            case 34837 -> GpuFormat.RGB32_FLOAT;
            case 36239 -> GpuFormat.RGB8_SINT;
            case 36221 -> GpuFormat.RGB8_UINT;
            case 36233 -> GpuFormat.RGB16_SINT;
            case 36215 -> GpuFormat.RGB16_UINT;
            default -> null;
        };
        if (rgbFormat != null) {
            return rgbFormat;
        }
        for (GpuFormat format : GpuFormat.values()) {
            if (format.hasColorAspect() && LegacyTextureFormats.encode(format) == sizedFormat) {
                return format;
            }
        }

        throw new IllegalArgumentException("Unsupported shader color format: " + internalFormat);
    }

    public static int encode(final GpuFormat gpuFormat) {
        return switch (gpuFormat) {
            case R8_UNORM -> 33321;
            case R8_SNORM -> 36756;
            case R16_UNORM -> 33322;
            case R16_SNORM -> 36760;
            case RG8_UNORM -> 33323;
            case RG8_SNORM -> 36757;
            case RG16_UNORM -> 33324;
            case RG16_SNORM -> 36761;
            default -> 0;
            case RGBA8_UNORM -> 32856;
            case RGBA8_SNORM -> 36759;
            case RGBA16_UNORM -> 32859;
            case RGB10A2_UNORM -> 32857;
            case D16_UNORM -> 33189;
            case RGBA16_SNORM -> 36763;
            case R8_UINT -> 33330;
            case R8_SINT -> 33329;
            case RG8_UINT -> 33336;
            case RG8_SINT -> 33335;
            case RGBA8_UINT -> 36220;
            case RGBA8_SINT -> 36238;
            case R16_UINT -> 33332;
            case R16_SINT -> 33331;
            case RG16_UINT -> 33338;
            case RG16_SINT -> 33337;
            case RGBA16_UINT -> 36214;
            case RGBA16_SINT -> 36232;
            case R32_UINT -> 33334;
            case R32_SINT -> 33333;
            case RG32_UINT -> 33340;
            case RG32_SINT -> 33339;
            case RGB32_UINT -> 36209;
            case RGB32_SINT -> 36227;
            case RGBA32_UINT -> 36208;
            case RGBA32_SINT -> 36226;
            case R16_FLOAT -> 33325;
            case RG16_FLOAT -> 33327;
            case RGBA16_FLOAT -> 34842;
            case R32_FLOAT -> 33326;
            case RG32_FLOAT -> 33328;
            case RGBA32_FLOAT -> 34836;
            case RGB10A2_UINT -> 36975;
            case RG11B10_FLOAT -> 35898;
            case D32_FLOAT -> 36012;
            case D32_FLOAT_S8_UINT -> 36013;
            case D24_UNORM_S8_UINT -> 35056;
            case S8_UINT -> 36168;
        };
    }
}

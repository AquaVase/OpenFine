package net.optifine.util;

import net.optifine.shaders.backend.ShaderBackends;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

public class GlUtil {
    public static ByteBuffer allocateMemory(int sizeIn) {
        return MemoryUtil.memAlloc(sizeIn);
    }

    public static void freeMemory(Buffer bufferIn) {
        MemoryUtil.memFree(bufferIn);
    }

    public static String getGlVendor() {
        return ShaderBackends.get().deviceInfo().vendor();
    }

    public static String getCpuInfo() {
        return net.minecraft.client.gui.components.debug.DebugEntrySystemSpecs.getCpuInfo();
    }

    public static String getGlRenderer() {
        return ShaderBackends.get().deviceInfo().renderer();
    }

    public static String getGlVersion() {
        return ShaderBackends.get().deviceInfo().version();
    }
}

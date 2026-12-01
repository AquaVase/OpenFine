package net.optifine.util;

import com.mojang.blaze3d.platform.NativeImage;
import java.lang.management.BufferPoolMXBean;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;

public class NativeMemory {
    private static final BufferPoolMXBean DIRECT_BUFFER_POOL = findDirectBufferPool();
    private static final long BUFFER_MAXIMUM = findBufferMaximum();
    private static long imageAllocated = 0L;

    public static long getBufferAllocated() {
        return DIRECT_BUFFER_POOL == null ? -1L : DIRECT_BUFFER_POOL.getMemoryUsed();
    }

    public static long getBufferMaximum() {
        return BUFFER_MAXIMUM < 0L ? Runtime.getRuntime().maxMemory() : BUFFER_MAXIMUM;
    }

    public static synchronized void imageAllocated(NativeImage nativeImage) {
        imageAllocated = imageAllocated + nativeImage.getSize();
    }

    public static synchronized void imageFreed(NativeImage nativeImage) {
        imageAllocated = imageAllocated - nativeImage.getSize();
    }

    public static long getImageAllocated() {
        return imageAllocated;
    }

    private static BufferPoolMXBean findDirectBufferPool() {
        for (BufferPoolMXBean pool : ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class)) {
            if ("direct".equals(pool.getName())) {
                return pool;
            }
        }

        return null;
    }

    private static long findBufferMaximum() {
        try {
            Method method = Class.forName("jdk.internal.misc.VM").getMethod("maxDirectMemory");
            return method.trySetAccessible() ? (long)method.invoke(null) : -1L;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return -1L;
        }
    }
}

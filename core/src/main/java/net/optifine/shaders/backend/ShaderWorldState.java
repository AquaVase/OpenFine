package net.optifine.shaders.backend;

import java.util.concurrent.atomic.AtomicLong;

/** World mutation signal; safe before device creation and from non-render threads. */
public final class ShaderWorldState {
    private static final AtomicLong REVISION = new AtomicLong();

    public static void invalidate() {
        REVISION.incrementAndGet();
    }

    public static long revision() {
        return REVISION.get();
    }

    private ShaderWorldState() {}
}

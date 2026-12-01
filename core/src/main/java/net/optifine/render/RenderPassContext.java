package net.optifine.render;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/** Supplies the active subpass to rendering code that predates explicit pass layouts. */
public final class RenderPassContext {
    private static final ThreadLocal<Deque<RenderPass>> ACTIVE =
            ThreadLocal.withInitial(ArrayDeque::new);

    public static void enter(RenderPass pass) {
        ACTIVE.get().push(Objects.requireNonNull(pass));
    }

    public static void exit(RenderPass pass) {
        Deque<RenderPass> passes = ACTIVE.get();
        if (passes.peek() != pass) {
            throw new IllegalStateException("Render passes must close in reverse creation order");
        }
        passes.pop();
        if (passes.isEmpty()) ACTIVE.remove();
    }

    public static RenderPassLayout.Subpass activeSubpass() {
        RenderPass pass = ACTIVE.get().peek();
        if (pass == null) {
            ACTIVE.remove();
            throw new IllegalStateException("A render pass is required to compile a pipeline");
        }
        return pass.activeSubpass();
    }

    private RenderPassContext() {}
}

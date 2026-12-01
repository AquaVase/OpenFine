package net.optifine.shaders.backend;

import java.util.function.Supplier;

public interface ShaderDebugLabels {
    ShaderDebugLabels NONE =
            new ShaderDebugLabels() {
                @Override
                public void pushDebugGroup(Supplier<String> label) {}

                @Override
                public void popDebugGroup() {}
            };

    void pushDebugGroup(Supplier<String> label);

    void popDebugGroup();
}

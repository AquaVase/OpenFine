package net.optifine.render;

import com.mojang.renderpearl.api.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Retains the vertex layout used to compile a pipeline across shader-pack changes. */
public final class VertexFormatSnapshot {
    public static List<VertexFormat> capture(List<VertexFormat> formats) {
        List<VertexFormat> result = new ArrayList<>(formats.size());
        for (VertexFormat format : formats) result.add(format == null ? null : format.duplicate());
        return Collections.unmodifiableList(result);
    }

    public static boolean matches(List<VertexFormat> captured, List<VertexFormat> current) {
        if (captured.size() != current.size()) return false;
        for (int i = 0; i < captured.size(); i++) {
            VertexFormat before = captured.get(i), after = current.get(i);
            if (before == null || after == null) {
                if (before != after) return false;
            } else if (!before.equals(after) || before.getStepRate() != after.getStepRate()) return false;
        }
        return true;
    }

    private VertexFormatSnapshot() {}
}

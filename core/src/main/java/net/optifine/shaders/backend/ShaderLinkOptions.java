package net.optifine.shaders.backend;

/** Explicit inputs to the legacy linker; no backend reads parser scratch globals. */
public record ShaderLinkOptions(
        boolean entity,
        boolean midTexCoord,
        boolean tangent,
        boolean velocity,
        boolean midBlock,
        boolean arbGeometry,
        boolean extGeometry,
        int maxVertices) {}

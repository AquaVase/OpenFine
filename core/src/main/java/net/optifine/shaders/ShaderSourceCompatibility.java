package net.optifine.shaders;

import java.util.regex.Pattern;

/** Normalizes unreachable legacy GLSL that desktop drivers accept after discard. */
public final class ShaderSourceCompatibility {
    private static final Pattern NON_CODE = Pattern.compile("(?s)/\\*.*?\\*/|//[^\\r\\n]*|(?m)^[\\t ]*#[^\\r\\n]*");
    private static final Pattern MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(\\s*(?:void\\s*)?\\)\\s*\\{");

    public static String removeDiscardedMainTail(String source) {
        // Vulkan calls this after preprocessing. For raw OpenGL source, retain
        // conditional branches so a disabled discard cannot remove reachable code.
        if (Pattern.compile("(?m)^[\\t ]*#\\s*(?:if|ifdef|ifndef|elif|else|endif)\\b").matcher(source).find()) return source;
        char[] code = source.toCharArray();
        var hidden = NON_CODE.matcher(source);
        while (hidden.find()) for (int i = hidden.start(); i < hidden.end(); i++)
            if (code[i] != '\n' && code[i] != '\r') code[i] = ' ';
        String visible = new String(code);
        var main = MAIN.matcher(visible);
        if (!main.find()) return source;
        int depth = 1, discardEnd = -1;
        char previous = '{';
        for (int i = main.end(); i < code.length; i++) {
            char token = code[i];
            if (Character.isWhitespace(token)) continue;
            if (token == '{') depth++;
            if (token == '}' && --depth == 0) {
                if (discardEnd < 0) return source;
                String tail = source.substring(discardEnd, i).replaceAll("[^\\r\\n]", " ");
                return source.substring(0, discardEnd) + tail + source.substring(i);
            } else if (token != '}') {
                // The decrement above only applies to closing braces.
                if (depth == 1 && discardEnd < 0 && (previous == '{' || previous == ';' || previous == '}')
                        && visible.startsWith("discard", i) && (i + 7 == code.length || !Character.isJavaIdentifierPart(code[i + 7]))) {
                    int semicolon = i + 7;
                    while (semicolon < code.length && Character.isWhitespace(code[semicolon])) semicolon++;
                    if (semicolon < code.length && code[semicolon] == ';') discardEnd = semicolon + 1;
                }
            }
            previous = token;
        }
        return source;
    }

    private ShaderSourceCompatibility() {}
}

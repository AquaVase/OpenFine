package net.optifine.shaders.vulkan;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/** Identifies explicit texture bindings before shaderc assigns bindings to all resources. */
final class VulkanTextureBindings {
    private static final Pattern TOKEN = Pattern.compile("[A-Za-z_][A-Za-z_0-9]*|[^\\s]");

    static Set<String> explicitNames(String source) {
        String clean = source.replaceAll("(?m)^\\s*#.*$", "");
        var matcher = TOKEN.matcher(clean);
        var statement = new java.util.ArrayList<String>();
        Set<String> names = new HashSet<>();
        int braces = 0;
        while (matcher.find()) {
            String token = matcher.group();
            if (token.equals("{")) { braces++; statement.clear(); }
            else if (token.equals("}")) { braces--; statement.clear(); }
            else if (braces == 0 && token.equals(";")) {
                collect(statement, names);
                statement.clear();
            } else if (braces == 0) statement.add(token);
        }
        return Set.copyOf(names);
    }

    private static void collect(java.util.List<String> tokens, Set<String> names) {
        if (!tokens.contains("uniform")) return;
        boolean binding = false;
        int type = -1;
        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            if (token.equals("layout") && i + 1 < tokens.size() && tokens.get(i + 1).equals("(")) {
                int depth = 1;
                for (i += 2; i < tokens.size() && depth > 0; i++) {
                    String qualifier = tokens.get(i);
                    if (qualifier.equals("(")) depth++;
                    if (qualifier.equals(")")) depth--;
                    if (depth == 1 && qualifier.equals("binding") && i + 1 < tokens.size()
                        && tokens.get(i + 1).equals("=")) binding = true;
                }
                i--;
            } else if (type < 0 && token.matches("(?:_of_)?[iu]?(?:sampler|image)\\w+")) type = i;
        }
        if (!binding || type < 0) return;
        int depth = 0;
        boolean name = true;
        for (int i = type + 1; i < tokens.size(); i++) {
            String token = tokens.get(i);
            if (name && depth == 0 && token.matches("[A-Za-z_]\\w*")) {
                names.add(token);
                name = false;
            }
            if (token.equals("[") || token.equals("(")) depth++;
            if (token.equals("]") || token.equals(")")) depth--;
            if (depth == 0 && token.equals(",")) name = true;
        }
    }

    static String baseName(String reflected) {
        String name = VulkanRectangleShaders.uniformName(reflected);
        int array = name.indexOf('[');
        return array < 0 ? name : name.substring(0, array);
    }
}

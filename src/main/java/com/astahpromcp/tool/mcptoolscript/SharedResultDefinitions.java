package com.astahpromcp.tool.mcptoolscript;

import com.astahpromcp.tool.JsonSupport;
import com.astahpromcp.tool.ToolDefinition;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// The definitions that the result schemas of the callable tool functions share, so that one answer carries each of them once.
final class SharedResultDefinitions {
    
    // victools refers to the type a schema describes as '#', which means that type only inside that schema
    private static final String ROOT_REF = "\"$ref\":\"#\"";
    
    private static final String DEFS_PREFIX = "#/$defs/";
    
    private static final Pattern REF = Pattern.compile("\"\\$ref\":\"([^\"]*)\"");
    
    // The result schema that one tool function is described with, and the shared definitions it refers to
    record Split(
        Map<String, Object> outputSchema,
        Map<String, Object> definitions
    ) {
    }
    
    private final Map<String, Split> splits;
    
    private SharedResultDefinitions(Map<String, Split> splits) {
        this.splits = splits;
    }
    
    Split splitOf(String toolName) {
        return splits.get(toolName);
    }
    
    static SharedResultDefinitions of(Collection<ToolDefinition> definitions) {
        // Every text each definition is written with, by its name
        Map<String, Set<String>> textsByName = new HashMap<>();
        for (ToolDefinition definition : definitions) {
            definitionsOf(definition.toolSchema().outputSchema()).forEach((name, schema) ->
                    textsByName.computeIfAbsent(name, key -> new LinkedHashSet<>()).add(json(schema)));
        }
        
        Map<String, Map<String, String>> candidates = new LinkedHashMap<>();
        for (ToolDefinition definition : definitions) {
            Map<String, String> candidate = candidateOf(definition.toolSchema().outputSchema(), textsByName);
            if (candidate != null) {
                candidates.put(definition.toolSchema().name(), candidate);
            }
        }
        
        // The text most result schemas write a definition with is the one they share; on a tie, the first registered
        Map<String, Map<String, Integer>> counts = new HashMap<>();
        candidates.values().forEach(candidate -> candidate.forEach((name, text) ->
                counts.computeIfAbsent(name, key -> new LinkedHashMap<>()).merge(text, 1, Integer::sum)));
        Map<String, String> shared = new HashMap<>();
        counts.forEach((name, byText) -> shared.put(name,
                byText.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey()));
        
        // A result schema with a definition written otherwise keeps its own '$defs': sharing one text would describe it wrongly
        Map<String, Split> splits = new HashMap<>();
        for (ToolDefinition definition : definitions) {
            Map<String, Object> schema = definition.toolSchema().outputSchema();
            Map<String, String> candidate = candidates.get(definition.toolSchema().name());
            
            if (candidate != null && candidate.entrySet().stream().allMatch(entry -> entry.getValue().equals(shared.get(entry.getKey())))) {
                Map<String, Object> referred = new LinkedHashMap<>();
                candidate.forEach((name, text) -> referred.put(name, parse(text)));
                splits.put(definition.toolSchema().name(), new Split(withoutDefinitions(schema), referred));
            } else {
                splits.put(definition.toolSchema().name(), new Split(schema == null ? Map.of() : schema, Map.of()));
            }
        }
        
        return new SharedResultDefinitions(Map.copyOf(splits));
    }
    
    // The definitions of a result schema as they would be shared, with a reference to its root pointing to the root's own definition.
    // Null when they cannot be shared: when the root matches no definition, or when a reference would point outside them.
    private static Map<String, String> candidateOf(Map<String, Object> schema, Map<String, Set<String>> textsByName) {
        Map<String, Object> definitions = definitionsOf(schema);
        Map<String, String> candidate = new LinkedHashMap<>();
        if (definitions.isEmpty()) {
            return candidate;
        }
        
        String rootText = json(withoutDefinitions(schema));
        String rootName = null;
        if (json(definitions).contains(ROOT_REF)) {
            List<String> names = textsByName.entrySet().stream()
                    .filter(entry -> entry.getValue().contains(rootText))
                    .map(Map.Entry::getKey)
                    .toList();
            if (names.size() != 1 || definitions.containsKey(names.get(0))) {
                return null;
            }
            rootName = names.get(0);
        }
        
        for (Map.Entry<String, Object> entry : definitions.entrySet()) {
            String text = json(entry.getValue());
            candidate.put(entry.getKey(), rootName == null ? text : text.replace(ROOT_REF, "\"$ref\":\"" + DEFS_PREFIX + rootName + "\""));
        }
        if (rootName != null) {
            candidate.put(rootName, rootText);
        }
        
        for (String text : List.of(String.join("", candidate.values()), rootText)) {
            Matcher matcher = REF.matcher(text);
            while (matcher.find()) {
                String ref = matcher.group(1);
                if (!ref.startsWith(DEFS_PREFIX) || !candidate.containsKey(ref.substring(DEFS_PREFIX.length()))) {
                    return null;
                }
            }
        }
        
        return candidate;
    }
    
    @SuppressWarnings("unchecked")
    private static Map<String, Object> definitionsOf(Map<String, Object> schema) {
        Object definitions = schema == null ? null : schema.get("$defs");
        return definitions instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }
    
    private static Map<String, Object> withoutDefinitions(Map<String, Object> schema) {
        if (schema == null) {
            return Map.of();
        }
        if (!schema.containsKey("$defs")) {
            return schema;
        }
        
        Map<String, Object> copy = new LinkedHashMap<>(schema);
        copy.remove("$defs");
        return copy;
    }
    
    private static String json(Object value) {
        return JsonSupport.OBJ_MAPPER.writeValueAsString(value);
    }
    
    @SuppressWarnings("unchecked")
    private static Map<String, Object> parse(String text) {
        return JsonSupport.OBJ_MAPPER.readValue(text, LinkedHashMap.class);
    }
}

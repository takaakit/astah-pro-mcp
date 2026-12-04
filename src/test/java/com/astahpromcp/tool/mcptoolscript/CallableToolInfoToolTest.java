package com.astahpromcp.tool.mcptoolscript;

import com.astahpromcp.config.McpServerConfig;
import com.astahpromcp.server.ToolCatalogAssembler;
import com.astahpromcp.tool.JsonSupport;
import com.astahpromcp.tool.ResponseSupport;
import com.astahpromcp.tool.ToolDefinition;
import com.astahpromcp.tool.ToolProvider;
import com.astahpromcp.tool.astah.pro.mcptoolscript.AstahMcpToolScriptHost;
import com.astahpromcp.tool.astah.pro.image.DiagramThumbnails;
import com.astahpromcp.tool.manifest.NotMcpToolScriptCallableReason;
import com.astahpromcp.tool.manifest.ToolCatalog;
import com.astahpromcp.tool.manifest.ToolManifest;
import com.astahpromcp.tool.mcptoolscript.outputdto.CallableToolChunkDTO;
import com.astahpromcp.tool.mcptoolscript.outputdto.CallableToolInfoDTO;
import com.astahpromcp.tool.mcptoolscript.outputdto.CallableToolInfoListDTO;
import com.astahpromcp.tool.mcptoolscript.outputdto.CallableToolSummaryDTO;
import com.astahpromcp.tool.projectdiff.ProjectDiffJobs;
import io.modelcontextprotocol.json.schema.JsonSchemaValidator;
import io.modelcontextprotocol.json.schema.jackson3.DefaultJsonSchemaValidator;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

public class CallableToolInfoToolTest {
    
    // Smaller than any entry, so that every tool function gets a chunk of its own.
    private static final int ONE_TOOL_PER_CHUNK = 1;
    
    @TempDir
    Path workspaceDir;
    
    // The project comparisons the tools of the catalog share
    private ProjectDiffJobs projectDiffJobs;
    
    @BeforeEach
    void setUp() {
        projectDiffJobs = new ProjectDiffJobs(workspaceDir.resolve("project-diff"));
    }
    
    @AfterEach
    void tearDown() {
        projectDiffJobs.shutdown();
    }
    
    private static ToolDefinition definition(String name, String description) {
        McpSchema.Tool schema = McpSchema.Tool.builder(name, JsonSupport.MCP_JSON_MAPPER,
                        "{\"type\":\"object\",\"properties\":{\"id\":{\"type\":\"string\"}}}")
                .description(description)
                .outputSchema(JsonSupport.MCP_JSON_MAPPER,
                        "{\"type\":\"object\",\"properties\":{\"name\":{\"type\":\"string\"}}}")
                .build();
        
        return new ToolDefinition(schema, ToolDefinition.ResultKind.DTO, (exchange, request) -> ResponseSupport.success(Map.of("ok", true)));
    }
    
    private static ToolDefinition definitionWithoutOutputSchema(String name, String description) {
        McpSchema.Tool schema = McpSchema.Tool.builder(name, JsonSupport.MCP_JSON_MAPPER,
                        "{\"type\":\"object\",\"properties\":{\"id\":{\"type\":\"string\"}}}")
                .description(description)
                .build();
        
        return new ToolDefinition(schema, ToolDefinition.ResultKind.DTO_AND_CONTENTS,
                (exchange, request) -> ResponseSupport.success(Map.of("ok", true), List.of()));
    }
    
    // A tool function that takes the arguments the given schema declares
    private static ToolDefinition definitionTaking(String name, String inputSchema) {
        McpSchema.Tool schema = McpSchema.Tool.builder(name, JsonSupport.MCP_JSON_MAPPER, inputSchema)
                .description("Tool " + name)
                .build();
        
        return new ToolDefinition(schema, ToolDefinition.ResultKind.DTO, (exchange, request) -> ResponseSupport.success(Map.of("ok", true)));
    }
    
    private static ToolDefinition definitionOf(String name, String description, int descriptionChars) {
        return definition(name, description.repeat(descriptionChars));
    }
    
    private static McpSchema.CallToolResult call(CallableToolInfoTool tool, String toolName, Map<String, Object> arguments) {
        ToolDefinition definition = tool.createToolDefinitions().stream()
                .filter(candidate -> candidate.toolSchema().name().equals(toolName))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No tool function is named " + toolName));
        
        return definition.toolHandler().apply(null, new McpSchema.CallToolRequest(toolName, arguments, null));
    }
    
    private static McpSchema.CallToolResult chunkResult(CallableToolInfoTool tool, Integer chunkIndex) {
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("chunkIndex", chunkIndex);
        
        return call(tool, "get_chunk_of_tools_callable_from_mcp_tool_script", arguments);
    }
    
    private static CallableToolChunkDTO chunk(CallableToolInfoTool tool, int chunkIndex) {
        McpSchema.CallToolResult result = chunkResult(tool, chunkIndex);
        
        assertFalse(Boolean.TRUE.equals(result.isError()), String.valueOf(result.content()));
        
        return JsonSupport.OBJ_MAPPER.convertValue(result.structuredContent(), CallableToolChunkDTO.class);
    }
    
    private static List<CallableToolChunkDTO> allChunks(CallableToolInfoTool tool) {
        List<CallableToolChunkDTO> chunks = new ArrayList<>();
        chunks.add(chunk(tool, 0));
        for (int index = 1; index < chunks.get(0).totalChunks(); index++) {
            chunks.add(chunk(tool, index));
        }
        return chunks;
    }
    
    private static CallableToolInfoListDTO info(AstahToolRegistry registry, List<String> toolNames) {
        return info(new CallableToolInfoTool(registry), toolNames);
    }
    
    private static CallableToolInfoListDTO info(CallableToolInfoTool tool, List<String> toolNames) {
        McpSchema.CallToolResult result = infoResult(tool, toolNames);
        
        assertFalse(Boolean.TRUE.equals(result.isError()), String.valueOf(result.content()));
        
        return JsonSupport.OBJ_MAPPER.convertValue(result.structuredContent(), CallableToolInfoListDTO.class);
    }
    
    private static McpSchema.CallToolResult infoResult(AstahToolRegistry registry, List<String> toolNames) {
        return infoResult(new CallableToolInfoTool(registry), toolNames);
    }
    
    private static McpSchema.CallToolResult infoResult(CallableToolInfoTool tool, List<String> toolNames) {
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("toolNames", toolNames);
        
        return call(tool, "get_info_of_tools_callable_from_mcp_tool_script", arguments);
    }
    
    // The schema of the answer this tool function publishes, which is what the MCP SDK checks every answer against
    private static Map<String, Object> publishedInfoOutputSchema(CallableToolInfoTool tool) {
        return tool.createToolDefinitions().stream()
                .filter(candidate -> candidate.toolSchema().name().equals("get_info_of_tools_callable_from_mcp_tool_script"))
                .findFirst()
                .orElseThrow()
                .toolSchema()
                .outputSchema();
    }
    
    private static String errorOf(McpSchema.CallToolResult result) {
        assertTrue(Boolean.TRUE.equals(result.isError()),
                "The call was expected to fail but succeeded: " + result.structuredContent());
        
        return String.valueOf(result.content());
    }
    
    private static String infoExpectingError(AstahToolRegistry registry, List<String> toolNames) {
        return errorOf(infoResult(registry, toolNames));
    }
    
    private static List<String> namesOf(List<CallableToolChunkDTO> chunks) {
        return chunks.stream().flatMap(chunk -> chunk.tools().stream()).map(CallableToolSummaryDTO::name).toList();
    }
    
    // The bytes the entries of a chunk take up, counted the way the split counts them
    private static int entryBytesOf(CallableToolChunkDTO chunk) {
        int bytes = 0;
        for (CallableToolSummaryDTO entry : chunk.tools()) {
            bytes += JsonSupport.OBJ_MAPPER.writeValueAsString(entry).getBytes(StandardCharsets.UTF_8).length + 1;
        }
        return bytes;
    }
    
    private static AstahToolRegistry registryOf(ToolDefinition... definitions) {
        ToolProvider provider = () -> List.of(definitions);
        return AstahToolRegistry.of(provider.createToolDefinitions(), Map.of());
    }
    
    private static AstahToolRegistry manyTools(int count, int descriptionChars) {
        ToolDefinition[] definitions = new ToolDefinition[count];
        for (int i = 0; i < count; i++) {
            definitions[i] = definitionOf("tool_" + i, "x", descriptionChars);
        }
        return registryOf(definitions);
    }
    
    private static AstahToolRegistry sampleRegistry() {
        ToolProvider provider = () -> List.of(
                definition("get_class_info", "Return the information of the specified class."),
                definition("get_attr_info", "Return the information of the specified attribute of a class."),
                definition("create_class", "Create a class in the project."),
                definitionWithoutOutputSchema("create_note", "Create a note on the specified diagram."),
                definition("capture_dgm_img", "Capture a PNG image of the specified diagram."),
                definition("get_info_of_document", "Return a reference document."));
        
        // The reasons the manifest gives these two, stated here because this registry has no manifest behind it
        return AstahToolRegistry.of(provider.createToolDefinitions(), Map.of(
                "capture_dgm_img", NotMcpToolScriptCallableReason.RETURNS_NO_STRUCTURED_CONTENT,
                "get_info_of_document", NotMcpToolScriptCallableReason.PERFORMS_BLOCKING_IO));
    }
    
    private AstahToolRegistry realRegistry() {
        ToolCatalog catalog = ToolCatalogAssembler.build(DiagramThumbnails.OMIT, workspaceDir.resolve("images"), workspaceDir, workspaceDir.resolve("document-cache"), projectDiffJobs);
        ToolManifest manifest = ToolManifest.load();
        
        return new McpToolScriptProviderFactory().createToolProviders(catalog, manifest, new AstahMcpToolScriptHost()).registry();
    }
    
    // One name at a time covers every tool function; as many names as one call accepts, in registration order and in reverse, covers answers that share definitions between several entries.
    private static List<List<String>> requestsOverTheCatalog(AstahToolRegistry registry) {
        List<String> names = List.copyOf(registry.mcpToolScriptCallableNames());
        List<String> reversed = new ArrayList<>(names);
        Collections.reverse(reversed);
        
        List<List<String>> requests = new ArrayList<>();
        names.forEach(name -> requests.add(List.of(name)));
        for (List<String> order : List.of(names, reversed)) {
            for (int from = 0; from < order.size(); from += McpServerConfig.CALLABLE_TOOL_INFO_MAX_NAMES) {
                requests.add(order.subList(from, Math.min(from + McpServerConfig.CALLABLE_TOOL_INFO_MAX_NAMES, order.size())));
            }
        }
        return requests;
    }
    
    private static final String DEFS_PREFIX = "#/$defs/";
    
    private static final String ROOT_REF = "\"$ref\":\"#\"";
    
    // Every '$ref' in a schema
    private static List<String> refsIn(Object schema) {
        List<String> refs = new ArrayList<>();
        Deque<Object> todo = new ArrayDeque<>();
        todo.push(schema == null ? Map.of() : schema);
        while (!todo.isEmpty()) {
            Object node = todo.pop();
            if (node instanceof Map<?, ?> map) {
                map.forEach((key, value) -> {
                    if ("$ref".equals(key) && value instanceof String ref) {
                        refs.add(ref);
                    } else if (value != null) {
                        todo.push(value);
                    }
                });
            } else if (node instanceof List<?> list) {
                list.forEach(todo::push);
            }
        }
        return refs;
    }
    
    // The names of the shared definitions a result schema reaches, directly or through other definitions
    private static Set<String> reachedFrom(CallableToolInfoListDTO answer, Map<String, Object> schema) {
        Set<String> reached = new LinkedHashSet<>();
        Deque<Object> todo = new ArrayDeque<>();
        todo.push(schema);
        while (!todo.isEmpty()) {
            for (String ref : refsIn(todo.pop())) {
                String name = ref.startsWith(DEFS_PREFIX) ? ref.substring(DEFS_PREFIX.length()) : null;
                if (name != null && reached.add(name) && answer.defs().get(name) != null) {
                    todo.push(answer.defs().get(name));
                }
            }
        }
        return reached;
    }
    
    // The result schema of an entry put back together from the answer: the shared definitions it reaches go back into '$defs', and a definition of its root back to '#'
    @SuppressWarnings("unchecked")
    private static Map<String, Object> rebuilt(CallableToolInfoListDTO answer, CallableToolInfoDTO entry) {
        Map<String, Object> schema = entry.outputSchema();
        Set<String> reached = schema.containsKey("$defs") ? Set.of() : reachedFrom(answer, schema);
        if (reached.isEmpty()) {
            return schema;
        }
        
        String rootText = JsonSupport.OBJ_MAPPER.writeValueAsString(schema);
        String rootName = reached.stream()
                .filter(name -> JsonSupport.OBJ_MAPPER.writeValueAsString(answer.defs().get(name)).equals(rootText))
                .findFirst()
                .orElse(null);
        
        Map<String, Object> definitions = new LinkedHashMap<>();
        for (String name : reached) {
            if (name.equals(rootName)) {
                continue;
            }
            String text = JsonSupport.OBJ_MAPPER.writeValueAsString(answer.defs().get(name));
            if (rootName != null) {
                text = text.replace("\"$ref\":\"" + DEFS_PREFIX + rootName + "\"", ROOT_REF);
            }
            definitions.put(name, JsonSupport.OBJ_MAPPER.readValue(text, LinkedHashMap.class));
        }
        
        Map<String, Object> rebuilt = new LinkedHashMap<>(schema);
        rebuilt.put("$defs", definitions);
        return rebuilt;
    }
    
    // A tool function whose result schema is the given JSON text
    private static ToolDefinition definitionReturning(String name, String outputSchema) {
        McpSchema.Tool schema = McpSchema.Tool.builder(name, JsonSupport.MCP_JSON_MAPPER,
                        "{\"type\":\"object\",\"properties\":{\"id\":{\"type\":\"string\"}}}")
                .description("Tool " + name)
                .outputSchema(JsonSupport.MCP_JSON_MAPPER, outputSchema)
                .build();
        
        return new ToolDefinition(schema, ToolDefinition.ResultKind.DTO, (exchange, request) -> ResponseSupport.success(Map.of("ok", true)));
    }
    
    // A result schema that refers twice to the named definition, whose description runs to the given length
    private static String schemaReferringTo(String definitionName, int descriptionChars) {
        return "{\"type\":\"object\",\"properties\":{"
                + "\"first\":{\"$ref\":\"" + DEFS_PREFIX + definitionName + "\"},"
                + "\"second\":{\"$ref\":\"" + DEFS_PREFIX + definitionName + "\"}},"
                + "\"$defs\":{\"" + definitionName + "\":{\"type\":\"object\",\"description\":\"" + "x".repeat(descriptionChars) + "\"}}}";
    }
    
    @Test
    void getChunkOfToolsCallable_ok_returnsOnlyTheToolFunctionsAScriptCanCall() {
        List<CallableToolChunkDTO> chunks = allChunks(new CallableToolInfoTool(sampleRegistry()));
        
        assertEquals(List.of("get_class_info", "get_attr_info", "create_class", "create_note"), namesOf(chunks));
        assertEquals(4, chunks.get(0).totalTools());
    }
    
    @Test
    void getChunkOfToolsCallable_ok_leavesOutTheToolFunctionsPublishedDirectly() {
        List<String> names = namesOf(allChunks(new CallableToolInfoTool(sampleRegistry(), ONE_TOOL_PER_CHUNK)));
        
        assertFalse(names.contains("capture_dgm_img"), "it returns binary content");
        assertFalse(names.contains("get_info_of_document"), "it performs blocking IO");
    }
    
    @Test
    void getChunkOfToolsCallable_ok_keepsRegistrationOrderAcrossChunks() {
        AstahToolRegistry registry = sampleRegistry();
        
        List<CallableToolChunkDTO> chunks = allChunks(new CallableToolInfoTool(registry, ONE_TOOL_PER_CHUNK));
        
        assertEquals(4, chunks.size());
        for (int index = 0; index < chunks.size(); index++) {
            assertEquals(index, chunks.get(index).chunkIndex(), "Every chunk states the index it answers for");
        }
        assertEquals(List.copyOf(registry.mcpToolScriptCallableNames()), namesOf(chunks),
                "The registry is ordered by the manifest, and reading the chunks in index order must not reorder it");
    }
    
    @Test
    void getChunkOfToolsCallable_ok_carriesTheDescriptionOfEveryToolFunction() {
        CallableToolSummaryDTO entry = chunk(new CallableToolInfoTool(sampleRegistry()), 0).tools().get(0);
        
        assertEquals("get_class_info", entry.name());
        assertEquals("Return the information of the specified class.", entry.description());
    }
    
    @Test
    void getChunkOfToolsCallable_ok_carriesTheArgumentNamesOfEveryToolFunction() {
        AstahToolRegistry registry = registryOf(
                definitionTaking("set_location", "{\"type\":\"object\",\"properties\":{\"nodePresentationId\":{\"type\":\"string\"},\"locationX\":{\"type\":\"integer\"},\"locationY\":{\"type\":\"integer\"}}}"),
                definitionTaking("get_project_info", "{\"type\":\"object\"}"));
        
        List<CallableToolSummaryDTO> entries = chunk(new CallableToolInfoTool(registry), 0).tools();
        
        assertEquals(List.of("nodePresentationId", "locationX", "locationY"), entries.get(0).arguments(),
                "The argument names come as the schema spells and orders them");
        assertEquals(List.of(), entries.get(1).arguments(), "A tool function that takes no arguments has none to list");
    }
    
    @Test
    @SuppressWarnings("unchecked")
    void getChunkOfToolsCallable_ok_listsTheDeclaredArgumentNamesOverTheRealCatalog() {
        AstahToolRegistry registry = realRegistry();
        
        for (CallableToolChunkDTO chunk : allChunks(new CallableToolInfoTool(registry))) {
            for (CallableToolSummaryDTO entry : chunk.tools()) {
                Map<String, Object> properties = (Map<String, Object>) registry.find(entry.name()).toolSchema().inputSchema().get("properties");
                List<String> declared = properties == null ? List.of() : List.copyOf(properties.keySet());
                
                assertEquals(declared, entry.arguments(), "The argument names of " + entry.name() + " must be those its arguments' schema declares");
            }
        }
    }
    
    // The MCP SDK checks every answer against the schema this tool function publishes, and an answer that fails the check reaches the caller as an error.
    @Test
    void getChunkOfToolsCallable_ok_answersWithinItsPublishedSchemaOverTheRealCatalog() {
        CallableToolInfoTool tool = new CallableToolInfoTool(realRegistry());
        Map<String, Object> schema = tool.createToolDefinitions().stream()
                .filter(candidate -> candidate.toolSchema().name().equals("get_chunk_of_tools_callable_from_mcp_tool_script"))
                .findFirst()
                .orElseThrow()
                .toolSchema()
                .outputSchema();
        JsonSchemaValidator validator = new DefaultJsonSchemaValidator(JsonSupport.OBJ_MAPPER);
        
        int totalChunks = chunk(tool, 0).totalChunks();
        for (int index = 0; index < totalChunks; index++) {
            McpSchema.CallToolResult result = chunkResult(tool, index);
            assertFalse(Boolean.TRUE.equals(result.isError()), String.valueOf(result.content()));
            
            JsonSchemaValidator.ValidationResponse validation = validator.validate(schema, result.structuredContent());
            assertTrue(validation.valid(), "Chunk " + index + " does not fit the published schema: " + validation.errorMessage());
        }
    }
    
    @Test
    void getChunkOfToolsCallable_ng_requiresTheChunkIndex() {
        CallableToolInfoTool tool = new CallableToolInfoTool(sampleRegistry());
        McpSchema.Tool schema = tool.createToolDefinitions().get(0).toolSchema();
        
        assertEquals("get_chunk_of_tools_callable_from_mcp_tool_script", schema.name());
        assertEquals(List.of("chunkIndex"), schema.inputSchema().get("required"));
        
        String message = errorOf(call(tool, "get_chunk_of_tools_callable_from_mcp_tool_script", Map.of()));
        assertTrue(message.contains("chunkIndex"), message);
    }
    
    @Test
    void getChunkOfToolsCallable_ng_rejectsANullChunkIndex() {
        errorOf(chunkResult(new CallableToolInfoTool(sampleRegistry()), null));
    }
    
    @Test
    void getChunkOfToolsCallable_ok_staysWithinItsBudgetOverTheRealCatalog() {
        AstahToolRegistry registry = realRegistry();
        
        List<CallableToolChunkDTO> chunks = allChunks(new CallableToolInfoTool(registry));
        
        assertEquals(List.copyOf(registry.mcpToolScriptCallableNames()), namesOf(chunks),
                "Reading every chunk must yield every callable tool function, once each and in order");
        assertEquals(namesOf(chunks).size(), chunks.get(0).totalTools(),
                "'totalTools' must count every entry the chunks carry");
        for (CallableToolChunkDTO chunk : chunks) {
            assertEquals(chunks.size(), chunk.totalChunks(), "Every chunk reports the same number of chunks");
            assertEquals(chunks.get(0).totalTools(), chunk.totalTools(), "Every chunk reports the same total");
        }
        
        for (CallableToolChunkDTO chunk : chunks) {
            int entryBytes = entryBytesOf(chunk);
            assertTrue(entryBytes <= McpServerConfig.CALLABLE_TOOL_CHUNK_MAX_BYTES,
                    "Chunk " + chunk.chunkIndex() + " holds " + entryBytes + " bytes of entries, above the budget of "
                            + McpServerConfig.CALLABLE_TOOL_CHUNK_MAX_BYTES + ". A single description has outgrown a whole chunk.");
            
            int responseBytes = JsonSupport.OBJ_MAPPER.writeValueAsString(chunk).getBytes(StandardCharsets.UTF_8).length;
            assertTrue(responseBytes <= McpServerConfig.CALLABLE_TOOL_CHUNK_MAX_BYTES + 1_024,
                    "Chunk " + chunk.chunkIndex() + " answers with " + responseBytes + " bytes, more than its entries and a small envelope");
        }
    }
    
    @Test
    void getChunkOfToolsCallable_ok_splitsIntoChunksWithinTheBudget() {
        int budget = 1_000;
        
        List<CallableToolChunkDTO> chunks = allChunks(new CallableToolInfoTool(manyTools(30, 100), budget));
        
        assertTrue(chunks.size() > 1, "Thirty entries of about 130 bytes do not fit in one chunk of " + budget + " bytes");
        for (CallableToolChunkDTO chunk : chunks) {
            assertTrue(entryBytesOf(chunk) <= budget, "Chunk " + chunk.chunkIndex() + " is over the budget: " + entryBytesOf(chunk));
        }
        
        List<String> expected = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            expected.add("tool_" + i);
        }
        assertEquals(expected, namesOf(chunks), "Every entry is in exactly one chunk, in order");
    }
    
    @Test
    void getChunkOfToolsCallable_ok_keepsAToolFunctionLargerThanTheBudgetInAChunkOfItsOwn() {
        AstahToolRegistry registry = registryOf(
                definitionOf("small_before", "x", 10),
                definitionOf("huge", "x", 5_000),
                definitionOf("small_after", "x", 10));
        
        List<CallableToolChunkDTO> chunks = allChunks(new CallableToolInfoTool(registry, 1_000));
        
        assertEquals(List.of("small_before", "huge", "small_after"), namesOf(chunks), "Nothing may be left out, however large");
        CallableToolChunkDTO huge = chunks.stream()
                .filter(chunk -> chunk.tools().stream().anyMatch(entry -> entry.name().equals("huge")))
                .findFirst()
                .orElseThrow();
        assertEquals(1, huge.tools().size(), "The oversized entry must not crowd out the entries around it");
    }
    
    @Test
    void getChunkOfToolsCallable_ok_answersInOneChunkWhenEverythingFits() {
        CallableToolInfoTool tool = new CallableToolInfoTool(sampleRegistry());
        
        CallableToolChunkDTO only = chunk(tool, 0);
        
        assertEquals(1, only.totalChunks());
        assertEquals(4, only.tools().size());
    }
    
    @Test
    void getChunkOfToolsCallable_ok_keepsIndexZeroValidWhenNothingIsCallable() {
        CallableToolChunkDTO empty = chunk(new CallableToolInfoTool(registryOf()), 0);
        
        assertEquals(1, empty.totalChunks());
        assertEquals(0, empty.totalTools());
        assertEquals(List.of(), empty.tools());
    }
    
    @Test
    void getChunkOfToolsCallable_ng_rejectsAnIndexOutOfRange() {
        CallableToolInfoTool tool = new CallableToolInfoTool(sampleRegistry(), ONE_TOOL_PER_CHUNK);
        
        String negative = errorOf(chunkResult(tool, -1));
        String pastTheEnd = errorOf(chunkResult(tool, 4));
        
        // The range of the chunk indexes, 0 to 3
        assertTrue(numbersIn(negative).containsAll(List.of(0, 3)), negative);
        assertTrue(numbersIn(pastTheEnd).containsAll(List.of(0, 3)), pastTheEnd);
    }
    
    private static List<Integer> numbersIn(String text) {
        return Pattern.compile("\\d+").matcher(text).results()
                .map(match -> Integer.parseInt(match.group()))
                .toList();
    }
    
    @Test
    void getInfoOfToolsCallable_ok_returnsBothSchemasOfEveryNamedToolFunction() {
        AstahToolRegistry registry = sampleRegistry();
        
        CallableToolInfoListDTO result = info(registry, List.of("get_class_info", "create_class"));
        
        assertEquals(List.of("get_class_info", "create_class"),
                result.tools().stream().map(CallableToolInfoDTO::name).toList(),
                "They come back in the order they were asked for");
        assertTrue(result.problems().isEmpty(), String.valueOf(result.problems()));
        
        CallableToolInfoDTO entry = result.tools().get(0);
        McpSchema.Tool declared = registry.find("get_class_info").toolSchema();
        assertEquals("Return the information of the specified class.", entry.description());
        assertEquals(declared.inputSchema(), entry.inputSchema(), "The arguments' schema comes as the JSON object the tool function declares");
        assertEquals(declared.outputSchema(), entry.outputSchema(), "So does the result's schema");
    }
    
    @Test
    void getInfoOfToolsCallable_ok_leavesTheResultSchemaEmptyWhenAToolFunctionDeclaresNone() {
        CallableToolInfoDTO entry = info(sampleRegistry(), List.of("create_note")).tools().get(0);
        
        assertFalse(entry.inputSchema().isEmpty(), "The arguments are still described");
        assertEquals(Map.of(), entry.outputSchema(), "An empty object stands for the result schema it does not declare");
    }
    
    @Test
    void getInfoOfToolsCallable_ok_carriesTheDeclaredSchemasOverTheRealCatalog() {
        AstahToolRegistry registry = realRegistry();
        CallableToolInfoTool tool = new CallableToolInfoTool(registry);
        
        for (List<String> request : requestsOverTheCatalog(registry)) {
            CallableToolInfoListDTO answer = info(tool, request);
            for (CallableToolInfoDTO entry : answer.tools()) {
                McpSchema.Tool declared = registry.find(entry.name()).toolSchema();
                Map<String, Object> declaredOutput = declared.outputSchema() == null ? Map.of() : declared.outputSchema();
                
                // Compared as JSON text, so that the order of the keys has to match as well as the content
                assertEquals(JsonSupport.OBJ_MAPPER.writeValueAsString(declared.inputSchema()), JsonSupport.OBJ_MAPPER.writeValueAsString(entry.inputSchema()),
                        "The arguments' schema of " + entry.name() + " must come as the tool function declares it");
                // Compared as JSON trees, since the shared definitions come back in the order the answer first needed them
                assertEquals(JsonSupport.OBJ_MAPPER.valueToTree(declaredOutput), JsonSupport.OBJ_MAPPER.valueToTree(rebuilt(answer, entry)),
                        "The result's schema of " + entry.name() + ", put back together from the answer for " + request + ", must be the one the tool function declares");
            }
        }
    }
    
    @Test
    void getInfoOfToolsCallable_ok_resolvesEveryReferenceWithinTheAnswerOverTheRealCatalog() {
        AstahToolRegistry registry = realRegistry();
        CallableToolInfoTool tool = new CallableToolInfoTool(registry);
        
        for (List<String> request : requestsOverTheCatalog(registry)) {
            CallableToolInfoListDTO answer = info(tool, request);
            
            List<Object> sharing = new ArrayList<>(answer.defs().values());
            Set<String> reached = new TreeSet<>();
            for (CallableToolInfoDTO entry : answer.tools()) {
                if (!entry.outputSchema().containsKey("$defs")) {
                    sharing.add(entry.outputSchema());
                    reached.addAll(reachedFrom(answer, entry.outputSchema()));
                }
            }
            for (Object schema : sharing) {
                for (String ref : refsIn(schema)) {
                    assertTrue(ref.startsWith(DEFS_PREFIX) && answer.defs().containsKey(ref.substring(DEFS_PREFIX.length())),
                            "In the answer for " + request + ", '" + ref + "' points to no definition the answer carries");
                }
            }
            assertEquals(new TreeSet<>(answer.defs().keySet()), reached,
                    "The answer for " + request + " must carry the definitions its result schemas refer to, and no others");
        }
    }
    
    // These four write ElementDTO as a definition inside NamedElementDTO, where every other result schema writes it in place, so they keep their own '$defs'.
    // One more here means that a definition has come apart from the one of the same name elsewhere, as two classes of one name would make it: find out why before adding it.
    @Test
    void getInfoOfToolsCallable_ok_sharesTheDefinitionsOfAllButTheKnownToolFunctionsOverTheRealCatalog() {
        AstahToolRegistry registry = realRegistry();
        CallableToolInfoTool tool = new CallableToolInfoTool(registry);
        
        Set<String> ownDefinitions = new TreeSet<>();
        for (String name : registry.mcpToolScriptCallableNames()) {
            if (info(tool, List.of(name)).tools().get(0).outputSchema().containsKey("$defs")) {
                ownDefinitions.add(name);
            }
        }
        
        assertEquals(new TreeSet<>(Set.of("create_constraint", "get_comment_info", "get_constraint_info", "set_specification_of_constraint")), ownDefinitions,
                "Only these result schemas may come with '$defs' of their own");
    }
    
    // The tool functions one class, sequence, state machine and activity diagram modeling task asked for.
    @Test
    void getInfoOfToolsCallable_ok_describesTenToolFunctionsOfOneModelingTaskInOneAnswer() {
        List<String> names = List.of("create_class_in_parent_pkg", "create_enum_in_parent_pkg", "create_class_dgm", "create_state_machine_dgm",
                "create_seq_dgm", "create_activity_dgm", "create_attr", "get_enum_info", "create_state", "create_partition");
        
        CallableToolInfoListDTO answer = info(new CallableToolInfoTool(realRegistry()), names);
        
        assertEquals(names, answer.tools().stream().map(CallableToolInfoDTO::name).toList());
        assertEquals(List.of(), answer.problems());
    }
    
    @Test
    void getInfoOfToolsCallable_ok_countsASharedDefinitionOnce() {
        List<ToolDefinition> many = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (int i = 0; i < McpServerConfig.CALLABLE_TOOL_INFO_MAX_NAMES; i++) {
            many.add(definitionReturning("tool_" + i, schemaReferringTo("Large", 20_000)));
            names.add("tool_" + i);
        }
        ToolProvider provider = () -> many;
        
        CallableToolInfoListDTO answer = info(AstahToolRegistry.of(provider.createToolDefinitions(), Map.of()), names);
        
        assertEquals(names, answer.tools().stream().map(CallableToolInfoDTO::name).toList(),
                "Ten result schemas sharing one definition of 20 KB fit in one answer when the definition is counted once");
        assertEquals(Set.of("Large"), answer.defs().keySet());
        answer.tools().forEach(entry -> assertFalse(entry.outputSchema().containsKey("$defs"), entry.name()));
    }
    
    @Test
    void getInfoOfToolsCallable_ok_leavesOutTheDefinitionsOfAToolFunctionLeftOutForRoom() {
        List<ToolDefinition> many = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (int i = 0; i < McpServerConfig.CALLABLE_TOOL_INFO_MAX_NAMES; i++) {
            many.add(definitionReturning("tool_" + i, schemaReferringTo("Large" + i, 20_000)));
            names.add("tool_" + i);
        }
        ToolProvider provider = () -> many;
        
        CallableToolInfoListDTO answer = info(AstahToolRegistry.of(provider.createToolDefinitions(), Map.of()), names);
        
        assertTrue(answer.tools().size() < names.size(), "Ten definitions of 20 KB each do not fit in one answer");
        assertEquals(answer.tools().stream().map(entry -> "Large" + entry.name().substring("tool_".length())).collect(Collectors.toSet()), answer.defs().keySet(),
                "The answer carries the definitions of the described tool functions only");
        int bytes = JsonSupport.OBJ_MAPPER.writeValueAsString(answer).getBytes(StandardCharsets.UTF_8).length;
        assertTrue(bytes <= McpServerConfig.CALLABLE_TOOL_INFO_MAX_RESULT_BYTES, "The response grew past its limit: " + bytes);
    }
    
    @Test
    void getInfoOfToolsCallable_ok_describesTheResultOfEveryToolFunctionOverTheRealCatalog() {
        AstahToolRegistry registry = realRegistry();
        CallableToolInfoTool tool = new CallableToolInfoTool(registry);
        
        List<String> undescribed = new ArrayList<>();
        for (String name : registry.mcpToolScriptCallableNames()) {
            if (info(tool, List.of(name)).tools().get(0).outputSchema().isEmpty()) {
                undescribed.add(name);
            }
        }
        
        assertEquals(List.of(), undescribed, "Every tool function an mcp tool script can call must describe its result");
    }
    
    @Test
    void getInfoOfToolsCallable_ok_answersWithinItsPublishedSchemaOverTheRealCatalog() {
        AstahToolRegistry registry = realRegistry();
        CallableToolInfoTool tool = new CallableToolInfoTool(registry);
        Map<String, Object> schema = publishedInfoOutputSchema(tool);
        JsonSchemaValidator validator = new DefaultJsonSchemaValidator(JsonSupport.OBJ_MAPPER);
        
        for (List<String> request : requestsOverTheCatalog(registry)) {
            McpSchema.CallToolResult result = infoResult(tool, request);
            assertFalse(Boolean.TRUE.equals(result.isError()), String.valueOf(result.content()));
            
            JsonSchemaValidator.ValidationResponse validation = validator.validate(schema, result.structuredContent());
            assertTrue(validation.valid(), "The answer for " + request + " does not fit the published schema: " + validation.errorMessage());
        }
    }
    
    @Test
    void getInfoOfToolsCallable_ok_publishesBothSchemasAsJsonObjects() {
        JsonNode schema = JsonSupport.OBJ_MAPPER.valueToTree(publishedInfoOutputSchema(new CallableToolInfoTool(sampleRegistry())));
        JsonNode entry = schema.at("/properties/tools/items/properties");
        
        assertEquals("object", entry.at("/inputSchema/type").asString(), String.valueOf(schema));
        assertEquals("object", entry.at("/outputSchema/type").asString(), String.valueOf(schema));
        assertEquals("object", schema.at("/properties/$defs/type").asString(), "The shared definitions come as a JSON object named '$defs': " + schema);
        assertNull(schema.get("$defs"), "The schemas must be written in place, not as a named definition: " + schema);
    }
    
    @Test
    void getInfoOfToolsCallable_ok_reportsAnUnknownNameWithoutLosingTheOthers() {
        CallableToolInfoListDTO result = info(sampleRegistry(), List.of("get_class_info", "zzzznotatool"));
        
        assertEquals(List.of("get_class_info"), result.tools().stream().map(CallableToolInfoDTO::name).toList(),
                "One wrong name must not cost the caller the schemas it did ask for");
        assertEquals(1, result.problems().size());
        assertTrue(result.problems().get(0).contains("zzzznotatool"), result.problems().get(0));
        assertTrue(result.problems().get(0).contains("get_chunk_of_tools_callable_from_mcp_tool_script"), result.problems().get(0));
    }
    
    @Test
    void getInfoOfToolsCallable_ok_saysWhyAToolFunctionPublishedDirectlyIsNotDescribed() {
        CallableToolInfoListDTO result = info(sampleRegistry(), List.of("get_class_info", "capture_dgm_img"));
        
        assertEquals(1, result.tools().size());
        assertEquals(1, result.problems().size());
        assertTrue(result.problems().get(0).contains("directly as an MCP tool"), result.problems().get(0));
    }
    
    @Test
    void getInfoOfToolsCallable_ng_failsWhenNoNameCouldBeDescribed() {
        String message = infoExpectingError(sampleRegistry(), List.of("zzzznotatool", "capture_dgm_img"));
        
        assertTrue(message.contains("zzzznotatool"), message);
        assertTrue(message.contains("directly as an MCP tool"), message);
    }
    
    @Test
    void getInfoOfToolsCallable_ng_rejectsAnEmptyRequest() {
        assertTrue(infoExpectingError(sampleRegistry(), List.of()).contains("toolNames"));
        assertTrue(infoExpectingError(sampleRegistry(), null).contains("toolNames"));
    }
    
    @Test
    void getInfoOfToolsCallable_ok_asksForEachToolFunctionOnlyOnce() {
        CallableToolInfoListDTO result = info(sampleRegistry(),
                List.of("get_class_info", "get_class_info", " get_class_info "));
        
        assertEquals(1, result.tools().size(), "A repeated name must not be described twice");
        assertTrue(result.problems().isEmpty(), String.valueOf(result.problems()));
    }
    
    @Test
    void getInfoOfToolsCallable_ng_capsHowManyNamesOneCallAcceptsAtOnce() {
        List<ToolDefinition> many = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (int i = 0; i < McpServerConfig.CALLABLE_TOOL_INFO_MAX_NAMES + 1; i++) {
            many.add(definition("tool_" + i, "Tool number " + i));
            names.add("tool_" + i);
        }
        ToolProvider provider = () -> many;
        
        String message = infoExpectingError(AstahToolRegistry.of(provider.createToolDefinitions(), Map.of()), names);
        
        assertTrue(message.contains(String.valueOf(McpServerConfig.CALLABLE_TOOL_INFO_MAX_NAMES)), message);
    }
    
    @Test
    void getInfoOfToolsCallable_ok_staysWithinItsResponseSizeLimitAndSaysWhatItLeftOut() {
        List<ToolDefinition> many = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (int i = 0; i < McpServerConfig.CALLABLE_TOOL_INFO_MAX_NAMES; i++) {
            many.add(definitionOf("tool_" + i, "x", 20_000));
            names.add("tool_" + i);
        }
        ToolProvider provider = () -> many;
        
        CallableToolInfoListDTO result = info(AstahToolRegistry.of(provider.createToolDefinitions(), Map.of()), names);
        
        int bytes = JsonSupport.OBJ_MAPPER.writeValueAsString(result).getBytes(StandardCharsets.UTF_8).length;
        assertTrue(bytes <= McpServerConfig.CALLABLE_TOOL_INFO_MAX_RESULT_BYTES + 25_000,
                "The response grew past its limit: " + bytes);
        assertTrue(result.tools().size() < names.size(), "Nothing was left out at all");
        assertEquals(names.size(), result.tools().size() + result.problems().size(),
                "Every name asked for is either described or accounted for in 'problems'");
        assertTrue(result.problems().get(0).contains("did not fit"), result.problems().get(0));
    }
    
    @Test
    void getInfoOfToolsCallable_ok_alwaysDescribesTheFirstToolFunctionHoweverLargeItIs() {
        ToolProvider provider = () -> List.of(definitionOf("tool_0", "x", McpServerConfig.CALLABLE_TOOL_INFO_MAX_RESULT_BYTES + 1_000));
        
        CallableToolInfoListDTO result = info(AstahToolRegistry.of(provider.createToolDefinitions(), Map.of()), List.of("tool_0"));
        
        assertEquals(1, result.tools().size());
        assertTrue(result.problems().isEmpty(), String.valueOf(result.problems()));
    }
}

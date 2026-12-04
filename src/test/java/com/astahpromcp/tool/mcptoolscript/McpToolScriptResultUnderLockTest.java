package com.astahpromcp.tool.mcptoolscript;

import com.astahpromcp.tool.JsonSupport;
import com.astahpromcp.tool.ResponseSupport;
import com.astahpromcp.tool.ToolDefinition;
import com.astahpromcp.tool.ToolProvider;
import com.astahpromcp.tool.astah.pro.AstahApiLock;
import com.astahpromcp.tool.astah.pro.ExclusiveToolProvider;
import com.astahpromcp.tool.astah.pro.FakeTransactionBoundary;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.mcptoolscript.AstahMcpToolScriptHost;
import com.change_vision.jude.api.inf.editor.ITransactionManager;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

public class McpToolScriptResultUnderLockTest {
    
    private static McpSchema.Tool schema(String name) {
        return McpSchema.Tool.builder(name, JsonSupport.MCP_JSON_MAPPER, "{\"type\":\"object\"}")
                .description("Test tool " + name)
                .build();
    }
    
    // A transaction manager a direct call would commit with. Inside a run it must never be reached.
    private static final class UnreachableTransactionManager implements ITransactionManager {
        @Override
        public void beginTransaction() {
            throw new AssertionError("An edit inside an mcp tool script must join the run's transaction");
        }
        
        @Override
        public void endTransaction() {
            throw new AssertionError("An edit inside an mcp tool script must join the run's transaction");
        }
        
        @Override
        public void abortTransaction() {
            throw new AssertionError("An edit inside an mcp tool script must join the run's transaction");
        }
        
        @Override
        public boolean isInTransaction() {
            return false;
        }
    }
    
    private static AstahToolRegistry registry() {
        TransactionSupport support = new TransactionSupport(new UnreachableTransactionManager());
        ToolProvider provider = () -> List.of(
                new ToolDefinition(schema("get_class_info"), ToolDefinition.ResultKind.DTO,
                        (exchange, request) -> ResponseSupport.success(Map.of("name", "Sample"))),
                // Stands in for a real editing tool: it funnels through TransactionSupport exactly as one would
                new ToolDefinition(schema("edit_class_info"), ToolDefinition.ResultKind.DTO,
                        (exchange, request) -> {
                            try {
                                support.run(() -> { });
                            } catch (Exception e) {
                                throw new RuntimeException(e);
                            }
                            return ResponseSupport.success(Map.of("edited", true));
                        }),
                new ToolDefinition(schema("fail_after_edit"), ToolDefinition.ResultKind.DTO,
                        (exchange, request) -> ResponseSupport.error("Exception @tool=fail_after_edit: failure")),
                new ToolDefinition(schema("wait_forever"), ToolDefinition.ResultKind.DTO,
                        (exchange, request) -> {
                            try {
                                Thread.sleep(30_000);
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                            }
                            return ResponseSupport.success(Map.of("ok", true));
                        }));
        
        return AstahToolRegistry.of(provider.createToolDefinitions(), Map.of());
    }
    
    // run_mcp_tool_script as the dispatcher builds it, with a one second budget so that a timeout is quick to reach
    private static ToolDefinition runMcpToolScript() {
        McpToolScriptExecutor executor = new McpToolScriptExecutor(registry(), 1, new AstahMcpToolScriptHost(new FakeTransactionBoundary()));
        return new McpToolScriptTool(executor).createToolDefinitions().get(0);
    }
    
    private static McpSchema.CallToolResult run(ToolDefinition definition, String script) throws InterruptedException {
        McpSchema.CallToolResult result = definition.toolHandler().apply(null,
                new McpSchema.CallToolRequest("run_mcp_tool_script", Map.of("script", script), null));
        // A timed-out run suspends Astah API access until its thread stops, which the next run must not run into
        assertTrue(awaitAccessRestored(10, TimeUnit.SECONDS), "Astah API access should be restored once the run's thread stops");
        return result;
    }
    
    private static void assertSameResultUnderTheLock(String script, String expectedModelChanges) throws Exception {
        McpSchema.CallToolResult unwrapped = run(runMcpToolScript(), script);
        ToolDefinition wrapped = new ExclusiveToolProvider(() -> List.of(runMcpToolScript()), 30).createToolDefinitions().get(0);
        McpSchema.CallToolResult underTheLock = run(wrapped, script);
        
        assertEquals(unwrapped, underTheLock, "The run's result must come out of the lock wrapper unchanged");
        assertEquals(expectedModelChanges, ((Map<?, ?>) underTheLock.structuredContent()).get("modelChanges"));
    }
    
    @Test
    void runMcpToolScript_ok_keepsTheResultOfARunThatCommitted() throws Exception {
        assertSameResultUnderTheLock("tools.edit_class_info({}); 'done';", "committed");
    }
    
    @Test
    void runMcpToolScript_ok_keepsTheResultOfARunThatWasRolledBack() throws Exception {
        assertSameResultUnderTheLock("tools.edit_class_info({}); tools.fail_after_edit({});", "rolled_back");
    }
    
    @Test
    void runMcpToolScript_ok_keepsTheResultOfARunThatOnlyRead() throws Exception {
        assertSameResultUnderTheLock("tools.get_class_info({}).name;", "none");
    }
    
    @Test
    void runMcpToolScript_ok_keepsTheResultOfARunThatTimedOut() throws Exception {
        assertSameResultUnderTheLock("tools.edit_class_info({}); tools.wait_forever({});", "unknown");
    }
    
    // A direct call that committed an edit and then succeeded runs on the same thread just before the run.
    @Test
    void runMcpToolScript_ok_keepsTheResultOfARunAfterADirectCallCommittedOnTheSameThread() throws Exception {
        TransactionSupport direct = new TransactionSupport(new ITransactionManager() {
            private boolean inTransaction;
            
            @Override
            public void beginTransaction() {
                inTransaction = true;
            }
            
            @Override
            public void endTransaction() {
                inTransaction = false;
            }
            
            @Override
            public void abortTransaction() {
                inTransaction = false;
            }
            
            @Override
            public boolean isInTransaction() {
                return inTransaction;
            }
        });
        ToolDefinition directEdit = new ExclusiveToolProvider(() -> List.of(new ToolDefinition(schema("direct_edit"), ToolDefinition.ResultKind.DTO,
                (exchange, request) -> {
                    try {
                        direct.run(() -> { });
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                    return ResponseSupport.success(Map.of("edited", true));
                })), 30).createToolDefinitions().get(0);
        directEdit.toolHandler().apply(null, new McpSchema.CallToolRequest("direct_edit", Map.of(), null));
        
        assertSameResultUnderTheLock("tools.edit_class_info({}); tools.fail_after_edit({});", "rolled_back");
    }
    
    private static boolean awaitAccessRestored(long timeout, TimeUnit unit) throws InterruptedException {
        long deadline = System.nanoTime() + unit.toNanos(timeout);
        while (System.nanoTime() < deadline) {
            if (AstahApiLock.suspensionReason() == null) {
                return true;
            }
            Thread.sleep(50);
        }
        return AstahApiLock.suspensionReason() == null;
    }
}

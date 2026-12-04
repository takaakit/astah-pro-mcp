package com.astahpromcp.tool.astah.pro;

import com.astahpromcp.config.McpServerConfig;
import com.astahpromcp.tool.ResponseSupport;
import com.astahpromcp.tool.ToolDefinition;
import com.astahpromcp.tool.ToolProvider;
import io.modelcontextprotocol.server.McpSyncServerExchange;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;

// Decorator that wraps every tool handler of a delegate provider
@Slf4j
public final class ExclusiveToolProvider implements ToolProvider {
    
    private final ToolProvider delegate;
    private final long lockTimeoutSeconds;
    
    public ExclusiveToolProvider(ToolProvider delegate) {
        this(delegate, McpServerConfig.ASTAH_API_LOCK_TIMEOUT_SECONDS);
    }
    
    public ExclusiveToolProvider(ToolProvider delegate, long lockTimeoutSeconds) {
        this.delegate = delegate;
        this.lockTimeoutSeconds = lockTimeoutSeconds;
    }
    
    @Override
    public String name() {
        return delegate.name();
    }
    
    @Override
    public List<ToolDefinition> createToolDefinitions() {
        return delegate.createToolDefinitions().stream()
                .map(definition -> new ToolDefinition(
                        definition.toolSchema(),
                        definition.resultKind(),
                        wrapWithLock(definition)))
                .toList();
    }
    
    // Wrap a tool handler so that it acquires the Astah API lock before running.
    private BiFunction<McpSyncServerExchange, McpSchema.CallToolRequest, McpSchema.CallToolResult> wrapWithLock(ToolDefinition definition) {
        
        String toolName = definition.toolSchema().name();
        
        return (exchange, request) -> {
            // Opened afresh for every call and closed whatever happens, because this thread goes on to run other calls.
            CallModelChanges.Scope modelChanges = CallModelChanges.open();
            try {
                return modelChanges.annotate(executeWithLock(definition, toolName, exchange, request));
            } catch (Throwable t) {
                String msg = String.format("Unexpected failure @tool=%s: %s", toolName, t);
                log.error(msg, t);
                return modelChanges.annotate(ResponseSupport.error(msg));
            } finally {
                modelChanges.close();
            }
        };
    }
    
    // Acquire the Astah API lock, run the tool handler, and release the lock.
    private McpSchema.CallToolResult executeWithLock(ToolDefinition definition, String toolName, McpSyncServerExchange exchange, McpSchema.CallToolRequest request) {
        
        boolean acquired;
        try {
            acquired = AstahApiLock.LOCK.tryLock(lockTimeoutSeconds, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            String msg = String.format("Interrupted while waiting for Astah API access @tool=%s", toolName);
            log.warn(msg);
            return ResponseSupport.error(msg);
        }
        
        if (!acquired) {
            String msg = String.format(
                    "Astah is busy processing another agent's request (waited %d seconds) @tool=%s. Please retry shortly.",
                    lockTimeoutSeconds, toolName);
            log.warn(msg);
            return ResponseSupport.error(msg);
        }
        
        try {
            // A tool that timed out earlier may have left a thread that is still using the Astah API.
            // Checked here rather than before tryLock, so that a suspension which starts while this call is waiting for the lock is caught too.
            String suspensionReason = AstahApiLock.suspensionReason();
            if (suspensionReason != null) {
                String msg = String.format("Astah API access is unavailable @tool=%s: %s", toolName, suspensionReason);
                log.warn(msg);
                return ResponseSupport.error(msg);
            }
            
            // The abandoned thread has since closed its run outside the lock (a rollback, or a commit it had begun), so what that queued on the EDT is drained here, once, before this tool reads anything.
            // On this thread rather than on the abandoned one: that thread was interrupted, and a drain on an interrupted thread returns without waiting.
            if (AstahApiLock.clearLiftedSuspension()) {
                EdtSupport.drain(toolName, "running the tool after an abandoned thread terminated");
            }
            
            McpSchema.CallToolResult result = definition.toolHandler().apply(exchange, request);
            EdtSupport.drain(toolName, "releasing the Astah API lock");  // Before the lock is released, so that the next holder never sees an edit half applied
            return result;
            
        } finally {
            AstahApiLock.LOCK.unlock();
        }
    }
}

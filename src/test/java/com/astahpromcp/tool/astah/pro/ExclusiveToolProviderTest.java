package com.astahpromcp.tool.astah.pro;

import com.astahpromcp.tool.JsonSupport;
import com.astahpromcp.tool.ResponseSupport;
import com.astahpromcp.tool.ToolDefinition;
import com.astahpromcp.tool.ToolProvider;
import com.astahpromcp.tool.ToolSupport;
import com.astahpromcp.tool.common.inputdto.NoInputDTO;
import com.change_vision.jude.api.inf.editor.ITransactionManager;
import com.change_vision.jude.api.inf.model.IClass;
import io.modelcontextprotocol.server.McpSyncServerExchange;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ExclusiveToolProviderTest {
    
    private static final McpSchema.Tool DUMMY_SCHEMA = McpSchema.Tool.builder(
                    "dummy_tool",
                    JsonSupport.MCP_JSON_MAPPER,
                    "{\"type\":\"object\"}")
            .description("Dummy tool for testing")
            .build();
    
    private static ToolDefinition definitionWith(
            BiFunction<McpSyncServerExchange, McpSchema.CallToolRequest, McpSchema.CallToolResult> handler) {
        return new ToolDefinition(DUMMY_SCHEMA, ToolDefinition.ResultKind.DTO, handler);
    }
    
    private static ToolDefinition wrap(ToolDefinition definition, long lockTimeoutSeconds) {
        ToolProvider delegate = () -> List.of(definition);
        return new ExclusiveToolProvider(delegate, lockTimeoutSeconds).createToolDefinitions().get(0);
    }
    
    private static String firstContentText(McpSchema.CallToolResult result) {
        return ((McpSchema.TextContent) result.content().get(0)).text();
    }
    
    @AfterEach
    void tearDown() {
        AstahApiLock.clearSuspension();
    }
    
    @Test
    void createToolDefinitions_ok_serializesConcurrentToolCalls() throws Exception {
        int threadCount = 8;
        AtomicInteger activeCalls = new AtomicInteger();
        AtomicInteger maxObservedConcurrency = new AtomicInteger();
        AtomicInteger completedCalls = new AtomicInteger();
        
        ToolDefinition wrapped = wrap(definitionWith((exchange, request) -> {
            int active = activeCalls.incrementAndGet();
            maxObservedConcurrency.accumulateAndGet(active, Math::max);
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            activeCalls.decrementAndGet();
            completedCalls.incrementAndGet();
            return ResponseSupport.success(List.of(McpSchema.TextContent.builder("ok").build()));
        }), 30);
        
        CountDownLatch startSignal = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        try {
            for (int i = 0; i < threadCount; i++) {
                executor.submit(() -> {
                    startSignal.await();
                    return wrapped.toolHandler().apply(null, null);
                });
            }
            startSignal.countDown();
            executor.shutdown();
            assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS), "Tool calls did not finish in time");
        } finally {
            executor.shutdownNow();
        }
        
        assertEquals(threadCount, completedCalls.get(), "All tool calls should complete");
        assertEquals(1, maxObservedConcurrency.get(), "Tool calls should never run concurrently");
        assertFalse(AstahApiLock.LOCK.isLocked(), "Lock should be released after all calls");
    }
    
    @Test
    void createToolDefinitions_ng_returnsErrorWhenLockNotAcquiredWithinTimeout() throws Exception {
        ToolDefinition wrapped = wrap(definitionWith((exchange, request) ->
                ResponseSupport.error("should not be reached")), 1);
        
        // Hold the lock on this thread, then invoke the handler on another thread
        // so that its tryLock cannot succeed via reentrancy.
        AstahApiLock.LOCK.lock();
        try {
            ExecutorService executor = Executors.newSingleThreadExecutor();
            try {
                McpSchema.CallToolResult result = executor
                        .submit(() -> wrapped.toolHandler().apply(null, null))
                        .get(30, TimeUnit.SECONDS);
                
                assertTrue(result.isError(), "Result should be an error when the lock is unavailable");
                assertTrue(firstContentText(result).contains("busy"),
                        "Error message should tell the caller that Astah is busy");
            } finally {
                executor.shutdownNow();
            }
        } finally {
            AstahApiLock.LOCK.unlock();
        }
    }
    
    @Test
    void createToolDefinitions_ng_releasesLockWhenHandlerThrows() {
        ToolDefinition wrapped = wrap(definitionWith((exchange, request) -> {
            throw new IllegalStateException("handler failure");
        }), 30);
        
        McpSchema.CallToolResult result = wrapped.toolHandler().apply(null, null);
        
        assertTrue(result.isError(), "Result should be an error when the handler throws");
        assertTrue(firstContentText(result).contains("handler failure"), "Error message should include the handler's failure reason");
        assertFalse(AstahApiLock.LOCK.isLocked(), "Lock should be released even when the handler throws");
    }
    
    @Test
    void createToolDefinitions_ng_refusesToolCallsWhileAnAbandonedThreadIsAlive() throws Exception {
        // Stand in for a timed-out script that is still running and may be touching the Astah API
        CountDownLatch stopAbandoned = new CountDownLatch(1);
        Thread abandoned = new Thread(() -> {
            try {
                stopAbandoned.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "abandoned-thread");
        abandoned.start();
        AstahApiLock.suspend(abandoned, "a timed-out script did not stop");
        
        try {
            ToolDefinition wrapped = wrap(definitionWith((exchange, request) -> {
                throw new AssertionError("The tool handler must not run while Astah API access is suspended");
            }), 30);
            
            McpSchema.CallToolResult result = wrapped.toolHandler().apply(null, null);
            
            assertTrue(result.isError(), "Result should be an error while Astah API access is suspended");
            assertTrue(firstContentText(result).contains("a timed-out script did not stop"),
                    "Error message should carry the suspension reason");
            assertFalse(AstahApiLock.LOCK.isLocked(), "Lock should be released even when the call is refused");
            
        } finally {
            stopAbandoned.countDown();
            abandoned.join();
        }
    }
    
    @Test
    void createToolDefinitions_ng_tellsTheClientToRestartAstahWhenTheInterruptIsIgnored() throws Exception {
        // Stand in for a computation loop: it never reaches an interruptible point, so the interrupt flag stays set and the thread keeps running
        AtomicBoolean keepSpinning = new AtomicBoolean(true);
        Thread abandoned = new Thread(() -> {
            while (keepSpinning.get()) {
                Thread.onSpinWait();
            }
        }, "abandoned-thread");
        abandoned.start();
        abandoned.interrupt();
        AstahApiLock.suspend(abandoned, "a script that timed out after 20 seconds is still running");
        
        try {
            // Outlast the grace period that guards against reporting a verdict too early
            Thread.sleep(1200);
            
            ToolDefinition wrapped = wrap(definitionWith((exchange, request) -> {
                throw new AssertionError("The tool handler must not run while Astah API access is suspended");
            }), 30);
            
            McpSchema.CallToolResult result = wrapped.toolHandler().apply(null, null);
            String message = firstContentText(result);
            
            assertTrue(result.isError(), "Result should be an error while Astah API access is suspended");
            assertTrue(message.contains("ignored its interrupt"),
                    "Error message should report that the interrupt was ignored: " + message);
            
        } finally {
            keepSpinning.set(false);
            abandoned.join();
        }
    }
    
    @Test
    void createToolDefinitions_ok_resumesAfterTheAbandonedThreadTerminates() throws Exception {
        // A suspension is derived from the abandoned thread's liveness, so a thread that has already finished must not block tool calls
        Thread abandoned = new Thread(() -> {
        }, "abandoned-thread");
        abandoned.start();
        abandoned.join();
        AstahApiLock.suspend(abandoned, "a timed-out script that has since stopped");
        
        ToolDefinition wrapped = wrap(definitionWith((exchange, request) ->
                ResponseSupport.success(List.of(McpSchema.TextContent.builder("ok").build()))), 30);
        
        McpSchema.CallToolResult result = wrapped.toolHandler().apply(null, null);
        
        assertFalse(result.isError(), "Tool calls should resume once the abandoned thread has terminated");
        assertFalse(AstahApiLock.LOCK.isLocked(), "Lock should be released after the call");
    }
    
    // The abandoned thread rolls its run back on its own after the call that gave up on it has drained the EDT and released the lock, so what Astah queued on the EDT for that rollback must have run before the next tool reads anything.
    @Test
    void createToolDefinitions_ok_drainsTheEventDispatchThreadBeforeTheFirstCallAfterTheAbandonedThreadTerminates() throws Exception {
        AtomicBoolean queuedWorkDone = new AtomicBoolean();
        CountDownLatch rollBack = new CountDownLatch(1);
        Thread abandoned = new Thread(() -> {
            try {
                rollBack.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            // Stands in for the work Astah queues on the EDT while rolling back. Slow on purpose: without the drain the handler
            // runs long before this finishes, so such a change fails every run.
            SwingUtilities.invokeLater(() -> {
                try {
                    Thread.sleep(200);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                queuedWorkDone.set(true);
            });
        }, "abandoned-thread");
        abandoned.start();
        AstahApiLock.suspend(abandoned, "a timed-out script that has since rolled back and stopped");
        rollBack.countDown();
        abandoned.join();
        
        AtomicBoolean queuedWorkDoneWhenHandlerRan = new AtomicBoolean();
        ToolDefinition wrapped = wrap(definitionWith((exchange, request) -> {
            queuedWorkDoneWhenHandlerRan.set(queuedWorkDone.get());
            return ResponseSupport.success(List.of(McpSchema.TextContent.builder("ok").build()));
        }), 30);
        
        McpSchema.CallToolResult result = wrapped.toolHandler().apply(null, null);
        
        assertFalse(result.isError(), "Tool calls should resume once the abandoned thread has terminated");
        assertTrue(queuedWorkDoneWhenHandlerRan.get(), "Work the abandoned thread queued on the EDT must have run before the next tool's handler");
        assertFalse(AstahApiLock.clearLiftedSuspension(), "The settled suspension should be forgotten, so that later calls do not drain for it again");
        assertFalse(AstahApiLock.LOCK.isLocked(), "Lock should be released after the call");
    }
    
    @Test
    void createToolDefinitions_ok_preservesToolSchemaAndDelegateName() {
        ToolDefinition definition = definitionWith((exchange, request) -> ResponseSupport.error("dummy"));
        ToolProvider delegate = new ToolProvider() {
            @Override
            public List<ToolDefinition> createToolDefinitions() {
                return List.of(definition);
            }
        };
        ExclusiveToolProvider provider = new ExclusiveToolProvider(delegate);
        
        List<ToolDefinition> wrapped = provider.createToolDefinitions();
        assertEquals(1, wrapped.size());
        assertSame(definition.toolSchema(), wrapped.get(0).toolSchema(), "Tool schema should be preserved as is");
        assertNotSame(definition.toolHandler(), wrapped.get(0).toolHandler(), "Tool handler should be wrapped");
        assertEquals(delegate.name(), provider.name(), "Provider name should be delegated for logging");
    }
    
    // The lock wrapper drains the EDT before it lets go of the lock, so that the next holder never sees an edit half applied.
    @Test
    void createToolDefinitions_ok_drainsTheEventDispatchThreadBeforeReleasingTheLock() {
        AtomicBoolean queuedWorkDone = new AtomicBoolean();
        AtomicBoolean lockHeldWhenItFinished = new AtomicBoolean();
        ToolDefinition wrapped = wrap(definitionWith((exchange, request) -> {
            // Stands in for the work Astah queues on the EDT while applying an edit. Slow on purpose: without the drain, or
            // with the drain after the release, the call is over long before this finishes, so such a change fails every run.
            SwingUtilities.invokeLater(() -> {
                try {
                    Thread.sleep(200);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                lockHeldWhenItFinished.set(AstahApiLock.LOCK.isLocked());
                queuedWorkDone.set(true);
            });
            return ResponseSupport.success(List.of(McpSchema.TextContent.builder("ok").build()));
        }), 30);
        
        wrapped.toolHandler().apply(null, null);
        
        assertTrue(queuedWorkDone.get(), "Work queued on the EDT by the handler must have run before the call returns");
        assertTrue(lockHeldWhenItFinished.get(), "The queued work must finish while the lock is still held");
        assertFalse(AstahApiLock.LOCK.isLocked(), "Lock should be released after the call");
    }
    
    // A tool told to stop returns with its interrupt set, and the drain on the way out must neither wait nor swallow it.
    @Test
    void createToolDefinitions_ok_keepsTheInterruptOfAnInterruptedHandler() throws Exception {
        ToolDefinition wrapped = wrap(definitionWith((exchange, request) -> {
            Thread.currentThread().interrupt();
            return ResponseSupport.success(List.of(McpSchema.TextContent.builder("ok").build()));
        }), 30);
        
        AtomicReference<McpSchema.CallToolResult> result = new AtomicReference<>();
        AtomicBoolean interruptKept = new AtomicBoolean();
        Thread caller = new Thread(() -> {
            result.set(wrapped.toolHandler().apply(null, null));
            interruptKept.set(Thread.currentThread().isInterrupted());
        }, "interrupted-caller");
        caller.start();
        caller.join(10_000);
        
        assertFalse(caller.isAlive(), "The call should have returned");
        assertNotEquals(Boolean.TRUE, result.get().isError(), "The handler's result should be returned as is");
        assertTrue(interruptKept.get(), "The caller's interrupt flag must survive the EDT drain");
        assertFalse(AstahApiLock.LOCK.isLocked(), "Lock should be released after the call");
    }
    
    // Called on the EDT, the drain must not wait for a no-op that can only run after it returns.
    @Test
    void createToolDefinitions_ok_doesNotWaitForItselfWhenCalledOnTheEventDispatchThread() throws Exception {
        ToolDefinition wrapped = wrap(definitionWith((exchange, request) ->
                ResponseSupport.success(List.of(McpSchema.TextContent.builder("ok").build()))), 30);
        
        AtomicReference<McpSchema.CallToolResult> result = new AtomicReference<>();
        long started = System.nanoTime();
        SwingUtilities.invokeAndWait(() -> result.set(wrapped.toolHandler().apply(null, null)));
        long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
        
        assertNotEquals(Boolean.TRUE, result.get().isError(), "The handler's result should be returned as is");
        // Without the early return the drain would wait for its own no-op until EDT_FLUSH_TIMEOUT_SECONDS (20 s)
        assertTrue(elapsedMillis < 5_000, "The call on the EDT should return at once: " + elapsedMillis + " ms");
        assertFalse(AstahApiLock.LOCK.isLocked(), "Lock should be released after the call");
    }
    
    private static final String NOTICE_START = "This call may have changed the model";
    
    // A transaction manager that commits and aborts whatever it is asked to
    private static final class CommittingTransactionManager implements ITransactionManager {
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
    }
    
    private static IClass classWithId(String id) {
        IClass created = mock(IClass.class);
        when(created.getId()).thenReturn(id);
        return created;
    }
    
    private static void commitAnEdit(Object result) {
        try {
            new TransactionSupport(new CommittingTransactionManager()).call(() -> result);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
    
    @Test
    void createToolDefinitions_ng_saysTheModelMayHaveChangedWhenACallFailsAfterACommit() {
        ToolDefinition wrapped = wrap(definitionWith((exchange, request) -> {
            commitAnEdit(classWithId("class-id"));
            return ResponseSupport.error("Exception @tool=dummy_tool: reading the result failed");
        }), 30);
        
        McpSchema.CallToolResult result = wrapped.toolHandler().apply(null, null);
        
        assertTrue(result.isError());
        assertEquals(1, result.content().size(), "The error stays one text");
        String text = firstContentText(result);
        assertTrue(text.startsWith(NOTICE_START), text);
        assertTrue(text.contains("with ID class-id."), text);
        assertTrue(text.endsWith("\nException @tool=dummy_tool: reading the result failed"), text);
    }
    
    @Test
    void createToolDefinitions_ng_leavesTheErrorOfACallThatChangedNothingAsItIs() {
        McpSchema.CallToolResult error = ResponseSupport.error("Exception @tool=dummy_tool: invalid input");
        ToolDefinition wrapped = wrap(definitionWith((exchange, request) -> {
            try {
                new TransactionSupport(new CommittingTransactionManager()).run(() -> {
                    throw new IllegalArgumentException("refused edit");
                });
            } catch (Exception rolledBack) {
                // Rolled back, so nothing changed
            }
            return error;
        }), 30);
        
        assertSame(error, wrapped.toolHandler().apply(null, null));
    }
    
    @Test
    void createToolDefinitions_ok_leavesASuccessAfterACommitAsItIs() {
        McpSchema.CallToolResult success = ResponseSupport.success(List.of(McpSchema.TextContent.builder("ok").build()));
        ToolDefinition wrapped = wrap(definitionWith((exchange, request) -> {
            commitAnEdit(null);
            return success;
        }), 30);
        
        assertSame(success, wrapped.toolHandler().apply(null, null));
    }
    
    // Jetty runs one call after another on the same thread, so what one call committed must not reach the error of the next.
    @Test
    void createToolDefinitions_ng_doesNotCarryACommitOverToTheNextCallOnTheSameThread() {
        ToolDefinition committing = wrap(definitionWith((exchange, request) -> {
            commitAnEdit(classWithId("class-id"));
            return ResponseSupport.success(List.of(McpSchema.TextContent.builder("ok").build()));
        }), 30);
        McpSchema.CallToolResult error = ResponseSupport.error("Exception @tool=dummy_tool: invalid input");
        ToolDefinition failing = wrap(definitionWith((exchange, request) -> error), 30);
        
        committing.toolHandler().apply(null, null);
        
        assertSame(error, failing.toolHandler().apply(null, null));
    }
    
    @Test
    void createToolDefinitions_ng_saysTheModelMayHaveChangedWhenTheHandlerThrowsAfterACommit() {
        ToolDefinition wrapped = wrap(definitionWith((exchange, request) -> {
            commitAnEdit(null);
            throw new IllegalStateException("handler failure");
        }), 30);
        
        McpSchema.CallToolResult result = wrapped.toolHandler().apply(null, null);
        
        String text = firstContentText(result);
        assertTrue(text.startsWith(NOTICE_START), text);
        assertTrue(text.contains("Unexpected failure @tool=dummy_tool"), text);
    }
    
    // The runner thread of an mcp tool script is not the thread of the call, and what it does is the run's to report.
    @Test
    void createToolDefinitions_ng_ignoresWhatAnotherThreadCommits() {
        McpSchema.CallToolResult error = ResponseSupport.error("Exception @tool=dummy_tool: failure");
        ToolDefinition wrapped = wrap(definitionWith((exchange, request) -> {
            Thread runner = new Thread(() -> commitAnEdit(classWithId("class-id")));
            runner.start();
            try {
                runner.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return error;
        }), 30);
        
        assertSame(error, wrapped.toolHandler().apply(null, null));
    }
    
    // Serializing the result happens after the tool function has returned, so after the commit as well.
    @Test
    void createToolDefinitions_ng_saysTheModelMayHaveChangedWhenTheResultCannotBeSerializedAfterACommit() {
        ToolDefinition definition = ToolSupport.toolDefinitionReturningDto(
                "dummy_tool",
                "Dummy tool for testing",
                (NoInputDTO input) -> {
                    commitAnEdit(null);
                    return new UnserializableDTO("value");
                },
                NoInputDTO.class,
                UnserializableDTO.class);
        ToolDefinition wrapped = wrap(definition, 30);
        
        McpSchema.CallToolResult result = wrapped.toolHandler().apply(null, new McpSchema.CallToolRequest("dummy_tool", Map.of(), null));
        
        assertTrue(result.isError());
        String text = firstContentText(result);
        assertTrue(text.startsWith(NOTICE_START), text);
        assertTrue(text.contains("Failed to serialize DTO"), text);
    }
    
    public record UnserializableDTO(String value) {
        @Override
        public String value() {
            throw new IllegalStateException("cannot be serialized");
        }
    }
}

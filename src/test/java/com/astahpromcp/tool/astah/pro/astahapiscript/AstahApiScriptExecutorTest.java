package com.astahpromcp.tool.astah.pro.astahapiscript;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.astahpromcp.config.McpServerConfig;
import com.astahpromcp.tool.astah.pro.AstahApiLock;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.editor.TransactionManager;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

public class AstahApiScriptExecutorTest {
    
    // The scripts of the timeout and interrupt tests below run on an unrestricted engine, which reaches the whole JVM.
    public static final CountDownLatch SCRIPT_RUNNING = new CountDownLatch(1);
    public static final CountDownLatch RELEASE_SCRIPT = new CountDownLatch(1);
    public static final CountDownLatch RELEASE_TIMED_OUT_SCRIPT = new CountDownLatch(1);
    
    private ProjectAccessor projectAccessor;
    
    // An executor on an engine without the restrictions of AstahApiScriptSandbox, for the tests of the timeout, the interrupt
    // and the error output, whose scripts block or write in ways the restricted engine refuses.
    private AstahApiScriptExecutor unrestrictedExecutor(long timeoutSeconds) {
        return new AstahApiScriptExecutor(projectAccessor, timeoutSeconds,
                AstahApiScriptExecutor.DanglingTransaction.OF_TRANSACTION_MANAGER,
                () -> new NashornScriptEngineFactory().getScriptEngine(new String[0], AstahApiScriptExecutorTest.class.getClassLoader()));
    }
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        projectAccessor.create();
    }
    
    @AfterEach
    void tearDown() throws Exception {
        AstahApiLock.clearSuspension();
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    @Test
    void execute_ng_timesOutAndDoesNotLeaveAccessSuspendedWhenTheScriptStops() throws Exception {
        // A 1 second budget against a script that blocks far longer, so the timeout path is taken
        AstahApiScriptExecutor executor = unrestrictedExecutor(1);
        
        AstahApiScriptExecutor.Result result = executor.execute("java.lang.Thread.sleep(30000);");
        
        assertFalse(result.ok(), "A timed-out script must be reported as a failure");
        assertTrue(result.errorMessage().contains("timed out"),
                "Error message should tell the caller that the script timed out: " + result.errorMessage());
        
        // Thread.sleep responds to the interrupt, so the runner terminates and the suspension, which is derived from that thread's liveness, must lift by itself.
        assertTrue(awaitAccessRestored(10, TimeUnit.SECONDS),
                "Astah API access should be restored once the interrupted script thread terminates");
    }
    
    // The suspension reason is what the next tool call is refused with, so its wording is part of what the client sees.
    // It is read while the script is still running: the reason lifts as soon as the abandoned thread terminates.
    @Test
    void execute_ng_suspendsAccessWithTheTimeoutAsTheReason() throws Exception {
        AstahApiScriptExecutor executor = unrestrictedExecutor(1);
        
        // Keeps running through its interrupt, so that the runner outlives the timeout.
        String script = """
                var test = Java.type('com.astahpromcp.tool.astah.pro.astahapiscript.AstahApiScriptExecutorTest');
                var millis = java.util.concurrent.TimeUnit.MILLISECONDS;
                var deadline = java.lang.System.nanoTime() + 30000000000;
                var released = false;
                while (!released && java.lang.System.nanoTime() < deadline) {
                    try { released = test.RELEASE_TIMED_OUT_SCRIPT.await(50, millis); } catch (e) { }
                }
                """;
        
        try {
            AstahApiScriptExecutor.Result result = executor.execute(script);
            
            assertFalse(result.ok(), "A timed-out script must be reported as a failure");
            assertTrue(result.errorMessage().startsWith("Astah API script execution timed out after 1 seconds."),
                    result.errorMessage());
            String reason = AstahApiLock.suspensionReason();
            assertNotNull(reason, "The script is still running, so access must be suspended");
            assertTrue(reason.startsWith("an astah api script that timed out after 1 seconds is still running. "), reason);
            
        } finally {
            RELEASE_TIMED_OUT_SCRIPT.countDown();
        }
        assertTrue(awaitAccessRestored(30, TimeUnit.SECONDS),
                "Astah API access should be restored once the abandoned runner terminates");
    }
    
    // The wait can be cut short by the caller as well as by the timeout: a cancelled or disconnected request interrupts
    // the thread waiting for the run. That interrupt does not stop the runner, so the same protection has to be in place,
    // and it has to be in place before this call returns, while it still holds the Astah API lock.
    @Test
    void execute_ng_suspendsAccessWhenTheWaitIsInterrupted() throws Exception {
        AstahApiScriptExecutor executor = unrestrictedExecutor(60);
        
        // Keeps running through its interrupt, so that the runner is still alive while the assertions run.
        String script = """
                var test = Java.type('com.astahpromcp.tool.astah.pro.astahapiscript.AstahApiScriptExecutorTest');
                var millis = java.util.concurrent.TimeUnit.MILLISECONDS;
                test.SCRIPT_RUNNING.countDown();
                var deadline = java.lang.System.nanoTime() + 30000000000;
                var released = false;
                while (!released && java.lang.System.nanoTime() < deadline) {
                    try { released = test.RELEASE_SCRIPT.await(50, millis); } catch (e) { }
                }
                """;
        
        AtomicReference<AstahApiScriptExecutor.Result> result = new AtomicReference<>();
        AtomicBoolean interruptFlagKept = new AtomicBoolean();
        Thread caller = new Thread(() -> {
            result.set(executor.execute(script));
            interruptFlagKept.set(Thread.currentThread().isInterrupted());
        }, "interrupted-caller");
        caller.setDaemon(true);
        caller.start();
        
        assertTrue(SCRIPT_RUNNING.await(30, TimeUnit.SECONDS), "The script should have started");
        caller.interrupt();
        caller.join(10_000);
        
        assertFalse(caller.isAlive(), "The interrupted caller should have stopped waiting");
        assertFalse(result.get().ok(), "An interrupted wait must be reported as a failure");
        assertTrue(result.get().errorMessage().startsWith("Interrupted while waiting for astah api script execution."),
                result.get().errorMessage());
        String reason = AstahApiLock.suspensionReason();
        assertNotNull(reason, "The abandoned runner may still be calling the Astah API, so access must be suspended");
        // What the next tool call is refused with, so its wording is part of what the client sees
        assertTrue(reason.startsWith("an astah api script whose caller stopped waiting is still running. "), reason);
        assertTrue(interruptFlagKept.get(), "The caller's interrupt flag must be restored");
        
        RELEASE_SCRIPT.countDown();
        assertTrue(awaitAccessRestored(30, TimeUnit.SECONDS),
                "Astah API access should be restored once the abandoned runner terminates");
    }
    
    @Test
    void execute_ok_leavesAccessUsable() throws Exception {
        AstahApiScriptExecutor executor = new AstahApiScriptExecutor(projectAccessor, 30);
        
        AstahApiScriptExecutor.Result result = executor.execute("1 + 1;");
        
        assertTrue(result.ok(), "A well-behaved script should succeed: " + result.errorMessage());
        assertNull(AstahApiLock.suspensionReason(), "A successful script must not suspend Astah API access");
    }

    @Test
    void execute_ok_endsEveryPrintedLineWithLf() {
        AstahApiScriptExecutor executor = new AstahApiScriptExecutor(projectAccessor, 30);

        AstahApiScriptExecutor.Result result = executor.execute("print('a'); print('b');");

        assertTrue(result.ok(), result.errorMessage());
        assertEquals("a\nb\n", result.output());
    }

    @Test
    void execute_ok_endsEveryLineOfTheErrorOutputWithLf() {
        AstahApiScriptExecutor executor = unrestrictedExecutor(30);

        AstahApiScriptExecutor.Result result = executor.execute("context.getErrorWriter().println('e');");

        assertTrue(result.ok(), result.errorMessage());
        assertEquals("e\n", result.errorOutput());
    }
    
    @Test
    void execute_ng_endsEveryLineOfTheErrorMessageWithLf() {
        AstahApiScriptExecutor executor = new AstahApiScriptExecutor(projectAccessor, 30);
        
        AstahApiScriptExecutor.Result result = executor.execute("var x = ;");
        
        assertFalse(result.ok());
        assertTrue(result.errorMessage().contains("Expected an operand but found ;\nvar x = ;\n"), result.errorMessage());
    }

    @Test
    void execute_ok_truncatesRunawayOutputAndSaysSo() {
        AstahApiScriptExecutor executor = new AstahApiScriptExecutor(projectAccessor, 30);
        
        AstahApiScriptExecutor.Result result = executor.execute(
                "for (var i = 0; i < 20000; i++) { print('0123456789012345678901234567890123456789'); } 'done';");
        
        assertTrue(result.ok(), result.errorMessage());
        assertEquals("done", result.value());
        assertTrue(result.output().getBytes(StandardCharsets.UTF_8).length
                        <= McpServerConfig.ASTAH_API_SCRIPT_MAX_STDOUT_BYTES,
                "Output must stay within its limit");
        assertTrue(result.errorOutput().contains("truncated"),
                "A truncated output must say so: " + result.errorOutput());
    }
    
    // The error writer of the script context takes the error output of an astah api script, under the same limit as print()
    @Test
    void execute_ok_saysWhatHappenedEvenWhenTheScriptFilledItsErrorOutput() {
        AstahApiScriptExecutor executor = unrestrictedExecutor(30);
        
        AstahApiScriptExecutor.Result result = executor.execute("""
                var err = context.getErrorWriter();
                for (var i = 0; i < 20000; i++) {
                    err.write('0123456789012345678901234567890123456789\\n');
                    print('0123456789012345678901234567890123456789');
                }
                Java.type('com.change_vision.jude.api.inf.editor.TransactionManager').beginTransaction();
                'done';
                """);
        
        assertTrue(result.ok(), result.errorMessage());
        assertTrue(result.errorOutput().contains("A transaction left open by the astah api script was aborted."), result.errorOutput());
        assertTrue(result.errorOutput().contains("Output was truncated"), result.errorOutput());
        assertTrue(result.errorOutput().contains("Error output was truncated"), result.errorOutput());
        assertFalse(TransactionManager.isInTransaction());
    }
    
    @Test
    void execute_ng_stopsAPrintLoopOnceItTimesOut() throws Exception {
        AstahApiScriptExecutor executor = new AstahApiScriptExecutor(projectAccessor, 1);
        
        AstahApiScriptExecutor.Result result = executor.execute("while (true) { print('x'); }");
        
        assertFalse(result.ok(), "A timed-out script must be reported as a failure");
        assertTrue(result.errorMessage().contains("timed out"), result.errorMessage());
        assertTrue(awaitAccessRestored(10, TimeUnit.SECONDS),
                "The print loop should stop at its next print once it is interrupted");
    }
    
    @Test
    void execute_ng_abortsTheTransactionOfAStoppedPrintLoopWithoutFailing() throws Exception {
        AstahApiScriptExecutor executor = new AstahApiScriptExecutor(projectAccessor, 1);
        Logger logger = (Logger) LoggerFactory.getLogger(AstahApiScriptExecutor.class);
        ListAppender<ILoggingEvent> captured = new ListAppender<>();
        captured.start();
        logger.addAppender(captured);
        try {
            AstahApiScriptExecutor.Result result = executor.execute("""
                    Java.type('com.change_vision.jude.api.inf.editor.TransactionManager').beginTransaction();
                    while (true) { print('x'); }
                    """);
            
            assertFalse(result.ok());
            assertTrue(awaitAccessRestored(10, TimeUnit.SECONDS),
                    "The print loop should stop at its next print once it is interrupted");
            assertFalse(TransactionManager.isInTransaction(), "The transaction the stopped script left open must be aborted");
            assertTrue(captured.list.stream().noneMatch(event -> event.getFormattedMessage().startsWith("Failed to abort")),
                    "Aborting the transaction must not be reported as failed: " + captured.list);
            
        } finally {
            logger.detachAppender(captured);
            captured.stop();
        }
    }
    
    @Test
    void execute_ng_rejectsASourceAboveTheSizeLimit() {
        AstahApiScriptExecutor executor = new AstahApiScriptExecutor(projectAccessor, 30);
        String script = "var x = '" + "y".repeat(McpServerConfig.ASTAH_API_SCRIPT_MAX_SOURCE_BYTES) + "';";
        
        AstahApiScriptExecutor.Result result = executor.execute(script);
        
        assertFalse(result.ok());
        assertTrue(result.errorMessage().contains("above the limit"), result.errorMessage());
        assertNull(AstahApiLock.suspensionReason(), "A source refused before it runs must not suspend Astah API access");
    }
    
    @Test
    void execute_ok_acceptsASourceExactlyAtTheSizeLimit() {
        AstahApiScriptExecutor executor = new AstahApiScriptExecutor(projectAccessor, 30);
        // An opening quote, the body, and a closing quote with a semicolon
        String script = "'" + "y".repeat(McpServerConfig.ASTAH_API_SCRIPT_MAX_SOURCE_BYTES - 3) + "';";
        assertEquals(McpServerConfig.ASTAH_API_SCRIPT_MAX_SOURCE_BYTES, script.getBytes(StandardCharsets.UTF_8).length);
        
        AstahApiScriptExecutor.Result result = executor.execute(script);
        
        assertTrue(result.ok(), result.errorMessage());
    }
    
    @Test
    void execute_ng_countsTheSourceInUtf8Bytes() {
        AstahApiScriptExecutor executor = new AstahApiScriptExecutor(projectAccessor, 30);
        // Fewer characters than the limit, but three bytes each in UTF-8
        String script = "'" + "あ".repeat(McpServerConfig.ASTAH_API_SCRIPT_MAX_SOURCE_BYTES / 3) + "';";
        assertTrue(script.length() < McpServerConfig.ASTAH_API_SCRIPT_MAX_SOURCE_BYTES);
        assertTrue(script.getBytes(StandardCharsets.UTF_8).length > McpServerConfig.ASTAH_API_SCRIPT_MAX_SOURCE_BYTES);
        
        AstahApiScriptExecutor.Result result = executor.execute(script);
        
        assertFalse(result.ok());
        assertTrue(result.errorMessage().contains("above the limit"), result.errorMessage());
    }
    
    // A transaction that stays open and refuses to be aborted, which the real TransactionManager cannot be made to do on demand
    private static final AstahApiScriptExecutor.DanglingTransaction UNABORTABLE = new AstahApiScriptExecutor.DanglingTransaction() {
        @Override
        public boolean isOpen() {
            return true;
        }
        
        @Override
        public void abort() {
            throw new IllegalStateException("abort refused for the test");
        }
    };
    
    @Test
    void execute_ng_failsAFinishedScriptWhoseTransactionCannotBeAborted() {
        AstahApiScriptExecutor executor = new AstahApiScriptExecutor(projectAccessor, 30, UNABORTABLE);
        
        AstahApiScriptExecutor.Result result = executor.execute("print('edited'); 'done';");
        
        assertFalse(result.ok(), "A run whose transaction is still open must not be reported as a success");
        assertTrue(result.errorMessage().startsWith(
                "The astah api script finished. The transaction the astah api script left open could not be aborted ("),
                result.errorMessage());
        assertTrue(result.errorMessage().contains("abort refused for the test"), result.errorMessage());
        // Running it again could apply the changes of the transactions it ended itself twice
        assertTrue(result.errorMessage().endsWith("Check the model before running the script again."), result.errorMessage());
        assertTrue(result.output().contains("edited"), result.output());
        assertTrue(result.errorOutput().contains("Failed to abort a transaction left open by the astah api script"), result.errorOutput());
    }
    
    @Test
    void execute_ng_saysTheAbortFailedAfterTheScriptsOwnError() {
        AstahApiScriptExecutor executor = new AstahApiScriptExecutor(projectAccessor, 30, UNABORTABLE);
        
        AstahApiScriptExecutor.Result result = executor.execute("var a = 1;\nthrow new Error('broke on purpose');");
        
        assertFalse(result.ok());
        assertEquals(2, result.errorLine(), "The line of the script's own error is kept");
        assertTrue(result.errorMessage().contains("broke on purpose"), result.errorMessage());
        assertTrue(result.errorMessage().contains("could not be aborted"), result.errorMessage());
        assertTrue(result.errorMessage().endsWith("Check the model before running the script again."), result.errorMessage());
    }
    
    // The column is the one Nashorn reports, counted from 0, so that it agrees with the column number in the message.
    @Test
    void execute_ng_reportsTheColumnOfASyntaxErrorCountedFromZero() {
        AstahApiScriptExecutor executor = new AstahApiScriptExecutor(projectAccessor, 30);
        
        AstahApiScriptExecutor.Result result = executor.execute("var x = ;");
        
        assertFalse(result.ok());
        assertEquals(1, result.errorLine(), result.errorMessage());
        assertEquals(8, result.errorColumn(), result.errorMessage());
        assertTrue(result.errorMessage().contains("at column number 8"), result.errorMessage());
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

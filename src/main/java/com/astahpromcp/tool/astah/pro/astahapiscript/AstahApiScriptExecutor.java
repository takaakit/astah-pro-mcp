package com.astahpromcp.tool.astah.pro.astahapiscript;

import com.astahpromcp.config.McpServerConfig;
import com.astahpromcp.tool.astah.pro.WatchedRunner;
import com.astahpromcp.tool.common.BoundedWriter;
import com.astahpromcp.tool.common.LfLineEndingPrintWriter;
import com.astahpromcp.tool.common.ScriptErrorOutput;
import com.astahpromcp.tool.common.StopWhenInterruptedWriter;
import com.change_vision.jude.api.inf.editor.TransactionManager;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import lombok.extern.slf4j.Slf4j;

import javax.script.ScriptEngine;
import javax.script.ScriptException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

// Runs an astah api script -- JavaScript (the bundled Nashorn engine, via JSR-223) evaluated inside Astah's JVM with the Astah API bound as global variables,
// in the restricted engine AstahApiScriptSandbox builds.
@Slf4j
public class AstahApiScriptExecutor {
    
    // Immutable outcome of one astah api script run.
    public record Result(
            boolean ok,
            String value,
            String output,
            String errorOutput,
            String errorMessage,
            int errorLine,
            int errorColumn) {
        
        static Result success(String value, String output, String errorOutput) {
            return new Result(
                true,
                value,
                output,
                errorOutput,
                "",
                -1,
                -1);
        }
        
        static Result failure(String errorMessage, int errorLine, int errorColumn, String output, String errorOutput) {
            return new Result(
                false,
                "",
                output,
                errorOutput,
                errorMessage,
                errorLine,
                errorColumn);
        }
    }
    
    // The transaction a run may leave open
    interface DanglingTransaction {
        
        boolean isOpen() throws Exception;
        
        void abort() throws Exception;
        
        DanglingTransaction OF_TRANSACTION_MANAGER = new DanglingTransaction() {
            @Override
            public boolean isOpen() {
                return TransactionManager.isInTransaction();
            }
            
            @Override
            public void abort() {
                TransactionManager.abortTransaction();
            }
        };
    }
    
    // Makes the engine a run is evaluated in
    interface EngineFactory {
        
        ScriptEngine create() throws Exception;
    }
    
    private final ProjectAccessor projectAccessor;
    private final long timeoutSeconds;
    private final DanglingTransaction danglingTransaction;
    private final EngineFactory engineFactory;
    
    public AstahApiScriptExecutor(ProjectAccessor projectAccessor) {
        this(projectAccessor, McpServerConfig.ASTAH_API_SCRIPT_TIMEOUT_SECONDS);
    }
    
    public AstahApiScriptExecutor(ProjectAccessor projectAccessor, long timeoutSeconds) {
        this(projectAccessor, timeoutSeconds, DanglingTransaction.OF_TRANSACTION_MANAGER);
    }
    
    // For testing
    AstahApiScriptExecutor(ProjectAccessor projectAccessor, long timeoutSeconds, DanglingTransaction danglingTransaction) {
        this(projectAccessor, timeoutSeconds, danglingTransaction, AstahApiScriptSandbox::createEngine);
    }
    
    // For testing
    AstahApiScriptExecutor(ProjectAccessor projectAccessor, long timeoutSeconds, DanglingTransaction danglingTransaction,
            EngineFactory engineFactory) {
        this.projectAccessor = projectAccessor;
        this.timeoutSeconds = timeoutSeconds;
        this.danglingTransaction = danglingTransaction;
        this.engineFactory = engineFactory;
    }
    
    // Evaluates the astah api script on a dedicated thread with a bounded timeout.
    // Never throws: every failure mode is reported through the Result.
    public Result execute(String script) {
        // Refused before a thread or an engine is made for it, as an mcp tool script is.
        int sourceBytes = script == null ? 0 : script.getBytes(StandardCharsets.UTF_8).length;
        if (sourceBytes > McpServerConfig.ASTAH_API_SCRIPT_MAX_SOURCE_BYTES) {
            return Result.failure(
                String.format("The astah api script is %d bytes, above the limit of %d bytes. Split it into several runs.",
                        sourceBytes, McpServerConfig.ASTAH_API_SCRIPT_MAX_SOURCE_BYTES),
                -1,
                -1,
                "",
                "");
        }
        
        WatchedRunner.Outcome<Result> outcome = WatchedRunner.run(
                "astah-api-script-runner", "an astah api script", timeoutSeconds, () -> evaluate(script));
        
        return switch (outcome.kind()) {
            case COMPLETED -> outcome.value();
            case TIMED_OUT -> timeoutFailure();
            case INTERRUPTED -> interruptionFailure();
            case FAILED -> unexpectedFailure(outcome.failure());
        };
    }
    
    // The runner was interrupted but may still be running, and WatchedRunner has suspended Astah API access until it stops.
    private Result timeoutFailure() {
        String message = String.format(
            "Astah API script execution timed out after %d seconds. The script thread was interrupted but may still be running, so Astah API access is blocked until it stops. Wait and retry; restart Astah if it never stops. Keep scripts short and avoid blocking operations.",
            timeoutSeconds);
        log.warn(message);
        
        return Result.failure(
            message,
            -1,
            -1,
            "",
            "");
    }
    
    // The wait was cut short, not the script: the runner may still be running, and WatchedRunner has suspended Astah API access until it stops.
    private Result interruptionFailure() {
        String message = "Interrupted while waiting for astah api script execution. The script thread was interrupted but may still be running, so Astah API access is blocked until it stops.";
        // Logged because the caller that was waiting for this result is usually gone: what an agent sees is the next tool call being refused.
        log.warn(message);
        
        return Result.failure(
            message,
            -1,
            -1,
            "",
            "");
    }
    
    // evaluate() reports its own failures through the Result; this is a safety net.
    private static Result unexpectedFailure(Throwable failure) {
        return Result.failure(
            String.valueOf(failure),
            -1,
            -1,
            "",
            "");
    }
    
    // Evaluates the astah api script on the calling thread. Never throws: every failure mode is reported through the Result.
    private Result evaluate(String script) {
        BoundedWriter output = new BoundedWriter(McpServerConfig.ASTAH_API_SCRIPT_MAX_STDOUT_BYTES);
        BoundedWriter errorOutput = new BoundedWriter(McpServerConfig.ASTAH_API_SCRIPT_MAX_STDOUT_BYTES);
        
        ScriptEngine engine;
        try {
            engine = engineFactory.create();
            
        } catch (Throwable t) {
            // The script is not run at all rather than run without the restrictions
            return Result.failure(
                "Failed to prepare a restricted environment for the astah api script: " + t,
                -1,
                -1,
                "",
                "");
        }
        // Capture print() and error output per run instead of hijacking System.out/err, with every line ending in LF
        engine.getContext().setWriter(new LfLineEndingPrintWriter(new StopWhenInterruptedWriter(output)));
        engine.getContext().setErrorWriter(new LfLineEndingPrintWriter(new StopWhenInterruptedWriter(errorOutput)));
        engine.put("astah", projectAccessor);
        engine.put("projectAccessor", projectAccessor);
        
        Object value = null;
        Throwable error = null;
        try {
            value = engine.eval(script);
        } catch (Throwable throwable) {
            error = throwable;
        }
        
        // Abort a dangling transaction before building the result, so that the note it leaves is included in the result.
        List<String> notes = new ArrayList<>();
        Throwable abortFailure = abortDanglingTransaction(notes);
        
        String errorText = ScriptErrorOutput.of(
            output, errorOutput, McpServerConfig.ASTAH_API_SCRIPT_MAX_STDOUT_BYTES, "astah api script", notes);
        
        if (error == null && abortFailure == null) {
            return Result.success(
                value == null ? "" : String.valueOf(value),
                output.toString(),
                errorText);
            
        } else if (error == null) {
            // A script that finished is still a failed run when its transaction could not be aborted
            return Result.failure(
                withAbortFailureNote("The astah api script finished", abortFailure),
                -1,
                -1,
                output.toString(),
                errorText);
            
        } else if (error instanceof ScriptException exception) {
            return Result.failure(
                withAbortFailureNote(scriptErrorMessage(exception), abortFailure),
                exception.getLineNumber(),
                exception.getColumnNumber(),
                output.toString(),
                errorText);
            
        } else {
            return Result.failure(
                withAbortFailureNote(String.valueOf(error), abortFailure),
                -1,
                -1,
                output.toString(),
                errorText);
        }
    }
    
    // Safety net for editing astah api scripts that fail between beginTransaction and endTransaction.
    // Returns why the abort failed, or null when there was nothing to abort or the abort succeeded.
    private Throwable abortDanglingTransaction(List<String> notes) {
        try {
            if (danglingTransaction.isOpen()) {
                danglingTransaction.abort();
                notes.add("A transaction left open by the astah api script was aborted.");
            }
            return null;
            
        } catch (Throwable t) {
            // If the abort itself fails, every later edit would be blocked; make it visible.
            log.warn("Failed to abort a transaction left open by the astah api script", t);
            notes.add("Failed to abort a transaction left open by the astah api script: " + t);
            return t;
        }
    }
    
    // The message says what a failed abort means for the model, because the message is what an agent reads first.
    private static String withAbortFailureNote(String message, Throwable abortFailure) {
        if (abortFailure == null) {
            return message;
        }
        
        String note = "The transaction the astah api script left open could not be aborted (" + abortFailure
                + "), so later edits may fail until it is closed. The script may have changed the model: what a transaction it ended itself changed is kept, and what the one left open changed may not have been discarded. Check the model before running the script again.";
        String trimmed = message.stripTrailing();
        if (trimmed.isEmpty()) {
            return note;
        }
        if (trimmed.endsWith(".") || trimmed.endsWith("!") || trimmed.endsWith("?")) {
            return trimmed + " " + note;
        }
        return trimmed + ". " + note;
    }
    
    private static String scriptErrorMessage(ScriptException exception) {
        String message = exception.getLocalizedMessage();
        if (message == null) {
            return exception.toString();
        } else {
            return message.replaceFirst("javax\\.script\\.ScriptException: ", "");
        }
    }
}

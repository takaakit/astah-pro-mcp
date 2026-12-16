package com.astahpromcp.tool.common;

import javax.script.ScriptException;

// The message a script run reports a ScriptException with
public final class ScriptErrorMessage {
    
    private ScriptErrorMessage() {
    }
    
    public static String of(ScriptException exception) {
        String message = exception.getLocalizedMessage();
        if (message == null) {
            return exception.toString();
        }
        
        // Nashorn breaks the lines of the message with the platform's line separator, so they end with LF here, as the output does.
        return message.replaceFirst("javax\\.script\\.ScriptException: ", "").replace(System.lineSeparator(), "\n");
    }
}

package com.astahpromcp.tool.common;

import java.io.PrintWriter;
import java.io.Writer;

// The writer a script prints through: it ends every line with LF instead of the platform's line separator.
public final class LfLineEndingPrintWriter extends PrintWriter {

    private static final String PLATFORM_LINE_SEPARATOR = System.lineSeparator();

    public LfLineEndingPrintWriter(Writer target) {
        super(target, true);
    }

    @Override
    public void write(String text) {
        super.write(PLATFORM_LINE_SEPARATOR.equals(text) ? "\n" : text);
    }

    // A script that reaches this writer itself, as context.getWriter() lets an astah api script do, ends its lines here
    @Override
    public void println() {
        synchronized (lock) {
            write('\n');
            flush();
        }
    }
}

package com.astahpromcp.tool.common;

import org.junit.jupiter.api.Test;
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory;

import javax.script.ScriptEngine;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.*;

public class LfLineEndingPrintWriterTest {

    // What a script prints through print(), which Nashorn sends through a PrintWriter of its own wrapped around this one
    private static String printedBy(String script) throws Exception {
        StringWriter target = new StringWriter();
        ScriptEngine engine = new NashornScriptEngineFactory().getScriptEngine();
        engine.getContext().setWriter(new LfLineEndingPrintWriter(target));
        engine.eval(script);
        return target.toString();
    }

    @Test
    void print_ok_endsEveryLineAScriptPrintsWithLf() throws Exception {
        assertEquals("a\nb c\n\n", printedBy("print('a'); print('b', 'c'); print();"));
    }

    // A CR LF the script put into the text is part of what it printed, even when it is all the text, as in the second print
    @Test
    void print_ok_keepsTheLineBreaksInsideThePrintedText() throws Exception {
        assertEquals("x\r\ny\n\r\n\n",
                printedBy("print('x' + String.fromCharCode(13, 10) + 'y'); print(String.fromCharCode(13, 10));"));
    }

    @Test
    void println_ok_endsTheLineWithLfWhenTheWriterIsCalledDirectly() {
        StringWriter target = new StringWriter();
        LfLineEndingPrintWriter writer = new LfLineEndingPrintWriter(target);

        writer.println("a");
        writer.println();
        writer.print("b");
        writer.println(1);

        assertEquals("a\n\nb1\n", target.toString());
    }
}

package com.astahpromcp.tool.common;

import org.junit.jupiter.api.Test;
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory;

import javax.script.ScriptEngine;
import javax.script.ScriptException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NashornHardeningTest {
    
    private static final List<String> COMMON = List.of(
            "engine", "context", "exit", "quit", "load", "loadWithNewGlobal", "readFully", "__noSuchProperty__");
    
    @Test
    void alsoDenying_ok_deniesTheCommonGlobalsAndThenTheEnginesOwn() {
        assertEquals(COMMON, NashornHardening.alsoDenying().deniedGlobals());
        
        List<String> denied = NashornHardening.alsoDenying("Java", "Packages").deniedGlobals();
        assertEquals(COMMON, denied.subList(0, COMMON.size()));
        assertEquals(List.of("Java", "Packages"), denied.subList(COMMON.size(), denied.size()));
    }
    
    // A name goes into the bootstrap as source text, so anything but an identifier would change what the bootstrap does
    @Test
    void alsoDenying_ng_refusesWhatIsNotTheNameOfAGlobal() {
        assertThrows(IllegalArgumentException.class, () -> NashornHardening.alsoDenying("x\"]); exit(1); ([\""));
        assertThrows(IllegalArgumentException.class, () -> NashornHardening.alsoDenying(""));
    }
    
    @Test
    void applyTo_ok_leavesEveryDeniedGlobalUndefined() throws ScriptException {
        NashornHardening hardening = NashornHardening.alsoDenying("Java", "Packages");
        ScriptEngine engine = new NashornScriptEngineFactory().getScriptEngine();
        assertEquals("function", engine.eval("typeof exit"), "Without the hardening, exit is there to be called");
        
        hardening.applyTo(engine);
        
        for (String name : hardening.deniedGlobals()) {
            assertEquals("undefined", engine.eval("typeof " + name), name);
        }
        assertEquals("undefined", engine.eval("typeof Object.bindProperties"));
    }
}

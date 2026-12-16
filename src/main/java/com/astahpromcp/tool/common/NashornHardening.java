package com.astahpromcp.tool.common;

import javax.script.ScriptEngine;
import javax.script.ScriptException;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// Removes the globals a Nashorn script could escape through
public final class NashornHardening {
    
    // The globals every engine denies
    private static final List<String> COMMON_DENIED_GLOBALS = List.of(
            "engine", "context",
            "exit", "quit", "load", "loadWithNewGlobal", "readFully",
            "__noSuchProperty__");
    
    private static final Pattern GLOBAL_NAME = Pattern.compile("[A-Za-z_$][A-Za-z0-9_$]*");
    
    // ECMAScript 5.1 only. The names to deny arrive as the array 'denied'.
    private static final String BOOTSTRAP = """
            (function (global, denied) {
                "use strict";
                
                function neutralize(owner, name) {
                    try { delete owner[name]; } catch (ignored) {}
                    try {
                        Object.defineProperty(owner, name, {
                            value: undefined,
                            writable: false,
                            configurable: false,
                            enumerable: false
                        });
                    } catch (ignored) {}
                }
                
                for (var i = 0; i < denied.length; i++) {
                    neutralize(global, denied[i]);
                }
                neutralize(Object, "bindProperties");
                
                var survivors = [];
                for (var j = 0; j < denied.length; j++) {
                    if (typeof global[denied[j]] !== "undefined") {
                        survivors.push(denied[j]);
                    }
                }
                if (typeof Object.bindProperties !== "undefined") {
                    survivors.push("Object.bindProperties");
                }
                if (survivors.length > 0) {
                    throw new Error("Failed to neutralize globals: " + survivors.join(", "));
                }
            })(this, %s);
            """;
    
    private final List<String> deniedGlobals;
    
    private final String bootstrap;
    
    private NashornHardening(List<String> deniedGlobals) {
        this.deniedGlobals = deniedGlobals;
        this.bootstrap = BOOTSTRAP.formatted(deniedGlobals.stream()
                .map(name -> "\"" + name + "\"")
                .collect(Collectors.joining(", ", "[", "]")));
    }
    
    // The hardening of an engine that denies these globals besides the ones every engine denies
    public static NashornHardening alsoDenying(String... engineGlobals) {
        List<String> denied = Stream.concat(COMMON_DENIED_GLOBALS.stream(), Stream.of(engineGlobals)).toList();
        for (String name : denied) {
            if (!GLOBAL_NAME.matcher(name).matches()) {
                throw new IllegalArgumentException("Not the name of a global: " + name);
            }
        }
        
        return new NashornHardening(denied);
    }
    
    // Every global this hardening denies, the ones every engine denies first
    public List<String> deniedGlobals() {
        return deniedGlobals;
    }
    
    // Neutralizes the globals in the engine, or throws naming the ones that survived.
    public void applyTo(ScriptEngine engine) throws ScriptException {
        engine.eval(bootstrap);
    }
}

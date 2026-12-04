package com.astahpromcp.tool.astah.pro.astahapiscript;

import org.openjdk.nashorn.api.scripting.ClassFilter;
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory;

import javax.script.ScriptEngine;
import javax.script.ScriptException;
import java.io.IOException;
import java.net.URL;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Set;

// Builds the engine an astah api script runs in, so that the script reaches the model through the Astah API but not files,
// the network or the Astah process around it. Three layers, each closing what the others cannot:
//
//   1. The ClassFilter decides which classes a script may look up by name: the Astah API, less the three classes that hand
//      out a ProjectAccessor, the network or the settings of Astah afresh, and the two value types the Astah API takes.
//      With a ClassFilter in place, Nashorn also refuses Java reflection.
//   2. The hardening removes the globals that hand out an engine without the filter, read files, or link the members of a
//      Java object past the linker below (Object.bindProperties).
//   3. AstahApiScriptLinkerExporter decides, member by member, what a script may do with a Java object it holds, which
//      the ClassFilter cannot: a ProjectAccessor that saves, a diagram that exports its image.
//
// This narrows what a script can do by mistake or by being led to; it does not make an untrusted script safe to run.
final class AstahApiScriptSandbox {
    
    // Classes of the Astah API that hand out a ProjectAccessor, the network or the settings of Astah, past the one bound as 'astah'
    private static final Set<String> EXCLUDED_API_CLASSES = Set.of(
            "com.change_vision.jude.api.inf.AstahAPI",
            "com.change_vision.jude.api.inf.project.ProjectAccessorFactory",
            "com.change_vision.jude.api.inf.system.SystemPropertyAccessorFactory");
    
    // The Astah API takes positions as Point2D and colours as Color, which a script has to be able to make
    private static final Set<String> ALLOWED_JAVA_CLASSES = Set.of(
            "java.awt.geom.Point2D",
            "java.awt.geom.Point2D$Double",
            "java.awt.geom.Point2D$Float",
            "java.awt.Color");
    
    static final ClassFilter CLASS_FILTER = className -> !EXCLUDED_API_CLASSES.contains(className)
            && (className.startsWith(AstahApiScriptMemberPolicy.API_PACKAGE) || ALLOWED_JAVA_CLASSES.contains(className));
    
    // Removes the globals a script could escape through, before any script runs.
    private static final String HARDENING_BOOTSTRAP = """
            (function (global) {
                "use strict";
                var denied = [
                    "exit", "quit", "load", "loadWithNewGlobal", "readFully",
                    "engine", "context",
                    "__noSuchProperty__"
                ];
                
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
            })(this);
            """;
    
    private static final String LINKER_SERVICE_FILE = "META-INF/services/jdk.dynalink.linker.GuardingDynamicLinkerExporter";
    private static final String LINKER_SERVICE_RESOURCE = "/astah-api-script-sandbox/jdk.dynalink.linker.GuardingDynamicLinkerExporter";
    
    private static final ClassLoader LINKER_LOADER = new LinkerDiscoveringClassLoader(AstahApiScriptSandbox.class.getClassLoader());
    
    private AstahApiScriptSandbox() {
    }
    
    // A new engine for every run: the hardening only affects the engine it ran in.
    static ScriptEngine createEngine() throws ScriptException {
        // Checked before Nashorn looks for the linker. Without the service file, making the engine does not fail but never
        // ends, so that every run times out and leaves Astah API access suspended; this refuses the run at once instead.
        if (AstahApiScriptSandbox.class.getResource(LINKER_SERVICE_RESOURCE) == null) {
            throw new IllegalStateException("The service file of the astah api script linker is missing: " + LINKER_SERVICE_RESOURCE);
        }
        
        ScriptEngine engine = new NashornScriptEngineFactory().getScriptEngine(new String[0], LINKER_LOADER, CLASS_FILTER);
        engine.eval(HARDENING_BOOTSTRAP);
        return engine;
    }
    
    // Nashorn finds the linkers it consults through the ServiceLoader of the class loader its engine is created with (Bootstrap.createDynamicLinker).
    private static final class LinkerDiscoveringClassLoader extends ClassLoader {
        
        LinkerDiscoveringClassLoader(ClassLoader parent) {
            super(parent);
        }
        
        @Override
        public Enumeration<URL> getResources(String name) throws IOException {
            if (!LINKER_SERVICE_FILE.equals(name)) {
                return super.getResources(name);
            }
            
            URL service = AstahApiScriptSandbox.class.getResource(LINKER_SERVICE_RESOURCE);
            if (service == null) {
                throw new IOException("The service file of the astah api script linker is missing: " + LINKER_SERVICE_RESOURCE);
            }
            return Collections.enumeration(List.of(service));
        }
    }
}

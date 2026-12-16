package com.astahpromcp.tool.astah.pro.astahapiscript;

import com.astahpromcp.tool.astah.pro.AstahApiLock;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class AstahApiScriptSandboxTest {
    
    private static final String IDIAGRAM = "com.change_vision.jude.api.inf.model.IDiagram";
    
    private static final String REFUSED = "Refused in an astah api script";
    
    // Makes a class drawn on a class diagram, and leaves its node presentation in 'node'
    private static final String MAKE_NODE = """
            var tm = astah.getTransactionManager();
            tm.beginTransaction();
            var made = astah.getModelEditorFactory().getBasicModelEditor().createClass(astah.getProject(), 'Drawn');
            var editor = astah.getDiagramEditorFactory().getClassDiagramEditor();
            var diagram = editor.createClassDiagram(astah.getProject(), 'Drawing');
            editor.setDiagram(diagram);
            var node = editor.createNodePresentation(made, new (Java.type('java.awt.geom.Point2D$Double'))(0, 0));
            tm.endTransaction();
            """;
    
    @TempDir
    Path tempDir;
    
    private ProjectAccessor projectAccessor;
    
    @BeforeEach
    void setUp() throws Exception {
        projectAccessor = AstahAPI.getAstahAPI().getProjectAccessor();
        projectAccessor.create();
    }
    
    @AfterEach
    void tearDown() {
        AstahApiLock.clearSuspension();
        if (projectAccessor != null && projectAccessor.hasProject()) {
            projectAccessor.close();
        }
    }
    
    @Test
    void execute_ok_usesTheAstahApiByMethodsAndByProperties() {
        assertEquals("no_title", value("astah.getProject().getName()"));
        assertEquals("no_title", value("astah.project.name"));
        assertEquals("0", value("String(astah.findElements(Java.type('" + IDIAGRAM + "').class).length)"));
        assertEquals("true", value("String(astah.hashCode() === astah.hashCode() && astah.equals(astah) && astah.toString().length > 0)"));
    }
    
    @Test
    void execute_ok_editsTheModelInATransaction() throws Exception {
        assertEquals("Renamed / Renamed", value("""
                var tm = astah.getTransactionManager();
                tm.beginTransaction();
                var made = astah.getModelEditorFactory().getBasicModelEditor().createClass(astah.getProject(), 'Made');
                made.setName('Renamed');
                tm.endTransaction();
                made.getName() + ' / ' + made.name;
                """));
        
        assertEquals(1, projectAccessor.findElements(IClass.class, "Renamed").length);
    }
    
    @Test
    void execute_ok_makesThePointsAndColoursTheAstahApiTakes() {
        assertEquals("true", value("var P = Java.type('java.awt.geom.Point2D$Double'); var p = new P(1, 2); String(p.getX() + p.y === 3)"));
        assertEquals("true", value("var C = Java.type('java.awt.Color'); String(new C(1, 2, 3).getGreen() === 2)"));
    }
    
    @Test
    void execute_ok_readsACollectionTheAstahApiReturns() {
        assertEquals("true", value("""
                var types = astah.getPrimitiveTypes();
                String(types.size() > 0 && !types.isEmpty() && types.contains(types.iterator().next()));
                """));
        
        // A whole map of properties is not handed out (execute_ng_handsOutNoWholeMap), but one property at a time is
        assertEquals("true", value(MAKE_NODE + """
                var Key = Java.type('com.change_vision.jude.api.inf.presentation.PresentationPropertyConstants$Key');
                String(node.getProperty(Key.FILL_COLOR) !== undefined);
                """));
    }
    
    @Test
    void execute_ok_readsTheSizeOfACollectionAsItsLength() {
        assertEquals("true", value("var types = astah.getPrimitiveTypes(); String(types.length === types.size())"));
    }
    
    @Test
    void execute_ok_readsTheMessageOfAJavaException() {
        String read = value("try { astah.saveAs('x'); 'not refused'; } catch (e) { e.message + ' | ' + e.getMessage() + ' | ' + (e.getCause() === null); }");
        
        assertTrue(read.startsWith(REFUSED), read);
        assertTrue(read.endsWith(" | true"), read);
        assertRefused("try { astah.saveAs('x'); } catch (e) { e.setStackTrace(null); }");
    }
    
    @Test
    void execute_ok_runsTheShippedExamplesUpToTheirFirstLookupOfTheModel() throws Exception {
        for (String example : List.of("move-transition-label.js", "move-association-label.js", "move-message-label.js", "move-flow-label.js")) {
            AstahApiScriptExecutor.Result result = run(readExample(example));
            
            // An empty project has no diagram for them to find, which is the only thing that may stop them
            assertFalse(result.ok(), example);
            assertTrue(result.errorMessage().contains("Expected 1 diagram named"), example + ": " + result.errorMessage());
        }
    }
    
    @Test
    void execute_ng_looksUpNoClassOutsideTheAllowlist() {
        for (String attempt : List.of(
                "Java.type('java.io.File')",
                "Java.type('java.' + 'io.File')",
                "Java.type(['java', 'io', 'File'].join('.'))",
                "new Packages.java.io.File('x')",
                "new java.io.File('x')",
                "var imported = new JavaImporter(java.io); with (imported) { new File('x'); }",
                "Java.type('java.nio.file.Files')",
                "Java.type('java.net.URL')",
                "Java.type('java.lang.System')",
                "Java.type('java.lang.Runtime')",
                "Java.type('java.lang.Thread')",
                "Java.type('java.lang.Class')",
                "Java.type('java.lang.reflect.Method')",
                "Java.type('java.util.ArrayList')",
                "Java.type('com.change_vision.jude.api.inf.AstahAPI')",
                "Java.type('com.change_vision.jude.api.inf.project.ProjectAccessorFactory')",
                "Java.type('com.change_vision.jude.api.inf.system.SystemPropertyAccessorFactory')")) {
            
            assertFalse(run(attempt).ok(), "This should not have run: " + attempt);
        }
    }
    
    @Test
    void execute_ng_hasNoGlobalToEscapeThrough() {
        assertEquals("undefined,undefined,undefined,undefined,undefined,undefined,undefined,undefined,undefined", value(
                "[typeof engine, typeof context, typeof load, typeof loadWithNewGlobal, typeof readFully, typeof exit,"
                        + " typeof quit, typeof Object.bindProperties, typeof eval('this').engine].join(',')"));
    }
    
    // The same denials the mcp tool script engine makes, less the ones only it needs.
    @Test
    void execute_ng_locksEveryGlobalTheHardeningDenies() {
        for (String name : AstahApiScriptSandbox.HARDENING.deniedGlobals()) {
            assertEquals("undefined", value("typeof " + name), name + " is denied by the hardening but is defined here");
        }
    }
    
    @Test
    void execute_ng_reflectsOnNoClass() {
        assertRefused("astah.getClass()");
        assertRefused("astah.getProject().getClass()");
        assertRefused("Java.type('" + IDIAGRAM + "').class.getClassLoader()");
    }
    
    @Test
    void execute_ng_writesNoFileThroughTheProjectAccessor() {
        int attempt = 0;
        for (String script : List.of(
                "astah.saveAs('%s');",
                "astah['save' + 'As']('%s');",
                "var name = ['save', 'As'].join(''); astah[name]('%s');",
                "var saveAs = astah.saveAs; saveAs('%s');",
                "astah.exportXMI('%s');",
                "Object.bindProperties({}, astah).saveAs('%s');")) {
            
            Path target = tempDir.resolve("written-" + (++attempt) + ".asta");
            String formatted = String.format(script, jsPath(target));
            
            assertFalse(run(formatted).ok(), "This should not have run: " + formatted);
            assertFalse(Files.exists(target), "A script wrote a file: " + formatted);
        }
    }
    
    @Test
    void execute_ng_exportsNoDiagramImage() throws Exception {
        String message = refusal(MAKE_NODE + "diagram.exportImage('" + jsPath(tempDir) + "', 'png', 96);");
        
        assertTrue(message.contains("'exportImage' reaches files or the network"), message);
        try (var written = Files.list(tempDir)) {
            assertEquals(0, written.count());
        }
    }
    
    @Test
    void execute_ng_readsNoFileThroughTheProjectAccessor() {
        String path = jsPath(tempDir.resolve("absent.asta"));
        for (String member : List.of("open", "importXMI", "easyCompare", "addReferenceProject", "changeReferenceProject",
                "updateReferenceProject", "removeReferenceProject", "clearReferenceProject")) {
            String message = refusal("astah." + member + "('" + path + "');");
            assertTrue(message.contains("'" + member + "' reaches files or the network"), message);
        }
        assertTrue(refusal("astah.easyMerge('" + path + "', true);").contains("'easyMerge' reaches files or the network"));
    }
    
    @Test
    void execute_ng_pointsASaveToTheToolFunctionsThatSave() {
        // The member is refused where the script reads it, so the arguments never matter
        for (String member : List.of("save", "saveAs")) {
            String message = refusal("astah." + member + "();");
            assertTrue(message.contains("'" + member + "' would save the project"), message);
            assertTrue(message.contains("'save_proj'"), message);
        }
    }
    
    @Test
    void execute_ng_neitherClosesNorReplacesTheOpenProject() {
        assertTrue(refusal("astah.close();").contains("'close' would discard the open project"));
        assertTrue(refusal("astah.create();").contains("'create' would discard the open project"));
        
        assertTrue(projectAccessor.hasProject(), "The project the script was refused to close must still be open");
    }
    
    @Test
    void execute_ng_registersNoListener() {
        assertTrue(refusal("astah.addProjectEventListener(null);").contains("would keep running after the script has ended"));
        assertTrue(refusal("astah.addEntityEditListener(null);").contains("would keep running after the script has ended"));
    }
    
    @Test
    void execute_ng_usesNoMemberTheAstahApiDoesNotDeclare() {
        // Looked up only: whether these obfuscated methods of the implementation classes do anything harmful is unknown
        for (String attempt : List.of("typeof astah.a", "typeof astah.getProject().g", "typeof astah.entityStoreChanged")) {
            assertTrue(refusal(attempt).contains("is not a member an astah api script may use"), attempt);
        }
        assertRefused("astah.wait(1);");
        assertRefused("astah.notify();");
    }
    
    @Test
    void execute_ng_handsOutNoWholeMap() throws Exception {
        for (String attempt : List.of(
                MAKE_NODE + "node.getProperties();",
                MAKE_NODE + "node.properties;",
                MAKE_NODE + "diagram.getProperties();")) {
            
            // A project of its own for each, as MAKE_NODE names what it makes
            projectAccessor.close();
            projectAccessor.create();
            
            assertTrue(refusal(attempt).contains("hands out a whole java.util.Map"), attempt);
        }
    }
    
    @Test
    void execute_ng_changesNoCollectionTheAstahApiReturns() {
        for (String attempt : List.of(
                "astah.getPrimitiveTypes().add(null);",
                "astah.getPrimitiveTypes().remove(null);",
                "astah.getPrimitiveTypes().clear();",
                "astah.getPrimitiveTypes().stream();",
                "astah.getPrimitiveTypes().forEach(function (type) {});")) {
            
            assertTrue(refusal(attempt).contains(REFUSED), attempt);
        }
    }
    
    @Test
    void createEngine_ok_restrictsOnlyTheEnginesItMakes() throws Exception {
        Object size = new NashornScriptEngineFactory()
                .getScriptEngine(new String[0], AstahApiScriptSandbox.class.getClassLoader())
                .eval("var list = new java.util.ArrayList(); list.add('a'); list.size()");
        
        assertEquals(1, ((Number) size).intValue());
    }
    
    private AstahApiScriptExecutor.Result run(String script) {
        return new AstahApiScriptExecutor(projectAccessor, 30).execute(script);
    }
    
    private String value(String script) {
        AstahApiScriptExecutor.Result result = run(script);
        assertTrue(result.ok(), "Script should have run: " + result.errorMessage());
        return result.value();
    }
    
    private void assertRefused(String script) {
        assertFalse(run(script).ok(), "This should not have run: " + script);
    }
    
    // The message of a run the linker refused
    private String refusal(String script) {
        AstahApiScriptExecutor.Result result = run(script);
        assertFalse(result.ok(), "This should not have run: " + script);
        assertTrue(result.errorMessage().contains(REFUSED), "Refused for another reason: " + result.errorMessage());
        return result.errorMessage();
    }
    
    private static String readExample(String name) throws Exception {
        try (InputStream in = AstahApiScriptSandboxTest.class.getResourceAsStream("/astah-api-script-example/" + name)) {
            assertNotNull(in, "The shipped example is not on the class path: " + name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
    
    // A path written into a JavaScript string literal. java.io.File takes forward slashes on Windows as well.
    private static String jsPath(Path path) {
        return path.toAbsolutePath().toString().replace('\\', '/');
    }
}

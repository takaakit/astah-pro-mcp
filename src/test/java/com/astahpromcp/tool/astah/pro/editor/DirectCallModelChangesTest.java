package com.astahpromcp.tool.astah.pro.editor;

import com.astahpromcp.tool.ToolDefinition;
import com.astahpromcp.tool.ToolProvider;
import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.ExclusiveToolProvider;
import com.astahpromcp.tool.astah.pro.SystemPropertySupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.image.ImageCaptureSupport;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.editor.BasicModelEditor;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.model.INamedElement;
import com.change_vision.jude.api.inf.model.IPackage;
import com.change_vision.jude.api.inf.model.IState;
import com.change_vision.jude.api.inf.model.IStateMachineDiagram;
import com.change_vision.jude.api.inf.presentation.INodePresentation;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class DirectCallModelChangesTest {
    
    private static final String NOTICE_START = "This call may have changed the model";
    
    private ProjectAccessor projectAccessor;
    
    @AfterEach
    void tearDown() {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    // The tool as a direct call reaches it: behind the lock wrapper
    private static ToolDefinition directlyCalled(ToolProvider tool, String toolName) {
        ToolDefinition definition = tool.createToolDefinitions().stream()
                .filter(d -> d.toolSchema().name().equals(toolName))
                .findFirst()
                .orElseThrow();
        return new ExclusiveToolProvider(() -> List.of(definition)).createToolDefinitions().get(0);
    }
    
    private static McpSchema.CallToolResult call(ToolDefinition definition, Map<String, Object> arguments) {
        return definition.toolHandler().apply(null, new McpSchema.CallToolRequest(definition.toolSchema().name(), arguments, null));
    }
    
    private static String textOf(McpSchema.CallToolResult result) {
        return ((McpSchema.TextContent) result.content().get(0)).text();
    }
    
    // The class is created and committed, and only reading it back for the response fails.
    @Test
    void createClassInParentPackage_ng_saysTheClassWasCommittedWhenItCannotBeReadBack() throws Exception {
        projectAccessor = AstahAPI.getAstahAPI().getProjectAccessor();
        projectAccessor.open("src/test/resources/modelfile/editor/BasicModelEditorToolTest.asta");
        
        BasicModelEditor realEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        BasicModelEditor editor = mock(BasicModelEditor.class, delegatesTo(realEditor));
        doAnswer(invocation -> {
            IClass created = realEditor.createClass((IPackage) invocation.getArgument(0), (String) invocation.getArgument(1));
            IClass unreadable = mock(IClass.class, delegatesTo(created));
            doThrow(new IllegalStateException("attributes unreadable")).when(unreadable).getAttributes();
            return unreadable;
        }).when(editor).createClass(any(IPackage.class), anyString());
        
        BasicModelEditorTool tool = new BasicModelEditorTool(
                editor,
                projectAccessor.getModelEditorFactory().getERModelEditor(),
                projectAccessor,
                new TransactionSupport(projectAccessor.getTransactionManager()),
                new AstahProToolSupport(projectAccessor),
                new SystemPropertySupport());
        
        McpSchema.CallToolResult result = call(directlyCalled(tool, "create_class_in_parent_pkg"), Map.of(
                "parentPackageId", projectAccessor.getProject().getId(),
                "newClassName", "NoticeProbe"));
        
        INamedElement[] classes = projectAccessor.findElements(IClass.class, "NoticeProbe");
        assertEquals(1, classes.length, "The class is committed exactly once");
        
        assertTrue(result.isError());
        String text = textOf(result);
        assertTrue(text.startsWith(NOTICE_START), text);
        assertTrue(text.contains("with ID " + classes[0].getId() + "."), "The error names the class it committed: " + text);
        assertTrue(text.contains("attributes unreadable"), "The error still says what failed: " + text);
        assertFalse(projectAccessor.getTransactionManager().isInTransaction());
    }
    
    // Astah adds no region to a state that already has two
    @Test
    void addRegion_ng_rollsBackARegionAstahDidNotAdd() throws Exception {
        projectAccessor = AstahAPI.getAstahAPI().getProjectAccessor();
        projectAccessor.open("src/test/resources/modelfile/editor/StateMachineDiagramEditorToolTest.asta");
        
        ImageCaptureSupport imageCaptureSupport = mock(ImageCaptureSupport.class);
        when(imageCaptureSupport.createThumbnailContent(anyString()))
                .thenReturn(McpSchema.ImageContent.builder("", "image/png").build());
        StateMachineDiagramEditorTool tool = new StateMachineDiagramEditorTool(
                projectAccessor,
                new TransactionSupport(projectAccessor.getTransactionManager()),
                projectAccessor.getDiagramEditorFactory().getStateMachineDiagramEditor(),
                new AstahProToolSupport(projectAccessor),
                imageCaptureSupport);
        ToolDefinition addRegion = directlyCalled(tool, "add_region");
        
        IStateMachineDiagram diagram = (IStateMachineDiagram) TestSupport.instance().getNamedElementByClassAndName(
                IStateMachineDiagram.class,
                "Statemachine Diagram0");
        INodePresentation stateNode = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel("State", "State0");
        IState state = (IState) stateNode.getModel();
        Map<String, Object> arguments = Map.of(
                "targetDiagramId", diagram.getId(),
                "parentNodePresentationId", stateNode.getID(),
                "isHorizontal", true);
        
        // Add regions until Astah stops adding one
        McpSchema.CallToolResult result = null;
        for (int i = 0; i < 5; i++) {
            result = call(addRegion, arguments);
            if (Boolean.TRUE.equals(result.isError())) {
                break;
            }
        }
        int regionCount = state.getRegionSize();
        
        assertNotNull(result);
        assertTrue(result.isError(), "A call that adds no region has to fail");
        String text = textOf(result);
        assertTrue(text.startsWith("Exception @tool=add_region: No region was added"), "A rolled-back edit changed nothing, so the error says nothing about the model: " + text);
        assertEquals(regionCount, state.getRegionSize());
        assertFalse(projectAccessor.getTransactionManager().isInTransaction(), "The refused edit is rolled back, not left open");
    }
}

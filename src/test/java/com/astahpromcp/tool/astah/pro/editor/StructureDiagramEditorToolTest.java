package com.astahpromcp.tool.astah.pro.editor;

import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewLinkPresentationDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewNestingLinkPresentationDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewNodePresentationDTO;
import com.astahpromcp.tool.astah.pro.image.ImageCaptureSupport;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.LinkPresentationDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.NodePresentationDTO;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.editor.BasicModelEditor;
import com.change_vision.jude.api.inf.editor.ClassDiagramEditor;
import com.change_vision.jude.api.inf.editor.StateMachineDiagramEditor;
import com.change_vision.jude.api.inf.editor.UseCaseModelEditor;
import com.change_vision.jude.api.inf.model.*;
import com.change_vision.jude.api.inf.presentation.INodePresentation;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class StructureDiagramEditorToolTest {
    
    private ProjectAccessor projectAccessor;
    private StructureDiagramEditorTool tool;
    private Method createNodePresentation;
    private Method createLinkPresentation;
    private Method createNestingLinkPresentation;
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        TransactionSupport transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        projectAccessor.open("src/test/resources/modelfile/editor/StructureDiagramEditorToolTest.asta");
        AstahProToolSupport astahProToolSupport = new AstahProToolSupport(projectAccessor);
        DiagramEditorSupport diagramEditorSupport = new DiagramEditorSupport(projectAccessor);
        ImageCaptureSupport imageCaptureSupport = mock(ImageCaptureSupport.class);
        when(imageCaptureSupport.createThumbnailContent(anyString()))
            .thenReturn(McpSchema.ImageContent.builder("", "image/png").build());
        
        // Tool
        tool = new StructureDiagramEditorTool(
            projectAccessor,
            transactionSupport,
            astahProToolSupport,
            diagramEditorSupport,
            imageCaptureSupport);
        
        // createNodePresentation() method
        createNodePresentation = TestSupport.getAccessibleMethod(
            StructureDiagramEditorTool.class,
            "createNodePresentation",
            NewNodePresentationDTO.class);
        
        // createLinkPresentation() method
        createLinkPresentation = TestSupport.getAccessibleMethod(
            StructureDiagramEditorTool.class,
            "createLinkPresentation",
            NewLinkPresentationDTO.class);
        
        // createNestingLinkPresentation() method
        createNestingLinkPresentation = TestSupport.getAccessibleMethod(
            StructureDiagramEditorTool.class,
            "createNestingLinkPresentation",
            NewNestingLinkPresentationDTO.class);
    }
    
    @AfterEach
    void tearDown() throws Exception {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    @Test
    void createNodePresentation_ok() throws Exception {
        // Get class diagram
        IClassDiagram classDiagram = (IClassDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IClassDiagram.class,
            "Class Diagram0");
        
        // Get class
        IClass clazz = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Foo");
        
        // Create input DTO
        NewNodePresentationDTO inputDTO = new NewNodePresentationDTO(
            classDiagram.getId(),
            clazz.getId(),
            10,
            20);
        
        // ----------------------------------------
        // Call createNodePresentation()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createNodePresentation,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createNodePresentation_ok_interfaceKeepsTheGivenLocation() throws Exception {
        // Get class diagram
        IClassDiagram classDiagram = (IClassDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IClassDiagram.class,
            "Class Diagram0");
        
        // Create interface
        BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        IClass paymentPort = new TransactionSupport(projectAccessor.getTransactionManager()).call(() -> basicModelEditor.createInterface(projectAccessor.getProject(), "PaymentPort"));
        
        // Create input DTO
        NewNodePresentationDTO inputDTO = new NewNodePresentationDTO(
            classDiagram.getId(),
            paymentPort.getId(),
            200,
            300);
        
        // ----------------------------------------
        // Call createNodePresentation()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createNodePresentation,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check that the interface is drawn as a rectangle, not as an icon, with its top-left corner at the given point
        assertEquals(200, outputDTO.drawnRectangle().x());
        assertEquals(300, outputDTO.drawnRectangle().y());
        assertTrue(outputDTO.drawnRectangle().width() > 40);
    }
    
    @Test
    void createNodePresentation_ok_actorKeepsTheGivenLocation() throws Exception {
        // Get class diagram
        IClassDiagram classDiagram = (IClassDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IClassDiagram.class,
            "Class Diagram0");
        
        // Create actor
        UseCaseModelEditor useCaseModelEditor = projectAccessor.getModelEditorFactory().getUseCaseModelEditor();
        IClass operator = new TransactionSupport(projectAccessor.getTransactionManager()).call(() -> useCaseModelEditor.createActor(projectAccessor.getProject(), "Operator"));
        
        // Create input DTO
        NewNodePresentationDTO inputDTO = new NewNodePresentationDTO(
            classDiagram.getId(),
            operator.getId(),
            200,
            300);
        
        // ----------------------------------------
        // Call createNodePresentation()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createNodePresentation,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check that the actor is drawn as a rectangle, not as an icon, with its top-left corner at the given point
        assertEquals(200, outputDTO.drawnRectangle().x());
        assertEquals(300, outputDTO.drawnRectangle().y());
        assertTrue(outputDTO.drawnRectangle().width() > 40);
    }
    
    @Test
    void createNodePresentation_ng_unsupportedDiagram() throws Exception {
        // Get class
        IClass clazz = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Foo");
        
        // Create state machine diagram
        StateMachineDiagramEditor stateMachineDiagramEditor = projectAccessor.getDiagramEditorFactory().getStateMachineDiagramEditor();
        IStateMachineDiagram stateMachineDiagram = new TransactionSupport(projectAccessor.getTransactionManager()).call(() -> stateMachineDiagramEditor.createStatemachineDiagram(projectAccessor.getProject(), "Unsupported Diagram"));
        
        int presentationCountBefore = stateMachineDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createNodePresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createNodePresentation,
                tool,
                new NewNodePresentationDTO(stateMachineDiagram.getId(), clazz.getId(), 10, 20),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target diagram 'Unsupported Diagram' (ID: " + stateMachineDiagram.getId() + ", type: StateMachineDiagram) is not supported."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, stateMachineDiagram.getPresentations().length);
    }
    
    @Test
    void createLinkPresentation_ok_1() throws Exception {
        // Get class diagram
        IClassDiagram classDiagram = (IClassDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IClassDiagram.class,
            "Class Diagram0");
        
        // Get association
        IClass classBarModel = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Bar");
        IAssociation association = classBarModel.getAttributes()[0].getAssociation();
        
        // Get source node presentation
        INodePresentation classBar = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Class",
            "Bar");
        
        // Get target node presentation
        INodePresentation classBaz = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Class",
            "Baz");
        
        // Create input DTO
        NewLinkPresentationDTO inputDTO = new NewLinkPresentationDTO(
            classDiagram.getId(),
            association.getId(),
            classBar.getID(),
            classBaz.getID());
        
        // ----------------------------------------
        // Call createLinkPresentation()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createLinkPresentation,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createLinkPresentation_ok_2() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get connector
        IConnector connector = (IConnector) TestSupport.instance().getNamedElementByClassAndName(
            IConnector.class,
            "");
        
        // Get parts
        INodePresentation part0 = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Part",
            "Part0");
        INodePresentation part1 = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Part",
            "Part1");
        
        // Create input DTO
        NewLinkPresentationDTO inputDTO = new NewLinkPresentationDTO(
            compositeStructureDiagram.getId(),
            connector.getId(),
            part0.getID(),
            part1.getID());
        
        // ----------------------------------------
        // Call createLinkPresentation()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createLinkPresentation,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(connector.getId(), outputDTO.presentation().correspondingModelElement().id());
    }
    
    @Test
    void createLinkPresentation_ng_notOnTargetDiagram() throws Exception {
        // Get class diagram
        IClassDiagram classDiagram = (IClassDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IClassDiagram.class,
            "Class Diagram0");
        
        // Get association
        IClass classBarModel = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Bar");
        IAssociation association = classBarModel.getAttributes()[0].getAssociation();
        
        // Get source node presentation
        INodePresentation classBar = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Class",
            "Bar");
        
        // Get target node presentation
        INodePresentation classBaz = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Class",
            "Baz");
        
        // Create another class diagram
        ClassDiagramEditor classDiagramEditor = projectAccessor.getDiagramEditorFactory().getClassDiagramEditor();
        IClassDiagram anotherClassDiagram = new TransactionSupport(projectAccessor.getTransactionManager()).call(() -> classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "Another Class Diagram"));
        
        int presentationCountBefore = classDiagram.getPresentations().length;
        int anotherPresentationCountBefore = anotherClassDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createLinkPresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createLinkPresentation,
                tool,
                new NewLinkPresentationDTO(anotherClassDiagram.getId(), association.getId(), classBar.getID(), classBaz.getID()),
                LinkPresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The source node presentation (ID: " + classBar.getID() + ") is on the diagram 'Class Diagram0' (ID: " + classDiagram.getId() + "), not on the target diagram 'Another Class Diagram' (ID: " + anotherClassDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on either diagram
        assertEquals(presentationCountBefore, classDiagram.getPresentations().length);
        assertEquals(anotherPresentationCountBefore, anotherClassDiagram.getPresentations().length);
    }
    
    @Test
    void createLinkPresentation_ng_unsupportedDiagram() throws Exception {
        // Get association
        IClass classBarModel = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Bar");
        IAssociation association = classBarModel.getAttributes()[0].getAssociation();
        
        // Create state machine diagram with two states
        TransactionSupport transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        StateMachineDiagramEditor stateMachineDiagramEditor = projectAccessor.getDiagramEditorFactory().getStateMachineDiagramEditor();
        IStateMachineDiagram stateMachineDiagram = transactionSupport.call(() -> stateMachineDiagramEditor.createStatemachineDiagram(projectAccessor.getProject(), "Unsupported Diagram"));
        stateMachineDiagramEditor.setDiagram(stateMachineDiagram);
        INodePresentation state0 = transactionSupport.call(() -> stateMachineDiagramEditor.createState("State0", null, new Point2D.Double(0, 0)));
        INodePresentation state1 = transactionSupport.call(() -> stateMachineDiagramEditor.createState("State1", null, new Point2D.Double(300, 0)));
        
        int presentationCountBefore = stateMachineDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createLinkPresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createLinkPresentation,
                tool,
                new NewLinkPresentationDTO(stateMachineDiagram.getId(), association.getId(), state0.getID(), state1.getID()),
                LinkPresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target diagram 'Unsupported Diagram' (ID: " + stateMachineDiagram.getId() + ", type: StateMachineDiagram) is not supported."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, stateMachineDiagram.getPresentations().length);
    }
    
    @Test
    void createNestingLinkPresentation_ok() throws Exception {
        // Get class diagram
        IClassDiagram classDiagram = (IClassDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IClassDiagram.class,
            "Class Diagram0");
        
        // Get class
        IClass classBarModel = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Bar");
        INodePresentation classBar = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Class",
            "Bar");
        
        // Create nested class
        BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        IClass nestedClass = new TransactionSupport(projectAccessor.getTransactionManager()).call(() -> basicModelEditor.createClass(classBarModel, "Nested"));
        
        // Draw nested class
        NodePresentationDTO nestedClassDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createNodePresentation,
            tool,
            new NewNodePresentationDTO(classDiagram.getId(), nestedClass.getId(), 400, 400),
            NodePresentationDTO.class);
        
        // Create input DTO
        NewNestingLinkPresentationDTO inputDTO = new NewNestingLinkPresentationDTO(
            classDiagram.getId(),
            classBar.getID(),
            nestedClassDTO.presentation().id());
        
        // ----------------------------------------
        // Call createNestingLinkPresentation()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createNestingLinkPresentation,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(classDiagram.getId(), outputDTO.presentation().renderedInDiagram().id());
    }
    
    @Test
    void createNestingLinkPresentation_ng_notOnTargetDiagram() throws Exception {
        // Get class diagram
        IClassDiagram classDiagram = (IClassDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IClassDiagram.class,
            "Class Diagram0");
        
        // Get class
        IClass classBarModel = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Bar");
        INodePresentation classBar = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Class",
            "Bar");
        
        // Create nested class
        BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        IClass nestedClass = new TransactionSupport(projectAccessor.getTransactionManager()).call(() -> basicModelEditor.createClass(classBarModel, "Nested"));
        
        // Draw nested class
        NodePresentationDTO nestedClassDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createNodePresentation,
            tool,
            new NewNodePresentationDTO(classDiagram.getId(), nestedClass.getId(), 400, 400),
            NodePresentationDTO.class);
        
        // Create another class diagram
        ClassDiagramEditor classDiagramEditor = projectAccessor.getDiagramEditorFactory().getClassDiagramEditor();
        IClassDiagram anotherClassDiagram = new TransactionSupport(projectAccessor.getTransactionManager()).call(() -> classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "Another Class Diagram"));
        
        int presentationCountBefore = classDiagram.getPresentations().length;
        int anotherPresentationCountBefore = anotherClassDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createNestingLinkPresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createNestingLinkPresentation,
                tool,
                new NewNestingLinkPresentationDTO(anotherClassDiagram.getId(), classBar.getID(), nestedClassDTO.presentation().id()),
                LinkPresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The parent node presentation (ID: " + classBar.getID() + ") is on the diagram 'Class Diagram0' (ID: " + classDiagram.getId() + "), not on the target diagram 'Another Class Diagram' (ID: " + anotherClassDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on either diagram
        assertEquals(presentationCountBefore, classDiagram.getPresentations().length);
        assertEquals(anotherPresentationCountBefore, anotherClassDiagram.getPresentations().length);
    }
    
    @Test
    void createNestingLinkPresentation_ng_unsupportedDiagram() throws Exception {
        // Create state machine diagram with two states
        TransactionSupport transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        StateMachineDiagramEditor stateMachineDiagramEditor = projectAccessor.getDiagramEditorFactory().getStateMachineDiagramEditor();
        IStateMachineDiagram stateMachineDiagram = transactionSupport.call(() -> stateMachineDiagramEditor.createStatemachineDiagram(projectAccessor.getProject(), "Unsupported Diagram"));
        stateMachineDiagramEditor.setDiagram(stateMachineDiagram);
        INodePresentation state0 = transactionSupport.call(() -> stateMachineDiagramEditor.createState("State0", null, new Point2D.Double(0, 0)));
        INodePresentation state1 = transactionSupport.call(() -> stateMachineDiagramEditor.createState("State1", null, new Point2D.Double(300, 0)));
        
        int presentationCountBefore = stateMachineDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createNestingLinkPresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createNestingLinkPresentation,
                tool,
                new NewNestingLinkPresentationDTO(stateMachineDiagram.getId(), state0.getID(), state1.getID()),
                LinkPresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target diagram 'Unsupported Diagram' (ID: " + stateMachineDiagram.getId() + ", type: StateMachineDiagram) is not supported."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, stateMachineDiagram.getPresentations().length);
    }
}

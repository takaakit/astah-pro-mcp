package com.astahpromcp.tool.astah.pro.editor;

import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.editor.inputdto.*;
import com.astahpromcp.tool.astah.pro.image.ImageCaptureSupport;
import com.astahpromcp.tool.astah.pro.model.outputdto.DiagramDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.NodePresentationDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.PresentationDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.PresentationListDTO;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.editor.CompositeStructureDiagramEditor;
import com.change_vision.jude.api.inf.model.*;
import com.change_vision.jude.api.inf.presentation.INodePresentation;
import com.change_vision.jude.api.inf.presentation.IPresentation;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class CompositeStructureDiagramEditorToolTest {
    
    private ProjectAccessor projectAccessor;
    private CompositeStructureDiagramEditorTool tool;
    private Method createCompositeStructureDiagram;
    private Method createStructuredClassPresentation;
    private Method createPartPresentation;
    private Method createPortPresentation;
    private Method createProvidedInterfacePresentation;
    private Method createRequiredInterfacePresentation;
    private Method showInterfacePresentationsOfPort;
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        TransactionSupport transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        CompositeStructureDiagramEditor compositeStructureDiagramEditor = projectAccessor.getDiagramEditorFactory().getCompositeStructureDiagramEditor();
        projectAccessor.open("src/test/resources/modelfile/editor/CompositeStructureDiagramEditorToolTest.asta");
        AstahProToolSupport astahProToolSupport = new AstahProToolSupport(projectAccessor);
        ImageCaptureSupport imageCaptureSupport = mock(ImageCaptureSupport.class);
        when(imageCaptureSupport.createThumbnailContent(anyString()))
            .thenReturn(McpSchema.ImageContent.builder("", "image/png").build());
        
        // Tool
        tool = new CompositeStructureDiagramEditorTool(
            projectAccessor,
            transactionSupport,
            compositeStructureDiagramEditor,
            astahProToolSupport,
            imageCaptureSupport);
        
        // createCompositeStructureDiagram() method
        createCompositeStructureDiagram = TestSupport.getAccessibleMethod(
            CompositeStructureDiagramEditorTool.class,
            "createCompositeStructureDiagram",
            NewDiagramInPackageDTO.class);
        
        // createStructuredClassPresentation() method
        createStructuredClassPresentation = TestSupport.getAccessibleMethod(
            CompositeStructureDiagramEditorTool.class,
            "createStructuredClassPresentation",
            NewStructuredClassPresentationDTO.class);
        
        // createPartPresentation() method
        createPartPresentation = TestSupport.getAccessibleMethod(
            CompositeStructureDiagramEditorTool.class,
            "createPartPresentation",
            NewPartPresentationDTO.class);
        
        // createPortPresentation() method
        createPortPresentation = TestSupport.getAccessibleMethod(
            CompositeStructureDiagramEditorTool.class,
            "createPortPresentation",
            NewPortPresentationDTO.class);
        
        // createProvidedInterfacePresentation() method
        createProvidedInterfacePresentation = TestSupport.getAccessibleMethod(
            CompositeStructureDiagramEditorTool.class,
            "createProvidedInterfacePresentation",
            NewProvidedInterfacePresentationDTO.class);
        
        // createRequiredInterfacePresentation() method
        createRequiredInterfacePresentation = TestSupport.getAccessibleMethod(
            CompositeStructureDiagramEditorTool.class,
            "createRequiredInterfacePresentation",
            NewRequiredInterfacePresentationDTO.class);
        
        // showInterfacePresentationsOfPort() method
        showInterfacePresentationsOfPort = TestSupport.getAccessibleMethod(
            CompositeStructureDiagramEditorTool.class,
            "showInterfacePresentationsOfPort",
            ShowInterfacePresentationsOfPortDTO.class);
    }
    
    @AfterEach
    void tearDown() throws Exception {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    @Test
    void createCompositeStructureDiagram_ok() throws Exception {
        // Get root package
        IPackage rootPackage = projectAccessor.getProject();
        
        // Check that the diagram does not exist
        assertEquals(0, TestSupport.instance().countNamedElementsByClassAndName(
            ICompositeStructureDiagram.class,
            "TestCompositeStructureDiagram"));
        
        // Create input DTO
        NewDiagramInPackageDTO inputDTO = new NewDiagramInPackageDTO(
            rootPackage.getId(),
            "TestCompositeStructureDiagram");
        
        // ----------------------------------------
        // Call createCompositeStructureDiagram()
        // ----------------------------------------
        DiagramDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            createCompositeStructureDiagram,
            tool,
            inputDTO,
            DiagramDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals("TestCompositeStructureDiagram", outputDTO.namedElement().name());
        
        // Check that the diagram exists
        assertNotNull(TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "TestCompositeStructureDiagram"));
    }
    
    @Test
    void createStructuredClassPresentation_ok() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get class
        IClass clazz = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class1");
        
        // Create input DTO
        NewStructuredClassPresentationDTO inputDTO = new NewStructuredClassPresentationDTO(
            compositeStructureDiagram.getId(),
            clazz.getId(),
            800,
            600);
        
        // ----------------------------------------
        // Call createStructuredClassPresentation()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createStructuredClassPresentation,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertTrue(PresentationDTO.Type.STRUCTURED_CLASS.matches(outputDTO.presentation().type()));
        assertEquals(clazz.getId(), outputDTO.presentation().correspondingModelElement().id());
    }
    
    @Test
    void createPartPresentation_ok() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get elements
        IClass ownerClass = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class0");
        IClass typeClass = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class1");
        IAttribute attribute = new TransactionSupport(projectAccessor.getTransactionManager()).call(() ->
            projectAccessor.getModelEditorFactory().getBasicModelEditor().createAttribute(ownerClass, "Part4", typeClass));
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class0");
        
        // Create input DTO. The point is an absolute coordinate on the diagram, inside the parent.
        NewPartPresentationDTO inputDTO = new NewPartPresentationDTO(
            compositeStructureDiagram.getId(),
            attribute.getId(),
            structuredClass.getID(),
            200,
            130);
        
        // ----------------------------------------
        // Call createPartPresentation()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createPartPresentation,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertTrue(PresentationDTO.Type.PART.matches(outputDTO.presentation().type()));
        assertEquals(attribute.getId(), outputDTO.presentation().correspondingModelElement().id());
        assertEquals(compositeStructureDiagram.getId(), outputDTO.presentation().renderedInDiagram().id());
    }
    
    @Test
    void createPartPresentation_ng_1() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class3");
        IPort port = portOwner.getPorts()[0];
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class0");
        
        // Create input DTO
        NewPartPresentationDTO inputDTO = new NewPartPresentationDTO(
            compositeStructureDiagram.getId(),
            port.getId(),
            structuredClass.getID(),
            200,
            130);
        
        // ----------------------------------------
        // Call createPartPresentation()
        // ----------------------------------------
        assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPartPresentation,
                tool,
                inputDTO,
                NodePresentationDTO.class);
        });
    }
    
    @Test
    void createPartPresentation_ng_2() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "Part0");
        
        // Get part
        INodePresentation part = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Part",
            "Part0");
        
        // Create input DTO
        NewPartPresentationDTO inputDTO = new NewPartPresentationDTO(
            compositeStructureDiagram.getId(),
            attribute.getId(),
            part.getID(),
            80,
            235);
        
        // ----------------------------------------
        // Call createPartPresentation()
        // ----------------------------------------
        assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPartPresentation,
                tool,
                inputDTO,
                NodePresentationDTO.class);
        });
    }
    
    @Test
    void createPartPresentation_ng_3() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "Part0");
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class3");
        
        // Create input DTO
        NewPartPresentationDTO inputDTO = new NewPartPresentationDTO(
            compositeStructureDiagram.getId(),
            attribute.getId(),
            structuredClass.getID(),
            570,
            330);
        
        // ----------------------------------------
        // Call createPartPresentation()
        // ----------------------------------------
        assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPartPresentation,
                tool,
                inputDTO,
                NodePresentationDTO.class);
        });
    }
    
    @Test
    void createPartPresentation_ng_4() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "Part0");
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class0");
        
        // Create input DTO
        NewPartPresentationDTO inputDTO = new NewPartPresentationDTO(
            compositeStructureDiagram.getId(),
            attribute.getId(),
            structuredClass.getID(),
            200,
            130);
        
        // ----------------------------------------
        // Call createPartPresentation() for an attribute whose part presentation is already drawn inside the same parent
        // ----------------------------------------
        assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPartPresentation,
                tool,
                inputDTO,
                NodePresentationDTO.class);
        });
        
        // Check that only one part presentation of the attribute is drawn inside the parent
        int partCount = 0;
        for (IPresentation presentation : attribute.getPresentations()) {
            if (presentation instanceof INodePresentation nodePresentation && structuredClass.equals(nodePresentation.getParent())) {
                partCount++;
            }
        }
        assertEquals(1, partCount);
    }
    
    @Test
    void createPartPresentation_ng_notOnTargetDiagram() throws Exception {
        // Get elements
        IClass ownerClass = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class0");
        IClass typeClass = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class1");
        IAttribute attribute = new TransactionSupport(projectAccessor.getTransactionManager()).call(() ->
            projectAccessor.getModelEditorFactory().getBasicModelEditor().createAttribute(ownerClass, "Part4", typeClass));
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class0");
        ICompositeStructureDiagram structuredClassDiagram = (ICompositeStructureDiagram) structuredClass.getDiagram();
        
        // Create another composite structure diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createCompositeStructureDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Composite Structure Diagram"),
            DiagramDTO.class);
        ICompositeStructureDiagram anotherCompositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Another Composite Structure Diagram");
        
        int structuredClassDiagramPresentationCountBefore = structuredClassDiagram.getPresentations().length;
        int anotherDiagramPresentationCountBefore = anotherCompositeStructureDiagram.getPresentations().length;
        int partPresentationCountBefore = attribute.getPresentations().length;
        
        // ----------------------------------------
        // Call createPartPresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPartPresentation,
                tool,
                new NewPartPresentationDTO(anotherCompositeStructureDiagram.getId(), attribute.getId(), structuredClass.getID(), 200, 130),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The parent node presentation (ID: " + structuredClass.getID() + ") is on the diagram 'Composite Structure Diagram0' (ID: " + structuredClassDiagram.getId() + "), not on the target diagram 'Another Composite Structure Diagram' (ID: " + anotherCompositeStructureDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on either diagram and no part presentation was created
        assertEquals(structuredClassDiagramPresentationCountBefore, structuredClassDiagram.getPresentations().length);
        assertEquals(anotherDiagramPresentationCountBefore, anotherCompositeStructureDiagram.getPresentations().length);
        assertEquals(partPresentationCountBefore, attribute.getPresentations().length);
    }
    
    @Test
    void createPortPresentation_ok() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class3");
        IPort port = portOwner.getPorts()[0];
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class3");
        
        // Create input DTO
        NewPortPresentationDTO inputDTO = new NewPortPresentationDTO(
            compositeStructureDiagram.getId(),
            structuredClass.getID(),
            port.getId(),
            694,
            348);
        
        // ----------------------------------------
        // Call createPortPresentation()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createPortPresentation,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertTrue(PresentationDTO.Type.PORT.matches(outputDTO.presentation().type()));
        assertEquals(port.getId(), outputDTO.presentation().correspondingModelElement().id());
    }
    
    @Test
    void createPortPresentation_ng_notStructuredClassOrPart() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class3");
        IPort port = portOwner.getPorts()[0];
        
        // Get port presentation
        INodePresentation portPresentation = (INodePresentation) port.getPresentations()[0];
        
        int presentationCountBefore = compositeStructureDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createPortPresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPortPresentation,
                tool,
                new NewPortPresentationDTO(compositeStructureDiagram.getId(), portPresentation.getID(), port.getId(), 694, 348),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target node presentation (ID: " + portPresentation.getID() + ") must be one of the following node presentation types: StructuredClass, or Part (actual type: Port)."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, compositeStructureDiagram.getPresentations().length);
    }
    
    @Test
    void createPortPresentation_ng_notOnTargetDiagram() throws Exception {
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class3");
        IPort port = portOwner.getPorts()[0];
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class3");
        ICompositeStructureDiagram structuredClassDiagram = (ICompositeStructureDiagram) structuredClass.getDiagram();
        
        // Create another composite structure diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createCompositeStructureDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Composite Structure Diagram"),
            DiagramDTO.class);
        ICompositeStructureDiagram anotherCompositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Another Composite Structure Diagram");
        
        int structuredClassDiagramPresentationCountBefore = structuredClassDiagram.getPresentations().length;
        int anotherDiagramPresentationCountBefore = anotherCompositeStructureDiagram.getPresentations().length;
        int portPresentationCountBefore = port.getPresentations().length;
        
        // ----------------------------------------
        // Call createPortPresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPortPresentation,
                tool,
                new NewPortPresentationDTO(anotherCompositeStructureDiagram.getId(), structuredClass.getID(), port.getId(), 694, 348),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target node presentation (ID: " + structuredClass.getID() + ") is on the diagram 'Composite Structure Diagram0' (ID: " + structuredClassDiagram.getId() + "), not on the target diagram 'Another Composite Structure Diagram' (ID: " + anotherCompositeStructureDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on either diagram and no port presentation was created
        assertEquals(structuredClassDiagramPresentationCountBefore, structuredClassDiagram.getPresentations().length);
        assertEquals(anotherDiagramPresentationCountBefore, anotherCompositeStructureDiagram.getPresentations().length);
        assertEquals(portPresentationCountBefore, port.getPresentations().length);
    }
    
    @Test
    void createPortPresentation_ng_notPortOfStructuredClass() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class4");
        IPort port = portOwner.getPorts()[0];
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class3");
        
        // Get class
        IClass clazz = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class3");
        
        int presentationCountBefore = compositeStructureDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createPortPresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPortPresentation,
                tool,
                new NewPortPresentationDTO(compositeStructureDiagram.getId(), structuredClass.getID(), port.getId(), 694, 348),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The port '' (ID: " + port.getId() + ") is owned by 'Class4' (ID: " + portOwner.getId() + "), which is neither the class 'Class3' (ID: " + clazz.getId() + ") of the target structured class (ID: " + structuredClass.getID() + ") nor one of its superclasses."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, compositeStructureDiagram.getPresentations().length);
    }
    
    @Test
    void createPortPresentation_ng_notPortOfPart() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class4");
        IPort port = portOwner.getPorts()[0];
        
        // Get part
        INodePresentation part = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Part",
            "Part2");
        
        // Get class
        IClass typeClass = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class3");
        
        int presentationCountBefore = compositeStructureDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createPortPresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPortPresentation,
                tool,
                new NewPortPresentationDTO(compositeStructureDiagram.getId(), part.getID(), port.getId(), 200, 130),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The port '' (ID: " + port.getId() + ") is owned by 'Class4' (ID: " + portOwner.getId() + "), which is neither the type 'Class3' (ID: " + typeClass.getId() + ") of the target part 'Part2' (ID: " + part.getID() + ") nor one of its superclasses."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, compositeStructureDiagram.getPresentations().length);
    }
    
    @Test
    void createPortPresentation_ok_part() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get class
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class1");
        
        // Create port
        IPort port = new TransactionSupport(projectAccessor.getTransactionManager()).call(() ->
            projectAccessor.getModelEditorFactory().getBasicModelEditor().createPort(portOwner, "Port0"));
        
        // Get part
        INodePresentation part = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Part",
            "Part0");
        
        // Create input DTO
        NewPortPresentationDTO inputDTO = new NewPortPresentationDTO(
            compositeStructureDiagram.getId(),
            part.getID(),
            port.getId(),
            200,
            130);
        
        // ----------------------------------------
        // Call createPortPresentation()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createPortPresentation,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertTrue(PresentationDTO.Type.PORT.matches(outputDTO.presentation().type()));
        assertEquals(port.getId(), outputDTO.presentation().correspondingModelElement().id());
    }
    
    @Test
    void createPortPresentation_ok_inheritedPort() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class4");
        IPort port = portOwner.getPorts()[0];
        
        // Get class
        IClass subClass = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class3");
        
        // Create generalization
        new TransactionSupport(projectAccessor.getTransactionManager()).call(() ->
            projectAccessor.getModelEditorFactory().getBasicModelEditor().createGeneralization(subClass, portOwner, ""));
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class3");
        
        // Create input DTO
        NewPortPresentationDTO inputDTO = new NewPortPresentationDTO(
            compositeStructureDiagram.getId(),
            structuredClass.getID(),
            port.getId(),
            694,
            348);
        
        // ----------------------------------------
        // Call createPortPresentation()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createPortPresentation,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertTrue(PresentationDTO.Type.PORT.matches(outputDTO.presentation().type()));
        assertEquals(port.getId(), outputDTO.presentation().correspondingModelElement().id());
    }
    
    @Test
    void createProvidedInterfacePresentation_ok() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class4");
        IPort port = portOwner.getPorts()[0];
        INodePresentation portPresentation = (INodePresentation) port.getPresentations()[0];
        
        // Get interface
        IClass targetInterface = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Interface0");
        
        // Create input DTO
        NewProvidedInterfacePresentationDTO inputDTO = new NewProvidedInterfacePresentationDTO(
            compositeStructureDiagram.getId(),
            portPresentation.getID(),
            targetInterface.getId(),
            300,
            430);
        
        // ----------------------------------------
        // Call createProvidedInterfacePresentation()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createProvidedInterfacePresentation,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(targetInterface.getId(), outputDTO.presentation().correspondingModelElement().id());
        
        // Check that the interface became a provided interface of the port
        assertEquals(1, port.getClientRealizations().length);
        assertEquals(targetInterface.getId(), port.getClientRealizations()[0].getSupplier().getId());
    }
    
    @Test
    void createProvidedInterfacePresentation_ng_notPortOrPart() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class0");
        
        // Get interface
        IClass targetInterface = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Interface0");
        
        int presentationCountBefore = compositeStructureDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createProvidedInterfacePresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createProvidedInterfacePresentation,
                tool,
                new NewProvidedInterfacePresentationDTO(compositeStructureDiagram.getId(), structuredClass.getID(), targetInterface.getId(), 300, 430),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("Target node for provided interface presentation must be one of the following node presentation types: Port, or Part (actual type: StructuredClass)."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, compositeStructureDiagram.getPresentations().length);
    }
    
    @Test
    void createProvidedInterfacePresentation_ng_notOnTargetDiagram() throws Exception {
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class4");
        IPort port = portOwner.getPorts()[0];
        INodePresentation portPresentation = (INodePresentation) port.getPresentations()[0];
        ICompositeStructureDiagram portDiagram = (ICompositeStructureDiagram) portPresentation.getDiagram();
        
        // Get interface
        IClass targetInterface = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Interface0");
        
        // Create another composite structure diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createCompositeStructureDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Composite Structure Diagram"),
            DiagramDTO.class);
        ICompositeStructureDiagram anotherCompositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Another Composite Structure Diagram");
        
        int portDiagramPresentationCountBefore = portDiagram.getPresentations().length;
        int anotherDiagramPresentationCountBefore = anotherCompositeStructureDiagram.getPresentations().length;
        int realizationCountBefore = port.getClientRealizations().length;
        
        // ----------------------------------------
        // Call createProvidedInterfacePresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createProvidedInterfacePresentation,
                tool,
                new NewProvidedInterfacePresentationDTO(anotherCompositeStructureDiagram.getId(), portPresentation.getID(), targetInterface.getId(), 300, 430),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target node presentation (ID: " + portPresentation.getID() + ") is on the diagram 'Composite Structure Diagram0' (ID: " + portDiagram.getId() + "), not on the target diagram 'Another Composite Structure Diagram' (ID: " + anotherCompositeStructureDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on either diagram and no realization was created
        assertEquals(portDiagramPresentationCountBefore, portDiagram.getPresentations().length);
        assertEquals(anotherDiagramPresentationCountBefore, anotherCompositeStructureDiagram.getPresentations().length);
        assertEquals(realizationCountBefore, port.getClientRealizations().length);
    }
    
    @Test
    void createProvidedInterfacePresentation_ng_notInterface() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class4");
        IPort port = portOwner.getPorts()[0];
        INodePresentation portPresentation = (INodePresentation) port.getPresentations()[0];
        
        // Get an ordinary class
        IClass ordinaryClass = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class0");
        assertFalse(ordinaryClass.hasStereotype("interface"));
        
        int presentationCountBefore = compositeStructureDiagram.getPresentations().length;
        int realizationCountBefore = port.getClientRealizations().length;
        
        // ----------------------------------------
        // Call createProvidedInterfacePresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createProvidedInterfacePresentation,
                tool,
                new NewProvidedInterfacePresentationDTO(compositeStructureDiagram.getId(), portPresentation.getID(), ordinaryClass.getId(), 300, 430),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("Failed to get interface (ID: " + ordinaryClass.getId() + ") because 'Class0' is a class without the 'interface' stereotype."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on the diagram and no realization was created
        assertEquals(presentationCountBefore, compositeStructureDiagram.getPresentations().length);
        assertEquals(realizationCountBefore, port.getClientRealizations().length);
    }
    
    @Test
    void createRequiredInterfacePresentation_ok() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class3");
        IPort port = portOwner.getPorts()[0];
        INodePresentation portPresentation = (INodePresentation) port.getPresentations()[0];
        
        // Get interface
        IClass targetInterface = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Interface1");
        
        // Create input DTO
        NewRequiredInterfacePresentationDTO inputDTO = new NewRequiredInterfacePresentationDTO(
            compositeStructureDiagram.getId(),
            portPresentation.getID(),
            targetInterface.getId(),
            200,
            430);
        
        // ----------------------------------------
        // Call createRequiredInterfacePresentation()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createRequiredInterfacePresentation,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(targetInterface.getId(), outputDTO.presentation().correspondingModelElement().id());
        
        // Check that the interface became a required interface of the port
        assertEquals(1, port.getClientUsages().length);
        assertEquals(targetInterface.getId(), port.getClientUsages()[0].getSupplier().getId());
    }
    
    @Test
    void createRequiredInterfacePresentation_ng_notPortOrPart() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class0");
        
        // Get interface
        IClass targetInterface = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Interface1");
        
        int presentationCountBefore = compositeStructureDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createRequiredInterfacePresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createRequiredInterfacePresentation,
                tool,
                new NewRequiredInterfacePresentationDTO(compositeStructureDiagram.getId(), structuredClass.getID(), targetInterface.getId(), 200, 430),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("Target node for required interface presentation must be one of the following node presentation types: Port, or Part (actual type: StructuredClass)."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, compositeStructureDiagram.getPresentations().length);
    }
    
    @Test
    void createRequiredInterfacePresentation_ng_notOnTargetDiagram() throws Exception {
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class3");
        IPort port = portOwner.getPorts()[0];
        INodePresentation portPresentation = (INodePresentation) port.getPresentations()[0];
        ICompositeStructureDiagram portDiagram = (ICompositeStructureDiagram) portPresentation.getDiagram();
        
        // Get interface
        IClass targetInterface = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Interface1");
        
        // Create another composite structure diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createCompositeStructureDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Composite Structure Diagram"),
            DiagramDTO.class);
        ICompositeStructureDiagram anotherCompositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Another Composite Structure Diagram");
        
        int portDiagramPresentationCountBefore = portDiagram.getPresentations().length;
        int anotherDiagramPresentationCountBefore = anotherCompositeStructureDiagram.getPresentations().length;
        int usageCountBefore = port.getClientUsages().length;
        
        // ----------------------------------------
        // Call createRequiredInterfacePresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createRequiredInterfacePresentation,
                tool,
                new NewRequiredInterfacePresentationDTO(anotherCompositeStructureDiagram.getId(), portPresentation.getID(), targetInterface.getId(), 200, 430),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target node presentation (ID: " + portPresentation.getID() + ") is on the diagram 'Composite Structure Diagram0' (ID: " + portDiagram.getId() + "), not on the target diagram 'Another Composite Structure Diagram' (ID: " + anotherCompositeStructureDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on either diagram and no usage was created
        assertEquals(portDiagramPresentationCountBefore, portDiagram.getPresentations().length);
        assertEquals(anotherDiagramPresentationCountBefore, anotherCompositeStructureDiagram.getPresentations().length);
        assertEquals(usageCountBefore, port.getClientUsages().length);
    }
    
    @Test
    void createRequiredInterfacePresentation_ng_notInterface() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class3");
        IPort port = portOwner.getPorts()[0];
        INodePresentation portPresentation = (INodePresentation) port.getPresentations()[0];
        
        // Get class
        IClass ordinaryClass = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class0");
        assertFalse(ordinaryClass.hasStereotype("interface"));
        
        int presentationCountBefore = compositeStructureDiagram.getPresentations().length;
        int usageCountBefore = port.getClientUsages().length;
        
        // ----------------------------------------
        // Call createRequiredInterfacePresentation()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createRequiredInterfacePresentation,
                tool,
                new NewRequiredInterfacePresentationDTO(compositeStructureDiagram.getId(), portPresentation.getID(), ordinaryClass.getId(), 200, 430),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("Failed to get interface (ID: " + ordinaryClass.getId() + ") because 'Class0' is a class without the 'interface' stereotype."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on the diagram and no usage was created
        assertEquals(presentationCountBefore, compositeStructureDiagram.getPresentations().length);
        assertEquals(usageCountBefore, port.getClientUsages().length);
    }
    
    @Test
    void showInterfacePresentationsOfPort_ok() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class3");
        IPort port = portOwner.getPorts()[0];
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class3");
        
        // Draw port
        NodePresentationDTO portPresentation = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createPortPresentation,
            tool,
            new NewPortPresentationDTO(
                compositeStructureDiagram.getId(),
                structuredClass.getID(),
                port.getId(),
                694,
                348),
            NodePresentationDTO.class);
        
        // Create input DTO
        ShowInterfacePresentationsOfPortDTO inputDTO = new ShowInterfacePresentationsOfPortDTO(
            compositeStructureDiagram.getId(),
            portPresentation.presentation().id(),
            740,
            400);
        
        // ----------------------------------------
        // Call showInterfacePresentationsOfPort()
        // ----------------------------------------
        PresentationListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            showInterfacePresentationsOfPort,
            tool,
            inputDTO,
            PresentationListDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(2, outputDTO.value().size());
    }
    
    @Test
    void showInterfacePresentationsOfPort_ng() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class0");
        
        // Create input DTO
        ShowInterfacePresentationsOfPortDTO inputDTO = new ShowInterfacePresentationsOfPortDTO(
            compositeStructureDiagram.getId(),
            structuredClass.getID(),
            200,
            450);
        
        // ----------------------------------------
        // Call showInterfacePresentationsOfPort()
        // ----------------------------------------
        assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                showInterfacePresentationsOfPort,
                tool,
                inputDTO,
                PresentationListDTO.class);
        });
    }
    
    @Test
    void showInterfacePresentationsOfPort_ng_notOnTargetDiagram() throws Exception {
        // Get composite structure diagram
        ICompositeStructureDiagram compositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Composite Structure Diagram0");
        
        // Get port
        IClass portOwner = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Class3");
        IPort port = portOwner.getPorts()[0];
        
        // Get structured class
        INodePresentation structuredClass = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "StructuredClass",
            "Class3");
        
        // Draw port
        NodePresentationDTO portPresentation = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createPortPresentation,
            tool,
            new NewPortPresentationDTO(
                compositeStructureDiagram.getId(),
                structuredClass.getID(),
                port.getId(),
                694,
                348),
            NodePresentationDTO.class);
        
        // Create another composite structure diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createCompositeStructureDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Composite Structure Diagram"),
            DiagramDTO.class);
        ICompositeStructureDiagram anotherCompositeStructureDiagram = (ICompositeStructureDiagram) TestSupport.instance().getNamedElementByClassAndName(
            ICompositeStructureDiagram.class,
            "Another Composite Structure Diagram");
        
        int presentationCountBefore = compositeStructureDiagram.getPresentations().length;
        int anotherDiagramPresentationCountBefore = anotherCompositeStructureDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call showInterfacePresentationsOfPort()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                showInterfacePresentationsOfPort,
                tool,
                new ShowInterfacePresentationsOfPortDTO(anotherCompositeStructureDiagram.getId(), portPresentation.presentation().id(), 740, 400),
                PresentationListDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target port presentation (ID: " + portPresentation.presentation().id() + ") is on the diagram 'Composite Structure Diagram0' (ID: " + compositeStructureDiagram.getId() + "), not on the target diagram 'Another Composite Structure Diagram' (ID: " + anotherCompositeStructureDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on either diagram
        assertEquals(presentationCountBefore, compositeStructureDiagram.getPresentations().length);
        assertEquals(anotherDiagramPresentationCountBefore, anotherCompositeStructureDiagram.getPresentations().length);
    }
}

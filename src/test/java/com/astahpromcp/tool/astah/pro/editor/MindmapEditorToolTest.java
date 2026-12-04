package com.astahpromcp.tool.astah.pro.editor;

import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.editor.inputdto.*;
import com.astahpromcp.tool.astah.pro.image.ImageCaptureSupport;
import com.astahpromcp.tool.astah.pro.model.outputdto.DiagramDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.LinkPresentationDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.NodePresentationDTO;
import com.astahpromcp.tool.common.ImageConvertSupport;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.editor.MindmapEditor;
import com.change_vision.jude.api.inf.model.IMindMapDiagram;
import com.change_vision.jude.api.inf.model.IPackage;
import com.change_vision.jude.api.inf.presentation.INodePresentation;
import com.change_vision.jude.api.inf.presentation.IPresentation;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.net.URL;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class MindmapEditorToolTest {
    
    private ProjectAccessor projectAccessor;
    private MindmapEditorTool tool;
    private Method createMindmapDiagram;
    private Method changeToFloatingTopic;
    private Method createFloatingTopic;
    private Method createTopic;
    private Method createTopicLink;
    private Method changeParentOfTopic;
    private Method moveTopicWithinSiblingOrder;
    private Method insertSvgImageIntoTopic;
    private Method insertPngOrJpgImageIntoTopic;
    private Method deleteChildTopics;
    private Method deleteImageFromTopic;
    private Method setBoundaryOfTopic;
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        TransactionSupport transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        projectAccessor.open("src/test/resources/modelfile/editor/MindmapEditorToolTest.asta");
        AstahProToolSupport astahProToolSupport = new AstahProToolSupport(projectAccessor);
        MindmapEditor mindmapEditor = projectAccessor.getDiagramEditorFactory().getMindmapEditor();
        ImageConvertSupport imageConvertSupport = new ImageConvertSupport();
        ImageCaptureSupport imageCaptureSupport = mock(ImageCaptureSupport.class);
        when(imageCaptureSupport.createThumbnailContent(anyString()))
            .thenReturn(McpSchema.ImageContent.builder("", "image/png").build());
        
        // Tool
        tool = new MindmapEditorTool(
            projectAccessor,
            transactionSupport,
            mindmapEditor,
            astahProToolSupport,
            imageConvertSupport,
            imageCaptureSupport);
        
        // createMindmapDiagram() method
        createMindmapDiagram = TestSupport.getAccessibleMethod(
            MindmapEditorTool.class,
            "createMindmapDiagram",
            NewDiagramInPackageDTO.class);
        
        // changeToFloatingTopic() method
        changeToFloatingTopic = TestSupport.getAccessibleMethod(
            MindmapEditorTool.class,
            "changeToFloatingTopic",
            ChangeToFloatingTopicDTO.class);
        
        // createFloatingTopic() method
        createFloatingTopic = TestSupport.getAccessibleMethod(
            MindmapEditorTool.class,
            "createFloatingTopic",
            NewFloatingTopicDTO.class);
        
        // createTopic() method
        createTopic = TestSupport.getAccessibleMethod(
            MindmapEditorTool.class,
            "createTopic",
            NewTopicDTO.class);
        
        // createTopicLink() method
        createTopicLink = TestSupport.getAccessibleMethod(
            MindmapEditorTool.class,
            "createTopicLink",
            NewLinkBetweenTopicsDTO.class);
        
        // changeParentOfTopic() method
        changeParentOfTopic = TestSupport.getAccessibleMethod(
            MindmapEditorTool.class,
            "changeParentOfTopic",
            ChangeParentOfTopicDTO.class);
        
        // moveTopicWithinSiblingOrder() method
        moveTopicWithinSiblingOrder = TestSupport.getAccessibleMethod(
            MindmapEditorTool.class,
            "moveTopicWithinSiblingOrder",
            MoveTopicWithinSiblingOrderDTO.class);
        
        // insertSvgImageIntoTopic() method
        insertSvgImageIntoTopic = TestSupport.getAccessibleMethod(
            MindmapEditorTool.class,
            "insertSvgImageIntoTopic",
            NewSvgImageIntoTopicDTO.class);
        
        // insertPngOrJpgImageIntoTopic() method
        insertPngOrJpgImageIntoTopic = TestSupport.getAccessibleMethod(
            MindmapEditorTool.class,
            "insertPngOrJpgImageIntoTopic",
            NewPngOrJpgImageIntoTopicDTO.class);
        
        // deleteChildTopics() method
        deleteChildTopics = TestSupport.getAccessibleMethod(
            MindmapEditorTool.class,
            "deleteChildTopics",
            DeleteChildTopicsDTO.class);
        
        // deleteImageFromTopic() method
        deleteImageFromTopic = TestSupport.getAccessibleMethod(
            MindmapEditorTool.class,
            "deleteImageFromTopic",
            DeleteImageFromTopicDTO.class);
        
        // setBoundaryOfTopic() method
        setBoundaryOfTopic = TestSupport.getAccessibleMethod(
            MindmapEditorTool.class,
            "setBoundaryOfTopic",
            TopicWithBoundaryVisibilityDTO.class);
    }
    
    @AfterEach
    void tearDown() throws Exception {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    @Test
    void createMindmapDiagram_ok() throws Exception {
        // Get package
        IPackage astahPackage = (IPackage) TestSupport.instance().getNamedElementByClassAndName(
            IPackage.class,
            "subPackage");
        
        // Create input DTO
        NewDiagramInPackageDTO inputDTO = new NewDiagramInPackageDTO(
            astahPackage.getId(),
            "Test Mind Map Diagram");
        
        // ----------------------------------------
        // Call createMindmapDiagram()
        // ----------------------------------------
        DiagramDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            createMindmapDiagram,
            tool,
            inputDTO,
            DiagramDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createFloatingTopic_ok() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Create input DTO
        NewFloatingTopicDTO inputDTO = new NewFloatingTopicDTO(
            mindMapDiagram.getId(),
            "Test Floating Topic",
            200,
            150);
        
        // ----------------------------------------
        // Call createFloatingTopic()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createFloatingTopic,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createTopic_ok() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get root topic
        INodePresentation rootTopic = mindMapDiagram.getRoot();
        
        // Create input DTO
        NewTopicDTO inputDTO = new NewTopicDTO(
            mindMapDiagram.getId(),
            rootTopic.getID(),
            "Test Child Topic");
        
        // ----------------------------------------
        // Call createTopic()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createTopic,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createTopic_ng_parentIsNotTopic() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get topic
        INodePresentation topic = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Topic",
            "Topic0");
        
        // Show boundary
        TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setBoundaryOfTopic,
            tool,
            new TopicWithBoundaryVisibilityDTO(mindMapDiagram.getId(), topic.getID(), true),
            NodePresentationDTO.class);
        
        // Get boundary
        IPresentation boundary = Arrays.stream(mindMapDiagram.getPresentations())
            .filter(presentation -> "MMBoundary".equals(presentation.getType()))
            .findFirst()
            .orElseThrow();
        
        int presentationCountBefore = mindMapDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createTopic()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createTopic,
                tool,
                new NewTopicDTO(mindMapDiagram.getId(), boundary.getID(), "Test Child Topic"),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The parent topic (ID: " + boundary.getID() + ") must be one of the following node presentation types: Topic (actual type: MMBoundary)."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, mindMapDiagram.getPresentations().length);
    }
    
    @Test
    void createTopic_ng_parentOnAnotherMindMap() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Create another mind map diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createMindmapDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Mind Map Diagram"),
            DiagramDTO.class);
        IMindMapDiagram anotherMindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Another Mind Map Diagram");
        
        // Get root topic
        INodePresentation anotherRootTopic = anotherMindMapDiagram.getRoot();
        
        int presentationCountBefore = mindMapDiagram.getPresentations().length;
        int anotherPresentationCountBefore = anotherMindMapDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createTopic()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createTopic,
                tool,
                new NewTopicDTO(mindMapDiagram.getId(), anotherRootTopic.getID(), "Test Child Topic"),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The parent topic (ID: " + anotherRootTopic.getID() + ") is on the diagram 'Another Mind Map Diagram' (ID: " + anotherMindMapDiagram.getId() + "), not on the target diagram 'Mindmap0' (ID: " + mindMapDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on either diagram
        assertEquals(presentationCountBefore, mindMapDiagram.getPresentations().length);
        assertEquals(anotherPresentationCountBefore, anotherMindMapDiagram.getPresentations().length);
    }
    
    @Test
    void createTopicLink_ok() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get root topic
        INodePresentation rootTopic = mindMapDiagram.getRoot();
        
        // Get floating topic
        INodePresentation floatingTopic = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Topic",
            "FloatingTopic0");
        
        // Create input DTO
        NewLinkBetweenTopicsDTO inputDTO = new NewLinkBetweenTopicsDTO(
            mindMapDiagram.getId(),
            rootTopic.getID(),
            floatingTopic.getID());
        
        // ----------------------------------------
        // Call createTopicLink()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createTopicLink,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createTopicLink_ng_topicsOnAnotherMindMap() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Create another mind map diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createMindmapDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Mind Map Diagram"),
            DiagramDTO.class);
        IMindMapDiagram anotherMindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Another Mind Map Diagram");
        
        // Get root topic
        INodePresentation anotherRootTopic = anotherMindMapDiagram.getRoot();
        
        // Create floating topic
        NodePresentationDTO anotherFloatingTopicDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createFloatingTopic,
            tool,
            new NewFloatingTopicDTO(anotherMindMapDiagram.getId(), "Test Floating Topic", 200, 150),
            NodePresentationDTO.class);
        INodePresentation anotherFloatingTopic = findNodePresentation(anotherMindMapDiagram, anotherFloatingTopicDTO.presentation().id());
        
        int presentationCountBefore = mindMapDiagram.getPresentations().length;
        int anotherPresentationCountBefore = anotherMindMapDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createTopicLink()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createTopicLink,
                tool,
                new NewLinkBetweenTopicsDTO(mindMapDiagram.getId(), anotherRootTopic.getID(), anotherFloatingTopic.getID()),
                LinkPresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The source topic (ID: " + anotherRootTopic.getID() + ") is on the diagram 'Another Mind Map Diagram' (ID: " + anotherMindMapDiagram.getId() + "), not on the target diagram 'Mindmap0' (ID: " + mindMapDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on either diagram
        assertEquals(presentationCountBefore, mindMapDiagram.getPresentations().length);
        assertEquals(anotherPresentationCountBefore, anotherMindMapDiagram.getPresentations().length);
    }
    
    @Test
    void changeToFloatingTopic_ok() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get topic
        INodePresentation topic = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Topic",
            "Topic0");
        
        // Create input DTO
        ChangeToFloatingTopicDTO inputDTO = new ChangeToFloatingTopicDTO(
            mindMapDiagram.getId(),
            topic.getID());
        
        // ----------------------------------------
        // Call changeToFloatingTopic()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            changeToFloatingTopic,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void changeToFloatingTopic_ng_topicOnAnotherMindMap() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Create another mind map diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createMindmapDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Mind Map Diagram"),
            DiagramDTO.class);
        IMindMapDiagram anotherMindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Another Mind Map Diagram");
        
        // Create topic
        INodePresentation anotherChildTopic = createChildTopicOfRoot(anotherMindMapDiagram, "Test Child Topic");
        
        int floatingTopicCountBefore = anotherMindMapDiagram.getFloatingTopics().length;
        
        // ----------------------------------------
        // Call changeToFloatingTopic()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                changeToFloatingTopic,
                tool,
                new ChangeToFloatingTopicDTO(mindMapDiagram.getId(), anotherChildTopic.getID()),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target topic (ID: " + anotherChildTopic.getID() + ") is on the diagram 'Another Mind Map Diagram' (ID: " + anotherMindMapDiagram.getId() + "), not on the target diagram 'Mindmap0' (ID: " + mindMapDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that the topic was not changed to a floating topic
        assertEquals(floatingTopicCountBefore, anotherMindMapDiagram.getFloatingTopics().length);
    }
    
    @Test
    void changeParentOfTopic_ok() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get target topic
        INodePresentation targetTopic = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Topic",
            "Topic0");
        
        // Get new parent topic
        INodePresentation newParentTopic = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Topic",
            "Topic4");
        
        // Create input DTO
        ChangeParentOfTopicDTO inputDTO = new ChangeParentOfTopicDTO(
            mindMapDiagram.getId(),
            targetTopic.getID(),
            newParentTopic.getID());
        
        // ----------------------------------------
        // Call changeParentOfTopic()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            changeParentOfTopic,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void changeParentOfTopic_ng_topicsOnAnotherMindMap() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Create another mind map diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createMindmapDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Mind Map Diagram"),
            DiagramDTO.class);
        IMindMapDiagram anotherMindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Another Mind Map Diagram");
        
        // Get root topic
        INodePresentation anotherRootTopic = anotherMindMapDiagram.getRoot();
        
        // Create topics
        INodePresentation anotherTargetTopic = createChildTopicOfRoot(anotherMindMapDiagram, "Test Target Topic");
        INodePresentation anotherNewParentTopic = createChildTopicOfRoot(anotherMindMapDiagram, "Test New Parent Topic");
        
        // ----------------------------------------
        // Call changeParentOfTopic()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                changeParentOfTopic,
                tool,
                new ChangeParentOfTopicDTO(mindMapDiagram.getId(), anotherTargetTopic.getID(), anotherNewParentTopic.getID()),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target topic (ID: " + anotherTargetTopic.getID() + ") is on the diagram 'Another Mind Map Diagram' (ID: " + anotherMindMapDiagram.getId() + "), not on the target diagram 'Mindmap0' (ID: " + mindMapDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that the parent of the topic was not changed
        assertEquals(anotherRootTopic, anotherTargetTopic.getParent());
    }
    
    @Test
    void moveTopicWithinSiblingOrder_ok() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get topic
        INodePresentation topic = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Topic",
            "Topic0");
        
        // Create input DTO
        MoveTopicWithinSiblingOrderDTO inputDTO = new MoveTopicWithinSiblingOrderDTO(
            mindMapDiagram.getId(),
            topic.getID(),
            1);
        
        // ----------------------------------------
        // Call moveTopicWithinSiblingOrder()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            moveTopicWithinSiblingOrder,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void moveTopicWithinSiblingOrder_ng_topicOnAnotherMindMap() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Create another mind map diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createMindmapDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Mind Map Diagram"),
            DiagramDTO.class);
        IMindMapDiagram anotherMindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Another Mind Map Diagram");
        
        // Get root topic
        INodePresentation anotherRootTopic = anotherMindMapDiagram.getRoot();
        
        // Create topics
        INodePresentation anotherTargetTopic = createChildTopicOfRoot(anotherMindMapDiagram, "Test Target Topic");
        createChildTopicOfRoot(anotherMindMapDiagram, "Test Sibling Topic");
        
        // ----------------------------------------
        // Call moveTopicWithinSiblingOrder()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                moveTopicWithinSiblingOrder,
                tool,
                new MoveTopicWithinSiblingOrderDTO(mindMapDiagram.getId(), anotherTargetTopic.getID(), 1),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target topic (ID: " + anotherTargetTopic.getID() + ") is on the diagram 'Another Mind Map Diagram' (ID: " + anotherMindMapDiagram.getId() + "), not on the target diagram 'Mindmap0' (ID: " + mindMapDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that the topic was not moved
        assertEquals(anotherTargetTopic, anotherRootTopic.getChildren()[0]);
    }
    
    @Test
    void moveTopicWithinSiblingOrder_ok_indexPastTheLastSibling() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get root topic
        INodePresentation rootTopic = mindMapDiagram.getRoot();
        
        // Get topic
        INodePresentation topic = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Topic",
            "Topic0");
        
        // Create input DTO
        MoveTopicWithinSiblingOrderDTO inputDTO = new MoveTopicWithinSiblingOrderDTO(
            mindMapDiagram.getId(),
            topic.getID(),
            999);
        
        // ----------------------------------------
        // Call moveTopicWithinSiblingOrder()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            moveTopicWithinSiblingOrder,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check that the topic was moved to the end
        assertEquals(topic, rootTopic.getChildren()[rootTopic.getChildren().length - 1]);
    }
    
    @Test
    void moveTopicWithinSiblingOrder_ng_negativeIndex() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get root topic
        INodePresentation rootTopic = mindMapDiagram.getRoot();
        
        // Get topic
        INodePresentation topic = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Topic",
            "Topic0");
        
        // ----------------------------------------
        // Call moveTopicWithinSiblingOrder()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                moveTopicWithinSiblingOrder,
                tool,
                new MoveTopicWithinSiblingOrderDTO(mindMapDiagram.getId(), topic.getID(), -1),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The new sibling index must be 0 or greater: -1. An index past the last sibling moves the topic to the end."), exception.getCause().getMessage());
        
        // Check that the topic was not moved
        assertEquals(topic, rootTopic.getChildren()[0]);
    }
    
    @Test
    void moveTopicWithinSiblingOrder_ng_rootTopic() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get root topic
        INodePresentation rootTopic = mindMapDiagram.getRoot();
        
        // ----------------------------------------
        // Call moveTopicWithinSiblingOrder()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                moveTopicWithinSiblingOrder,
                tool,
                new MoveTopicWithinSiblingOrderDTO(mindMapDiagram.getId(), rootTopic.getID(), 0),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target topic 'Mindmap0' (ID: " + rootTopic.getID() + ") has no parent topic, so it has no sibling topics to be ordered among. The root topic and floating topics have no parent topic."), exception.getCause().getMessage());
    }
    
    @Test
    void moveTopicWithinSiblingOrder_ng_floatingTopic() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get floating topic
        INodePresentation floatingTopic = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Topic",
            "FloatingTopic0");
        
        // ----------------------------------------
        // Call moveTopicWithinSiblingOrder()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                moveTopicWithinSiblingOrder,
                tool,
                new MoveTopicWithinSiblingOrderDTO(mindMapDiagram.getId(), floatingTopic.getID(), 0),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target topic 'FloatingTopic0' (ID: " + floatingTopic.getID() + ") has no parent topic, so it has no sibling topics to be ordered among. The root topic and floating topics have no parent topic."), exception.getCause().getMessage());
    }
    
    @Test
    void insertSvgImageIntoTopic_ok() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get root topic
        INodePresentation rootTopic = mindMapDiagram.getRoot();
        
        String svgCode = "<svg xmlns='http://www.w3.org/2000/svg' width='20' height='20'><rect width='20' height='20' fill='blue'/></svg>";
        
        // Create input DTO
        NewSvgImageIntoTopicDTO inputDTO = new NewSvgImageIntoTopicDTO(
            mindMapDiagram.getId(),
            rootTopic.getID(),
            svgCode);
        
        // ----------------------------------------
        // Call insertSvgImageIntoTopic()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            insertSvgImageIntoTopic,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void insertSvgImageIntoTopic_ng_topicOnAnotherMindMap() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Create another mind map diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createMindmapDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Mind Map Diagram"),
            DiagramDTO.class);
        IMindMapDiagram anotherMindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Another Mind Map Diagram");
        
        // Get root topic
        INodePresentation anotherRootTopic = anotherMindMapDiagram.getRoot();
        
        String svgCode = "<svg xmlns='http://www.w3.org/2000/svg' width='20' height='20'><rect width='20' height='20' fill='blue'/></svg>";
        
        double widthBefore = anotherRootTopic.getWidth();
        double heightBefore = anotherRootTopic.getHeight();
        
        // ----------------------------------------
        // Call insertSvgImageIntoTopic()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                insertSvgImageIntoTopic,
                tool,
                new NewSvgImageIntoTopicDTO(mindMapDiagram.getId(), anotherRootTopic.getID(), svgCode),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target topic (ID: " + anotherRootTopic.getID() + ") is on the diagram 'Another Mind Map Diagram' (ID: " + anotherMindMapDiagram.getId() + "), not on the target diagram 'Mindmap0' (ID: " + mindMapDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that no image was inserted into the topic
        assertEquals(widthBefore, anotherRootTopic.getWidth());
        assertEquals(heightBefore, anotherRootTopic.getHeight());
    }
    
    @Test
    void insertPngOrJpgImageIntoTopic_ok_insertsAPngImage() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get root topic
        INodePresentation rootTopic = mindMapDiagram.getRoot();
        
        URL pngResource = getClass().getClassLoader().getResource("img/topic-image.png");
        String imageUrl = pngResource.toExternalForm();
        
        // Create input DTO
        NewPngOrJpgImageIntoTopicDTO inputDTO = new NewPngOrJpgImageIntoTopicDTO(
            mindMapDiagram.getId(),
            rootTopic.getID(),
            imageUrl);
        
        // ----------------------------------------
        // Call insertPngOrJpgImageIntoTopic()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            insertPngOrJpgImageIntoTopic,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void insertPngOrJpgImageIntoTopic_ok_insertsAJpgImage() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get root topic
        INodePresentation rootTopic = mindMapDiagram.getRoot();
        
        URL jpgResource = getClass().getClassLoader().getResource("img/topic-image.jpg");
        String imageUrl = jpgResource.toExternalForm();
        
        // Create input DTO
        NewPngOrJpgImageIntoTopicDTO inputDTO = new NewPngOrJpgImageIntoTopicDTO(
            mindMapDiagram.getId(),
            rootTopic.getID(),
            imageUrl);
        
        // ----------------------------------------
        // Call insertPngOrJpgImageIntoTopic()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            insertPngOrJpgImageIntoTopic,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void insertPngOrJpgImageIntoTopic_ng_topicOnAnotherMindMap() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Create another mind map diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createMindmapDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Mind Map Diagram"),
            DiagramDTO.class);
        IMindMapDiagram anotherMindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Another Mind Map Diagram");
        
        // Get root topic
        INodePresentation anotherRootTopic = anotherMindMapDiagram.getRoot();
        
        URL pngResource = getClass().getClassLoader().getResource("img/topic-image.png");
        String imageUrl = pngResource.toExternalForm();
        
        double widthBefore = anotherRootTopic.getWidth();
        double heightBefore = anotherRootTopic.getHeight();
        
        // ----------------------------------------
        // Call insertPngOrJpgImageIntoTopic()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                insertPngOrJpgImageIntoTopic,
                tool,
                new NewPngOrJpgImageIntoTopicDTO(mindMapDiagram.getId(), anotherRootTopic.getID(), imageUrl),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target topic (ID: " + anotherRootTopic.getID() + ") is on the diagram 'Another Mind Map Diagram' (ID: " + anotherMindMapDiagram.getId() + "), not on the target diagram 'Mindmap0' (ID: " + mindMapDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that no image was inserted into the topic
        assertEquals(widthBefore, anotherRootTopic.getWidth());
        assertEquals(heightBefore, anotherRootTopic.getHeight());
    }
    
    @Test
    void deleteChildTopics_ok() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get root topic
        INodePresentation rootTopic = mindMapDiagram.getRoot();
        
        // Create input DTO
        DeleteChildTopicsDTO inputDTO = new DeleteChildTopicsDTO(
            mindMapDiagram.getId(),
            rootTopic.getID());
        
        // ----------------------------------------
        // Call deleteChildTopics()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            deleteChildTopics,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void deleteChildTopics_ng_parentOnAnotherMindMap() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Create another mind map diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createMindmapDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Mind Map Diagram"),
            DiagramDTO.class);
        IMindMapDiagram anotherMindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Another Mind Map Diagram");
        
        // Get root topic
        INodePresentation anotherRootTopic = anotherMindMapDiagram.getRoot();
        
        // Create topic
        createChildTopicOfRoot(anotherMindMapDiagram, "Test Child Topic");
        
        int childTopicCountBefore = anotherRootTopic.getChildren().length;
        
        // ----------------------------------------
        // Call deleteChildTopics()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                deleteChildTopics,
                tool,
                new DeleteChildTopicsDTO(mindMapDiagram.getId(), anotherRootTopic.getID()),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target parent topic (ID: " + anotherRootTopic.getID() + ") is on the diagram 'Another Mind Map Diagram' (ID: " + anotherMindMapDiagram.getId() + "), not on the target diagram 'Mindmap0' (ID: " + mindMapDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that the child topic was not deleted
        assertEquals(childTopicCountBefore, anotherRootTopic.getChildren().length);
    }
    
    @Test
    void deleteImageFromTopic_ok() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get root topic
        INodePresentation rootTopic = mindMapDiagram.getRoot();
        
        // Create input DTO
        DeleteImageFromTopicDTO inputDTO = new DeleteImageFromTopicDTO(
            mindMapDiagram.getId(),
            rootTopic.getID());
        
        // ----------------------------------------
        // Call deleteImageFromTopic()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            deleteImageFromTopic,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void deleteImageFromTopic_ng_topicOnAnotherMindMap() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Create another mind map diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createMindmapDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Mind Map Diagram"),
            DiagramDTO.class);
        IMindMapDiagram anotherMindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Another Mind Map Diagram");
        
        // Get root topic
        INodePresentation anotherRootTopic = anotherMindMapDiagram.getRoot();
        
        String svgCode = "<svg xmlns='http://www.w3.org/2000/svg' width='20' height='20'><rect width='20' height='20' fill='blue'/></svg>";
        
        // Insert image
        TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            insertSvgImageIntoTopic,
            tool,
            new NewSvgImageIntoTopicDTO(anotherMindMapDiagram.getId(), anotherRootTopic.getID(), svgCode),
            NodePresentationDTO.class);
        
        double widthBefore = anotherRootTopic.getWidth();
        double heightBefore = anotherRootTopic.getHeight();
        
        // ----------------------------------------
        // Call deleteImageFromTopic()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                deleteImageFromTopic,
                tool,
                new DeleteImageFromTopicDTO(mindMapDiagram.getId(), anotherRootTopic.getID()),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target topic (ID: " + anotherRootTopic.getID() + ") is on the diagram 'Another Mind Map Diagram' (ID: " + anotherMindMapDiagram.getId() + "), not on the target diagram 'Mindmap0' (ID: " + mindMapDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that the image was not deleted from the topic
        assertEquals(widthBefore, anotherRootTopic.getWidth());
        assertEquals(heightBefore, anotherRootTopic.getHeight());
    }
    
    @Test
    void setBoundaryOfTopic_ok() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get topic
        INodePresentation topic = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Topic",
            "Topic0");
        
        // Create input DTO
        TopicWithBoundaryVisibilityDTO inputDTO = new TopicWithBoundaryVisibilityDTO(
            mindMapDiagram.getId(),
            topic.getID(),
            true);
        
        // ----------------------------------------
        // Call setBoundaryOfTopic()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setBoundaryOfTopic,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check that the boundary was set on the topic
        assertEquals(1, countBoundariesOf(mindMapDiagram, topic));
    }
    
    @Test
    void setBoundaryOfTopic_ng_rootTopic() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get root topic
        INodePresentation rootTopic = mindMapDiagram.getRoot();
        
        int presentationCountBefore = mindMapDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call setBoundaryOfTopic()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                setBoundaryOfTopic,
                tool,
                new TopicWithBoundaryVisibilityDTO(mindMapDiagram.getId(), rootTopic.getID(), true),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("A boundary cannot be shown on the root topic: " + rootTopic.getLabel() + "(" + rootTopic.getID() + ")."), exception.getCause().getMessage());
        
        // Check that no boundary was created
        assertEquals(presentationCountBefore, mindMapDiagram.getPresentations().length);
    }
    
    @Test
    void setBoundaryOfTopic_ng_floatingTopic() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get floating topic
        INodePresentation floatingTopic = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Topic",
            "FloatingTopic0");
        
        int presentationCountBefore = mindMapDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call setBoundaryOfTopic()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                setBoundaryOfTopic,
                tool,
                new TopicWithBoundaryVisibilityDTO(mindMapDiagram.getId(), floatingTopic.getID(), true),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("A boundary cannot be shown on a floating topic: FloatingTopic0(" + floatingTopic.getID() + ")."), exception.getCause().getMessage());
        
        // Check that no boundary was created
        assertEquals(presentationCountBefore, mindMapDiagram.getPresentations().length);
    }
    
    @Test
    void setBoundaryOfTopic_ng_topicOnAnotherMindMap() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Create another mind map diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createMindmapDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Mind Map Diagram"),
            DiagramDTO.class);
        IMindMapDiagram anotherMindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Another Mind Map Diagram");
        
        // Create topic
        INodePresentation anotherChildTopic = createChildTopicOfRoot(anotherMindMapDiagram, "Test Bounded Topic");
        
        int presentationCountBefore = mindMapDiagram.getPresentations().length;
        int anotherPresentationCountBefore = anotherMindMapDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call setBoundaryOfTopic()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                setBoundaryOfTopic,
                tool,
                new TopicWithBoundaryVisibilityDTO(mindMapDiagram.getId(), anotherChildTopic.getID(), true),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target topic (ID: " + anotherChildTopic.getID() + ") is on the diagram 'Another Mind Map Diagram' (ID: " + anotherMindMapDiagram.getId() + "), not on the target diagram 'Mindmap0' (ID: " + mindMapDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that no boundary was created on either diagram
        assertEquals(presentationCountBefore, mindMapDiagram.getPresentations().length);
        assertEquals(anotherPresentationCountBefore, anotherMindMapDiagram.getPresentations().length);
    }
    
    @Test
    void setBoundaryOfTopic_ng_rootTopicOnAnotherMindMap() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Create another mind map diagram
        TestSupport.instance().invokeToolMethodReturningDto(
            createMindmapDiagram,
            tool,
            new NewDiagramInPackageDTO(projectAccessor.getProject().getId(), "Another Mind Map Diagram"),
            DiagramDTO.class);
        IMindMapDiagram anotherMindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Another Mind Map Diagram");
        
        // Get root topic
        INodePresentation anotherRootTopic = anotherMindMapDiagram.getRoot();
        
        int presentationCountBefore = mindMapDiagram.getPresentations().length;
        int anotherPresentationCountBefore = anotherMindMapDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call setBoundaryOfTopic()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                setBoundaryOfTopic,
                tool,
                new TopicWithBoundaryVisibilityDTO(mindMapDiagram.getId(), anotherRootTopic.getID(), true),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The target topic (ID: " + anotherRootTopic.getID() + ") is on the diagram 'Another Mind Map Diagram' (ID: " + anotherMindMapDiagram.getId() + "), not on the target diagram 'Mindmap0' (ID: " + mindMapDiagram.getId() + ")."), exception.getCause().getMessage());
        
        // Check that no boundary was created on either diagram
        assertEquals(presentationCountBefore, mindMapDiagram.getPresentations().length);
        assertEquals(anotherPresentationCountBefore, anotherMindMapDiagram.getPresentations().length);
    }
    
    @Test
    void setBoundaryOfTopic_ok_hideOnRootTopic() throws Exception {
        // Get mind map diagram
        IMindMapDiagram mindMapDiagram = (IMindMapDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IMindMapDiagram.class,
            "Mindmap0");
        
        // Get root topic
        INodePresentation rootTopic = mindMapDiagram.getRoot();
        
        // Create a boundary on the root topic through the Astah API directly, as the tool did before it rejected this.
        // Astah does not draw this boundary, but it is in the project.
        MindmapEditor mindmapEditor = projectAccessor.getDiagramEditorFactory().getMindmapEditor();
        mindmapEditor.setDiagram(mindMapDiagram);
        new TransactionSupport(projectAccessor.getTransactionManager()).run(() -> {
            mindmapEditor.setBoundaryVisibility(rootTopic, true);
        });
        assertEquals(1, countBoundariesOf(mindMapDiagram, rootTopic));
        
        // ----------------------------------------
        // Call setBoundaryOfTopic()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setBoundaryOfTopic,
            tool,
            new TopicWithBoundaryVisibilityDTO(mindMapDiagram.getId(), rootTopic.getID(), false),
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check that the boundary was removed
        assertEquals(0, countBoundariesOf(mindMapDiagram, rootTopic));
    }
    
    // Create a child topic of the root topic with the tool, and return it
    private INodePresentation createChildTopicOfRoot(IMindMapDiagram mindMapDiagram, String label) throws Exception {
        NodePresentationDTO childTopicDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createTopic,
            tool,
            new NewTopicDTO(mindMapDiagram.getId(), mindMapDiagram.getRoot().getID(), label),
            NodePresentationDTO.class);
        return findNodePresentation(mindMapDiagram, childTopicDTO.presentation().id());
    }
    
    private static INodePresentation findNodePresentation(IMindMapDiagram mindMapDiagram, String id) throws Exception {
        return (INodePresentation) Arrays.stream(mindMapDiagram.getPresentations())
            .filter(presentation -> presentation.getID().equals(id))
            .findFirst()
            .orElseThrow();
    }
    
    // Count the boundaries set on the topic. The parent of a boundary is the topic it is set on.
    private static long countBoundariesOf(IMindMapDiagram mindMapDiagram, INodePresentation topic) throws Exception {
        return Arrays.stream(mindMapDiagram.getPresentations())
            .filter(presentation -> "MMBoundary".equals(presentation.getType()))
            .filter(presentation -> topic.equals(((INodePresentation) presentation).getParent()))
            .count();
    }
}

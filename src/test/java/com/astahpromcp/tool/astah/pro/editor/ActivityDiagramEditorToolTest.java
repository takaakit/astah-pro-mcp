package com.astahpromcp.tool.astah.pro.editor;

import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.editor.inputdto.*;
import com.astahpromcp.tool.astah.pro.image.ImageCaptureSupport;
import com.astahpromcp.tool.astah.pro.model.outputdto.ActivityDiagramDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.LinkPresentationDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.NodePresentationDTO;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.editor.ActivityDiagramEditor;
import com.change_vision.jude.api.inf.model.IAction;
import com.change_vision.jude.api.inf.model.IActivityDiagram;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.model.IDependency;
import com.change_vision.jude.api.inf.model.IFlow;
import com.change_vision.jude.api.inf.model.IPackage;
import com.change_vision.jude.api.inf.model.IPartition;
import com.change_vision.jude.api.inf.presentation.ILinkPresentation;
import com.change_vision.jude.api.inf.presentation.INodePresentation;
import com.change_vision.jude.api.inf.presentation.IPresentation;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ActivityDiagramEditorToolTest {
    
    private ProjectAccessor projectAccessor;
    private TransactionSupport transactionSupport;
    private ActivityDiagramEditorTool tool;
    private Method createAcceptEventAction;
    private Method createAcceptTimeEventAction;
    private Method createAction;
    private Method createActivityDiagram;
    private Method createActivityParameterNode;
    private Method createCallBehaviorAction;
    private Method createConnector;
    private Method createDecisionMergeNode;
    private Method createDependency;
    private Method createFinalNode;
    private Method createFlow;
    private Method createFlowFinalNode;
    private Method createForkNode;
    private Method createInitialNode;
    private Method createJoinNode;
    private Method createObjectNode;
    private Method createPartition;
    private Method createPin;
    private Method createProcess;
    private Method createSendSignalAction;
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        ActivityDiagramEditor activityDiagramEditor = projectAccessor.getDiagramEditorFactory().getActivityDiagramEditor();
        projectAccessor.open("src/test/resources/modelfile/editor/ActivityDiagramEditorToolTest.asta");
        AstahProToolSupport astahProToolSupport = new AstahProToolSupport(projectAccessor);
        ImageCaptureSupport imageCaptureSupport = mock(ImageCaptureSupport.class);
        when(imageCaptureSupport.createThumbnailContent(anyString()))
            .thenReturn(McpSchema.ImageContent.builder("", "image/png").build());
        
        // Tool
        tool = new ActivityDiagramEditorTool(
            projectAccessor,
            transactionSupport,
            activityDiagramEditor,
            astahProToolSupport,
            imageCaptureSupport);
        
        // createAcceptEventAction() method
        createAcceptEventAction = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createAcceptEventAction",
            NewAcceptEventActionDTO.class);
        
        // createAcceptTimeEventAction() method
        createAcceptTimeEventAction = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createAcceptTimeEventAction",
            NewAcceptTimeEventActionDTO.class);
        
        // createAction() method
        createAction = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createAction",
            NewActionDTO.class);
        
        // createActivityDiagram() method
        createActivityDiagram = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createActivityDiagram",
            NewActivityDiagramDTO.class);
        
        // createActivityParameterNode() method
        createActivityParameterNode = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createActivityParameterNode",
            NewActivityParameterNodeDTO.class);
        
        // createCallBehaviorAction() method
        createCallBehaviorAction = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createCallBehaviorAction",
            NewCallBehaviorActionDTO.class);
        
        // createConnector() method
        createConnector = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createConnector",
            NewConnectorDTO.class);
        
        // createDecisionMergeNode() method
        createDecisionMergeNode = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createDecisionMergeNode",
            NewDecisionMergeNodeDTO.class);
        
        // createDependency() method
        createDependency = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createDependency",
            NewDependencyDTO.class);
        
        // createFinalNode() method
        createFinalNode = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createFinalNode",
            NewFinalNodeDTO.class);
        
        // createFlow() method
        createFlow = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createFlow",
            NewFlowDTO.class);
        
        // createFlowFinalNode() method
        createFlowFinalNode = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createFlowFinalNode",
            NewFlowFinalNodeDTO.class);
        
        // createForkNode() method
        createForkNode = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createForkNode",
            NewForkNodeDTO.class);
        
        // createInitialNode() method
        createInitialNode = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createInitialNode",
            NewInitialNodeDTO.class);
        
        // createJoinNode() method
        createJoinNode = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createJoinNode",
            NewJoinNodeDTO.class);
        
        // createObjectNode() method
        createObjectNode = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createObjectNode",
            NewObjectNodeDTO.class);
        
        // createPartition() method
        createPartition = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createPartition",
            NewPartitionDTO.class);
        
        // createPin() method
        createPin = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createPin",
            NewPinWithBaseClassAndParentActionDTO.class);
        
        // createProcess() method
        createProcess = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createProcess",
            NewProcessDTO.class);
        
        // createSendSignalAction() method
        createSendSignalAction = TestSupport.getAccessibleMethod(
            ActivityDiagramEditorTool.class,
            "createSendSignalAction",
            NewSendSignalActionDTO.class);
    }
    
    @AfterEach
    void tearDown() throws Exception {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    @Test
    void createAcceptEventAction_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Create input DTO
        NewAcceptEventActionDTO inputDTO = new NewAcceptEventActionDTO(
            activityDiagram.getId(),
            "Test Accept Event Action",
            100,
            200);
        
        // ----------------------------------------
        // Call createAcceptEventAction()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createAcceptEventAction,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createAcceptTimeEventAction_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Create input DTO
        NewAcceptTimeEventActionDTO inputDTO = new NewAcceptTimeEventActionDTO(
            activityDiagram.getId(),
            "Test Accept Time Event Action",
            120,
            220);
        
        // ----------------------------------------
        // Call createAcceptTimeEventAction()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createAcceptTimeEventAction,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createAction_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Create input DTO
        NewActionDTO inputDTO = new NewActionDTO(
            activityDiagram.getId(),
            "Test Action",
            150,
            250);
        
        // ----------------------------------------
        // Call createAction()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createAction,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createActivityDiagram_ok() throws Exception {
        // Get package
        IPackage package_ = (IPackage) TestSupport.instance().getNamedElementByClassAndName(
            IPackage.class,
            "subPackage");
        
        // Create input DTO
        NewActivityDiagramDTO inputDTO = new NewActivityDiagramDTO(
            package_.getId(),
            "Test Activity Diagram");
        
        // ----------------------------------------
        // Call createActivityDiagram()
        // ----------------------------------------
        ActivityDiagramDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            createActivityDiagram,
            tool,
            inputDTO,
            ActivityDiagramDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createActivityParameterNode_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Get class
        IClass class_ = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Foo");
        
        // Create input DTO
        NewActivityParameterNodeDTO inputDTO = new NewActivityParameterNodeDTO(
            activityDiagram.getId(),
            class_.getId(),
            "Test Activity Parameter Node",
            130,
            230);
        
        // ----------------------------------------
        // Call createActivityParameterNode()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createActivityParameterNode,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createActivityParameterNode_ok_emptyName() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Get class
        IClass class_ = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Foo");
        
        // Create input DTO
        NewActivityParameterNodeDTO inputDTO = new NewActivityParameterNodeDTO(
            activityDiagram.getId(),
            class_.getId(),
            "",
            130,
            230);
        
        // ----------------------------------------
        // Call createActivityParameterNode()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createActivityParameterNode,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check that the activity parameter node is created without a name and is shown by its base class only
        assertEquals("", outputDTO.presentation().correspondingModelElement().name());
        assertEquals(" : Foo", outputDTO.presentation().label());
    }
    
    @Test
    void createCallBehaviorAction_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Get reference activity diagram
        IActivityDiagram referenceActivityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram1");
        
        // Create input DTO
        NewCallBehaviorActionDTO inputDTO = new NewCallBehaviorActionDTO(
            activityDiagram.getId(),
            referenceActivityDiagram.getId(),
            "Test Call Behavior Action",
            140,
            240);
        
        // ----------------------------------------
        // Call createCallBehaviorAction()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createCallBehaviorAction,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createConnector_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Create input DTO
        NewConnectorDTO inputDTO = new NewConnectorDTO(
            activityDiagram.getId(),
            "Test Connector",
            160,
            260);
        
        // ----------------------------------------
        // Call createConnector()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createConnector,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createDecisionMergeNode_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Create input DTO
        NewDecisionMergeNodeDTO inputDTO = new NewDecisionMergeNodeDTO(
            activityDiagram.getId(),
            170,
            270);
        
        // ----------------------------------------
        // Call createDecisionMergeNode()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createDecisionMergeNode,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createDependency_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Get client node presentation
        INodePresentation clientNodePresentation = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Action",
            "Action0");
        
        // Get supplier node presentation
        INodePresentation supplierNodePresentation = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Action",
            "Action1");
        
        // Create input DTO
        NewDependencyDTO inputDTO = new NewDependencyDTO(
            activityDiagram.getId(),
            clientNodePresentation.getID(),
            supplierNodePresentation.getID(),
            "Test Dependency");
        
        // ----------------------------------------
        // Call createDependency()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createDependency,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Get created link presentation
        ILinkPresentation createdLinkPresentation = (ILinkPresentation) TestSupport.instance().getPresentationById(
            outputDTO.presentation().id());
        
        // Check with the created link presentation
        assertEquals(((IAction) clientNodePresentation.getModel()).getId(), ((IDependency) createdLinkPresentation.getModel()).getClient().getId());
        assertEquals(((IAction) supplierNodePresentation.getModel()).getId(), ((IDependency) createdLinkPresentation.getModel()).getSupplier().getId());
    }
    
    @Test
    void createFinalNode_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Create input DTO
        NewFinalNodeDTO inputDTO = new NewFinalNodeDTO(
            activityDiagram.getId(),
            "Test Final Node",
            200,
            300);
        
        // ----------------------------------------
        // Call createFinalNode()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createFinalNode,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createFlow_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Get source node presentation
        INodePresentation sourceNodePresentation = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Action",
            "Action0");
        
        // Get target node presentation
        INodePresentation targetNodePresentation = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Action",
            "Action1");
        
        // Create input DTO
        NewFlowDTO inputDTO = new NewFlowDTO(
            activityDiagram.getId(),
            sourceNodePresentation.getID(),
            targetNodePresentation.getID());
        
        // ----------------------------------------
        // Call createFlow()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createFlow,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Get created link presentation
        ILinkPresentation createdLinkPresentation = (ILinkPresentation) TestSupport.instance().getPresentationById(
            outputDTO.presentation().id());
        
        // Check with the created link presentation
        assertEquals(((IAction) sourceNodePresentation.getModel()).getId(), ((IFlow) createdLinkPresentation.getModel()).getSource().getId());
        assertEquals(((IAction) targetNodePresentation.getModel()).getId(), ((IFlow) createdLinkPresentation.getModel()).getTarget().getId());
    }
    
    @Test
    void createFlowFinalNode_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Create input DTO
        NewFlowFinalNodeDTO inputDTO = new NewFlowFinalNodeDTO(
            activityDiagram.getId(),
            "Test Flow Final Node",
            210,
            310);
        
        // ----------------------------------------
        // Call createFlowFinalNode()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createFlowFinalNode,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createForkNode_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Create input DTO
        NewForkNodeDTO inputDTO = new NewForkNodeDTO(
            activityDiagram.getId(),
            220,
            320);
        
        // ----------------------------------------
        // Call createForkNode()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createForkNode,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createInitialNode_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Create input DTO
        NewInitialNodeDTO inputDTO = new NewInitialNodeDTO(
            activityDiagram.getId(),
            "Test Initial Node",
            50,
            100);
        
        // ----------------------------------------
        // Call createInitialNode()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createInitialNode,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createJoinNode_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Create input DTO
        NewJoinNodeDTO inputDTO = new NewJoinNodeDTO(
            activityDiagram.getId(),
            230,
            330);
        
        // ----------------------------------------
        // Call createJoinNode()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createJoinNode,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createObjectNode_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Get class
        IClass class_ = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Foo");
        
        // Create input DTO
        NewObjectNodeDTO inputDTO = new NewObjectNodeDTO(
            activityDiagram.getId(),
            class_.getId(),
            "Test Object Node",
            240,
            340);
        
        // ----------------------------------------
        // Call createObjectNode()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createObjectNode,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createObjectNode_ok_primitiveTypeAsBaseClass() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Get primitive type
        IClass primitiveType = null;
        for (IClass candidate : new AstahProToolSupport(projectAccessor).getPrimitiveTypes()) {
            if ("int".equals(candidate.getName())) {
                primitiveType = candidate;
            }
        }
        assertNotNull(primitiveType);
        
        // Create input DTO
        NewObjectNodeDTO inputDTO = new NewObjectNodeDTO(
            activityDiagram.getId(),
            primitiveType.getId(),
            "overdueDays",
            240,
            440);
        
        // ----------------------------------------
        // Call createObjectNode()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createObjectNode,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals("overdueDays : int", outputDTO.presentation().label());
    }
    
    @Test
    void createObjectNode_ok_emptyName() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Get class
        IClass class_ = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Foo");
        
        // Create input DTO
        NewObjectNodeDTO inputDTO = new NewObjectNodeDTO(
            activityDiagram.getId(),
            class_.getId(),
            "",
            240,
            340);
        
        // ----------------------------------------
        // Call createObjectNode()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createObjectNode,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check that the object node is created without a name and is shown by its base class only
        assertEquals("", outputDTO.presentation().correspondingModelElement().name());
        assertEquals(" : Foo", outputDTO.presentation().label());
    }
    
    @Disabled
    @Test
    void createPartition_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Get super partition
        INodePresentation superPartition = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Partition",
            "Partition0");
        
        // Get previous partition
        INodePresentation previousPartition = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Partition",
            "Partition3");
        
        // Create input DTO
        NewPartitionDTO inputDTO = new NewPartitionDTO(
            activityDiagram.getId(),
            superPartition.getID(),
            previousPartition.getID(),
            "Test Partition",
            true);
        
        // ----------------------------------------
        // Call createPartition()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createPartition,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createPartition_ok_nullTreatedAsEmpty() throws Exception {
        // Create activity diagram
        ActivityDiagramEditor activityDiagramEditor = projectAccessor.getDiagramEditorFactory().getActivityDiagramEditor();
        IActivityDiagram activityDiagram = transactionSupport.call(() ->
            activityDiagramEditor.createActivityDiagram(projectAccessor.getProject(), "Partition Fixture"));
        activityDiagramEditor.setDiagram(activityDiagram);
        
        // Create partitions
        INodePresentation partitionP1 = transactionSupport.call(() -> activityDiagramEditor.createPartition(null, null, "P1", false));
        INodePresentation partitionP2 = transactionSupport.call(() -> activityDiagramEditor.createPartition(null, partitionP1, "P2", false));
        transactionSupport.call(() -> activityDiagramEditor.createPartition(partitionP2, null, "S1", false));
        
        // ----------------------------------------
        // Call createPartition()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createPartition,
            tool,
            new NewPartitionDTO(activityDiagram.getId(), null, null, "Test Partition", false),
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check that the new partition is appended after the last top-level partition
        IPartition newPartition = (IPartition) TestSupport.instance().getPresentationById(outputDTO.presentation().id()).getModel();
        assertEquals(partitionP2.getModel().getId(), newPartition.getPreviousPartition().getId());
        assertNull(newPartition.getSuperPartition().getSuperPartition());
    }
    
    @Test
    void createPartition_ok_emptySuperWithNestedPrevious() throws Exception {
        // Create activity diagram
        ActivityDiagramEditor activityDiagramEditor = projectAccessor.getDiagramEditorFactory().getActivityDiagramEditor();
        IActivityDiagram activityDiagram = transactionSupport.call(() ->
            activityDiagramEditor.createActivityDiagram(projectAccessor.getProject(), "Partition Fixture"));
        activityDiagramEditor.setDiagram(activityDiagram);
        
        // Create partitions
        INodePresentation partitionP1 = transactionSupport.call(() -> activityDiagramEditor.createPartition(null, null, "P1", false));
        INodePresentation partitionP2 = transactionSupport.call(() -> activityDiagramEditor.createPartition(null, partitionP1, "P2", false));
        INodePresentation partitionS1 = transactionSupport.call(() -> activityDiagramEditor.createPartition(partitionP2, null, "S1", false));
        
        // ----------------------------------------
        // Call createPartition()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createPartition,
            tool,
            new NewPartitionDTO(activityDiagram.getId(), "", partitionS1.getID(), "Test Partition", false),
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check that the new partition is placed in the super partition of the previous partition
        IPartition newPartition = (IPartition) TestSupport.instance().getPresentationById(outputDTO.presentation().id()).getModel();
        assertEquals(partitionP2.getModel().getId(), newPartition.getSuperPartition().getId());
        assertEquals(partitionS1.getModel().getId(), newPartition.getPreviousPartition().getId());
    }
    
    @Test
    void createPartition_ng_superNotPartition() throws Exception {
        // Create activity diagram
        ActivityDiagramEditor activityDiagramEditor = projectAccessor.getDiagramEditorFactory().getActivityDiagramEditor();
        IActivityDiagram activityDiagram = transactionSupport.call(() ->
            activityDiagramEditor.createActivityDiagram(projectAccessor.getProject(), "Partition Fixture"));
        activityDiagramEditor.setDiagram(activityDiagram);
        
        // Create action
        INodePresentation action = transactionSupport.call(() -> activityDiagramEditor.createAction("Fixture Action", new Point2D.Double(800, 300)));
        
        int presentationCountBefore = activityDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createPartition()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPartition,
                tool,
                new NewPartitionDTO(activityDiagram.getId(), action.getID(), "", "Test Partition", false),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The super partition (ID: " + action.getID() + ", type: Action) is not a partition."));
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, activityDiagram.getPresentations().length);
    }
    
    @Test
    void createPartition_ng_previousNotPartition() throws Exception {
        // Create activity diagram
        ActivityDiagramEditor activityDiagramEditor = projectAccessor.getDiagramEditorFactory().getActivityDiagramEditor();
        IActivityDiagram activityDiagram = transactionSupport.call(() ->
            activityDiagramEditor.createActivityDiagram(projectAccessor.getProject(), "Partition Fixture"));
        activityDiagramEditor.setDiagram(activityDiagram);
        
        // Create action
        INodePresentation action = transactionSupport.call(() -> activityDiagramEditor.createAction("Fixture Action", new Point2D.Double(800, 300)));
        
        int presentationCountBefore = activityDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createPartition()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPartition,
                tool,
                new NewPartitionDTO(activityDiagram.getId(), "", action.getID(), "Test Partition", false),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The previous partition (ID: " + action.getID() + ", type: Action) is not a partition."));
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, activityDiagram.getPresentations().length);
    }
    
    @Test
    void createPartition_ng_superNotOnTargetDiagram() throws Exception {
        // Create activity diagram
        ActivityDiagramEditor activityDiagramEditor = projectAccessor.getDiagramEditorFactory().getActivityDiagramEditor();
        IActivityDiagram activityDiagram = transactionSupport.call(() ->
            activityDiagramEditor.createActivityDiagram(projectAccessor.getProject(), "Partition Fixture"));
        
        // Create another activity diagram
        IActivityDiagram anotherActivityDiagram = transactionSupport.call(() ->
            activityDiagramEditor.createActivityDiagram(projectAccessor.getProject(), "Another Partition Fixture"));
        activityDiagramEditor.setDiagram(anotherActivityDiagram);
        
        // Create partition
        INodePresentation partitionP1 = transactionSupport.call(() -> activityDiagramEditor.createPartition(null, null, "P1", false));
        
        int presentationCountBefore = activityDiagram.getPresentations().length;
        int anotherPresentationCountBefore = anotherActivityDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createPartition()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPartition,
                tool,
                new NewPartitionDTO(activityDiagram.getId(), partitionP1.getID(), "", "Test Partition", false),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The super partition (ID: " + partitionP1.getID() + ") is not on the target activity diagram 'Partition Fixture'"));
        assertTrue(exception.getCause().getMessage().contains("'Another Partition Fixture'"));
        
        // Check that nothing was drawn on either diagram
        assertEquals(presentationCountBefore, activityDiagram.getPresentations().length);
        assertEquals(anotherPresentationCountBefore, anotherActivityDiagram.getPresentations().length);
    }
    
    @Test
    void createPartition_ng_previousNotOnTargetDiagram() throws Exception {
        // Create activity diagram
        ActivityDiagramEditor activityDiagramEditor = projectAccessor.getDiagramEditorFactory().getActivityDiagramEditor();
        IActivityDiagram activityDiagram = transactionSupport.call(() ->
            activityDiagramEditor.createActivityDiagram(projectAccessor.getProject(), "Partition Fixture"));
        
        // Create another activity diagram
        IActivityDiagram anotherActivityDiagram = transactionSupport.call(() ->
            activityDiagramEditor.createActivityDiagram(projectAccessor.getProject(), "Another Partition Fixture"));
        activityDiagramEditor.setDiagram(anotherActivityDiagram);
        
        // Create partition
        INodePresentation partitionP1 = transactionSupport.call(() -> activityDiagramEditor.createPartition(null, null, "P1", false));
        
        int presentationCountBefore = activityDiagram.getPresentations().length;
        int anotherPresentationCountBefore = anotherActivityDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createPartition()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPartition,
                tool,
                new NewPartitionDTO(activityDiagram.getId(), "", partitionP1.getID(), "Test Partition", false),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The previous partition (ID: " + partitionP1.getID() + ") is not on the target activity diagram 'Partition Fixture'"));
        assertTrue(exception.getCause().getMessage().contains("'Another Partition Fixture'"));
        
        // Check that nothing was drawn on either diagram
        assertEquals(presentationCountBefore, activityDiagram.getPresentations().length);
        assertEquals(anotherPresentationCountBefore, anotherActivityDiagram.getPresentations().length);
    }
    
    @Test
    void createPartition_ng_superOrientationMismatch() throws Exception {
        // Create activity diagram
        ActivityDiagramEditor activityDiagramEditor = projectAccessor.getDiagramEditorFactory().getActivityDiagramEditor();
        IActivityDiagram activityDiagram = transactionSupport.call(() ->
            activityDiagramEditor.createActivityDiagram(projectAccessor.getProject(), "Partition Fixture"));
        activityDiagramEditor.setDiagram(activityDiagram);
        
        // Create partitions
        INodePresentation partitionP1 = transactionSupport.call(() -> activityDiagramEditor.createPartition(null, null, "P1", false));
        INodePresentation partitionP2 = transactionSupport.call(() -> activityDiagramEditor.createPartition(null, partitionP1, "P2", false));
        
        int presentationCountBefore = activityDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createPartition()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPartition,
                tool,
                new NewPartitionDTO(activityDiagram.getId(), partitionP2.getID(), "", "Test Partition", true),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The super partition 'P2' (ID: " + partitionP2.getID() + ") is vertical, but isHorizontal specifies a horizontal partition."));
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, activityDiagram.getPresentations().length);
    }
    
    @Test
    void createPartition_ng_previousOrientationMismatch() throws Exception {
        // Create activity diagram
        ActivityDiagramEditor activityDiagramEditor = projectAccessor.getDiagramEditorFactory().getActivityDiagramEditor();
        IActivityDiagram activityDiagram = transactionSupport.call(() ->
            activityDiagramEditor.createActivityDiagram(projectAccessor.getProject(), "Partition Fixture"));
        activityDiagramEditor.setDiagram(activityDiagram);
        
        // Create partition
        INodePresentation partitionP1 = transactionSupport.call(() -> activityDiagramEditor.createPartition(null, null, "P1", false));
        
        int presentationCountBefore = activityDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createPartition()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPartition,
                tool,
                new NewPartitionDTO(activityDiagram.getId(), "", partitionP1.getID(), "Test Partition", true),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The previous partition 'P1' (ID: " + partitionP1.getID() + ") is vertical, but isHorizontal specifies a horizontal partition."));
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, activityDiagram.getPresentations().length);
    }
    
    @Test
    void createPartition_ng_previousNotSubPartitionOfSuper() throws Exception {
        // Create activity diagram
        ActivityDiagramEditor activityDiagramEditor = projectAccessor.getDiagramEditorFactory().getActivityDiagramEditor();
        IActivityDiagram activityDiagram = transactionSupport.call(() ->
            activityDiagramEditor.createActivityDiagram(projectAccessor.getProject(), "Partition Fixture"));
        activityDiagramEditor.setDiagram(activityDiagram);
        
        // Create partitions
        INodePresentation partitionP1 = transactionSupport.call(() -> activityDiagramEditor.createPartition(null, null, "P1", false));
        INodePresentation partitionP2 = transactionSupport.call(() -> activityDiagramEditor.createPartition(null, partitionP1, "P2", false));
        
        int presentationCountBefore = activityDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createPartition()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPartition,
                tool,
                new NewPartitionDTO(activityDiagram.getId(), partitionP2.getID(), partitionP1.getID(), "Test Partition", false),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The previous partition 'P1' (ID: " + partitionP1.getID() + ") is not a sub partition of the super partition 'P2' (ID: " + partitionP2.getID() + ")."));
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, activityDiagram.getPresentations().length);
    }
    
    @Test
    void createPartition_ng_previousIsDimension() throws Exception {
        // Create activity diagram
        ActivityDiagramEditor activityDiagramEditor = projectAccessor.getDiagramEditorFactory().getActivityDiagramEditor();
        IActivityDiagram activityDiagram = transactionSupport.call(() ->
            activityDiagramEditor.createActivityDiagram(projectAccessor.getProject(), "Partition Fixture"));
        activityDiagramEditor.setDiagram(activityDiagram);
        
        // Create partition
        INodePresentation partitionP1 = transactionSupport.call(() -> activityDiagramEditor.createPartition(null, null, "P1", false));
        
        // Get dimension
        // Astah creates the dimension to hold the top-level partitions
        IPresentation dimension = ((IPartition) partitionP1.getModel()).getSuperPartition().getPresentations()[0];
        
        int presentationCountBefore = activityDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createPartition()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPartition,
                tool,
                new NewPartitionDTO(activityDiagram.getId(), "", dimension.getID(), "Test Partition", false),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The previous partition (ID: " + dimension.getID() + ") is the dimension that Astah creates to hold the partitions of one orientation."));
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, activityDiagram.getPresentations().length);
    }
    
    @Test
    void createPin_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Get class
        IClass class_ = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Foo");
        
        // Get parent action
        INodePresentation parentAction = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Action",
            "Action0");
        
        // Create input DTO
        NewPinWithBaseClassAndParentActionDTO inputDTO = new NewPinWithBaseClassAndParentActionDTO(
            activityDiagram.getId(),
            class_.getId(),
            parentAction.getID(),
            "Test Pin",
            true,
            250,
            350);
        
        // ----------------------------------------
        // Call createPin()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createPin,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createPin_ok_emptyName() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Get class
        IClass class_ = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Foo");
        
        // Get parent action
        INodePresentation parentAction = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Action",
            "Action0");
        
        // Create input DTO
        NewPinWithBaseClassAndParentActionDTO inputDTO = new NewPinWithBaseClassAndParentActionDTO(
            activityDiagram.getId(),
            class_.getId(),
            parentAction.getID(),
            "",
            true,
            250,
            350);
        
        // ----------------------------------------
        // Call createPin()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createPin,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check that the pin is created without a name and is shown by its base class only
        assertEquals("", outputDTO.presentation().correspondingModelElement().name());
        assertEquals(" : Foo", outputDTO.presentation().label());
    }
    
    @Test
    void createPin_ng_parentNotAction() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Get class
        IClass class_ = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Foo");
        
        // Get partition
        INodePresentation partition = (INodePresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Partition",
            "Partition2");
        
        int presentationCountBefore = activityDiagram.getPresentations().length;
        
        // ----------------------------------------
        // Call createPin()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                createPin,
                tool,
                new NewPinWithBaseClassAndParentActionDTO(activityDiagram.getId(), class_.getId(), partition.getID(), "Test Pin", true, 250, 350),
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The parent action (ID: " + partition.getID() + ") must be the presentation of an action (actual type: Partition)."), exception.getCause().getMessage());
        
        // Check that nothing was drawn on the diagram
        assertEquals(presentationCountBefore, activityDiagram.getPresentations().length);
    }
    
    @Test
    void createProcess_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Create input DTO
        NewProcessDTO inputDTO = new NewProcessDTO(
            activityDiagram.getId(),
            "Test Process",
            300,
            400);
        
        // ----------------------------------------
        // Call createProcess()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createProcess,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void createSendSignalAction_ok() throws Exception {
        // Get activity diagram
        IActivityDiagram activityDiagram = (IActivityDiagram) TestSupport.instance().getNamedElementByClassAndName(
            IActivityDiagram.class,
            "Activity Diagram0");
        
        // Create input DTO
        NewSendSignalActionDTO inputDTO = new NewSendSignalActionDTO(
            activityDiagram.getId(),
            "Test Send Signal Action",
            260,
            360);
        
        // ----------------------------------------
        // Call createSendSignalAction()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            createSendSignalAction,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
}

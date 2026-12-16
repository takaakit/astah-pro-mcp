package com.astahpromcp.tool.astah.pro.editor;

import com.astahpromcp.tool.astah.pro.AstahToolProvider;
import com.astahpromcp.tool.ToolDefinition;
import com.astahpromcp.tool.ToolSupport;
import com.astahpromcp.tool.astah.pro.AstahElementType;
import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewLinkPresentationDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewNestingLinkPresentationDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewNodePresentationDTO;
import com.astahpromcp.tool.astah.pro.image.ImageCaptureSupport;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.LinkPresentationDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.assembler.LinkPresentationDTOAssembler;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.NodePresentationDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.assembler.NodePresentationDTOAssembler;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.change_vision.jude.api.inf.editor.DiagramEditor;
import com.change_vision.jude.api.inf.editor.StructureDiagramEditor;
import com.change_vision.jude.api.inf.exception.InvalidEditingException;
import com.change_vision.jude.api.inf.model.IDiagram;
import com.change_vision.jude.api.inf.model.IElement;
import com.change_vision.jude.api.inf.model.IUseCaseDiagram;
import com.change_vision.jude.api.inf.presentation.ILinkPresentation;
import com.change_vision.jude.api.inf.presentation.INodePresentation;
import com.change_vision.jude.api.inf.presentation.PresentationPropertyConstants.Key;
import com.change_vision.jude.api.inf.presentation.PresentationPropertyConstants.Value;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;

import java.awt.geom.Point2D;
import java.util.List;

// Tools definition for the following Astah API.
//   https://members.change-vision.com/javadoc/astah-api/latest/api/en/doc/javadoc/com/change_vision/jude/api/inf/editor/StructureDiagramEditor.html
@Slf4j
public class StructureDiagramEditorTool extends AstahToolProvider {
    
    private final ProjectAccessor projectAccessor;
    private final TransactionSupport txnAstah;
    private final AstahProToolSupport astahProToolSupport;
    private final DiagramEditorSupport diagramEditorSupport;
    private final ImageCaptureSupport imageCaptureSupport;
    
    public StructureDiagramEditorTool(ProjectAccessor projectAccessor, TransactionSupport transactionSupport, AstahProToolSupport astahProToolSupport, DiagramEditorSupport diagramEditorSupport, ImageCaptureSupport imageCaptureSupport) {
        this.projectAccessor = projectAccessor;
        this.txnAstah = transactionSupport;
        this.astahProToolSupport = astahProToolSupport;
        this.diagramEditorSupport = diagramEditorSupport;
        this.imageCaptureSupport = imageCaptureSupport;
    }
    
    @Override
    protected List<ToolDefinition> createTools() {
        return List.of(
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "create_node_prst_on_dgm",
                "Create a new node presentation of the specified element (specified by ID) on the specified diagram (specified by ID), and return the newly created node presentation along with the updated diagram image in low resolution.",
                this::createNodePresentation,
                NewNodePresentationDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "create_link_prst_on_dgm",
                "Create a new link presentation between the specified source node presentation (specified by ID) and the specified target node presentation (specified by ID) on the specified diagram (specified by ID), and return the newly created link presentation along with the updated diagram image in low resolution.",
                this::createLinkPresentation,
                NewLinkPresentationDTO.class,
                LinkPresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "create_nesting_link_prst_on_dgm",
                "Create a new link presentation that indicates nesting (\"circle-plus\" notation) between the specified parent node presentation (specified by ID) and the specified child node presentation (specified by ID) on the specified diagram (specified by ID), and return the newly created link presentation along with the updated diagram image in low resolution. For example, use this tool to draw nested relationships between requirements in a requirements diagram.",
                this::createNestingLinkPresentation,
                NewNestingLinkPresentationDTO.class,
                LinkPresentationDTO.class)
        );
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> createNodePresentation(NewNodePresentationDTO param) throws Exception {
        IElement astahElement = astahProToolSupport.getElement(param.targetElementId());
        IDiagram astahStructureDiagram = astahProToolSupport.getDiagram(param.targetDiagramId());
        
        StructureDiagramEditor structureDiagramEditor = structureDiagramEditorFor(astahStructureDiagram, astahElement);
        
        INodePresentation astahNodePresentation = txnAstah.call(() -> {
            INodePresentation nodePresentation = structureDiagramEditor.createNodePresentation(
                astahElement,
                new Point2D.Double(
                        param.locationX(),
                        param.locationY()));
            Point2D createdAt = nodePresentation.getLocation();
            
            // Use normal notation (e.g., interfaces as rectangles), except for actors on Use Case diagrams.
            if (astahElement.hasStereotype("actor") && astahStructureDiagram instanceof IUseCaseDiagram) {
                nodePresentation.setProperty(
                    Key.NOTATION_TYPE,
                    Value.NOTATION_TYPE_ICON);
            } else {
                nodePresentation.setProperty(
                    Key.NOTATION_TYPE,
                    Value.NOTATION_TYPE_NORMAL);
            }
            
            // Workaround: switching an icon (such as the lollipop of an interface, or an actor on a class diagram) to normal notation resizes the presentation around the centre of the icon, which moves its top-left corner away from the given point. So put it back where it was created. A presentation whose notation did not change has not moved, and is left alone.
            if (!nodePresentation.getLocation().equals(createdAt)) {
                nodePresentation.setLocation(createdAt);
            }
            return nodePresentation;
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahNodePresentation);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<LinkPresentationDTO, List<McpSchema.Content>> createLinkPresentation(NewLinkPresentationDTO param) throws Exception {
        IDiagram astahStructureDiagram = astahProToolSupport.getDiagram(param.targetDiagramId());
        IElement astahElement = astahProToolSupport.getElement(param.targetElementId());
        INodePresentation astahSourceNode = astahProToolSupport.getNodePresentationOnTargetDiagram(param.sourceNodePresentationId(), "source node presentation", astahStructureDiagram);
        INodePresentation astahTargetNode = astahProToolSupport.getNodePresentationOnTargetDiagram(param.targetNodePresentationId(), "target node presentation", astahStructureDiagram);
        
        StructureDiagramEditor structureDiagramEditor = structureDiagramEditorFor(astahStructureDiagram, astahElement);
        
        ILinkPresentation astahLinkPresentation = txnAstah.call(() -> {
            return structureDiagramEditor.createLinkPresentation(astahElement, astahSourceNode, astahTargetNode);
        });
        
        LinkPresentationDTO dto = LinkPresentationDTOAssembler.toDTO(astahLinkPresentation);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<LinkPresentationDTO, List<McpSchema.Content>> createNestingLinkPresentation(NewNestingLinkPresentationDTO param) throws Exception {
        IDiagram astahStructureDiagram = astahProToolSupport.getDiagram(param.targetDiagramId());
        INodePresentation astahParentNode = astahProToolSupport.getNodePresentationOnTargetDiagram(param.parentNodePresentationId(), "parent node presentation", astahStructureDiagram);
        INodePresentation astahChildNode = astahProToolSupport.getNodePresentationOnTargetDiagram(param.childNodePresentationId(), "child node presentation", astahStructureDiagram);
        
        // A nesting link draws no model element of its own
        StructureDiagramEditor structureDiagramEditor = structureDiagramEditorFor(astahStructureDiagram, null);
        
        ILinkPresentation astahLinkPresentation = txnAstah.call(() -> {
            return structureDiagramEditor.createContainmentLinkPresentation(astahParentNode, astahChildNode);
        });
        
        LinkPresentationDTO dto = LinkPresentationDTOAssembler.toDTO(astahLinkPresentation);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    // The editor that draws presentations on the diagram. Only the editors of class, use case, component, deployment, composite structure and requirement diagrams are structure diagram editors, so any other diagram fails with an error naming the tool functions to use instead. astahElement is null when the presentation draws no model element of its own.
    private StructureDiagramEditor structureDiagramEditorFor(IDiagram astahDiagram, IElement astahElement) throws InvalidEditingException {
        DiagramEditor diagramEditor;
        try {
            diagramEditor = diagramEditorSupport.getCorrespondingDiagramEditor(astahDiagram, astahElement);
        } catch (Exception e) {
            throw new RuntimeException("Failed to get structure diagram editor.", e);
        }
        
        if (!(diagramEditor instanceof StructureDiagramEditor structureDiagramEditor)) {
            throw new IllegalArgumentException(String.format(
                "The target diagram '%s' (ID: %s, type: %s) is not supported. This tool function draws on class, use case, component, deployment, composite structure, and requirement diagrams only. On other diagrams, use the tool functions for that diagram type, such as 'create_lifeline' and 'create_msg' on a sequence diagram, 'create_state' and 'create_transition' on a state machine diagram, 'create_act' and 'create_flow' on an activity diagram, or 'create_topic' on a mind map.",
                astahDiagram.getName(), astahDiagram.getId(), AstahElementType.getCorrespondingType(astahDiagram).typeName));
        }
        
        structureDiagramEditor.setDiagram(astahDiagram);
        return structureDiagramEditor;
    }
}

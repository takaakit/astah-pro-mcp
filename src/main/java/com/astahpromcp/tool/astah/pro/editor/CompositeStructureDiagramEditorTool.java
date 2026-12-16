package com.astahpromcp.tool.astah.pro.editor;

import com.astahpromcp.tool.astah.pro.AstahToolProvider;
import com.astahpromcp.tool.ToolDefinition;
import com.astahpromcp.tool.ToolSupport;
import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewDiagramInPackageDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewPartPresentationDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewPortPresentationDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewProvidedInterfacePresentationDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewRequiredInterfacePresentationDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewStructuredClassPresentationDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.ShowInterfacePresentationsOfPortDTO;
import com.astahpromcp.tool.astah.pro.image.ImageCaptureSupport;
import com.astahpromcp.tool.astah.pro.model.outputdto.DiagramDTO;
import com.astahpromcp.tool.astah.pro.model.outputdto.assembler.DiagramDTOAssembler;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.LinkPresentationDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.NodePresentationDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.PresentationDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.PresentationDTO.Type;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.PresentationListDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.assembler.LinkPresentationDTOAssembler;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.assembler.NodePresentationDTOAssembler;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.assembler.PresentationDTOAssembler;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.change_vision.jude.api.inf.editor.CompositeStructureDiagramEditor;
import com.change_vision.jude.api.inf.model.IAttribute;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.model.ICompositeStructureDiagram;
import com.change_vision.jude.api.inf.model.IElement;
import com.change_vision.jude.api.inf.model.IGeneralization;
import com.change_vision.jude.api.inf.model.INamedElement;
import com.change_vision.jude.api.inf.model.IPackage;
import com.change_vision.jude.api.inf.model.IPort;
import com.change_vision.jude.api.inf.presentation.ILinkPresentation;
import com.change_vision.jude.api.inf.presentation.INodePresentation;
import com.change_vision.jude.api.inf.presentation.IPresentation;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;

import java.awt.geom.Point2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Tools definition for the following Astah API.
//   https://members.change-vision.com/javadoc/astah-api/latest/api/en/doc/javadoc/com/change_vision/jude/api/inf/editor/CompositeStructureDiagramEditor.html
@Slf4j
public class CompositeStructureDiagramEditorTool extends AstahToolProvider {
    
    private final ProjectAccessor projectAccessor;
    private final TransactionSupport txnAstah;
    private final CompositeStructureDiagramEditor compositeStructureDiagramEditor;
    private final AstahProToolSupport astahProToolSupport;
    private final ImageCaptureSupport imageCaptureSupport;
    
    public CompositeStructureDiagramEditorTool(ProjectAccessor projectAccessor, TransactionSupport transactionSupport, CompositeStructureDiagramEditor compositeStructureDiagramEditor, AstahProToolSupport astahProToolSupport, ImageCaptureSupport imageCaptureSupport) {
        this.projectAccessor = projectAccessor;
        this.txnAstah = transactionSupport;
        this.compositeStructureDiagramEditor = compositeStructureDiagramEditor;
        this.astahProToolSupport = astahProToolSupport;
        this.imageCaptureSupport = imageCaptureSupport;
    }
    
    @Override
    protected List<ToolDefinition> createTools() {
        return List.of(
            ToolSupport.toolDefinitionReturningDto(
                "create_composite_structure_dgm",
                "Create a new composite structure diagram under the specified package (specified by ID), and return the newly created model element of the composite structure diagram.",
                this::createCompositeStructureDiagram,
                NewDiagramInPackageDTO.class,
                DiagramDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "create_port_prst",
                "Create a new port presentation of the specified port (specified by ID) on the specified part (specified by presentation ID) or structured class (specified by presentation ID) at the specified point (specified by x and y coordinates) on the specified composite structure diagram (specified by ID), and return the newly created node presentation of the port along with the updated diagram image in low resolution.",
                this::createPortPresentation,
                NewPortPresentationDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "create_provided_interface_prst",
                "Create a new provided interface presentation of the specified interface (specified by ID) for the specified port (specified by presentation ID) or part (specified by presentation ID) at the specified point (specified by x and y coordinates) on the specified composite structure diagram (specified by ID), and return the newly created node presentation of the provided interface along with the updated diagram image in low resolution. Note that if the specified interface is already a provided interface of the specified port or part, only the interface symbol is placed and no line connecting it to the port or part is drawn.",
                this::createProvidedInterfacePresentation,
                NewProvidedInterfacePresentationDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "create_required_interface_prst",
                "Create a new required interface presentation of the specified interface (specified by ID) for the specified port (specified by presentation ID) or part (specified by presentation ID) at the specified point (specified by x and y coordinates) on the specified composite structure diagram (specified by ID), and return the newly created node presentation of the required interface along with the updated diagram image in low resolution. Note that if the specified interface is already a required interface of the specified port or part, only the interface symbol is placed and no line connecting it to the port or part is drawn.",
                this::createRequiredInterfacePresentation,
                NewRequiredInterfacePresentationDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "create_structured_class_prst",
                "Create a new structured class presentation of the specified class (specified by ID) at the specified point (specified by x and y coordinates) on the specified composite structure diagram (specified by ID), and return the newly created node presentation of the structured class along with the updated diagram image in low resolution. Since a structured class presentation cannot be shrunk once it has part presentations inside, use other tool function to set its width and height before creating part presentations.",
                this::createStructuredClassPresentation,
                NewStructuredClassPresentationDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "create_part_prst",
                "Create a new part presentation of the specified attribute (specified by ID) inside the specified parent structured class presentation (specified by ID) at the specified point (specified by x and y coordinates) on the specified composite structure diagram (specified by ID), and return the newly created node presentation of the part along with the updated diagram image in low resolution. Since the specified point is an absolute coordinate on the diagram, specify a point inside the parent structured class presentation; otherwise the parent is automatically enlarged to enclose the part. Only one part presentation of the same attribute can be drawn inside the same parent structured class presentation.",
                this::createPartPresentation,
                NewPartPresentationDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "show_interface_prsts_of_port",
                "Show the provided and required interfaces that the specified port (specified by presentation ID) already has, as interface presentations connected to the port at the specified point (specified by x and y coordinates) on the specified composite structure diagram (specified by ID), and return the newly created presentations along with the updated diagram image in low resolution. Since all the interface symbols are placed at the same point, use other tool function to move each of them afterwards. Note that nothing is created when the port has no interfaces or when its interfaces are already shown on the diagram.",
                this::showInterfacePresentationsOfPort,
                ShowInterfacePresentationsOfPortDTO.class,
                PresentationListDTO.class)
        );
    }
    
    private DiagramDTO createCompositeStructureDiagram(NewDiagramInPackageDTO param) throws Exception {
        IPackage astahPackage = astahProToolSupport.getPackage(param.targetPackageId());
        
        ICompositeStructureDiagram createdAstahCompositeStructureDiagram = txnAstah.call(() -> {
            return compositeStructureDiagramEditor.createCompositeStructureDiagram(astahPackage, param.newDiagramName());
        });
        
        return DiagramDTOAssembler.toDTO(createdAstahCompositeStructureDiagram);
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> createPortPresentation(NewPortPresentationDTO param) throws Exception {
        ICompositeStructureDiagram astahCompositeStructureDiagram = astahProToolSupport.getCompositeStructureDiagram(param.targetCompositeStructureDiagramId());
        INodePresentation astahTargetNodePresentation = astahProToolSupport.getNodePresentationOnTargetDiagram(
            param.targetNodePresentationId(),
            "target node presentation",
            astahCompositeStructureDiagram,
            Type.STRUCTURED_CLASS.typeName,
            Type.PART.typeName);
        IPort astahPort = astahProToolSupport.getPort(param.targetPortId());
        requirePortOfDrawnClass(astahTargetNodePresentation, astahPort);
        
        compositeStructureDiagramEditor.setDiagram(astahCompositeStructureDiagram);
        
        INodePresentation astahNodePresentation = txnAstah.call(() -> {
            return compositeStructureDiagramEditor.createPortPresentation(
                astahTargetNodePresentation,
                astahPort,
                new Point2D.Double(
                    param.locationX(),
                    param.locationY()));
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahNodePresentation);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetCompositeStructureDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    // Fail unless the port belongs to the class that the structured class or part presentation draws. A port that a superclass owns is inherited by the class, so it is accepted as well.
    private static void requirePortOfDrawnClass(INodePresentation astahTargetNodePresentation, IPort astahPort) {
        IElement astahTargetModel = astahTargetNodePresentation.getModel();
        IClass astahDrawnClass;
        String drawnClassDescription;
        if (astahTargetModel instanceof IAttribute astahPart) {
            // A part draws an attribute, and shows the ports of the attribute's type
            astahDrawnClass = astahPart.getType();
            if (astahDrawnClass == null) {
                throw new IllegalArgumentException(String.format(
                    "The target part '%s' (ID: %s) has no type, so it has no ports. Set the type of the part first.",
                    astahPart.getName(), astahTargetNodePresentation.getID()));
            }
            drawnClassDescription = String.format(
                "the type '%s' (ID: %s) of the target part '%s' (ID: %s)",
                astahDrawnClass.getName(), astahDrawnClass.getId(), astahPart.getName(), astahTargetNodePresentation.getID());
        } else if (astahTargetModel instanceof IClass astahStructuredClass) {
            astahDrawnClass = astahStructuredClass;
            drawnClassDescription = String.format(
                "the class '%s' (ID: %s) of the target structured class (ID: %s)",
                astahDrawnClass.getName(), astahDrawnClass.getId(), astahTargetNodePresentation.getID());
        } else {
            // The presentation types a port can be drawn on have been checked already
            return;
        }
        
        IElement astahPortOwner = astahPort.getOwner();
        if (isClassOrOneOfItsSuperclasses(astahPortOwner, astahDrawnClass)) {
            return;
        }
        
        throw new IllegalArgumentException(String.format(
            "The port '%s' (ID: %s) is owned by %s, which is neither %s nor one of its superclasses. Pass a port of that class, or the presentation of a structured class or part whose class has the port.",
            astahPort.getName(), astahPort.getId(),
            astahPortOwner instanceof INamedElement astahNamedOwner
                ? String.format("'%s' (ID: %s)", astahNamedOwner.getName(), astahNamedOwner.getId())
                : "no class",
            drawnClassDescription));
    }
    
    // Walk up the generalizations from the class. A visited set keeps a cyclic generalization from looping.
    private static boolean isClassOrOneOfItsSuperclasses(IElement astahCandidate, IClass astahClass) {
        Set<IClass> astahVisitedClasses = new HashSet<>();
        Deque<IClass> astahPendingClasses = new ArrayDeque<>();
        astahPendingClasses.push(astahClass);
        while (!astahPendingClasses.isEmpty()) {
            IClass astahCurrentClass = astahPendingClasses.pop();
            if (!astahVisitedClasses.add(astahCurrentClass)) {
                continue;
            }
            if (astahCurrentClass.equals(astahCandidate)) {
                return true;
            }
            for (IGeneralization astahGeneralization : astahCurrentClass.getGeneralizations()) {
                if (astahGeneralization.getSuperType() != null) {
                    astahPendingClasses.push(astahGeneralization.getSuperType());
                }
            }
        }
        return false;
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> createProvidedInterfacePresentation(NewProvidedInterfacePresentationDTO param) throws Exception {
        ICompositeStructureDiagram astahCompositeStructureDiagram = astahProToolSupport.getCompositeStructureDiagram(param.targetCompositeStructureDiagramId());
        
        INodePresentation astahTargetNodePresentation = astahProToolSupport.getNodePresentation(param.targetNodePresentationId());
        if (!Type.PORT.matches(astahTargetNodePresentation.getType()) && !Type.PART.matches(astahTargetNodePresentation.getType())) {
            throw new IllegalArgumentException(String.format(
                "Target node for provided interface presentation must be one of the following node presentation types: Port, or Part (actual type: %s).",
                astahTargetNodePresentation.getType()));
        }

        AstahProToolSupport.requireOnTargetDiagram(
            astahTargetNodePresentation,
            "target node presentation",
            astahCompositeStructureDiagram);
        
        IClass astahInterface = astahProToolSupport.getInterface(param.targetInterfaceId());
        
        compositeStructureDiagramEditor.setDiagram(astahCompositeStructureDiagram);
        
        INodePresentation astahNodePresentation = txnAstah.call(() -> {
            return compositeStructureDiagramEditor.createProvidedInterfacePresentation(
                astahTargetNodePresentation,
                astahInterface,
                new Point2D.Double(
                    param.locationX(),
                    param.locationY()));
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahNodePresentation);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetCompositeStructureDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> createRequiredInterfacePresentation(NewRequiredInterfacePresentationDTO param) throws Exception {
        ICompositeStructureDiagram astahCompositeStructureDiagram = astahProToolSupport.getCompositeStructureDiagram(param.targetCompositeStructureDiagramId());
        
        INodePresentation astahTargetNodePresentation = astahProToolSupport.getNodePresentation(param.targetNodePresentationId());
        if (!Type.PORT.matches(astahTargetNodePresentation.getType()) && !Type.PART.matches(astahTargetNodePresentation.getType())) {
            throw new IllegalArgumentException(String.format(
                "Target node for required interface presentation must be one of the following node presentation types: Port, or Part (actual type: %s).",
                astahTargetNodePresentation.getType()));
        }

        AstahProToolSupport.requireOnTargetDiagram(
            astahTargetNodePresentation,
            "target node presentation",
            astahCompositeStructureDiagram);
        
        IClass astahInterface = astahProToolSupport.getInterface(param.targetInterfaceId());
        
        compositeStructureDiagramEditor.setDiagram(astahCompositeStructureDiagram);
        
        INodePresentation astahNodePresentation = txnAstah.call(() -> {
            return compositeStructureDiagramEditor.createRequiredInterfacePresentation(
                astahTargetNodePresentation,
                astahInterface,
                new Point2D.Double(
                    param.locationX(),
                    param.locationY()));
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahNodePresentation);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetCompositeStructureDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> createStructuredClassPresentation(NewStructuredClassPresentationDTO param) throws Exception {
        ICompositeStructureDiagram astahCompositeStructureDiagram = astahProToolSupport.getCompositeStructureDiagram(param.targetCompositeStructureDiagramId());
        IClass astahClass = astahProToolSupport.getClass(param.targetClassId());
        
        compositeStructureDiagramEditor.setDiagram(astahCompositeStructureDiagram);
        
        INodePresentation astahNodePresentation = txnAstah.call(() -> {
            return compositeStructureDiagramEditor.createStructuredClassPresentation(
                astahClass,
                new Point2D.Double(
                    param.locationX(),
                    param.locationY()));
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahNodePresentation);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetCompositeStructureDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> createPartPresentation(NewPartPresentationDTO param) throws Exception {
        ICompositeStructureDiagram astahCompositeStructureDiagram = astahProToolSupport.getCompositeStructureDiagram(param.targetCompositeStructureDiagramId());
        
        // IPort extends IAttribute, so a port is accepted here and drawn as a part box instead of a port.
        IAttribute astahAttribute = astahProToolSupport.getAttribute(param.targetAttributeId());
        if (astahAttribute instanceof IPort) {
            throw new IllegalArgumentException("Target attribute for part presentation must not be a port.");
        }
        
        INodePresentation astahParentNodePresentation = astahProToolSupport.getNodePresentation(param.parentNodePresentationId());
        if (!Type.STRUCTURED_CLASS.matches(astahParentNodePresentation.getType())) {
            throw new IllegalArgumentException("Parent node for part presentation must be one of the following node presentation types: StructuredClass.");
        }
        AstahProToolSupport.requireOnTargetDiagram(
            astahParentNodePresentation,
            "parent node presentation",
            astahCompositeStructureDiagram);
        
        // Nothing is added to the diagram and no error is raised when the parent structured class does not own the attribute.
        IElement astahParentModel = astahParentNodePresentation.getModel();
        if (astahParentModel == null || !astahParentModel.equals(astahAttribute.getOwner())) {
            throw new IllegalArgumentException("Target attribute for part presentation must be owned by the class that the parent node presentation represents.");
        }
        
        // Astah silently discards a second part presentation of the same attribute inside the same parent when the transaction is committed, and still returns it as if it had been created.
        for (IPresentation astahExistingPresentation : astahAttribute.getPresentations()) {
            if (astahExistingPresentation instanceof INodePresentation astahExistingNodePresentation
                    && Type.PART.matches(astahExistingNodePresentation.getType())
                    && astahParentNodePresentation.equals(astahExistingNodePresentation.getParent())) {
                throw new IllegalArgumentException("A part presentation (ID: " + astahExistingNodePresentation.getID() + ") of the target attribute already exists inside the parent structured class presentation. Only one part presentation of the same attribute can be drawn inside the same parent, so use the existing one.");
            }
        }
        
        compositeStructureDiagramEditor.setDiagram(astahCompositeStructureDiagram);
        
        INodePresentation astahNodePresentation = txnAstah.call(() -> {
            return compositeStructureDiagramEditor.createStructuredClassPresentation(
                astahAttribute,
                astahParentNodePresentation,
                new Point2D.Double(
                    param.locationX(),
                    param.locationY()));
        });
        
        // Safety net for any other case in which Astah discards the part presentation on commit: it then belongs to no diagram and its ID cannot be resolved.
        if (astahNodePresentation.getDiagram() == null) {
            throw new IllegalStateException("Astah discarded the part presentation when the edit was committed, so nothing was added to the diagram. Check the part presentations of the target attribute that already exist on the diagram.");
        }
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahNodePresentation);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetCompositeStructureDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<PresentationListDTO, List<McpSchema.Content>> showInterfacePresentationsOfPort(ShowInterfacePresentationsOfPortDTO param) throws Exception {
        ICompositeStructureDiagram astahCompositeStructureDiagram = astahProToolSupport.getCompositeStructureDiagram(param.targetCompositeStructureDiagramId());
        
        INodePresentation astahNodePresentation = astahProToolSupport.getNodePresentation(param.targetNodePresentationId());
        if (!Type.PORT.matches(astahNodePresentation.getType())) {
            throw new IllegalArgumentException("Target node for showing interface presentations must be one of the following node presentation types: Port.");
        }
        // Checked before the presentations are counted, since the new ones would otherwise be sought on a diagram the port is not on
        AstahProToolSupport.requireOnTargetDiagram(
            astahNodePresentation,
            "target port presentation",
            astahCompositeStructureDiagram);
        
        compositeStructureDiagramEditor.setDiagram(astahCompositeStructureDiagram);
        
        Set<String> beforePresentationIds = new HashSet<>();
        for (IPresentation astahPresentation : AstahProToolSupport.getPresentationsOnDiagram(astahCompositeStructureDiagram)) {
            beforePresentationIds.add(astahPresentation.getID());
        }
        
        txnAstah.run(() -> {
            compositeStructureDiagramEditor.showInterfacePresentations(
                astahNodePresentation,
                new Point2D.Double(
                    param.locationX(),
                    param.locationY()));
        });
        
        // The newly created presentations
        List<PresentationDTO> presentationDTOs = new ArrayList<>();
        for (IPresentation astahPresentation : AstahProToolSupport.getPresentationsOnDiagram(astahCompositeStructureDiagram)) {
            if (!beforePresentationIds.contains(astahPresentation.getID())) {
                presentationDTOs.add(PresentationDTOAssembler.toDTO(astahPresentation));
            }
        }
        
        PresentationListDTO dto = new PresentationListDTO(presentationDTOs);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetCompositeStructureDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
}

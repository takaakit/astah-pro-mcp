package com.astahpromcp.tool.astah.pro.editor;

import com.astahpromcp.tool.astah.pro.AstahToolProvider;
import com.astahpromcp.tool.ToolDefinition;
import com.astahpromcp.tool.ToolSupport;
import com.astahpromcp.tool.common.ImageConvertSupport;
import com.astahpromcp.tool.common.ImageConvertSupport.ParsedSvg;
import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.editor.inputdto.ChangeToFloatingTopicDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.DeleteChildTopicsDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.DeleteImageFromTopicDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewDiagramInPackageDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewFloatingTopicDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.ChangeParentOfTopicDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.MoveTopicWithinSiblingOrderDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewLinkBetweenTopicsDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewPngOrJpgImageIntoTopicDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewSvgImageIntoTopicDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.NewTopicDTO;
import com.astahpromcp.tool.astah.pro.editor.inputdto.TopicWithBoundaryVisibilityDTO;
import com.astahpromcp.tool.astah.pro.image.ImageCaptureSupport;
import com.astahpromcp.tool.astah.pro.model.outputdto.DiagramDTO;
import com.astahpromcp.tool.astah.pro.model.outputdto.assembler.DiagramDTOAssembler;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.LinkPresentationDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.NodePresentationDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.PresentationDTO.Type;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.assembler.LinkPresentationDTOAssembler;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.assembler.NodePresentationDTOAssembler;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.change_vision.jude.api.inf.editor.MindmapEditor;
import com.change_vision.jude.api.inf.model.IMindMapDiagram;
import com.change_vision.jude.api.inf.model.IPackage;
import com.change_vision.jude.api.inf.presentation.ILinkPresentation;
import com.change_vision.jude.api.inf.presentation.INodePresentation;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;

import java.awt.*;
import java.awt.geom.Point2D;
import java.util.Arrays;
import java.util.List;

// Tools definition for the following Astah API.
//   https://members.change-vision.com/javadoc/astah-api/latest/api/en/doc/javadoc/com/change_vision/jude/api/inf/editor/MindmapEditor.html
@Slf4j
public class MindmapEditorTool extends AstahToolProvider {
    
    private final ProjectAccessor projectAccessor;
    private final TransactionSupport txnAstah;
    private final MindmapEditor mindmapEditor;
    private final AstahProToolSupport astahProToolSupport;
    private final ImageConvertSupport imageConvertSupport;
    private final ImageCaptureSupport imageCaptureSupport;
    
    public MindmapEditorTool(ProjectAccessor projectAccessor, TransactionSupport transactionSupport, MindmapEditor mindmapEditor, AstahProToolSupport astahProToolSupport, ImageConvertSupport imageConvertSupport, ImageCaptureSupport imageCaptureSupport) {
        this.projectAccessor = projectAccessor;
        this.txnAstah = transactionSupport;
        this.mindmapEditor = mindmapEditor;
        this.astahProToolSupport = astahProToolSupport;
        this.imageConvertSupport = imageConvertSupport;
        this.imageCaptureSupport = imageCaptureSupport;
    }
    
    @Override
    protected List<ToolDefinition> createTools() {
        return List.of(
            ToolSupport.toolDefinitionReturningDto(
                "create_mind_map_dgm",
                "Create a new mind map diagram under the specified package (specified by ID), and return the newly created model element of the mind map diagram. The diagram name is also used as the root topic label.",
                this::createMindmapDiagram,
                NewDiagramInPackageDTO.class,
                DiagramDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "change_to_floating_topic",
                "Change the specified topic (specified by presentation ID) to a floating topic on the specified mind map diagram (specified by ID), and return the node presentation of the changed topic along with the updated diagram image in low resolution. A floating topic is a separate topic from the root topic.",
                this::changeToFloatingTopic,
                ChangeToFloatingTopicDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "create_floating_topic",
                "Create a new floating topic at the specified point (specified by x and y coordinates) on the specified mind map diagram (specified by ID), and return the newly created node presentation of the floating topic along with the updated diagram image in low resolution. A floating topic is a separate topic from the root topic.",
                this::createFloatingTopic,
                NewFloatingTopicDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "create_topic",
                "Create a new topic under the specified parent topic (specified by presentation ID) on the specified mind map diagram (specified by ID), and return the newly created node presentation of the topic along with the updated diagram image in low resolution.",
                this::createTopic,
                NewTopicDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "create_link_between_topics",
                "Create a new link between the specified source topic (specified by presentation ID) and the specified target topic (specified by presentation ID) on the specified mind map diagram (specified by ID), and return the newly created link presentation of the link along with the updated diagram image in low resolution.",
                this::createTopicLink,
                NewLinkBetweenTopicsDTO.class,
                LinkPresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "change_parent_of_topic",
                "Change the parent topic (specified by presentation ID) on the specified topic (specified by presentation ID) on the specified mind map diagram (specified by ID), and return the node presentation of the changed topic along with the updated diagram image in low resolution.",
                this::changeParentOfTopic,
                ChangeParentOfTopicDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "move_topic_within_sibling_order",
                "Move the specified topic (specified by presentation ID) within the order of its sibling topics on the specified mind map diagram (specified by ID), and return the node presentation of the moved topic along with the updated diagram image in low resolution.",
                this::moveTopicWithinSiblingOrder,
                MoveTopicWithinSiblingOrderDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "insert_svg_img_into_topic",
                "Insert an SVG image (specified by SVG code) into the specified topic (specified by presentation ID) on the specified mind map diagram (specified by ID), and return the node presentation of the image-inserted topic along with the updated diagram image in low resolution.",
                this::insertSvgImageIntoTopic,
                NewSvgImageIntoTopicDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "insert_png_or_jpg_img_into_topic",
                "Insert a PNG or JPG image (specified by image URL) into the specified topic (specified by presentation ID) on the specified mind map diagram (specified by ID), and return the node presentation of the image-inserted topic along with the updated diagram image in low resolution.",
                this::insertPngOrJpgImageIntoTopic,
                NewPngOrJpgImageIntoTopicDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "delete_child_topics",
                "Delete the child topics of the specified topic (specified by presentation ID) from the specified mind map diagram (specified by ID), and return the node presentation of the parent topic information of the deleted child topics along with the updated diagram image in low resolution.",
                this::deleteChildTopics,
                DeleteChildTopicsDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "delete_img_from_topic",
                "Delete the image from the specified topic (specified by presentation ID) on the specified mind map diagram (specified by ID), and return the node presentation of the image-deleted topic along with the updated diagram image in low resolution.",
                this::deleteImageFromTopic,
                DeleteImageFromTopicDTO.class,
                NodePresentationDTO.class),
            
            ToolSupport.toolDefinitionReturningDtoAndContents(
                "set_boundary_of_topic",
                "Set the boundary visibility of the specified topic (specified by presentation ID) on the specified mind map diagram (specified by ID), and return the node presentation of the root topic within the set boundary along with the updated diagram image in low resolution. A boundary is an outline that collectively encloses a specific topic and its subordinate topics. It is used to make a particular group of topics stand out or to emphasize it. A boundary cannot be shown on the root topic of the diagram or on a floating topic.",
                this::setBoundaryOfTopic,
                TopicWithBoundaryVisibilityDTO.class,
                NodePresentationDTO.class)
        );
    }
    
    private DiagramDTO createMindmapDiagram(NewDiagramInPackageDTO param) throws Exception {
        IPackage astahPackage = astahProToolSupport.getPackage(param.targetPackageId());
        
        IMindMapDiagram createdAstahMindmapDiagram = txnAstah.call(() -> {
            return mindmapEditor.createMindmapDiagram(astahPackage, param.newDiagramName());
        });
        
        return DiagramDTOAssembler.toDTO(createdAstahMindmapDiagram);
    }
    
    // A topic on the target mind map diagram. MindmapEditor edits the mind map a topic is on, whichever diagram setDiagram() was given,
    // so a topic of another mind map would be changed while the call reported the target one.
    private INodePresentation getTopicOnTargetDiagram(String id, String role, IMindMapDiagram astahMindMapDiagram) {
        return astahProToolSupport.getNodePresentationOnTargetDiagram(id, role, astahMindMapDiagram, Type.TOPIC.typeName);
    }

    private Pair<NodePresentationDTO, List<McpSchema.Content>> changeToFloatingTopic(ChangeToFloatingTopicDTO param) throws Exception {
        IMindMapDiagram astahMindMapDiagram = astahProToolSupport.getMindMapDiagram(param.targetDiagramId());
        INodePresentation astahTopic = getTopicOnTargetDiagram(param.targetTopicId(), "target topic", astahMindMapDiagram);
        
        mindmapEditor.setDiagram(astahMindMapDiagram);
        
        txnAstah.run(() -> {
            mindmapEditor.changeToFloatingTopic(astahTopic);
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahTopic);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> createFloatingTopic(NewFloatingTopicDTO param) throws Exception {
        IMindMapDiagram astahMindMapDiagram = astahProToolSupport.getMindMapDiagram(param.targetDiagramId());
        
        mindmapEditor.setDiagram(astahMindMapDiagram);
        
        INodePresentation astahFloatingTopic = txnAstah.call(() -> {
            return mindmapEditor.createFloatingTopic(
                param.newFloatingTopicLabel(),
                new Point2D.Double(
                    param.locationX(),
                    param.locationY()));
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahFloatingTopic);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> createTopic(NewTopicDTO param) throws Exception {
        IMindMapDiagram astahMindMapDiagram = astahProToolSupport.getMindMapDiagram(param.targetDiagramId());
        
        INodePresentation astahParentTopic = getTopicOnTargetDiagram(param.parentTopicId(), "parent topic", astahMindMapDiagram);
        
        mindmapEditor.setDiagram(astahMindMapDiagram);
        
        INodePresentation astahTopic = txnAstah.call(() -> {
            return mindmapEditor.createTopic(astahParentTopic, param.newTopicLabel());
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahTopic);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<LinkPresentationDTO, List<McpSchema.Content>> createTopicLink(NewLinkBetweenTopicsDTO param) throws Exception {
        IMindMapDiagram astahMindMapDiagram = astahProToolSupport.getMindMapDiagram(param.targetDiagramId());
        INodePresentation astahSourceTopic = getTopicOnTargetDiagram(param.sourceTopicId(), "source topic", astahMindMapDiagram);
        INodePresentation astahTargetTopic = getTopicOnTargetDiagram(param.targetTopicId(), "target topic", astahMindMapDiagram);
        
        mindmapEditor.setDiagram(astahMindMapDiagram);
        
        ILinkPresentation astahLink = txnAstah.call(() -> {
            return mindmapEditor.createMMLinkPresentation(astahSourceTopic, astahTargetTopic);
        });
        
        LinkPresentationDTO dto = LinkPresentationDTOAssembler.toDTO(astahLink);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> changeParentOfTopic(ChangeParentOfTopicDTO param) throws Exception {
        IMindMapDiagram astahMindMapDiagram = astahProToolSupport.getMindMapDiagram(param.targetDiagramId());
        INodePresentation astahTargetTopic = getTopicOnTargetDiagram(param.targetTopicId(), "target topic", astahMindMapDiagram);
        INodePresentation astahNewParentTopic = getTopicOnTargetDiagram(param.newParentTopicId(), "new parent topic", astahMindMapDiagram);
        
        mindmapEditor.setDiagram(astahMindMapDiagram);
        
        txnAstah.run(() -> {
            mindmapEditor.moveTo(astahTargetTopic, astahNewParentTopic);
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahTargetTopic);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> moveTopicWithinSiblingOrder(MoveTopicWithinSiblingOrderDTO param) throws Exception {
        if (param.newSiblingIndex() < 0) {
            throw new IllegalArgumentException(String.format(
                "The new sibling index must be 0 or greater: %d. An index past the last sibling moves the topic to the end.",
                param.newSiblingIndex()));
        }
        
        IMindMapDiagram astahMindMapDiagram = astahProToolSupport.getMindMapDiagram(param.targetDiagramId());
        INodePresentation astahTargetTopic = getTopicOnTargetDiagram(param.targetTopicId(), "target topic", astahMindMapDiagram);
        INodePresentation astahParentTopic = astahTargetTopic.getParent();
        
        if (astahParentTopic == null) {
            throw new IllegalArgumentException(String.format(
                "The target topic '%s' (ID: %s) has no parent topic, so it has no sibling topics to be ordered among. The root topic and floating topics have no parent topic.",
                astahTargetTopic.getLabel(), astahTargetTopic.getID()));
        }
        
        mindmapEditor.setDiagram(astahMindMapDiagram);
        
        txnAstah.run(() -> {
            mindmapEditor.moveTo(
                astahTargetTopic,
                astahParentTopic,
                param.newSiblingIndex());
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahTargetTopic);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> insertSvgImageIntoTopic(NewSvgImageIntoTopicDTO param) throws Exception {
        IMindMapDiagram astahMindMapDiagram = astahProToolSupport.getMindMapDiagram(param.targetDiagramId());
        INodePresentation astahTopic = getTopicOnTargetDiagram(param.targetTopicId(), "target topic", astahMindMapDiagram);
        
        mindmapEditor.setDiagram(astahMindMapDiagram);
        
        ParsedSvg svg = imageConvertSupport.parseSvg(param.imageSvgCode());
        imageConvertSupport.requireInsertableSize(svg);
        
        Image image = imageConvertSupport.rasterize(svg, svg.naturalWidth(), svg.naturalHeight());
        
        txnAstah.run(() -> {
            mindmapEditor.setImage(astahTopic, image);
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahTopic);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> insertPngOrJpgImageIntoTopic(NewPngOrJpgImageIntoTopicDTO param) throws Exception {
        IMindMapDiagram astahMindMapDiagram = astahProToolSupport.getMindMapDiagram(param.targetDiagramId());
        INodePresentation astahTopic = getTopicOnTargetDiagram(param.targetTopicId(), "target topic", astahMindMapDiagram);
        
        mindmapEditor.setDiagram(astahMindMapDiagram);
        
        Image image = imageConvertSupport.urlToImage(param.imageUrl());
        
        txnAstah.run(() -> {
            mindmapEditor.setImage(astahTopic, image);
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahTopic);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> deleteChildTopics(DeleteChildTopicsDTO param) throws Exception {
        IMindMapDiagram astahMindMapDiagram = astahProToolSupport.getMindMapDiagram(param.targetDiagramId());
        INodePresentation astahTargetParentTopic = getTopicOnTargetDiagram(param.targetParentTopicId(), "target parent topic", astahMindMapDiagram);
        
        mindmapEditor.setDiagram(astahMindMapDiagram);
        
        txnAstah.run(() -> {
            mindmapEditor.deleteChildren(astahTargetParentTopic);
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahTargetParentTopic);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> deleteImageFromTopic(DeleteImageFromTopicDTO param) throws Exception {
        IMindMapDiagram astahMindMapDiagram = astahProToolSupport.getMindMapDiagram(param.targetDiagramId());
        INodePresentation astahTargetTopic = getTopicOnTargetDiagram(param.targetTopicId(), "target topic", astahMindMapDiagram);
        
        mindmapEditor.setDiagram(astahMindMapDiagram);
        
        txnAstah.run(() -> {
            mindmapEditor.deleteImage(astahTargetTopic);
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahTargetTopic);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
    
    private Pair<NodePresentationDTO, List<McpSchema.Content>> setBoundaryOfTopic(TopicWithBoundaryVisibilityDTO param) throws Exception {
        IMindMapDiagram astahMindMapDiagram = astahProToolSupport.getMindMapDiagram(param.targetDiagramId());
        INodePresentation astahTargetTopic = getTopicOnTargetDiagram(param.targetTopicId(), "target topic", astahMindMapDiagram);
        
        boolean isRootTopic = astahTargetTopic.equals(astahMindMapDiagram.getRoot());
        boolean isFloatingTopic = Arrays.asList(astahMindMapDiagram.getFloatingTopics()).contains(astahTargetTopic);
        if (param.boundaryVisibility() && (isRootTopic || isFloatingTopic)) {
            throw new IllegalArgumentException(String.format(
                "A boundary cannot be shown on %s: %s(%s). Astah does not draw a boundary on the root topic or on a floating topic. Show it on a topic that has a parent topic instead.",
                isRootTopic ? "the root topic" : "a floating topic", astahTargetTopic.getLabel(), astahTargetTopic.getID()));
        }
        
        mindmapEditor.setDiagram(astahMindMapDiagram);
        
        txnAstah.run(() -> {
            mindmapEditor.setBoundaryVisibility(astahTargetTopic, param.boundaryVisibility());
        });
        
        NodePresentationDTO dto = NodePresentationDTOAssembler.toDTO(astahTargetTopic);
        
        McpSchema.Content thumbnailContent = imageCaptureSupport.createThumbnailContent(param.targetDiagramId());
        
        return Pair.of(dto, List.of(thumbnailContent));
    }
}

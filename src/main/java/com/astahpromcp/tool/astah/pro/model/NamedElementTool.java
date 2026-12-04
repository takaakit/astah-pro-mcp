package com.astahpromcp.tool.astah.pro.model;

import com.astahpromcp.tool.astah.pro.AstahElementType;
import com.astahpromcp.tool.astah.pro.AstahToolProvider;
import com.astahpromcp.tool.ToolDefinition;
import com.astahpromcp.tool.ToolSupport;
import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.common.inputdto.IdDTO;
import com.astahpromcp.tool.astah.pro.model.inputdto.*;
import com.astahpromcp.tool.astah.pro.model.outputdto.NamedElementDTO;
import com.astahpromcp.tool.astah.pro.model.outputdto.NamedElementTypeListDTO;
import com.astahpromcp.tool.astah.pro.model.outputdto.assembler.NamedElementDTOAssembler;
import com.astahpromcp.tool.common.inputdto.NoInputDTO;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.change_vision.jude.api.inf.exception.InvalidEditingException;
import com.change_vision.jude.api.inf.model.INamedElement;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.List;

// Tools definition for the following Astah API.
//   https://members.change-vision.com/javadoc/astah-api/latest/api/en/doc/javadoc/com/change_vision/jude/api/inf/model/INamedElement.html
@Slf4j
public class NamedElementTool extends AstahToolProvider {
    
    private final ProjectAccessor projectAccessor;
    private final TransactionSupport txnAstah;
    private final AstahProToolSupport astahProToolSupport;
    
    public NamedElementTool(ProjectAccessor projectAccessor, TransactionSupport transactionSupport, AstahProToolSupport astahProToolSupport) {
        this.projectAccessor = projectAccessor;
        this.txnAstah = transactionSupport;
        this.astahProToolSupport = astahProToolSupport;
    }
    
    @Override
    protected List<ToolDefinition> createTools() {
        return List.of(
            ToolSupport.toolDefinitionReturningDto(
                "get_named_element_info",
                "Return model element information of the specified named element (specified by ID).",
                this::getInfo,
                IdDTO.class,
                NamedElementDTO.class),
            
            ToolSupport.toolDefinitionReturningDto(
                "get_all_named_element_types",
                "Return the list of all named element type names. Note that \"Unknown\" is excluded from the type names. The list also contains supertypes such as NamedElement, Vertex, ActivityNode and Pin; each element is reported with the most specific type that applies to it.",
                this::getAllTypes,
                NoInputDTO.class,
                NamedElementTypeListDTO.class),
            
            ToolSupport.toolDefinitionReturningDto(
                "set_name",
                "Set the name of the specified named element (specified by ID), and return the model element of the named element after it is edited. The name must be a plain, literal Unicode string; do NOT HTML/XML-escape special characters (e.g., pass \"A & B\", not \"A &amp; B\"; \"<x>\", not \"&lt;x&gt;\").",
                this::setName,
                NamedElementWithNameDTO.class,
                NamedElementDTO.class),
            
            ToolSupport.toolDefinitionReturningDto(
                "set_alias1",
                "Set the alias1 of the specified named element (specified by ID), and return the model element of the named element after it is edited.",
                this::setAlias1,
                NamedElementWithAlias1DTO.class,
                NamedElementDTO.class),
            
            ToolSupport.toolDefinitionReturningDto(
                "set_alias2",
                "Set the alias2 of the specified named element (specified by ID), and return the model element of the named element after it is edited.",
                this::setAlias2,
                NamedElementWithAlias2DTO.class,
                NamedElementDTO.class),
            
            ToolSupport.toolDefinitionReturningDto(
                "set_definition",
                "Set the definition of the specified named element (specified by ID), and return the model element of the named element after it is edited. The definition is automatically wrapped at the right edge, so there is no need to insert line breaks in the middle of a sentence to fit the definition's display width.",
                this::setDefinition,
                NamedElementWithDefinitionDTO.class,
                NamedElementDTO.class),
            
            ToolSupport.toolDefinitionReturningDto(
                "set_visibility",
                "Set the visibility of the specified named element (specified by ID), and return the model element of the named element after it is edited.",
                this::setVisibility,
                NamedElementWithVisibilityDTO.class,
                NamedElementDTO.class)
        );
    }
    
    private NamedElementDTO getInfo(IdDTO param) throws Exception {
        INamedElement astahNamedElement = astahProToolSupport.getNamedElement(param.id());
        
        return NamedElementDTOAssembler.toDTO(astahNamedElement);
    }
    
    private NamedElementTypeListDTO getAllTypes(NoInputDTO param) throws Exception {
        // Element, Entity, MultiplicityRange and TaggedValue are not named elements, so no named element is ever reported with one of them, and Unknown has no type at all
        List<String> typeNames = Arrays.stream(AstahElementType.values())
                .filter(type -> type.typeClass != null && INamedElement.class.isAssignableFrom(type.typeClass))
                .map(type -> type.typeName)
                .toList();
        
        return new NamedElementTypeListDTO(typeNames);
    }
    
    private NamedElementDTO setName(NamedElementWithNameDTO param) throws Exception {
        INamedElement astahNamedElement = astahProToolSupport.getNamedElement(param.targetNamedElementId());
        
        try {
            txnAstah.run(() -> {
                astahNamedElement.setName(param.name());
            });
            
        } catch (InvalidEditingException e) {
            // Most element types reject a line break in the name with the same message, while actions, use cases, comments and constraints accept one, so it is told only after Astah rejects it.
            if (InvalidEditingException.PARAMETER_ERROR_KEY.equals(e.getKey())
                    && (param.name().contains("\n") || param.name().contains("\r"))) {
                throw new InvalidEditingException(
                    e.getKey(),
                    e.getMessage() + " The name of this element type cannot contain line breaks.");
            } else {
                throw e;
            }
        }
        
        return NamedElementDTOAssembler.toDTO(astahNamedElement);
    }
    
    private NamedElementDTO setAlias1(NamedElementWithAlias1DTO param) throws Exception {
        INamedElement astahNamedElement = astahProToolSupport.getNamedElement(param.targetNamedElementId());
        
        txnAstah.run(() -> {
            astahNamedElement.setAlias1(param.alias1());
        });
        
        return NamedElementDTOAssembler.toDTO(astahNamedElement);
    }
    
    private NamedElementDTO setAlias2(NamedElementWithAlias2DTO param) throws Exception {
        INamedElement astahNamedElement = astahProToolSupport.getNamedElement(param.targetNamedElementId());
        
        txnAstah.run(() -> {
            astahNamedElement.setAlias2(param.alias2());
        });
        
        return NamedElementDTOAssembler.toDTO(astahNamedElement);
    }
    
    private NamedElementDTO setDefinition(NamedElementWithDefinitionDTO param) throws Exception {
        INamedElement astahNamedElement = astahProToolSupport.getNamedElement(param.targetNamedElementId());
        
        txnAstah.run(() -> {
            astahNamedElement.setDefinition(param.definition());
        });
        
        return NamedElementDTOAssembler.toDTO(astahNamedElement);
    }
    
    private NamedElementDTO setVisibility(NamedElementWithVisibilityDTO param) throws Exception {
        INamedElement astahNamedElement = astahProToolSupport.getNamedElement(param.targetNamedElementId());
        
        txnAstah.run(() -> {
            astahNamedElement.setVisibility(param.visibility().astahValue);
        });
        
        return NamedElementDTOAssembler.toDTO(astahNamedElement);
    }
}

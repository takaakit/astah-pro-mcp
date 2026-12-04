package com.astahpromcp.tool.astah.pro.model;

import com.astahpromcp.tool.astah.pro.AstahToolProvider;
import com.astahpromcp.tool.ToolDefinition;
import com.astahpromcp.tool.ToolSupport;
import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.common.inputdto.IdDTO;
import com.astahpromcp.tool.astah.pro.model.inputdto.*;
import com.astahpromcp.tool.astah.pro.model.outputdto.AttributeDTO;
import com.astahpromcp.tool.astah.pro.model.outputdto.assembler.AttributeDTOAssembler;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.change_vision.jude.api.inf.exception.InvalidEditingException;
import com.change_vision.jude.api.inf.model.IAttribute;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

// Tools definition for the following Astah API.
//   https://members.change-vision.com/javadoc/astah-api/latest/api/en/doc/javadoc/com/change_vision/jude/api/inf/model/IAttribute.html
@Slf4j
public class AttributeTool extends AstahToolProvider {
    
    private final ProjectAccessor projectAccessor;
    private final TransactionSupport txnAstah;
    private final AstahProToolSupport astahProToolSupport;
    
    public AttributeTool(ProjectAccessor projectAccessor, TransactionSupport transactionSupport, AstahProToolSupport astahProToolSupport) {
        this.projectAccessor = projectAccessor;
        this.txnAstah = transactionSupport;
        this.astahProToolSupport = astahProToolSupport;
    }
    
    @Override
    protected List<ToolDefinition> createTools() {
        return List.of(
            ToolSupport.toolDefinitionReturningDto(
                "get_attr_info",
                "Return model element information about the specified attribute (specified by ID).",
                this::getInfo,
                IdDTO.class,
                AttributeDTO.class),
            
            ToolSupport.toolDefinitionReturningDto(
                "set_init_val_of_attr",
                "Set the initial value of the specified attribute (specified by ID), and return the model element of the attribute after it is set.",
                this::setInitialValue,
                AttributeWithInitialValueDTO.class,
                AttributeDTO.class),
            
            ToolSupport.toolDefinitionReturningDto(
                "set_static_of_attr",
                "Set the Static of the specified attribute (specified by ID), and return the model element of the attribute after it is set.",
                this::setStatic,
                AttributeWithStaticDTO.class,
                AttributeDTO.class),
            
            ToolSupport.toolDefinitionReturningDto(
                "set_type_of_attr",
                "Set the type (specified by ID) of the specified attribute (specified by ID), and return the model element of the attribute after it is set. Before using this tool function, obtain or create the type to assign to the attribute type. An association end, including a part, cannot be specified.",
                this::setType,
                AttributeWithTypeDTO.class,
                AttributeDTO.class),
            
            ToolSupport.toolDefinitionReturningDto(
                "set_type_expression_of_attr",
                "Set the type expression (specified by string) of the specified attribute (specified by ID), and return the model element of the attribute after it is set. Use this tool function to set a primitive type for an attribute only when you want to set a Java or C++ primitive type. If it is not a primitive type, obtain or create the type and then set it to the attribute type. For example, 'int' and 'string' are primitive types, whereas 'Integer', 'String' and 'List<int>' require creating a type with that exact name before they can be used. An association end, including a part, cannot be specified.",
                this::setTypeExpression,
                AttributeWithTypeExpressionDTO.class,
                AttributeDTO.class),
            
            ToolSupport.toolDefinitionReturningDto(
                "set_multiplicity_of_attr",
                "Set the upper and lower multiplicity (specified by string) of the specified attribute (specified by ID), and return the model element of the attribute after it is set. If there is only one multiplicity, set either the upper or the lower multiplicity, and set the other to an empty string.",
                this::setMultiplicity,
                AttributeWithMultiplicityDTO.class,
                AttributeDTO.class)
        );
    }
    
    private AttributeDTO getInfo(IdDTO param) throws Exception {
        IAttribute astahAttribute = astahProToolSupport.getAttribute(param.id());
        
        return AttributeDTOAssembler.toDTO(astahAttribute);
    }
    
    private AttributeDTO setInitialValue(AttributeWithInitialValueDTO param) throws Exception {
        IAttribute astahAttribute = astahProToolSupport.getAttribute(param.targetAttributeId());
        
        txnAstah.run(() -> {
            astahAttribute.setInitialValue(param.initialValue());
        });
        
        return AttributeDTOAssembler.toDTO(astahAttribute);
    }
    
    private AttributeDTO setStatic(AttributeWithStaticDTO param) throws Exception {
        IAttribute astahAttribute = astahProToolSupport.getAttribute(param.targetAttributeId());
        
        txnAstah.run(() -> {
            astahAttribute.setStatic(param.isStatic());
        });
        
        return AttributeDTOAssembler.toDTO(astahAttribute);
    }
    
    private AttributeDTO setType(AttributeWithTypeDTO param) throws Exception {
        IAttribute astahAttribute = astahProToolSupport.getAttribute(param.targetAttributeId());
        requireNotAssociationEnd(astahAttribute);
        IClass astahType = astahProToolSupport.getClassOrPrimitiveType(param.attributeTypeId());
        
        txnAstah.run(() -> {
            astahAttribute.setType(astahType);
        });
        
        return AttributeDTOAssembler.toDTO(astahAttribute);
    }
    
    private AttributeDTO setTypeExpression(AttributeWithTypeExpressionDTO param) throws Exception {
        IAttribute astahAttribute = astahProToolSupport.getAttribute(param.targetAttributeId());
        requireNotAssociationEnd(astahAttribute);
        
        try {
            txnAstah.run(() -> {
                astahAttribute.setTypeExpression(param.typeExpression());
            });
            
        } catch (InvalidEditingException e) {
            // Astah reports a type name that names no classifier with NO_TARGET_CLASSIFIER_KEY.
            if (InvalidEditingException.NO_TARGET_CLASSIFIER_KEY.equals(e.getKey())
                    && !param.typeExpression().isBlank()) {
                InvalidEditingException advised = new InvalidEditingException(
                    e.getKey(),
                    e.getMessage() + " If the type is not a primitive type, create a model element with that exact name before setting it (for example, 'String' and 'List<int>').");
                advised.initCause(e);
                throw advised;
            } else {
                throw e;
            }
        }
        
        return AttributeDTOAssembler.toDTO(astahAttribute);
    }
    
    private static void requireNotAssociationEnd(IAttribute astahAttribute) {
        if (astahAttribute.getAssociation() != null) {
            throw new IllegalArgumentException(String.format(
                "Failed to set the type of attribute (ID: %s) because it is an end of an association, whose type is the class at that end. A part of a structured class is an association end too.",
                astahAttribute.getId()));
        }
    }
    
    private AttributeDTO setMultiplicity(AttributeWithMultiplicityDTO param) throws Exception {
        IAttribute astahAttribute = astahProToolSupport.getAttribute(param.targetAttributeId());
        
        String lowerStringMultiplicity = AstahProToolSupport.requireMultiplicityBound(param.lowerMultiplicity());
        String upperStringMultiplicity = AstahProToolSupport.requireMultiplicityBound(param.upperMultiplicity());
        
        if (!lowerStringMultiplicity.isEmpty() && !upperStringMultiplicity.isEmpty()) {
            txnAstah.run(() -> {
                astahAttribute.setMultiplicityStrings(new String[][]{{lowerStringMultiplicity, upperStringMultiplicity}});
            });
        } else if (!lowerStringMultiplicity.isEmpty() && upperStringMultiplicity.isEmpty()) {
            txnAstah.run(() -> {
                astahAttribute.setMultiplicityString(lowerStringMultiplicity);
            });
        } else if (lowerStringMultiplicity.isEmpty() && !upperStringMultiplicity.isEmpty()) {
            txnAstah.run(() -> {
                astahAttribute.setMultiplicityString(upperStringMultiplicity);
            });
        } else {
            throw new IllegalArgumentException("Lower multiplicity and upper multiplicity are both empty.");
        }
        
        return AttributeDTOAssembler.toDTO(astahAttribute);
    }
}

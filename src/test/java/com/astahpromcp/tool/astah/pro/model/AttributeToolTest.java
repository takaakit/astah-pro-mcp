package com.astahpromcp.tool.astah.pro.model;

import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.common.inputdto.IdDTO;
import com.astahpromcp.tool.astah.pro.model.inputdto.*;
import com.astahpromcp.tool.astah.pro.model.outputdto.AttributeDTO;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.exception.InvalidEditingException;
import com.change_vision.jude.api.inf.model.IAssociation;
import com.change_vision.jude.api.inf.model.IAttribute;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class AttributeToolTest {
    
    private ProjectAccessor projectAccessor;
    private AttributeTool tool;
    private Method getInfo;
    private Method setInitialValue;
    private Method setMultiplicity;
    private Method setStatic;
    private Method setType;
    private Method setTypeExpression;
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        TransactionSupport transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        projectAccessor.open("src/test/resources/modelfile/model/AttributeToolTest.asta");
        AstahProToolSupport astahProToolSupport = new AstahProToolSupport(projectAccessor);
        
        // Tool
        tool = new AttributeTool(
            projectAccessor,
            transactionSupport,
            astahProToolSupport);
        
        // getInfo() method
        getInfo = TestSupport.getAccessibleMethod(
            AttributeTool.class,
            "getInfo",
            IdDTO.class);
        
        // setInitialValue() method
        setInitialValue = TestSupport.getAccessibleMethod(
            AttributeTool.class,
            "setInitialValue",
            AttributeWithInitialValueDTO.class);
        
        // setStatic() method
        setStatic = TestSupport.getAccessibleMethod(
            AttributeTool.class,
            "setStatic",
            AttributeWithStaticDTO.class);
        
        // setType() method
        setType = TestSupport.getAccessibleMethod(
            AttributeTool.class,
            "setType",
            AttributeWithTypeDTO.class);
        
        // setTypeExpression() method
        setTypeExpression = TestSupport.getAccessibleMethod(
            AttributeTool.class,
            "setTypeExpression",
            AttributeWithTypeExpressionDTO.class);
        
        // setMultiplicity() method
        setMultiplicity = TestSupport.getAccessibleMethod(
            AttributeTool.class,
            "setMultiplicity",
            AttributeWithMultiplicityDTO.class);
    }
    
    @AfterEach
    void tearDown() throws Exception {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    @Test
    void getInfo_ok() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(attribute.getId());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(attribute.getId(), outputDTO.namedElement().element().id());
        assertEquals(attribute.getName(), outputDTO.namedElement().name());
    }
    
    @Test
    void setInitialValue_ok() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        AttributeWithInitialValueDTO inputDTO = new AttributeWithInitialValueDTO(
            attribute.getId(),
            "777");
        
        // Check initial value before setting
        assertNotEquals("777", attribute.getInitialValue());
        
        // ----------------------------------------
        // Call setInitialValue()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setInitialValue,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check initial value after setting
        assertEquals("777", attribute.getInitialValue());
    }
    
    @Test
    void setStatic_ok() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        AttributeWithStaticDTO inputDTO = new AttributeWithStaticDTO(
            attribute.getId(),
            true);
        
        // Check static before setting
        assertFalse(attribute.isStatic());
        
        // ----------------------------------------
        // Call setStatic()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setStatic,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check static after setting
        assertTrue(attribute.isStatic());
    }
    
    @Test
    void setType_ok() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Get class
        IClass clazz = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "String");
        
        // Create input DTO
        AttributeWithTypeDTO inputDTO = new AttributeWithTypeDTO(
            attribute.getId(),
            clazz.getId());
        
        // Check type before setting
        assertNotEquals(clazz.getId(), attribute.getType().getId());
        
        // ----------------------------------------
        // Call setType()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setType,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check type after setting
        assertEquals(clazz.getId(), attribute.getType().getId());
    }
    
    @Test
    void setType_ng_withAssociationEnd() throws Exception {
        // Create association
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        IClass classA = (IClass) attribute.getOwner();
        IClass classB = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "String");
        IAssociation association = new TransactionSupport(projectAccessor.getTransactionManager()).call(() -> {
            return projectAccessor.getModelEditorFactory().getBasicModelEditor().createAssociation(classA, classB, "", "", "");
        });
        
        // Get association ends
        IAttribute associationEndA = association.getMemberEnds()[0];
        IAttribute associationEndB = association.getMemberEnds()[1];
        String endBTypeIdBefore = associationEndB.getType().getId();
        String endAOwnerIdBefore = associationEndA.getOwner().getId();
        
        // Create input DTO
        AttributeWithTypeDTO inputDTO = new AttributeWithTypeDTO(
            associationEndB.getId(),
            classA.getId());
        
        // ----------------------------------------
        // Call setType()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setType,
                tool,
                inputDTO,
                AttributeDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("because it is an end of an association"));
        
        // Check that neither the type of end B nor the owner of end A moved
        assertEquals(endBTypeIdBefore, associationEndB.getType().getId());
        assertEquals(endAOwnerIdBefore, associationEndA.getOwner().getId());
    }
    
    @Test
    void setTypeExpression_ok() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        AttributeWithTypeExpressionDTO inputDTO = new AttributeWithTypeExpressionDTO(
            attribute.getId(),
            "long");
        
        // Check type expression before setting
        assertNotEquals("long", attribute.getTypeExpression());
        
        // ----------------------------------------
        // Call setTypeExpression()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setTypeExpression,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check type expression after setting
        assertEquals("long", attribute.getTypeExpression());
    }
    
    @Test
    void setTypeExpression_ng_withAssociationEnd() throws Exception {
        // Create association
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        IClass classA = (IClass) attribute.getOwner();
        IClass classB = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "String");
        IAssociation association = new TransactionSupport(projectAccessor.getTransactionManager()).call(() -> {
            return projectAccessor.getModelEditorFactory().getBasicModelEditor().createAssociation(classA, classB, "", "", "");
        });
        
        // Get association ends
        IAttribute associationEndA = association.getMemberEnds()[0];
        IAttribute associationEndB = association.getMemberEnds()[1];
        String endBTypeIdBefore = associationEndB.getType().getId();
        String endAOwnerIdBefore = associationEndA.getOwner().getId();
        
        // Create input DTO
        AttributeWithTypeExpressionDTO inputDTO = new AttributeWithTypeExpressionDTO(
            associationEndB.getId(),
            "int");
        
        // ----------------------------------------
        // Call setTypeExpression()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setTypeExpression,
                tool,
                inputDTO,
                AttributeDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("because it is an end of an association"));
        
        // Check that neither the type of end B nor the owner of end A moved
        assertEquals(endBTypeIdBefore, associationEndB.getType().getId());
        assertEquals(endAOwnerIdBefore, associationEndA.getOwner().getId());
    }
    
    @Test
    void setTypeExpression_ng_typeNotFound() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        String typeExpressionBefore = attribute.getTypeExpression();
        
        // ----------------------------------------
        // Call setTypeExpression()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setTypeExpression,
                tool,
                new AttributeWithTypeExpressionDTO(attribute.getId(), "List<int>"),
                AttributeDTO.class);
        });
        
        // Check exception
        InvalidEditingException cause = assertInstanceOf(InvalidEditingException.class, exception.getCause());
        assertEquals(InvalidEditingException.NO_TARGET_CLASSIFIER_KEY, cause.getKey());
        assertTrue(cause.getMessage().contains("Target classifier doesn't exist. If the type is not a primitive type, create a model element with that exact name"));
        assertInstanceOf(InvalidEditingException.class, cause.getCause());
        
        // Check that the type expression is unchanged
        assertEquals(typeExpressionBefore, attribute.getTypeExpression());
    }
    
    @Test
    void setTypeExpression_ng_blank() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        String typeExpressionBefore = attribute.getTypeExpression();
        
        // ----------------------------------------
        // Call setTypeExpression()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setTypeExpression,
                tool,
                new AttributeWithTypeExpressionDTO(attribute.getId(), "   "),
                AttributeDTO.class);
        });
        
        // Check exception
        InvalidEditingException cause = assertInstanceOf(InvalidEditingException.class, exception.getCause());
        assertEquals(InvalidEditingException.NO_TARGET_CLASSIFIER_KEY, cause.getKey());
        assertEquals(InvalidEditingException.NO_TARGET_CLASSIFIER_MESSAGE, cause.getMessage());
        
        // Check that the type expression is unchanged
        assertEquals(typeExpressionBefore, attribute.getTypeExpression());
    }
    
    @Test
    void setTypeExpression_ng_readOnly() throws Exception {
        // Astah rejects an edit of a read-only attribute this way, which the test model has none of
        IAttribute attribute = mock(IAttribute.class);
        doThrow(new InvalidEditingException(InvalidEditingException.READ_ONLY_KEY, InvalidEditingException.READ_ONLY_MESSAGE))
            .when(attribute).setTypeExpression("List<int>");
        
        AstahProToolSupport astahProToolSupport = mock(AstahProToolSupport.class);
        when(astahProToolSupport.getAttribute("read-only-attribute")).thenReturn(attribute);
        
        AttributeTool toolWithMock = new AttributeTool(
            projectAccessor,
            new TransactionSupport(projectAccessor.getTransactionManager()),
            astahProToolSupport);
        
        // ----------------------------------------
        // Call setTypeExpression()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setTypeExpression,
                toolWithMock,
                new AttributeWithTypeExpressionDTO("read-only-attribute", "List<int>"),
                AttributeDTO.class);
        });
        
        // Check exception
        InvalidEditingException cause = assertInstanceOf(InvalidEditingException.class, exception.getCause());
        assertEquals(InvalidEditingException.READ_ONLY_KEY, cause.getKey());
        assertEquals(InvalidEditingException.READ_ONLY_MESSAGE, cause.getMessage());
    }
    
    @Test
    void setMultiplicity_ok_byInt_1() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        AttributeWithMultiplicityDTO inputDTO = new AttributeWithMultiplicityDTO(
            attribute.getId(),
            "2",
            "5");
        
        // Check multiplicity before setting
        assertNotEquals("2..5", attribute.getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicity()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicity,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("2..5", attribute.getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicity_ok_byInt_2() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        AttributeWithMultiplicityDTO inputDTO = new AttributeWithMultiplicityDTO(
            attribute.getId(),
            "10",
            "*");
        
        // Check multiplicity before setting
        assertNotEquals("10..*", attribute.getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicity()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicity,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("10..*", attribute.getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicity_ok_byString() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        AttributeWithMultiplicityDTO inputDTO = new AttributeWithMultiplicityDTO(
            attribute.getId(),
            "MIN",
            "MAX");
        
        // Check multiplicity before setting
        assertNotEquals("MIN..MAX", attribute.getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicity()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicity,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("MIN..MAX", attribute.getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicity_ok_byIntAndString() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        AttributeWithMultiplicityDTO inputDTO = new AttributeWithMultiplicityDTO(
            attribute.getId(),
            "0",
            "MAX");
        
        // Check multiplicity before setting
        assertNotEquals("0..MAX", attribute.getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicity()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicity,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("0..MAX", attribute.getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicity_ok_byStringAndInt() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        AttributeWithMultiplicityDTO inputDTO = new AttributeWithMultiplicityDTO(
            attribute.getId(),
            "MIN",
            "5");
        
        // Check multiplicity before setting
        assertNotEquals("MIN..5", attribute.getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicity()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicity,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("MIN..5", attribute.getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicity_ok_byString_withOneValue_1() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        AttributeWithMultiplicityDTO inputDTO = new AttributeWithMultiplicityDTO(
            attribute.getId(),
            "MAX",
            "");
        
        // Check multiplicity before setting
        assertNotEquals("MAX", attribute.getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicity()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicity,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("MAX", attribute.getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicity_ok_byString_withOneValue_2() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        AttributeWithMultiplicityDTO inputDTO = new AttributeWithMultiplicityDTO(
            attribute.getId(),
            "",
            "MAX");
        
        // Check multiplicity before setting
        assertNotEquals("MAX", attribute.getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicity()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicity,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("MAX", attribute.getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicity_ok_byInt_withOneValue_1() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        AttributeWithMultiplicityDTO inputDTO = new AttributeWithMultiplicityDTO(
            attribute.getId(),
            "5",
            "");
        
        // Check multiplicity before setting
        assertNotEquals("5", attribute.getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicity()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicity,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("5", attribute.getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicity_ok_byInt_withOneValue_2() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        AttributeWithMultiplicityDTO inputDTO = new AttributeWithMultiplicityDTO(
            attribute.getId(),
            "",
            "5");
        
        // Check multiplicity before setting
        assertNotEquals("5", attribute.getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicity()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicity,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("5", attribute.getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicity_ok_withSameValue() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO
        AttributeWithMultiplicityDTO inputDTO = new AttributeWithMultiplicityDTO(
            attribute.getId(),
            "5",
            "5");
        
        // Check multiplicity before setting
        assertNotEquals("5", attribute.getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicity()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicity,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("5", attribute.getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicity_ng_withRange() throws Exception {
        // Get attribute
        IAttribute attribute = (IAttribute) TestSupport.instance().getNamedElementByClassAndName(
            IAttribute.class,
            "sum");
        
        // Create input DTO (Astah would store '5..2' as '0..*')
        AttributeWithMultiplicityDTO inputDTO = new AttributeWithMultiplicityDTO(
            attribute.getId(),
            "5..2",
            "");
        
        // Keep multiplicity before setting
        String multiplicityBefore = attribute.getMultiplicityRangeString();
        
        // ----------------------------------------
        // Call setMultiplicity()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setMultiplicity,
                tool,
                inputDTO,
                AttributeDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("Invalid multiplicity bound '5..2'"));
        
        // Check that the multiplicity is not changed
        assertEquals(multiplicityBefore, attribute.getMultiplicityRangeString());
    }
}

package com.astahpromcp.tool.astah.pro.model;

import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.model.inputdto.ParameterWithTypeDTO;
import com.astahpromcp.tool.astah.pro.model.inputdto.ParameterWithTypeExpressionDTO;
import com.astahpromcp.tool.astah.pro.model.outputdto.ParameterDTO;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.exception.InvalidEditingException;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.model.IParameter;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ParameterToolTest {
    
    private ProjectAccessor projectAccessor;
    private ParameterTool tool;
    private Method setType;
    private Method setTypeExpression;
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        TransactionSupport transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        projectAccessor.open("src/test/resources/modelfile/model/ParameterToolTest.asta");
        AstahProToolSupport astahProToolSupport = new AstahProToolSupport(projectAccessor);
        
        // Tool
        tool = new ParameterTool(
            projectAccessor,
            transactionSupport,
            astahProToolSupport);
        
        // setType() method
        setType = TestSupport.getAccessibleMethod(
            ParameterTool.class,
            "setType",
            ParameterWithTypeDTO.class);
        
        // setTypeExpression() method
        setTypeExpression = TestSupport.getAccessibleMethod(
            ParameterTool.class,
            "setTypeExpression",
            ParameterWithTypeExpressionDTO.class);
    }
    
    @AfterEach
    void tearDown() throws Exception {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    @Test
    void setType_ok() throws Exception {
        // Get parameter
        IParameter parameter = (IParameter) TestSupport.instance().getNamedElementByClassAndName(
            IParameter.class,
            "param0");
        
        // Get class
        IClass clazz = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Bar");
        
        // Create input DTO
        ParameterWithTypeDTO inputDTO = new ParameterWithTypeDTO(
            parameter.getId(),
            clazz.getId());
        
        // Check type before setting
        assertNotEquals(clazz.getId(), parameter.getType().getId());
        
        // ----------------------------------------
        // Call setType()
        // ----------------------------------------
        ParameterDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setType,
            tool,
            inputDTO,
            ParameterDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check type after setting
        assertEquals(clazz.getId(), parameter.getType().getId());
    }
    
    @Test
    void setTypeExpression_ok() throws Exception {
        // Get parameter
        IParameter parameter = (IParameter) TestSupport.instance().getNamedElementByClassAndName(
            IParameter.class,
            "param1");
        
        // Create input DTO
        ParameterWithTypeExpressionDTO inputDTO = new ParameterWithTypeExpressionDTO(
            parameter.getId(),
            "long");
        
        // Check type expression before setting
        assertNotEquals("long", parameter.getTypeExpression());
        
        // ----------------------------------------
        // Call setTypeExpression()
        // ----------------------------------------
        ParameterDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setTypeExpression,
            tool,
            inputDTO,
            ParameterDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check type expression after setting
        assertEquals("long", parameter.getTypeExpression());
    }
    
    @Test
    void setTypeExpression_ng_typeNotFound() throws Exception {
        // Get parameter
        IParameter parameter = (IParameter) TestSupport.instance().getNamedElementByClassAndName(
            IParameter.class,
            "param1");
        String typeExpressionBefore = parameter.getTypeExpression();
        
        // ----------------------------------------
        // Call setTypeExpression()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setTypeExpression,
                tool,
                new ParameterWithTypeExpressionDTO(parameter.getId(), "List<int>"),
                ParameterDTO.class);
        });
        
        // Check exception
        InvalidEditingException cause = assertInstanceOf(InvalidEditingException.class, exception.getCause());
        assertEquals(InvalidEditingException.NO_TARGET_CLASSIFIER_KEY, cause.getKey());
        assertTrue(cause.getMessage().contains("Target classifier doesn't exist. If the type is not a primitive type, create a model element with that exact name"));
        assertInstanceOf(InvalidEditingException.class, cause.getCause());
        
        // Check that the type expression is unchanged
        assertEquals(typeExpressionBefore, parameter.getTypeExpression());
    }
    
    @Test
    void setTypeExpression_ng_blank() throws Exception {
        // Get parameter
        IParameter parameter = (IParameter) TestSupport.instance().getNamedElementByClassAndName(
            IParameter.class,
            "param1");
        String typeExpressionBefore = parameter.getTypeExpression();
        
        // ----------------------------------------
        // Call setTypeExpression()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setTypeExpression,
                tool,
                new ParameterWithTypeExpressionDTO(parameter.getId(), "   "),
                ParameterDTO.class);
        });
        
        // Check exception
        InvalidEditingException cause = assertInstanceOf(InvalidEditingException.class, exception.getCause());
        assertEquals(InvalidEditingException.NO_TARGET_CLASSIFIER_KEY, cause.getKey());
        assertEquals(InvalidEditingException.NO_TARGET_CLASSIFIER_MESSAGE, cause.getMessage());
        
        // Check that the type expression is unchanged
        assertEquals(typeExpressionBefore, parameter.getTypeExpression());
    }
    
    @Test
    void setTypeExpression_ng_readOnly() throws Exception {
        // Astah rejects an edit of a read-only parameter this way, which the test model has none of
        IParameter parameter = mock(IParameter.class);
        doThrow(new InvalidEditingException(InvalidEditingException.READ_ONLY_KEY, InvalidEditingException.READ_ONLY_MESSAGE))
            .when(parameter).setTypeExpression("List<int>");
        
        AstahProToolSupport astahProToolSupport = mock(AstahProToolSupport.class);
        when(astahProToolSupport.getParameter("read-only-parameter")).thenReturn(parameter);
        
        ParameterTool toolWithMock = new ParameterTool(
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
                new ParameterWithTypeExpressionDTO("read-only-parameter", "List<int>"),
                ParameterDTO.class);
        });
        
        // Check exception
        InvalidEditingException cause = assertInstanceOf(InvalidEditingException.class, exception.getCause());
        assertEquals(InvalidEditingException.READ_ONLY_KEY, cause.getKey());
        assertEquals(InvalidEditingException.READ_ONLY_MESSAGE, cause.getMessage());
    }
}

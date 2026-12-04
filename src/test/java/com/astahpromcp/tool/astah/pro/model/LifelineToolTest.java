package com.astahpromcp.tool.astah.pro.model;

import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.common.inputdto.IdDTO;
import com.astahpromcp.tool.astah.pro.model.inputdto.LifelineWithBaseClassDTO;
import com.astahpromcp.tool.astah.pro.model.inputdto.LifelineWithLengthDTO;
import com.astahpromcp.tool.astah.pro.model.outputdto.LifelineDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.NodePresentationDTO;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.exception.InvalidEditingException;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.model.ILifeline;
import com.change_vision.jude.api.inf.presentation.INodePresentation;
import com.change_vision.jude.api.inf.presentation.IPresentation;
import com.change_vision.jude.api.inf.presentation.PresentationPropertyConstants.Key;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class LifelineToolTest {
    
    private ProjectAccessor projectAccessor;
    private LifelineTool tool;
    private Method getInfo;
    private Method setBaseClass;
    private Method setLength;
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        TransactionSupport transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        projectAccessor.open("src/test/resources/modelfile/model/LifelineToolTest.asta");
        AstahProToolSupport astahProToolSupport = new AstahProToolSupport(projectAccessor);
        
        // Tool
        tool = new LifelineTool(
            projectAccessor,
            transactionSupport,
            astahProToolSupport);
        
        // getInfo() method
        getInfo = TestSupport.getAccessibleMethod(
            LifelineTool.class,
            "getInfo",
            IdDTO.class);
        
        // setBaseClass() method
        setBaseClass = TestSupport.getAccessibleMethod(
            LifelineTool.class,
            "setBaseClass",
            LifelineWithBaseClassDTO.class);
        
        // setLength() method
        setLength = TestSupport.getAccessibleMethod(
            LifelineTool.class,
            "setLength",
            LifelineWithLengthDTO.class);
    }
    
    @AfterEach
    void tearDown() throws Exception {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    @Test
    void getInfo_ok() throws Exception {
        // Get lifeline
        ILifeline lifeline = (ILifeline) TestSupport.instance().getNamedElementByClassAndName(
            ILifeline.class,
            "foo");
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(lifeline.getId());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        LifelineDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            LifelineDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void setBaseClass_ok() throws Exception {
        // Get lifeline
        ILifeline lifeline = (ILifeline) TestSupport.instance().getNamedElementByClassAndName(
            ILifeline.class,
            "foo");
        
        // Get class
        IClass clazz = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Bar");
        
        // Create input DTO
        LifelineWithBaseClassDTO inputDTO = new LifelineWithBaseClassDTO(
            lifeline.getId(),
            clazz.getId());
        
        // Check base class before setting
        assertNotEquals(clazz, lifeline.getBase());
        
        // ----------------------------------------
        // Call setBaseClass()
        // ----------------------------------------
        LifelineDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setBaseClass,
            tool,
            inputDTO,
            LifelineDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check base class after setting
        assertEquals(clazz, lifeline.getBase());
    }
    
    @Test
    void setLength_ok() throws Exception {
        // Get lifeline
        ILifeline lifeline = (ILifeline) TestSupport.instance().getNamedElementByClassAndName(
            ILifeline.class,
            "foo");
        
        // Create input DTO
        LifelineWithLengthDTO inputDTO = new LifelineWithLengthDTO(
            lifeline.getPresentations()[0].getID(),
            100);
        
        // ----------------------------------------
        // Call setLength()
        // ----------------------------------------
        NodePresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setLength,
            tool,
            inputDTO,
            NodePresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check length after setting
        String lengthProperty = lifeline.getPresentations()[0].getProperty(Key.LIFELINE_LENGTH);
        assertNotNull(lengthProperty);
        assertEquals(100, (int) Double.parseDouble(lengthProperty));
    }
    
    @Test
    void setLength_ng_modelElementIdGiven() throws Exception {
        // Get lifeline
        ILifeline lifeline = (ILifeline) TestSupport.instance().getNamedElementByClassAndName(
            ILifeline.class,
            "foo");
        
        // Create input DTO
        LifelineWithLengthDTO inputDTO = new LifelineWithLengthDTO(
            lifeline.getId(),
            100);
        
        // ----------------------------------------
        // Call setLength()
        // ----------------------------------------
        assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setLength,
                tool,
                inputDTO,
                NodePresentationDTO.class);
        });
    }
    
    @Test
    void setLength_ng_otherNodePresentationType() throws Exception {
        // Get lifeline
        ILifeline lifeline = (ILifeline) TestSupport.instance().getNamedElementByClassAndName(
            ILifeline.class,
            "foo");
        
        // Get node presentation
        INodePresentation notLifelinePresentation = null;
        for (IPresentation presentation : lifeline.getPresentations()[0].getDiagram().getPresentations()) {
            if (presentation instanceof INodePresentation
                && !"Lifeline".equals(presentation.getType())) {
                notLifelinePresentation = (INodePresentation) presentation;
                break;
            }
        }
        assertNotNull(notLifelinePresentation);
        
        // Create input DTO
        LifelineWithLengthDTO inputDTO = new LifelineWithLengthDTO(
            notLifelinePresentation.getID(),
            100);
        
        // ----------------------------------------
        // Call setLength()
        // ----------------------------------------
        assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setLength,
                tool,
                inputDTO,
                NodePresentationDTO.class);
        });
    }
    
    @Test
    void setLength_ng_tooShort() throws Exception {
        // Get lifeline
        ILifeline lifeline = (ILifeline) TestSupport.instance().getNamedElementByClassAndName(
            ILifeline.class,
            "foo");
        IPresentation lifelinePresentation = lifeline.getPresentations()[0];
        String lengthBefore = lifelinePresentation.getProperty(Key.LIFELINE_LENGTH);
        
        // Create input DTO
        LifelineWithLengthDTO inputDTO = new LifelineWithLengthDTO(
            lifelinePresentation.getID(),
            10);
        
        // ----------------------------------------
        // Call setLength()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setLength,
                tool,
                inputDTO,
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("Cannot set the length of the lifeline 'foo : Foo' to 10: it is too short"));
        assertInstanceOf(InvalidEditingException.class, exception.getCause().getCause());
        
        // Check that the length is unchanged
        assertEquals(lengthBefore, lifelinePresentation.getProperty(Key.LIFELINE_LENGTH));
    }
    
    @Test
    void setLength_ng_notPositive() throws Exception {
        // Get lifeline
        ILifeline lifeline = (ILifeline) TestSupport.instance().getNamedElementByClassAndName(
            ILifeline.class,
            "foo");
        IPresentation lifelinePresentation = lifeline.getPresentations()[0];
        String lengthBefore = lifelinePresentation.getProperty(Key.LIFELINE_LENGTH);
        
        // Create input DTO
        LifelineWithLengthDTO inputDTO = new LifelineWithLengthDTO(
            lifelinePresentation.getID(),
            0);
        
        // ----------------------------------------
        // Call setLength()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setLength,
                tool,
                inputDTO,
                NodePresentationDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertEquals("The length of a lifeline must be greater than 0: 0", exception.getCause().getMessage());
        
        // Check that the length is unchanged
        assertEquals(lengthBefore, lifelinePresentation.getProperty(Key.LIFELINE_LENGTH));
    }
    
    @Test
    void setLength_ng_readOnly() throws Exception {
        // Astah rejects an edit of a read-only lifeline this way, which the test model has none of
        INodePresentation lifelinePresentation = mock(INodePresentation.class);
        when(lifelinePresentation.getType()).thenReturn("Lifeline");
        doThrow(new InvalidEditingException(InvalidEditingException.READ_ONLY_KEY, InvalidEditingException.READ_ONLY_MESSAGE))
            .when(lifelinePresentation).setProperty(Key.LIFELINE_LENGTH, "100");
        
        AstahProToolSupport astahProToolSupport = mock(AstahProToolSupport.class);
        when(astahProToolSupport.getNodePresentation("read-only-lifeline")).thenReturn(lifelinePresentation);
        
        LifelineTool toolWithMock = new LifelineTool(
            projectAccessor,
            new TransactionSupport(projectAccessor.getTransactionManager()),
            astahProToolSupport);
        
        // ----------------------------------------
        // Call setLength()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setLength,
                toolWithMock,
                new LifelineWithLengthDTO("read-only-lifeline", 100),
                NodePresentationDTO.class);
        });
        
        // Check exception
        InvalidEditingException cause = assertInstanceOf(InvalidEditingException.class, exception.getCause());
        assertEquals(InvalidEditingException.READ_ONLY_KEY, cause.getKey());
        assertEquals(InvalidEditingException.READ_ONLY_MESSAGE, cause.getMessage());
    }
}

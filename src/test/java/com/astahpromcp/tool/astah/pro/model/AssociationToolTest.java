package com.astahpromcp.tool.astah.pro.model;

import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.common.AggregationKind;
import com.astahpromcp.tool.astah.pro.common.NavigabilityKind;
import com.astahpromcp.tool.astah.pro.common.inputdto.IdDTO;
import com.astahpromcp.tool.astah.pro.model.inputdto.*;
import com.astahpromcp.tool.astah.pro.model.outputdto.AssociationDTO;
import com.astahpromcp.tool.astah.pro.model.outputdto.AttributeDTO;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.model.IAssociation;
import com.change_vision.jude.api.inf.model.IAttribute;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

public class AssociationToolTest {
    
    private ProjectAccessor projectAccessor;
    private AssociationTool tool;
    private Method getAssociationInfo;
    private Method getAssociationEndAInfo;
    private Method getAssociationEndBInfo;
    private Method setInitialValueOfAssociationEndA;
    private Method setInitialValueOfAssociationEndB;
    private Method setStaticOfAssociationEndA;
    private Method setStaticOfAssociationEndB;
    private Method setMultiplicityOfAssociationEndA;
    private Method setMultiplicityOfAssociationEndB;
    private Method setAggregationKindOfAssociationEndA;
    private Method setAggregationKindOfAssociationEndB;
    private Method setNavigabilityOfAssociationEndA;
    private Method setNavigabilityOfAssociationEndB;
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        TransactionSupport transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        projectAccessor.open("src/test/resources/modelfile/model/AssociationToolTest.asta");
        AstahProToolSupport astahProToolSupport = new AstahProToolSupport(projectAccessor);
        
        // Tool
        tool = new AssociationTool(
            projectAccessor,
            transactionSupport,
            astahProToolSupport);
        
        // getAssociationInfo() method
        getAssociationInfo = TestSupport.getAccessibleMethod(
            AssociationTool.class,
            "getAssociationInfo",
            IdDTO.class);
        
        // getAssociationEndAInfo() method
        getAssociationEndAInfo = TestSupport.getAccessibleMethod(
            AssociationTool.class,
            "getAssociationEndAInfo",
            IdDTO.class);
        
        // getAssociationEndBInfo() method
        getAssociationEndBInfo = TestSupport.getAccessibleMethod(
            AssociationTool.class,
            "getAssociationEndBInfo",
            IdDTO.class);
        
        // setInitialValueOfAssociationEndA() method
        setInitialValueOfAssociationEndA = TestSupport.getAccessibleMethod(
            AssociationTool.class,
            "setInitialValueOfAssociationEndA",
            AssociationEndWithInitialValueDTO.class);
        
        // setInitialValueOfAssociationEndB() method
        setInitialValueOfAssociationEndB = TestSupport.getAccessibleMethod(
            AssociationTool.class,
            "setInitialValueOfAssociationEndB",
            AssociationEndWithInitialValueDTO.class);
        
        // setStaticOfAssociationEndA() method
        setStaticOfAssociationEndA = TestSupport.getAccessibleMethod(
            AssociationTool.class,
            "setStaticOfAssociationEndA",
            AssociationEndWithStaticDTO.class);
        
        // setStaticOfAssociationEndB() method
        setStaticOfAssociationEndB = TestSupport.getAccessibleMethod(
            AssociationTool.class,
            "setStaticOfAssociationEndB",
            AssociationEndWithStaticDTO.class);
        
        // setMultiplicityOfAssociationEndA() method
        setMultiplicityOfAssociationEndA = TestSupport.getAccessibleMethod(
            AssociationTool.class,
            "setMultiplicityOfAssociationEndA",
            AssociationEndWithMultiplicityDTO.class);
        
        // setMultiplicityOfAssociationEndB() method
        setMultiplicityOfAssociationEndB = TestSupport.getAccessibleMethod(
            AssociationTool.class,
            "setMultiplicityOfAssociationEndB",
            AssociationEndWithMultiplicityDTO.class);
        
        // setAggregationKindOfAssociationEndA() method
        setAggregationKindOfAssociationEndA = TestSupport.getAccessibleMethod(
            AssociationTool.class,
            "setAggregationKindOfAssociationEndA",
            AssociationEndWithAggregationKindDTO.class);
        
        // setAggregationKindOfAssociationEndB() method
        setAggregationKindOfAssociationEndB = TestSupport.getAccessibleMethod(
            AssociationTool.class,
            "setAggregationKindOfAssociationEndB",
            AssociationEndWithAggregationKindDTO.class);
        
        // setNavigabilityOfAssociationEndA() method
        setNavigabilityOfAssociationEndA = TestSupport.getAccessibleMethod(
            AssociationTool.class,
            "setNavigabilityOfAssociationEndA",
            AssociationEndWithNavigabilityDTO.class);
        
        // setNavigabilityOfAssociationEndB() method
        setNavigabilityOfAssociationEndB = TestSupport.getAccessibleMethod(
            AssociationTool.class,
            "setNavigabilityOfAssociationEndB",
            AssociationEndWithNavigabilityDTO.class);
    }
    
    @AfterEach
    void tearDown() throws Exception {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    @Test
    void getAssociationInfo_ok() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(association.getId());
        
        // ----------------------------------------
        // Call getAssociationInfo()
        // ----------------------------------------
        AssociationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getAssociationInfo,
            tool,
            inputDTO,
            AssociationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(association.getMemberEnds()[1].getType().getId(), outputDTO.associationEndAOwner().id());
        assertEquals(association.getMemberEnds()[0].getType().getId(), outputDTO.associationEndBOwner().id());
    }
    
    @Test
    void getAssociationEndAInfo_ok() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(associationEndAId);
        
        // ----------------------------------------
        // Call getAssociationEndAInfo()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getAssociationEndAInfo,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void getAssociationEndBInfo_ok() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(associationEndBId);
        
        // ----------------------------------------
        // Call getAssociationEndBInfo()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getAssociationEndBInfo,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void getAssociationEndAInfo_ng_withAssociationEndB() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association ends
        String associationEndAId = association.getMemberEnds()[0].getId();
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // ----------------------------------------
        // Call getAssociationEndAInfo()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                getAssociationEndAInfo,
                tool,
                new IdDTO(associationEndBId),
                AttributeDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("because it is association end B"));
        assertTrue(exception.getCause().getMessage().contains(associationEndAId));
    }
    
    @Test
    void getAssociationEndBInfo_ng_withAssociationEndA() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association ends
        String associationEndAId = association.getMemberEnds()[0].getId();
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // ----------------------------------------
        // Call getAssociationEndBInfo()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                getAssociationEndBInfo,
                tool,
                new IdDTO(associationEndAId),
                AttributeDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("because it is association end A"));
        assertTrue(exception.getCause().getMessage().contains(associationEndBId));
    }
    
    @Test
    void getAssociationEndAInfo_ng_withOrdinaryAttribute() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Create attribute
        IClass clazz = (IClass) association.getMemberEnds()[0].getType();
        IAttribute attribute = new TransactionSupport(projectAccessor.getTransactionManager()).call(() -> {
            return projectAccessor.getModelEditorFactory().getBasicModelEditor().createAttribute(clazz, "ordinaryAttribute", "int");
        });
        
        // ----------------------------------------
        // Call getAssociationEndAInfo()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                getAssociationEndAInfo,
                tool,
                new IdDTO(attribute.getId()),
                AttributeDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("because it is not an end of an association"));
    }
    
    @Test
    void setInitialValueOfAssociationEndA_ok() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithInitialValueDTO inputDTO = new AssociationEndWithInitialValueDTO(
            associationEndAId,
            "888");
        
        // Check initial value before setting
        assertNotEquals("888", association.getMemberEnds()[0].getInitialValue());
        
        // ----------------------------------------
        // Call setInitialValueOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setInitialValueOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check initial value after setting
        assertEquals("888", association.getMemberEnds()[0].getInitialValue());
    }
    
    @Test
    void setInitialValueOfAssociationEndB_ok() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithInitialValueDTO inputDTO = new AssociationEndWithInitialValueDTO(
            associationEndBId,
            "888");
        
        // Check initial value before setting
        assertNotEquals("888", association.getMemberEnds()[1].getInitialValue());
        
        // ----------------------------------------
        // Call setInitialValueOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setInitialValueOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check initial value after setting
        assertEquals("888", association.getMemberEnds()[1].getInitialValue());
    }
    
    @Test
    void setStaticOfAssociationEndA_ok() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithStaticDTO inputDTO = new AssociationEndWithStaticDTO(
            associationEndAId,
            true);
        
        // Check static before setting
        assertFalse(association.getMemberEnds()[0].isStatic());
        
        // ----------------------------------------
        // Call setStaticOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setStaticOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check static after setting
        assertTrue(association.getMemberEnds()[0].isStatic());
    }
    
    @Test
    void setStaticOfAssociationEndB_ok() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithStaticDTO inputDTO = new AssociationEndWithStaticDTO(
            associationEndBId,
            true);
        
        // Check static before setting
        assertFalse(association.getMemberEnds()[1].isStatic());
        
        // ----------------------------------------
        // Call setStaticOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setStaticOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check static after setting
        assertTrue(association.getMemberEnds()[1].isStatic());
    }
    
    @Test
    void setMultiplicityOfAssociationEndA_ok_byInt_1() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndAId,
            "1",
            "10");
        
        // Check multiplicity before setting
        assertNotEquals("1..10", association.getMemberEnds()[0].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("1..10", association.getMemberEnds()[0].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndA_ok_byInt_2() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndAId,
            "10",
            "*");
        
        // Check multiplicity before setting
        assertNotEquals("10..*", association.getMemberEnds()[0].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("10..*", association.getMemberEnds()[0].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndA_ok_byString() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndAId,
            "MIN",
            "MAX");
        
        // Check multiplicity before setting
        assertNotEquals("MIN..MAX", association.getMemberEnds()[0].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("MIN..MAX", association.getMemberEnds()[0].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndA_ok_byIntAndString() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndAId,
            "0",
            "MAX");
        
        // Check multiplicity before setting
        assertNotEquals("0..MAX", association.getMemberEnds()[0].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("0..MAX", association.getMemberEnds()[0].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndA_ok_byStringAndInt() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndAId,
            "MIN",
            "5");
        
        // Check multiplicity before setting
        assertNotEquals("MIN..5", association.getMemberEnds()[0].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("MIN..5", association.getMemberEnds()[0].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndA_ok_byString_withOneValue_1() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndAId,
            "MAX",
            "");
        
        // Check multiplicity before setting
        assertNotEquals("MAX", association.getMemberEnds()[0].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("MAX", association.getMemberEnds()[0].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndA_ok_byString_withOneValue_2() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndAId,
            "",
            "MAX");
        
        // Check multiplicity before setting
        assertNotEquals("MAX", association.getMemberEnds()[0].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("MAX", association.getMemberEnds()[0].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndA_ok_byInt_withOneValue_1() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndAId,
            "5",
            "");
        
        // Check multiplicity before setting
        assertNotEquals("5", association.getMemberEnds()[0].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("5", association.getMemberEnds()[0].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndA_ok_byInt_withOneValue_2() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndAId,
            "",
            "5");
        
        // Check multiplicity before setting
        assertNotEquals("5", association.getMemberEnds()[0].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("5", association.getMemberEnds()[0].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndA_ok_withSameValue() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndAId,
            "5",
            "5");
        
        // Check multiplicity before setting
        assertNotEquals("5", association.getMemberEnds()[0].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("5", association.getMemberEnds()[0].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndA_ng_withRange() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO (Astah would store '5..2' as '0..*')
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndAId,
            "5..2",
            "");
        
        // Keep multiplicity before setting
        String multiplicityBefore = association.getMemberEnds()[0].getMultiplicityRangeString();
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndA()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setMultiplicityOfAssociationEndA,
                tool,
                inputDTO,
                AttributeDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("Invalid multiplicity bound '5..2'"));
        
        // Check that the multiplicity is not changed
        assertEquals(multiplicityBefore, association.getMemberEnds()[0].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndB_ok_byInt_1() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndBId,
            "1",
            "10");
        
        // Check multiplicity before setting
        assertNotEquals("1..10", association.getMemberEnds()[1].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("1..10", association.getMemberEnds()[1].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndB_ok_byInt_2() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndBId,
            "10",
            "*");
        
        // Check multiplicity before setting
        assertNotEquals("10..*", association.getMemberEnds()[1].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("10..*", association.getMemberEnds()[1].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndB_ok_byString() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndBId,
            "MIN",
            "MAX");
        
        // Check multiplicity before setting
        assertNotEquals("MIN..MAX", association.getMemberEnds()[1].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("MIN..MAX", association.getMemberEnds()[1].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndB_ok_byIntAndString() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndBId,
            "0",
            "MAX");
        
        // Check multiplicity before setting
        assertNotEquals("0..MAX", association.getMemberEnds()[1].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("0..MAX", association.getMemberEnds()[1].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndB_ok_byStringAndInt() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndBId,
            "MIN",
            "5");
        
        // Check multiplicity before setting
        assertNotEquals("MIN..5", association.getMemberEnds()[1].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("MIN..5", association.getMemberEnds()[1].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndB_ok_byString_withOneValue_1() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndBId,
            "MAX",
            "");
        
        // Check multiplicity before setting
        assertNotEquals("MAX", association.getMemberEnds()[1].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("MAX", association.getMemberEnds()[1].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndB_ok_byString_withOneValue_2() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndBId,
            "",
            "MAX");
        
        // Check multiplicity before setting
        assertNotEquals("MAX", association.getMemberEnds()[1].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("MAX", association.getMemberEnds()[1].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndB_ok_byInt_withOneValue_1() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndBId,
            "5",
            "");
        
        // Check multiplicity before setting
        assertNotEquals("5", association.getMemberEnds()[1].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("5", association.getMemberEnds()[1].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndB_ok_byInt_withOneValue_2() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndBId,
            "",
            "5");
        
        // Check multiplicity before setting
        assertNotEquals("5", association.getMemberEnds()[1].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("5", association.getMemberEnds()[1].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndB_ok_withSameValue() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndBId,
            "5",
            "5");
        
        // Check multiplicity before setting
        assertNotEquals("5", association.getMemberEnds()[1].getMultiplicityRangeString());
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setMultiplicityOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check multiplicity after setting
        assertEquals("5", association.getMemberEnds()[1].getMultiplicityRangeString());
    }
    
    @Test
    void setMultiplicityOfAssociationEndB_ng_withRange() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO (Astah would store '5..2' as '0..*')
        AssociationEndWithMultiplicityDTO inputDTO = new AssociationEndWithMultiplicityDTO(
            associationEndBId,
            "5..2",
            "");
        
        // Keep multiplicity before setting
        String multiplicityBefore = association.getMemberEnds()[1].getMultiplicityRangeString();
        
        // ----------------------------------------
        // Call setMultiplicityOfAssociationEndB()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setMultiplicityOfAssociationEndB,
                tool,
                inputDTO,
                AttributeDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("Invalid multiplicity bound '5..2'"));
        
        // Check that the multiplicity is not changed
        assertEquals(multiplicityBefore, association.getMemberEnds()[1].getMultiplicityRangeString());
    }
    
    @Test
    void setAggregationKindOfAssociationEndA_ok() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithAggregationKindDTO inputDTO = new AssociationEndWithAggregationKindDTO(
            associationEndAId,
            AggregationKind.AGGREGATE);
        
        // Check aggregation kind before setting
        assertFalse(association.getMemberEnds()[0].isAggregate());
        
        // ----------------------------------------
        // Call setAggregationKindOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setAggregationKindOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check aggregation kind after setting
        assertTrue(association.getMemberEnds()[0].isAggregate());
        assertFalse(association.getMemberEnds()[0].isComposite());
        assertFalse(association.getMemberEnds()[1].isAggregate());
        assertFalse(association.getMemberEnds()[1].isComposite());
    }
    
    @Test
    void setAggregationKindOfAssociationEndB_ok() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithAggregationKindDTO inputDTO = new AssociationEndWithAggregationKindDTO(
            associationEndBId,
            AggregationKind.COMPOSITE);
        
        // Check aggregation kind before setting
        assertFalse(association.getMemberEnds()[1].isComposite());
        
        // ----------------------------------------
        // Call setAggregationKindOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setAggregationKindOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check aggregation kind after setting
        assertFalse(association.getMemberEnds()[0].isAggregate());
        assertFalse(association.getMemberEnds()[0].isComposite());
        assertFalse(association.getMemberEnds()[1].isAggregate());
        assertTrue(association.getMemberEnds()[1].isComposite());
    }
    
    @Test
    void setNavigabilityOfAssociationEndA_ok() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end A
        String associationEndAId = association.getMemberEnds()[0].getId();
        
        // Create input DTO
        AssociationEndWithNavigabilityDTO inputDTO = new AssociationEndWithNavigabilityDTO(
            associationEndAId,
            NavigabilityKind.NON_NAVIGABLE);
        
        // Check navigability before setting
        assertNotEquals("Non_Navigable", association.getMemberEnds()[0].getNavigability());
        
        // ----------------------------------------
        // Call setNavigabilityOfAssociationEndA()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setNavigabilityOfAssociationEndA,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check navigability after setting
        assertEquals("Non_Navigable", association.getMemberEnds()[0].getNavigability());
        assertNotEquals("Non_Navigable", association.getMemberEnds()[1].getNavigability());
    }
    
    @Test
    void setNavigabilityOfAssociationEndB_ok() throws Exception {
        // Get association
        IAssociation association = (IAssociation) TestSupport.instance().getNamedElementByClassAndName(
            IAssociation.class,
            "");
        
        // Get association end B
        String associationEndBId = association.getMemberEnds()[1].getId();
        
        // Create input DTO
        AssociationEndWithNavigabilityDTO inputDTO = new AssociationEndWithNavigabilityDTO(
            associationEndBId,
            NavigabilityKind.NON_NAVIGABLE);
        
        // Check navigability before setting
        assertNotEquals("Non_Navigable", association.getMemberEnds()[1].getNavigability());
        
        // ----------------------------------------
        // Call setNavigabilityOfAssociationEndB()
        // ----------------------------------------
        AttributeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setNavigabilityOfAssociationEndB,
            tool,
            inputDTO,
            AttributeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check navigability after setting
        assertNotEquals("Non_Navigable", association.getMemberEnds()[0].getNavigability());
        assertEquals("Non_Navigable", association.getMemberEnds()[1].getNavigability());
    }
}

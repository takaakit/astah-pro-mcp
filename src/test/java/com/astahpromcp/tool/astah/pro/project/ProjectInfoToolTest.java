package com.astahpromcp.tool.astah.pro.project;

import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.common.inputdto.IdDTO;
import com.astahpromcp.tool.astah.pro.common.outputdto.*;
import com.astahpromcp.tool.astah.pro.common.outputdto.assembler.NameIdTypeDTOAssembler;
import com.astahpromcp.tool.astah.pro.project.inputdto.SearchDTO;
import com.astahpromcp.tool.astah.pro.project.inputdto.SnapshotChunkDTO;
import com.astahpromcp.tool.astah.pro.project.outputdto.AllDefinitionNameIdTypeDTO;
import com.astahpromcp.tool.astah.pro.project.outputdto.AllLabelIdTypeInfoDTO;
import com.astahpromcp.tool.astah.pro.project.outputdto.AllNameIdTypeInfoDTO;
import com.astahpromcp.tool.astah.pro.project.outputdto.NameIdTypeDefinitionListDTO;
import com.astahpromcp.tool.astah.pro.project.outputdto.NameIdTypeNamespaceListDTO;
import com.astahpromcp.tool.astah.pro.project.outputdto.SourceTargetNameIdTypeListDTO;
import com.astahpromcp.tool.common.inputdto.NoInputDTO;
import com.astahpromcp.tool.visualization.outputdto.PlantumlDTO;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.editor.BasicModelEditor;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.model.INamedElement;
import com.change_vision.jude.api.inf.model.IOperation;
import com.change_vision.jude.api.inf.model.IPackage;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import net.sourceforge.plantuml.BlockUml;
import net.sourceforge.plantuml.SourceStringReader;
import net.sourceforge.plantuml.classdiagram.ClassDiagram;
import net.sourceforge.plantuml.core.Diagram;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

public class ProjectInfoToolTest {
    
    private ProjectAccessor projectAccessor;
    private TransactionSupport transactionSupport;
    private ProjectInfoTool tool;
    private Method getAllNamedElements;
    private Method getNamedElementsChunk;
    private Method getAllPresentations;
    private Method getPresentationsChunk;
    private Method getAllDefinitions;
    private Method getDefinitionsChunk;
    private Method getAllConstraintsAndConditions;
    private Method retrieveReferencesToAndFromClassifier;
    private Method searchWithinNamedElements;
    private Method searchWithinPresentations;
    private Method retrieveClassifiersWithinPackage;
    private Method retrievePackageStructureAsPlantuml;
    private Method retrieveRelationshipsAsPlantuml;
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        projectAccessor.open("src/test/resources/modelfile/project/ProjectInfoToolTest.asta");
        AstahProToolSupport astahProToolSupport = new AstahProToolSupport(projectAccessor);
        
        // Tool
        tool = new ProjectInfoTool(
            projectAccessor,
            astahProToolSupport);
        
        // getAllNamedElements() method
        getAllNamedElements = TestSupport.getAccessibleMethod(
            ProjectInfoTool.class,
            "getAllNamedElements",
            NoInputDTO.class);
        
        // getNamedElementsChunk() method
        getNamedElementsChunk = TestSupport.getAccessibleMethod(
            ProjectInfoTool.class,
            "getNamedElementsChunk",
            SnapshotChunkDTO.class);
        
        // getAllPresentations() method
        getAllPresentations = TestSupport.getAccessibleMethod(
            ProjectInfoTool.class,
            "getAllPresentations",
            NoInputDTO.class);
        
        // getPresentationsChunk() method
        getPresentationsChunk = TestSupport.getAccessibleMethod(
            ProjectInfoTool.class,
            "getPresentationsChunk",
            SnapshotChunkDTO.class);
        
        // getAllDefinitions() method
        getAllDefinitions = TestSupport.getAccessibleMethod(
            ProjectInfoTool.class,
            "getAllDefinitions",
            NoInputDTO.class);
        
        // getDefinitionsChunk() method
        getDefinitionsChunk = TestSupport.getAccessibleMethod(
            ProjectInfoTool.class,
            "getDefinitionsChunk",
            SnapshotChunkDTO.class);
        
        // getAllConstraintsAndConditions() method
        getAllConstraintsAndConditions = TestSupport.getAccessibleMethod(
            ProjectInfoTool.class,
            "getAllConstraintsAndConditions",
            NoInputDTO.class);
        
        // retrieveReferencesToAndFromClassifier() method
        retrieveReferencesToAndFromClassifier = TestSupport.getAccessibleMethod(
            ProjectInfoTool.class,
            "retrieveReferencesToAndFromClassifier",
            IdDTO.class);
        
        // searchWithinNamedElements() method
        searchWithinNamedElements = TestSupport.getAccessibleMethod(
            ProjectInfoTool.class,
            "searchWithinNamedElements",
            SearchDTO.class);
        
        // searchWithinPresentations() method
        searchWithinPresentations = TestSupport.getAccessibleMethod(
            ProjectInfoTool.class,
            "searchWithinPresentations",
            SearchDTO.class);
        
        // retrieveClassifiersWithinPackage() method
        retrieveClassifiersWithinPackage = TestSupport.getAccessibleMethod(
            ProjectInfoTool.class,
            "retrieveClassifiersWithinPackage",
            IdDTO.class);
        
        // retrievePackageStructureAsPlantuml() method
        retrievePackageStructureAsPlantuml = TestSupport.getAccessibleMethod(
            ProjectInfoTool.class,
            "retrievePackageStructureAsPlantuml",
            NoInputDTO.class);
        
        // retrieveRelationshipsAsPlantuml() method
        retrieveRelationshipsAsPlantuml = TestSupport.getAccessibleMethod(
            ProjectInfoTool.class,
            "retrieveRelationshipsAsPlantuml",
            NoInputDTO.class);
    }
    
    @AfterEach
    void tearDown() throws Exception {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    @Test
    void getAllNamedElements_ok() throws Exception {
        // Create input DTO
        NoInputDTO inputDTO = new NoInputDTO();
        
        // ----------------------------------------
        // Call getAllNamedElements()
        // ----------------------------------------
        AllNameIdTypeInfoDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getAllNamedElements,
            tool,
            inputDTO,
            AllNameIdTypeInfoDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void getAllNamedElements_ok_sameSnapshotIdWhileTheModelIsUnchanged() throws Exception {
        // Create input DTO
        NoInputDTO inputDTO = new NoInputDTO();
        
        // ----------------------------------------
        // Call getAllNamedElements()
        // ----------------------------------------
        AllNameIdTypeInfoDTO first = TestSupport.instance().invokeToolMethodReturningDto(
            getAllNamedElements,
            tool,
            inputDTO,
            AllNameIdTypeInfoDTO.class);
        AllNameIdTypeInfoDTO second = TestSupport.instance().invokeToolMethodReturningDto(
            getAllNamedElements,
            tool,
            inputDTO,
            AllNameIdTypeInfoDTO.class);
        
        // Check output DTO
        assertEquals(first.snapshotId(), second.snapshotId());
        assertEquals(first.firstChunk(), second.firstChunk());
    }
    
    @Test
    void getNamedElementsChunk_ok() throws Exception {
        // ----------------------------------------
        // Call getAllNamedElements()
        // ----------------------------------------
        AllNameIdTypeInfoDTO info = TestSupport.instance().invokeToolMethodReturningDto(
            getAllNamedElements,
            tool,
            new NoInputDTO(),
            AllNameIdTypeInfoDTO.class);
        
        // Create input DTO
        SnapshotChunkDTO inputDTO = new SnapshotChunkDTO(info.snapshotId(), 0);
        
        // ----------------------------------------
        // Call getNamedElementsChunk()
        // ----------------------------------------
        NameIdTypeListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getNamedElementsChunk,
            tool,
            inputDTO,
            NameIdTypeListDTO.class);
        
        // Check output DTO
        assertEquals(info.firstChunk(), outputDTO.value());
    }
    
    @Test
    void getNamedElementsChunk_ok_changeTheListDoesNotShow() throws Exception {
        // ----------------------------------------
        // Call getAllNamedElements()
        // ----------------------------------------
        AllNameIdTypeInfoDTO info = TestSupport.instance().invokeToolMethodReturningDto(
            getAllNamedElements,
            tool,
            new NoInputDTO(),
            AllNameIdTypeInfoDTO.class);
        
        // Get class
        IClass clazz = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Foo");
        
        // A definition is not part of the list of names, identifiers and types
        transactionSupport.run(() -> clazz.setDefinition("Changed after the snapshot."));
        
        // Create input DTO
        SnapshotChunkDTO inputDTO = new SnapshotChunkDTO(info.snapshotId(), 0);
        
        // ----------------------------------------
        // Call getNamedElementsChunk()
        // ----------------------------------------
        NameIdTypeListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getNamedElementsChunk,
            tool,
            inputDTO,
            NameIdTypeListDTO.class);
        
        // Check output DTO
        assertEquals(info.firstChunk(), outputDTO.value());
    }
    
    @Test
    void getNamedElementsChunk_ng_modelEditedSinceTheSnapshot() throws Exception {
        // ----------------------------------------
        // Call getAllNamedElements()
        // ----------------------------------------
        AllNameIdTypeInfoDTO info = TestSupport.instance().invokeToolMethodReturningDto(
            getAllNamedElements,
            tool,
            new NoInputDTO(),
            AllNameIdTypeInfoDTO.class);
        
        // Another agent adds a class between the two calls
        transactionSupport.run(() -> projectAccessor.getModelEditorFactory().getBasicModelEditor()
            .createClass(projectAccessor.getProject(), "AddedAfterTheSnapshot"));
        
        // ----------------------------------------
        // Call getNamedElementsChunk()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                getNamedElementsChunk,
                tool,
                new SnapshotChunkDTO(info.snapshotId(), 0),
                NameIdTypeListDTO.class);
        });
        
        // Check exception
        assertListChangedError(exception, "get_info_of_all_named_elements");
    }
    
    @Test
    void getNamedElementsChunk_ng_anotherProjectOpened() throws Exception {
        // ----------------------------------------
        // Call getAllNamedElements()
        // ----------------------------------------
        AllNameIdTypeInfoDTO info = TestSupport.instance().invokeToolMethodReturningDto(
            getAllNamedElements,
            tool,
            new NoInputDTO(),
            AllNameIdTypeInfoDTO.class);
        
        // Open another project
        projectAccessor.close();
        projectAccessor.open("src/test/resources/modelfile/project/ProjectAccessorToolTest.asta");
        
        // ----------------------------------------
        // Call getNamedElementsChunk()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                getNamedElementsChunk,
                tool,
                new SnapshotChunkDTO(info.snapshotId(), 0),
                NameIdTypeListDTO.class);
        });
        
        // Check exception
        assertListChangedError(exception, "get_info_of_all_named_elements");
    }
    
    @Test
    void getNamedElementsChunk_ng_chunkIndexOutOfRange() throws Exception {
        // ----------------------------------------
        // Call getAllNamedElements()
        // ----------------------------------------
        AllNameIdTypeInfoDTO info = TestSupport.instance().invokeToolMethodReturningDto(
            getAllNamedElements,
            tool,
            new NoInputDTO(),
            AllNameIdTypeInfoDTO.class);
        
        // ----------------------------------------
        // Call getNamedElementsChunk()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                getNamedElementsChunk,
                tool,
                new SnapshotChunkDTO(info.snapshotId(), info.totalChunks()),
                NameIdTypeListDTO.class);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("'chunkIndex'"), exception.getCause().getMessage());
        assertTrue(exception.getCause().getMessage().contains(String.valueOf(info.totalChunks())), exception.getCause().getMessage());
    }
    
    @Test
    void getAllPresentations_ok() throws Exception {
        // Create input DTO
        NoInputDTO inputDTO = new NoInputDTO();
        
        // ----------------------------------------
        // Call getAllPresentations()
        // ----------------------------------------
        AllLabelIdTypeInfoDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getAllPresentations,
            tool,
            inputDTO,
            AllLabelIdTypeInfoDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void getPresentationsChunk_ok() throws Exception {
        AllLabelIdTypeInfoDTO info = TestSupport.instance().invokeToolMethodReturningDto(
            getAllPresentations,
            tool,
            new NoInputDTO(),
            AllLabelIdTypeInfoDTO.class);
        
        // Create input DTO
        SnapshotChunkDTO inputDTO = new SnapshotChunkDTO(info.snapshotId(), 0);
        
        // ----------------------------------------
        // Call getPresentationsChunk()
        // ----------------------------------------
        LabelIdTypeListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getPresentationsChunk,
            tool,
            inputDTO,
            LabelIdTypeListDTO.class);
        
        // Check output DTO
        assertEquals(info.firstChunk(), outputDTO.value());
    }
    
    @Test
    void getPresentationsChunk_ng_labelChangedSinceTheSnapshot() throws Exception {
        AllLabelIdTypeInfoDTO info = TestSupport.instance().invokeToolMethodReturningDto(
            getAllPresentations,
            tool,
            new NoInputDTO(),
            AllLabelIdTypeInfoDTO.class);
        
        // Get class
        IClass clazz = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Foo");
        
        // Renaming a class that is drawn on a diagram changes the label of its presentation
        transactionSupport.run(() -> clazz.setName(clazz.getName() + "Renamed"));
        
        // ----------------------------------------
        // Call getPresentationsChunk()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                getPresentationsChunk,
                tool,
                new SnapshotChunkDTO(info.snapshotId(), 0),
                LabelIdTypeListDTO.class);
        });
        
        // Check exception
        assertListChangedError(exception, "get_info_of_all_prsts");
    }
    
    @Test
    void getAllDefinitions_ok() throws Exception {
        // Create input DTO
        NoInputDTO inputDTO = new NoInputDTO();
        
        // ----------------------------------------
        // Call getAllDefinitions()
        // ----------------------------------------
        AllDefinitionNameIdTypeDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getAllDefinitions,
            tool,
            inputDTO,
            AllDefinitionNameIdTypeDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void getDefinitionsChunk_ok() throws Exception {
        AllDefinitionNameIdTypeDTO info = TestSupport.instance().invokeToolMethodReturningDto(
            getAllDefinitions,
            tool,
            new NoInputDTO(),
            AllDefinitionNameIdTypeDTO.class);
        
        // Create input DTO
        SnapshotChunkDTO inputDTO = new SnapshotChunkDTO(info.snapshotId(), 0);
        
        // ----------------------------------------
        // Call getDefinitionsChunk()
        // ----------------------------------------
        DefinitionNameIdTypeListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getDefinitionsChunk,
            tool,
            inputDTO,
            DefinitionNameIdTypeListDTO.class);
        
        // Check output DTO
        assertEquals(info.firstChunk(), outputDTO.value());
    }
    
    @Test
    void getDefinitionsChunk_ng_definitionChangedSinceTheSnapshot() throws Exception {
        AllDefinitionNameIdTypeDTO info = TestSupport.instance().invokeToolMethodReturningDto(
            getAllDefinitions,
            tool,
            new NoInputDTO(),
            AllDefinitionNameIdTypeDTO.class);
        
        // Get class
        IClass clazz = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Foo");
        
        // Set definition
        transactionSupport.run(() -> clazz.setDefinition("Changed after the snapshot."));
        
        // ----------------------------------------
        // Call getDefinitionsChunk()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                getDefinitionsChunk,
                tool,
                new SnapshotChunkDTO(info.snapshotId(), 0),
                DefinitionNameIdTypeListDTO.class);
        });
        
        // Check exception
        assertListChangedError(exception, "get_info_of_all_definitions");
    }
    
    @Test
    void getAllConstraintsAndConditions_ok() throws Exception {
        // Create input DTO
        NoInputDTO inputDTO = new NoInputDTO();
        
        // ----------------------------------------
        // Call getAllConstraintsAndConditions()
        // ----------------------------------------
        ReportDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getAllConstraintsAndConditions,
            tool,
            inputDTO,
            ReportDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.contents());
    }
    
    @Test
    void getAllConstraintsAndConditions_ok_readsAPrefixAsAConditionOnlyOnAnOperation() throws Exception {
        // Get class
        IClass clazz = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Foo");
        
        // Get operation
        IOperation operation = (IOperation) TestSupport.instance().getNamedElementByClassAndName(
            IOperation.class,
            "getTest03");
        
        // Add constraints and conditions
        BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        transactionSupport.run(() -> {
            basicModelEditor.createConstraint(clazz, "PRECONDITION:literal");
            basicModelEditor.createConstraint(clazz, "POSTCONDITION:literal");
            operation.addPreCondition("x > 0");
            operation.addPostCondition("y > 0");
        });
        
        // Create input DTO
        NoInputDTO inputDTO = new NoInputDTO();
        
        // ----------------------------------------
        // Call getAllConstraintsAndConditions()
        // ----------------------------------------
        ReportDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getAllConstraintsAndConditions,
            tool,
            inputDTO,
            ReportDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertTrue(outputDTO.contents().contains("# Foo\nType: Class\nID: " + clazz.getId() + "\nConstraint:\n```\nPRECONDITION:literal\n```\n"), outputDTO.contents());
        assertTrue(outputDTO.contents().contains("# Foo\nType: Class\nID: " + clazz.getId() + "\nConstraint:\n```\nPOSTCONDITION:literal\n```\n"), outputDTO.contents());
        assertTrue(outputDTO.contents().contains("# Test01.getTest03\nType: Operation\nID: " + operation.getId() + "\nPrecondition:\n```\nx > 0\n```\n"), outputDTO.contents());
        assertTrue(outputDTO.contents().contains("# Test01.getTest03\nType: Operation\nID: " + operation.getId() + "\nPostcondition:\n```\ny > 0\n```\n"), outputDTO.contents());
    }
    
    @Test
    void retrieveReferencesToAndFromClassifier_ok() throws Exception {
        // Get classifier
        IClass classifier = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Baz");
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(classifier.getId());
        
        // ----------------------------------------
        // Call retrieveReferencesToAndFromClassifier()
        // ----------------------------------------
        SourceTargetNameIdTypeListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            retrieveReferencesToAndFromClassifier,
            tool,
            inputDTO,
            SourceTargetNameIdTypeListDTO.class);
        
        // Get classifier
        IClass quux01 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux01");
        IClass quux02 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux02");
        IClass quux03 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux03");
        IClass quux04 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux04");
        IClass quux05 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux05");
        IClass quux06 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux06");
        IClass quux07 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux07");
        IClass quux08 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux08");
        IClass quux09 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux09");
        IClass quux10 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux10");
        IClass quux11 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux11");
        IClass quux12 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux12");
        IClass quux13 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux13");
        IClass quux14 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux14");
        IClass quux15 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quux15");
        
        IClass quuy01 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy01");
        IClass quuy02 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy02");
        IClass quuy03 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy03");
        IClass quuy04 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy04");
        IClass quuy05 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy05");
        IClass quuy06 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy06");
        IClass quuy07 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy07");
        IClass quuy08 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy08");
        IClass quuy09 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy09");
        IClass quuy10 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy10");
        IClass quuy11 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy11");
        IClass quuy12 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy12");
        IClass quuy13 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy13");
        IClass quuy14 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy14");
        IClass quuy15 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy15");
        IClass quuy16 = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Quuy16");
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        NameIdTypeDTO quux01DTO = NameIdTypeDTOAssembler.toDTO(quux01);
        NameIdTypeDTO quux02DTO = NameIdTypeDTOAssembler.toDTO(quux02);
        NameIdTypeDTO quux03DTO = NameIdTypeDTOAssembler.toDTO(quux03);
        NameIdTypeDTO quux04DTO = NameIdTypeDTOAssembler.toDTO(quux04);
        NameIdTypeDTO quux05DTO = NameIdTypeDTOAssembler.toDTO(quux05);
        NameIdTypeDTO quux06DTO = NameIdTypeDTOAssembler.toDTO(quux06);
        NameIdTypeDTO quux07DTO = NameIdTypeDTOAssembler.toDTO(quux07);
        NameIdTypeDTO quux08DTO = NameIdTypeDTOAssembler.toDTO(quux08);
        NameIdTypeDTO quux09DTO = NameIdTypeDTOAssembler.toDTO(quux09);
        NameIdTypeDTO quux10DTO = NameIdTypeDTOAssembler.toDTO(quux10);
        NameIdTypeDTO quux11DTO = NameIdTypeDTOAssembler.toDTO(quux11);
        NameIdTypeDTO quux12DTO = NameIdTypeDTOAssembler.toDTO(quux12);
        NameIdTypeDTO quux13DTO = NameIdTypeDTOAssembler.toDTO(quux13);
        NameIdTypeDTO quux14DTO = NameIdTypeDTOAssembler.toDTO(quux14);
        NameIdTypeDTO quux15DTO = NameIdTypeDTOAssembler.toDTO(quux15);
        
        List<NameIdTypeDTO> associationSources = outputDTO.associationSources();
        assertTrue(associationSources.contains(quux01DTO));
        assertTrue(associationSources.contains(quux02DTO));
        assertTrue(associationSources.contains(quux03DTO));
        assertTrue(associationSources.contains(quux04DTO));
        assertTrue(associationSources.contains(quux05DTO));
        assertTrue(associationSources.contains(quux06DTO));
        assertTrue(associationSources.contains(quux07DTO));
        assertTrue(associationSources.contains(quux08DTO));
        
        List<NameIdTypeDTO> inheritanceSources = outputDTO.inheritanceSources();
        assertTrue(inheritanceSources.contains(quux09DTO));
        
        List<NameIdTypeDTO> dependencySources = outputDTO.dependencySources();
        assertTrue(dependencySources.contains(quux10DTO));
        assertTrue(dependencySources.contains(quux11DTO));
        
        List<NameIdTypeDTO> typeUsageSources = outputDTO.typeUsageSources();
        assertTrue(typeUsageSources.contains(quux12DTO));
        assertTrue(typeUsageSources.contains(quux13DTO));
        assertTrue(typeUsageSources.contains(quux14DTO));
        assertTrue(typeUsageSources.contains(quux15DTO));
        
        NameIdTypeDTO quuy01DTO = NameIdTypeDTOAssembler.toDTO(quuy01);
        NameIdTypeDTO quuy02DTO = NameIdTypeDTOAssembler.toDTO(quuy02);
        NameIdTypeDTO quuy03DTO = NameIdTypeDTOAssembler.toDTO(quuy03);
        NameIdTypeDTO quuy04DTO = NameIdTypeDTOAssembler.toDTO(quuy04);
        NameIdTypeDTO quuy05DTO = NameIdTypeDTOAssembler.toDTO(quuy05);
        NameIdTypeDTO quuy06DTO = NameIdTypeDTOAssembler.toDTO(quuy06);
        NameIdTypeDTO quuy07DTO = NameIdTypeDTOAssembler.toDTO(quuy07);
        NameIdTypeDTO quuy08DTO = NameIdTypeDTOAssembler.toDTO(quuy08);
        NameIdTypeDTO quuy09DTO = NameIdTypeDTOAssembler.toDTO(quuy09);
        NameIdTypeDTO quuy10DTO = NameIdTypeDTOAssembler.toDTO(quuy10);
        NameIdTypeDTO quuy11DTO = NameIdTypeDTOAssembler.toDTO(quuy11);
        NameIdTypeDTO quuy12DTO = NameIdTypeDTOAssembler.toDTO(quuy12);
        NameIdTypeDTO quuy13DTO = NameIdTypeDTOAssembler.toDTO(quuy13);
        NameIdTypeDTO quuy14DTO = NameIdTypeDTOAssembler.toDTO(quuy14);
        NameIdTypeDTO quuy15DTO = NameIdTypeDTOAssembler.toDTO(quuy15);
        NameIdTypeDTO quuy16DTO = NameIdTypeDTOAssembler.toDTO(quuy16);
        
        List<NameIdTypeDTO> associationTargets = outputDTO.associationTargets();
        assertTrue(associationTargets.contains(quuy01DTO));
        assertTrue(associationTargets.contains(quuy02DTO));
        assertTrue(associationTargets.contains(quuy03DTO));
        assertTrue(associationTargets.contains(quuy04DTO));
        assertTrue(associationTargets.contains(quuy05DTO));
        assertTrue(associationTargets.contains(quuy06DTO));
        assertTrue(associationTargets.contains(quuy07DTO));
        assertTrue(associationTargets.contains(quuy08DTO));
        
        List<NameIdTypeDTO> inheritanceTargets = outputDTO.inheritanceTargets();
        assertTrue(inheritanceTargets.contains(quuy09DTO));
        
        List<NameIdTypeDTO> dependencyTargets = outputDTO.dependencyTargets();
        assertTrue(dependencyTargets.contains(quuy10DTO));
        assertTrue(dependencyTargets.contains(quuy11DTO));
        
        List<NameIdTypeDTO> typeUsageTargets = outputDTO.typeUsageTargets();
        assertTrue(typeUsageTargets.contains(quuy12DTO));
        assertTrue(typeUsageTargets.contains(quuy13DTO));
        assertTrue(typeUsageTargets.contains(quuy14DTO));
        assertTrue(typeUsageTargets.contains(quuy15DTO));
        
        List<NameIdTypeDTO> realizationTargets = outputDTO.realizationTargets();
        assertTrue(realizationTargets.contains(quuy16DTO));
    }

    // A package can be at either end of a dependency, and both ends are listed with their type
    @Test
    void retrieveReferencesToAndFromClassifier_ok_listsPackagesAtBothEndsOfADependency() throws Exception {
        // Create project
        createEmptyProject();

        // Create package, classes, dependencies and usage
        BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        IPackage astahPackage = transactionSupport.call(() -> basicModelEditor.createPackage(projectAccessor.getProject(), "P"));
        IClass target = transactionSupport.call(() -> basicModelEditor.createClass(projectAccessor.getProject(), "A"));
        IClass dependingClass = transactionSupport.call(() -> basicModelEditor.createClass(projectAccessor.getProject(), "B"));
        IClass usingClass = transactionSupport.call(() -> basicModelEditor.createClass(projectAccessor.getProject(), "C"));
        transactionSupport.run(() -> {
            // Unlike createUsage, createDependency takes the supplier first
            basicModelEditor.createDependency(astahPackage, target, "");
            basicModelEditor.createDependency(target, astahPackage, "");
            basicModelEditor.createDependency(target, dependingClass, "");
            basicModelEditor.createUsage(usingClass, target, "");
        });

        // Create input DTO
        IdDTO inputDTO = new IdDTO(target.getId());

        // ----------------------------------------
        // Call retrieveReferencesToAndFromClassifier()
        // ----------------------------------------
        SourceTargetNameIdTypeListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            retrieveReferencesToAndFromClassifier,
            tool,
            inputDTO,
            SourceTargetNameIdTypeListDTO.class);

        // Check output DTO
        assertNotNull(outputDTO);

        NameIdTypeDTO packageDTO = NameIdTypeDTOAssembler.toDTO(astahPackage);
        assertEquals("Package", packageDTO.type());

        assertEquals(List.of(packageDTO), outputDTO.dependencyTargets());
        assertEquals(
            Set.of(packageDTO, NameIdTypeDTOAssembler.toDTO(dependingClass), NameIdTypeDTOAssembler.toDTO(usingClass)),
            new HashSet<>(outputDTO.dependencySources()));
        assertEquals(3, outputDTO.dependencySources().size());
    }

    @Test
    void searchWithinNamedElements_ok_1() throws Exception {
        // Create input DTO
        SearchDTO inputDTO = new SearchDTO("test");
        
        // ----------------------------------------
        // Call searchWithinNamedElements()
        // ----------------------------------------
        NameIdTypeDefinitionListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            searchWithinNamedElements,
            tool,
            inputDTO,
            NameIdTypeDefinitionListDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.value());
        assertEquals(6, outputDTO.value().size());
    }
    
    @Test
    void searchWithinNamedElements_ok_2() throws Exception {
        // Create input DTO
        SearchDTO inputDTO = new SearchDTO("テスト");
        
        // ----------------------------------------
        // Call searchWithinNamedElements()
        // ----------------------------------------
        NameIdTypeDefinitionListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            searchWithinNamedElements,
            tool,
            inputDTO,
            NameIdTypeDefinitionListDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.value());
        assertEquals(5, outputDTO.value().size());
    }
    
    @Test
    void searchWithinNamedElements_ok_emptyStringTargetsAll() throws Exception {
        // Create input DTO
        SearchDTO inputDTO = new SearchDTO("");
        
        // ----------------------------------------
        // Call searchWithinNamedElements()
        // ----------------------------------------
        NameIdTypeDefinitionListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            searchWithinNamedElements,
            tool,
            inputDTO,
            NameIdTypeDefinitionListDTO.class);
        
        // Check output DTO: an empty search string targets all named elements
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.value());
        assertEquals(TestSupport.instance().getNamedElementsByClass(INamedElement.class).size(), outputDTO.value().size());
    }
    
    @Test
    void searchWithinPresentations_ok_1() throws Exception {
        // Create input DTO
        SearchDTO inputDTO = new SearchDTO("note");
        
        // ----------------------------------------
        // Call searchWithinPresentations()
        // ----------------------------------------
        LabelIdTypeListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            searchWithinPresentations,
            tool,
            inputDTO,
            LabelIdTypeListDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.value());
        assertEquals(3, outputDTO.value().size());
    }
    
    @Test
    void searchWithinPresentations_ok_2() throws Exception {
        // Create input DTO
        SearchDTO inputDTO = new SearchDTO("ノート");
        
        // ----------------------------------------
        // Call searchWithinPresentations()
        // ----------------------------------------
        LabelIdTypeListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            searchWithinPresentations,
            tool,
            inputDTO,
            LabelIdTypeListDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.value());
        assertEquals(2, outputDTO.value().size());
    }
    
    @Test
    void searchWithinPresentations_ok_emptyStringTargetsAll() throws Exception {
        // Create input DTO
        SearchDTO inputDTO = new SearchDTO("");
        
        // ----------------------------------------
        // Call searchWithinPresentations()
        // ----------------------------------------
        LabelIdTypeListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            searchWithinPresentations,
            tool,
            inputDTO,
            LabelIdTypeListDTO.class);
        
        // Check output DTO: an empty search string targets all presentations
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.value());
        assertFalse(outputDTO.value().isEmpty());
    }
    
    @Test
    void retrieveClassifiersWithinPackage_ok() throws Exception {
        // Get package
        IPackage package_ = (IPackage) TestSupport.instance().getNamedElementByClassAndName(
            IPackage.class,
            "package0");
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(package_.getId());
        
        // ----------------------------------------
        // Call retrieveClassifiersWithinPackage()
        // ----------------------------------------
        NameIdTypeNamespaceListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            retrieveClassifiersWithinPackage,
            tool,
            inputDTO,
            NameIdTypeNamespaceListDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.value());
        assertEquals(6, outputDTO.value().size());
    }
    
    @Test
    void retrievePackageStructureAsPlantuml_ok() throws Exception {
        // Create input DTO
        NoInputDTO inputDTO = new NoInputDTO();
        
        // ----------------------------------------
        // Call retrievePackageStructureAsPlantuml()
        // ----------------------------------------
        PlantumlDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            retrievePackageStructureAsPlantuml,
            tool,
            inputDTO,
            PlantumlDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.plantumlCode());
        
        // The code must be one PlantUML can read
        assertInstanceOf(ClassDiagram.class, parsePlantuml(outputDTO.plantumlCode()), outputDTO.plantumlCode());
    }
    
    // In braces after the class enclosing it, a nested class would be read as a member of that class and lost as a classifier
    @Test
    void retrievePackageStructureAsPlantuml_ok_declaresNestedClassesAsClassifiersOfTheirOwn() throws Exception {
        // Create project
        createEmptyProject();
        
        // Create classes
        transactionSupport.run(() -> {
            BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
            IClass outer = basicModelEditor.createClass(projectAccessor.getProject(), "Outer");
            IClass inner = basicModelEditor.createClass(outer, "Inner");
            basicModelEditor.createInterface(inner, "Innermost");
            // A nested class of the same name, declared in the same package
            IClass outer2 = basicModelEditor.createClass(projectAccessor.getProject(), "Outer2");
            basicModelEditor.createClass(outer2, "Inner");
        });
        
        // Create input DTO
        NoInputDTO inputDTO = new NoInputDTO();
        
        // ----------------------------------------
        // Call retrievePackageStructureAsPlantuml()
        // ----------------------------------------
        PlantumlDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            retrievePackageStructureAsPlantuml,
            tool,
            inputDTO,
            PlantumlDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.plantumlCode());
        
        String plantumlCode = outputDTO.plantumlCode();
        assertClassDiagramWithEntities(plantumlCode, 5);
        assertEquals(
            Set.of("Outer +-- Inner", "Inner +-- Innermost", "Outer2 +-- Inner"),
            nestingsOf(plantumlCode),
            plantumlCode);
        assertTrue(plantumlCode.contains("interface \"Innermost\" as "), plantumlCode);
    }
    
    @Test
    void retrievePackageStructureAsPlantuml_ok_writesADoubleQuoteInANameSoThatTheNameStaysWhole() throws Exception {
        // Create project
        createEmptyProject();
        
        // Create elements
        transactionSupport.run(() -> {
            BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
            basicModelEditor.createClass(projectAccessor.getProject(), "A\"B");
            basicModelEditor.createEnumeration(projectAccessor.getProject(), "E\"F");
            IPackage astahPackage = basicModelEditor.createPackage(projectAccessor.getProject(), "P\"Q");
            basicModelEditor.createClass(astahPackage, "C");
        });
        
        // Create input DTO
        NoInputDTO inputDTO = new NoInputDTO();
        
        // ----------------------------------------
        // Call retrievePackageStructureAsPlantuml()
        // ----------------------------------------
        PlantumlDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            retrievePackageStructureAsPlantuml,
            tool,
            inputDTO,
            PlantumlDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.plantumlCode());
        
        String plantumlCode = outputDTO.plantumlCode();
        assertClassDiagramWithEntities(plantumlCode, 3);
        assertTrue(plantumlCode.contains("class \"A<U+0022>B\" as "), plantumlCode);
        assertTrue(plantumlCode.contains("enum \"E<U+0022>F\" as "), plantumlCode);
        assertTrue(plantumlCode.contains("package \"P<U+0022>Q\""), plantumlCode);
    }
    
    // PlantUML cannot read what follows a package declared without braces.
    @Test
    void retrievePackageStructureAsPlantuml_ok_givesAnEmptyPackageItsBraces() throws Exception {
        // Create project
        createEmptyProject();
        
        // Create elements
        transactionSupport.run(() -> {
            BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
            basicModelEditor.createPackage(projectAccessor.getProject(), "Empty");
            IPackage onlyDiagram = basicModelEditor.createPackage(projectAccessor.getProject(), "OnlyDiagram");
            projectAccessor.getDiagramEditorFactory().getClassDiagramEditor().createClassDiagram(onlyDiagram, "Diagram");
            IPackage outer = basicModelEditor.createPackage(projectAccessor.getProject(), "Outer");
            basicModelEditor.createPackage(outer, "EmptyInside");
            basicModelEditor.createClass(outer, "X");
            basicModelEditor.createClass(projectAccessor.getProject(), "Y");
        });
        
        // Create input DTO
        NoInputDTO inputDTO = new NoInputDTO();
        
        // ----------------------------------------
        // Call retrievePackageStructureAsPlantuml()
        // ----------------------------------------
        PlantumlDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            retrievePackageStructureAsPlantuml,
            tool,
            inputDTO,
            PlantumlDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.plantumlCode());
        
        String plantumlCode = outputDTO.plantumlCode();
        assertInstanceOf(ClassDiagram.class, parsePlantuml(plantumlCode), plantumlCode);
        assertTrue(plantumlCode.contains("class \"X\" as "), plantumlCode);
        assertTrue(plantumlCode.contains("class \"Y\" as "), plantumlCode);
    }
    
    @Test
    void retrieveRelationshipsAsPlantuml_ok() throws Exception {
        // Get classifiers
        IClass baz = (IClass) TestSupport.instance().getNamedElementByClassAndName(IClass.class, "Baz");
        IClass quuy09 = (IClass) TestSupport.instance().getNamedElementByClassAndName(IClass.class, "Quuy09");
        IClass quuy10 = (IClass) TestSupport.instance().getNamedElementByClassAndName(IClass.class, "Quuy10");
        IClass quuy11 = (IClass) TestSupport.instance().getNamedElementByClassAndName(IClass.class, "Quuy11");
        IClass quuy16 = (IClass) TestSupport.instance().getNamedElementByClassAndName(IClass.class, "Quuy16");
        
        // Node names are fully-qualified names
        String bazFqn = baz.getFullName(".");
        String quuy09Fqn = quuy09.getFullName(".");
        String quuy10Fqn = quuy10.getFullName(".");
        String quuy11Fqn = quuy11.getFullName(".");
        String quuy16Fqn = quuy16.getFullName(".");
        
        // Create input DTO
        NoInputDTO inputDTO = new NoInputDTO();
        
        // ----------------------------------------
        // Call retrieveRelationshipsAsPlantuml()
        // ----------------------------------------
        PlantumlDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            retrieveRelationshipsAsPlantuml,
            tool,
            inputDTO,
            PlantumlDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.plantumlCode());
        
        String plantumlCode = outputDTO.plantumlCode();
        assertTrue(plantumlCode.startsWith("@startuml"));
        assertTrue(plantumlCode.contains("@enduml"));
        
        // Generalization, realization, dependency and usage are output using fully-qualified names
        assertTrue(plantumlCode.contains("\"" + bazFqn + "\" --|> \"" + quuy09Fqn + "\""));
        assertTrue(plantumlCode.contains("\"" + bazFqn + "\" ..|> \"" + quuy16Fqn + "\""));
        assertTrue(plantumlCode.contains("\"" + bazFqn + "\" ..> \"" + quuy10Fqn + "\""));
        assertTrue(plantumlCode.contains("\"" + bazFqn + "\" ..> \"" + quuy11Fqn + "\""));
        
        // Associations without a navigable end are output using fully-qualified names
        assertUndirectedAssociation(plantumlCode, bazFqn, fullNameOf("Quuy01"));
        assertUndirectedAssociation(plantumlCode, bazFqn, fullNameOf("Quuy05"));
        assertUndirectedAssociation(plantumlCode, bazFqn, fullNameOf("Quuy07"));
        
        // Associations whose end on the Quuy side is navigable get an arrowhead on that side
        assertDirectedAssociation(plantumlCode, bazFqn, fullNameOf("Quuy02"));
        assertDirectedAssociation(plantumlCode, bazFqn, fullNameOf("Quuy03"));
        assertDirectedAssociation(plantumlCode, bazFqn, fullNameOf("Quuy06"));
        assertDirectedAssociation(plantumlCode, bazFqn, fullNameOf("Quuy08"));
        
        // An association whose both ends are navigable is output as a single bidirectional relationship
        assertBidirectionalAssociation(plantumlCode, bazFqn, fullNameOf("Quuy04"));
        
        // Each association is reachable from the classes on both of its ends, but must be output only once
        List<String> relationshipLines = plantumlCode.lines()
            .filter(line -> !line.isBlank() && !line.startsWith("@"))
            .toList();
        assertEquals(
            relationshipLines.size(),
            new LinkedHashSet<>(relationshipLines).size(),
            "The PlantUML code contains duplicated relationship lines: " + plantumlCode);
    }
    
    // A double quote left as it is would end the quoted name, and PlantUML would read the whole line as the name of one element
    @Test
    void retrieveRelationshipsAsPlantuml_ok_writesADoubleQuoteInANameSoThatTheNameStaysWhole() throws Exception {
        // Create project
        createEmptyProject();
        
        // Create classes
        transactionSupport.run(() -> {
            BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
            IClass subtype = basicModelEditor.createClass(projectAccessor.getProject(), "A\"B");
            IClass supertype = basicModelEditor.createClass(projectAccessor.getProject(), "C");
            basicModelEditor.createGeneralization(subtype, supertype, "");
        });
        
        // Get classifiers
        IClass subtype = (IClass) TestSupport.instance().getNamedElementByClassAndName(IClass.class, "A\"B");
        IClass supertype = (IClass) TestSupport.instance().getNamedElementByClassAndName(IClass.class, "C");
        
        // Node names are fully-qualified names
        String subtypeFqn = subtype.getFullName(".");
        String supertypeFqn = supertype.getFullName(".");
        
        // Create input DTO
        NoInputDTO inputDTO = new NoInputDTO();
        
        // ----------------------------------------
        // Call retrieveRelationshipsAsPlantuml()
        // ----------------------------------------
        PlantumlDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            retrieveRelationshipsAsPlantuml,
            tool,
            inputDTO,
            PlantumlDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertNotNull(outputDTO.plantumlCode());
        
        String plantumlCode = outputDTO.plantumlCode();
        assertClassDiagramWithEntities(plantumlCode, 2);
        assertTrue(
            plantumlCode.contains("\"" + subtypeFqn.replace("\"", "<U+0022>") + "\" --|> \"" + supertypeFqn + "\""),
            plantumlCode);
    }
    
    private static String fullNameOf(String className) throws Exception {
        return ((IClass) TestSupport.instance().getNamedElementByClassAndName(IClass.class, className))
            .getFullName(".");
    }
    
    // A project of its own, holding nothing but what the test builds in it
    private void createEmptyProject() throws Exception {
        projectAccessor.close();
        projectAccessor.create();
    }
    
    private static Diagram parsePlantuml(String plantumlCode) {
        List<BlockUml> blocks = new SourceStringReader(plantumlCode).getBlocks();
        assertEquals(1, blocks.size(), plantumlCode);
        return blocks.get(0).getDiagram();
    }
    
    // PlantUML describes a class diagram by the number of classifiers it read, which tells whether each declaration was read as one
    private static void assertClassDiagramWithEntities(String plantumlCode, int entities) {
        Diagram diagram = parsePlantuml(plantumlCode);
        assertInstanceOf(ClassDiagram.class, diagram, plantumlCode);
        assertEquals("(" + entities + " entities)", diagram.getDescription().getDescription(), plantumlCode);
    }
    
    // The nesting connectors in the code, each written with the names of the two classifiers it ties
    private static Set<String> nestingsOf(String plantumlCode) {
        Map<String, String> namesByAlias = new HashMap<>();
        Matcher declaration = Pattern.compile("^\\s*(?:class|interface|enum) \"(.*)\" as (\\w+)$", Pattern.MULTILINE).matcher(plantumlCode);
        while (declaration.find()) {
            namesByAlias.put(declaration.group(2), declaration.group(1));
        }
        
        Set<String> nestings = new HashSet<>();
        Matcher nesting = Pattern.compile("^\\s*(\\w+) \\+-- (\\w+)$", Pattern.MULTILINE).matcher(plantumlCode);
        while (nesting.find()) {
            nestings.add(namesByAlias.get(nesting.group(1)) + " +-- " + namesByAlias.get(nesting.group(2)));
        }
        return nestings;
    }
    
    private static void assertListChangedError(Exception exception, String infoToolName) {
        assertInstanceOf(IllegalStateException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("'" + infoToolName + "'"), exception.getCause().getMessage());
    }
    
    // The direction of an association without a navigable end carries no meaning, so either orientation is correct
    private static void assertUndirectedAssociation(String plantumlCode, String fqn1, String fqn2) {
        assertTrue(
            plantumlCode.contains("\"" + fqn1 + "\" --- \"" + fqn2 + "\"")
                || plantumlCode.contains("\"" + fqn2 + "\" --- \"" + fqn1 + "\""),
            "The association between " + fqn1 + " and " + fqn2 + " is not output: " + plantumlCode);
    }
    
    // An arrowhead on the target side is written either as "source --> target" or as "target <-- source"
    private static void assertDirectedAssociation(String plantumlCode, String sourceFqn, String targetFqn) {
        assertTrue(
            plantumlCode.contains("\"" + sourceFqn + "\" --> \"" + targetFqn + "\"")
                || plantumlCode.contains("\"" + targetFqn + "\" <-- \"" + sourceFqn + "\""),
            "The association from " + sourceFqn + " to " + targetFqn + " is not output: " + plantumlCode);
    }
    
    // Arrowheads on both sides are written as "<-->", and either orientation is correct
    private static void assertBidirectionalAssociation(String plantumlCode, String fqn1, String fqn2) {
        assertTrue(
            plantumlCode.contains("\"" + fqn1 + "\" <--> \"" + fqn2 + "\"")
                || plantumlCode.contains("\"" + fqn2 + "\" <--> \"" + fqn1 + "\""),
            "The bidirectional association between " + fqn1 + " and " + fqn2 + " is not output: " + plantumlCode);
    }
}

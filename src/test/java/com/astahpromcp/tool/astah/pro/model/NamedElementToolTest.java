package com.astahpromcp.tool.astah.pro.model;

import com.astahpromcp.tool.astah.pro.AstahElementType;
import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.common.VisibilityKind;
import com.astahpromcp.tool.astah.pro.common.inputdto.IdDTO;
import com.astahpromcp.tool.astah.pro.common.outputdto.NameIdTypeDTO;
import com.astahpromcp.tool.astah.pro.model.inputdto.*;
import com.astahpromcp.tool.astah.pro.model.outputdto.NamedElementDTO;
import com.astahpromcp.tool.astah.pro.model.outputdto.NamedElementTypeListDTO;
import com.astahpromcp.tool.common.inputdto.NoInputDTO;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.editor.BasicModelEditor;
import com.change_vision.jude.api.inf.editor.ClassDiagramEditor;
import com.change_vision.jude.api.inf.editor.IDiagramEditorFactory;
import com.change_vision.jude.api.inf.editor.SequenceDiagramEditor;
import com.change_vision.jude.api.inf.editor.StateMachineDiagramEditor;
import com.change_vision.jude.api.inf.exception.InvalidEditingException;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.model.IClassDiagram;
import com.change_vision.jude.api.inf.model.IDiagram;
import com.change_vision.jude.api.inf.model.ILifeline;
import com.change_vision.jude.api.inf.model.IModel;
import com.change_vision.jude.api.inf.model.INamedElement;
import com.change_vision.jude.api.inf.model.IPackage;
import com.change_vision.jude.api.inf.model.ISequenceDiagram;
import com.change_vision.jude.api.inf.model.IStateMachineDiagram;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class NamedElementToolTest {
    
    private ProjectAccessor projectAccessor;
    private TransactionSupport transactionSupport;
    private NamedElementTool tool;
    private Method getInfo;
    private Method getAllTypes;
    private Method setName;
    private Method setAlias1;
    private Method setAlias2;
    private Method setDefinition;
    private Method setVisibility;
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        projectAccessor.open("src/test/resources/modelfile/model/NamedElementToolTest.asta");
        AstahProToolSupport astahProToolSupport = new AstahProToolSupport(projectAccessor);
        
        // Tool
        tool = new NamedElementTool(
            projectAccessor,
            transactionSupport,
            astahProToolSupport);
        
        // getInfo() method
        getInfo = TestSupport.getAccessibleMethod(
            NamedElementTool.class,
            "getInfo",
            IdDTO.class);
        
        // getAllTypes() method
        getAllTypes = TestSupport.getAccessibleMethod(
            NamedElementTool.class,
            "getAllTypes",
            NoInputDTO.class);
        
        // setName() method
        setName = TestSupport.getAccessibleMethod(
            NamedElementTool.class,
            "setName",
            NamedElementWithNameDTO.class);
        
        // setAlias1() method
        setAlias1 = TestSupport.getAccessibleMethod(
            NamedElementTool.class,
            "setAlias1",
            NamedElementWithAlias1DTO.class);
        
        // setAlias2() method
        setAlias2 = TestSupport.getAccessibleMethod(
            NamedElementTool.class,
            "setAlias2",
            NamedElementWithAlias2DTO.class);
        
        // setDefinition() method
        setDefinition = TestSupport.getAccessibleMethod(
            NamedElementTool.class,
            "setDefinition",
            NamedElementWithDefinitionDTO.class);
        
        // setVisibility() method
        setVisibility = TestSupport.getAccessibleMethod(
            NamedElementTool.class,
            "setVisibility",
            NamedElementWithVisibilityDTO.class);
    }
    
    @AfterEach
    void tearDown() throws Exception {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    @Test
    void getInfo_ok() throws Exception {
        // Get named element
        INamedElement namedElement = (INamedElement) TestSupport.instance().getNamedElementByClassAndName(
            INamedElement.class,
            "Foo");
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(namedElement.getId());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        NamedElementDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            NamedElementDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(namedElement.getId(), outputDTO.element().id());
        assertEquals("https://www.mlb.com/en", outputDTO.urlHyperlinks().get(0).url());
        assertEquals(".\\data\\sample1.xlsx", outputDTO.filePathHyperlinks().get(0).filePath());
        assertEquals("C:\\data\\sample2.xlsx", outputDTO.filePathHyperlinks().get(1).filePath());
        assertFalse(outputDTO.namedElementHyperlinks().get(0).namedElementId().isEmpty());
    }
    
    @Test
    void getInfo_ok_ownedDiagramsAndRenderedInDiagrams() throws Exception {
        IModel project = projectAccessor.getProject();
        BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        ClassDiagramEditor classDiagramEditor = projectAccessor.getDiagramEditorFactory().getClassDiagramEditor();
        StateMachineDiagramEditor stateMachineDiagramEditor = projectAccessor.getDiagramEditorFactory().getStateMachineDiagramEditor();
        
        // A class drawn twice on a class diagram owned by the root package, and owning a state machine diagram
        IClass clazz = transactionSupport.call(() -> basicModelEditor.createClass(project, "DiagramOwner"));
        IClassDiagram classDiagram = transactionSupport.call(() -> {
            IClassDiagram diagram = classDiagramEditor.createClassDiagram(project, "RootClassDiagram");
            classDiagramEditor.setDiagram(diagram);
            classDiagramEditor.createNodePresentation(clazz, new Point2D.Double(0, 0));
            classDiagramEditor.createNodePresentation(clazz, new Point2D.Double(300, 0));
            return diagram;
        });
        IStateMachineDiagram stateMachineDiagram = transactionSupport.call(() ->
            stateMachineDiagramEditor.createStatemachineDiagram(clazz, "OwnedStateMachineDiagram"));
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        NamedElementDTO classDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            new IdDTO(clazz.getId()),
            NamedElementDTO.class);
        NamedElementDTO classDiagramDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            new IdDTO(classDiagram.getId()),
            NamedElementDTO.class);
        
        // Check output DTO
        assertEquals(List.of(stateMachineDiagram.getId()), idsOf(classDTO.ownedDiagrams()));
        assertEquals(List.of(classDiagram.getId()), idsOf(classDTO.renderedInDiagrams()));
        assertTrue(classDiagramDTO.renderedInDiagrams().isEmpty());
    }
    
    @Test
    void getInfo_ok_ownedDiagramsIncludeBehaviorDiagramsButNotNestedOnes() throws Exception {
        IModel project = projectAccessor.getProject();
        BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        IDiagramEditorFactory diagramEditorFactory = projectAccessor.getDiagramEditorFactory();
        
        IPackage pkg = transactionSupport.call(() -> basicModelEditor.createPackage(project, "DiagramOwnerPackage"));
        IClass clazz = transactionSupport.call(() -> basicModelEditor.createClass(pkg, "DiagramOwnerClass"));
        IDiagram packageDiagram = transactionSupport.call(() ->
            diagramEditorFactory.getClassDiagramEditor().createClassDiagram(pkg, "PackageClassDiagram"));
        List<IDiagram> classDiagrams = transactionSupport.call(() -> List.of(
            diagramEditorFactory.getClassDiagramEditor().createClassDiagram(clazz, "ClassClassDiagram"),
            diagramEditorFactory.getCompositeStructureDiagramEditor().createCompositeStructureDiagram(clazz, "ClassCompositeStructureDiagram"),
            diagramEditorFactory.getStateMachineDiagramEditor().createStatemachineDiagram(clazz, "ClassStateMachineDiagram"),
            diagramEditorFactory.getActivityDiagramEditor().createActivityDiagram(clazz, "ClassActivityDiagram"),
            diagramEditorFactory.getSequenceDiagramEditor().createSequenceDiagram(clazz, "ClassSequenceDiagram")));
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        NamedElementDTO packageDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            new IdDTO(pkg.getId()),
            NamedElementDTO.class);
        NamedElementDTO classDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            new IdDTO(clazz.getId()),
            NamedElementDTO.class);
        
        // Check output DTO
        assertEquals(List.of(packageDiagram.getId()), idsOf(packageDTO.ownedDiagrams()));
        assertEquals(classDiagrams.stream().map(IDiagram::getId).sorted().toList(), idsOf(classDTO.ownedDiagrams()).stream().sorted().toList());
        assertTrue(packageDTO.renderedInDiagrams().isEmpty());
        assertTrue(classDTO.renderedInDiagrams().isEmpty());
    }
    
    @Test
    void getInfo_ok_lifelineOwnsNoDiagramsAndIsRenderedInItsSequenceDiagram() throws Exception {
        IModel project = projectAccessor.getProject();
        SequenceDiagramEditor sequenceDiagramEditor = projectAccessor.getDiagramEditorFactory().getSequenceDiagramEditor();
        
        ISequenceDiagram sequenceDiagram = transactionSupport.call(() ->
            sequenceDiagramEditor.createSequenceDiagram(project, "LifelineSequenceDiagram"));
        ILifeline lifeline = transactionSupport.call(() -> {
            sequenceDiagramEditor.setDiagram(sequenceDiagram);
            return (ILifeline) sequenceDiagramEditor.createLifeline("lifeline", 0).getModel();
        });
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        NamedElementDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            new IdDTO(lifeline.getId()),
            NamedElementDTO.class);
        
        // Check output DTO
        assertTrue(outputDTO.ownedDiagrams().isEmpty());
        assertEquals(List.of(sequenceDiagram.getId()), idsOf(outputDTO.renderedInDiagrams()));
    }
    
    @Test
    void getInfo_ok_clientListsHoldRelationshipsWhoseClientIsThisElement() throws Exception {
        IModel project = projectAccessor.getProject();
        BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        
        // A client class that uses one class, depends on another and realizes an interface
        IClass client = transactionSupport.call(() -> basicModelEditor.createClass(project, "RelationshipClient"));
        IClass usedClass = transactionSupport.call(() -> basicModelEditor.createClass(project, "UsedClass"));
        IClass dependedClass = transactionSupport.call(() -> basicModelEditor.createClass(project, "DependedClass"));
        IClass realizedInterface = transactionSupport.call(() -> basicModelEditor.createInterface(project, "RealizedInterface"));
        transactionSupport.call(() -> basicModelEditor.createUsage(client, usedClass, ""));
        // Unlike createUsage and createRealization, createDependency takes the supplier first
        transactionSupport.call(() -> basicModelEditor.createDependency(dependedClass, client, ""));
        transactionSupport.call(() -> basicModelEditor.createRealization(client, realizedInterface, ""));
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        NamedElementDTO clientDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            new IdDTO(client.getId()),
            NamedElementDTO.class);
        NamedElementDTO usedClassDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            new IdDTO(usedClass.getId()),
            NamedElementDTO.class);
        NamedElementDTO dependedClassDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            new IdDTO(dependedClass.getId()),
            NamedElementDTO.class);
        NamedElementDTO realizedInterfaceDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            new IdDTO(realizedInterface.getId()),
            NamedElementDTO.class);
        
        // Check output DTO
        assertEquals(List.of(usedClass.getId()), clientDTO.clientUsages().stream().map(usage -> usage.supplier().id()).toList());
        assertEquals(List.of(dependedClass.getId()), clientDTO.clientDependencies().stream().map(dependency -> dependency.supplier().id()).toList());
        assertEquals(List.of(realizedInterface.getId()), clientDTO.clientRealizations().stream().map(realization -> realization.supplier().id()).toList());
        assertTrue(clientDTO.supplierUsages().isEmpty());
        assertTrue(clientDTO.supplierDependencies().isEmpty());
        assertTrue(clientDTO.supplierRealizations().isEmpty());
        
        assertEquals(List.of(client.getId()), usedClassDTO.supplierUsages().stream().map(usage -> usage.client().id()).toList());
        assertEquals(List.of(client.getId()), dependedClassDTO.supplierDependencies().stream().map(dependency -> dependency.client().id()).toList());
        assertEquals(List.of(client.getId()), realizedInterfaceDTO.supplierRealizations().stream().map(realization -> realization.client().id()).toList());
        assertTrue(usedClassDTO.clientUsages().isEmpty());
        
        assertTrue(usedClassDTO.supplierDependencies().isEmpty());
        assertTrue(realizedInterfaceDTO.supplierDependencies().isEmpty());
    }
    
    private static List<String> idsOf(List<NameIdTypeDTO> diagrams) {
        return diagrams.stream().map(NameIdTypeDTO::id).toList();
    }
    
    @Test
    void getAllTypes_ok() throws Exception {
        // Create input DTO
        NoInputDTO inputDTO = new NoInputDTO();
        
        // ----------------------------------------
        // Call getAllTypes()
        // ----------------------------------------
        NamedElementTypeListDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getAllTypes,
            tool,
            inputDTO,
            NamedElementTypeListDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(AstahElementType.values().length - 5, outputDTO.value().size());
        assertFalse(outputDTO.value().contains("Unknown"));
        assertFalse(outputDTO.value().contains("Element"));
        assertFalse(outputDTO.value().contains("Entity"));
        assertFalse(outputDTO.value().contains("MultiplicityRange"));
        assertFalse(outputDTO.value().contains("TaggedValue"));
    }
    
    @Test
    void setName_ok() throws Exception {
        // Get named element
        INamedElement namedElement = (INamedElement) TestSupport.instance().getNamedElementByClassAndName(
            INamedElement.class,
            "Foo");
        
        // Create input DTO
        NamedElementWithNameDTO inputDTO = new NamedElementWithNameDTO(
            namedElement.getId(),
            "NewFoo");
        
        // Check name before setting
        assertNotEquals("NewFoo", namedElement.getName());
        
        // ----------------------------------------
        // Call setName()
        // ----------------------------------------
        NamedElementDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setName,
            tool,
            inputDTO,
            NamedElementDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check name after setting
        assertEquals("NewFoo", namedElement.getName());
    }
    
    @Test
    void setName_ng_lineBreakInClassName() throws Exception {
        IModel project = projectAccessor.getProject();
        BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        
        // A class rejects a line break in its name
        IClass clazz = transactionSupport.call(() -> basicModelEditor.createClass(project, "LineBreakTarget"));
        
        // Create input DTO
        NamedElementWithNameDTO inputDTO = new NamedElementWithNameDTO(
            clazz.getId(),
            "Line\nBreak");
        
        // ----------------------------------------
        // Call setName()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setName,
                tool,
                inputDTO,
                NamedElementDTO.class);
        });
        
        // Check exception
        assertInstanceOf(InvalidEditingException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("line breaks"));
        assertEquals("LineBreakTarget", clazz.getName());
    }
    
    @Test
    void setAlias1_ok() throws Exception {
        // Get named element
        INamedElement namedElement = (INamedElement) TestSupport.instance().getNamedElementByClassAndName(
            INamedElement.class,
            "Foo");
        
        // Create input DTO
        NamedElementWithAlias1DTO inputDTO = new NamedElementWithAlias1DTO(
            namedElement.getId(),
            "Alias1");
        
        // Check alias1 before setting
        assertNotEquals("Alias1", namedElement.getAlias1());
        
        // ----------------------------------------
        // Call setAlias1()
        // ----------------------------------------
        NamedElementDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setAlias1,
            tool,
            inputDTO,
            NamedElementDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check alias1 after setting
        assertEquals("Alias1", namedElement.getAlias1());
    }
    
    @Test
    void setAlias2_ok() throws Exception {
        // Get named element
        INamedElement namedElement = (INamedElement) TestSupport.instance().getNamedElementByClassAndName(
            INamedElement.class,
            "Foo");
        
        // Create input DTO
        NamedElementWithAlias2DTO inputDTO = new NamedElementWithAlias2DTO(
            namedElement.getId(),
            "Alias2");
        
        // Check alias2 before setting
        assertNotEquals("Alias2", namedElement.getAlias2());
        
        // ----------------------------------------
        // Call setAlias2()
        // ----------------------------------------
        NamedElementDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setAlias2,
            tool,
            inputDTO,
            NamedElementDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check alias2 after setting
        assertEquals("Alias2", namedElement.getAlias2());
    }
    
    @Test
    void setDefinition_ok() throws Exception {
        // Get named element
        INamedElement namedElement = (INamedElement) TestSupport.instance().getNamedElementByClassAndName(
            INamedElement.class,
            "Foo");
        
        // Create input DTO
        NamedElementWithDefinitionDTO inputDTO = new NamedElementWithDefinitionDTO(
            namedElement.getId(),
            "This is a test definition");
        
        // Check definition before setting
        assertNotEquals("This is a test definition", namedElement.getDefinition());
        
        // ----------------------------------------
        // Call setDefinition()
        // ----------------------------------------
        NamedElementDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setDefinition,
            tool,
            inputDTO,
            NamedElementDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check definition after setting
        assertEquals("This is a test definition", namedElement.getDefinition());
    }
    
    @Test
    void setVisibility_ok() throws Exception {
        // Get named element
        INamedElement namedElement = (INamedElement) TestSupport.instance().getNamedElementByClassAndName(
            INamedElement.class,
            "Foo");
        
        // Create input DTO
        NamedElementWithVisibilityDTO inputDTO = new NamedElementWithVisibilityDTO(
            namedElement.getId(),
            VisibilityKind.PRIVATE);
        
        // Check visibility before setting
        assertFalse(namedElement.isPrivateVisibility());
        
        // ----------------------------------------
        // Call setVisibility()
        // ----------------------------------------
        NamedElementDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setVisibility,
            tool,
            inputDTO,
            NamedElementDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check visibility after setting
        assertTrue(namedElement.isPrivateVisibility());
    }
}

package com.astahpromcp.tool.astah.pro.matrix;

import com.astahpromcp.tool.ToolDefinition;
import com.astahpromcp.tool.astah.pro.AstahElementType;
import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.common.MatrixDirection;
import com.astahpromcp.tool.astah.pro.common.MatrixRelationshipKind;
import com.astahpromcp.tool.astah.pro.common.MatrixShowElements;
import com.astahpromcp.tool.astah.pro.matrix.inputdto.MatrixColumnCriteriaDTO;
import com.astahpromcp.tool.astah.pro.matrix.inputdto.MatrixRowCriteriaDTO;
import com.astahpromcp.tool.astah.pro.matrix.inputdto.RelationshipMatrixDTO;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.editor.ActivityDiagramEditor;
import com.change_vision.jude.api.inf.editor.BasicModelEditor;
import com.change_vision.jude.api.inf.editor.ClassDiagramEditor;
import com.change_vision.jude.api.inf.editor.CompositeStructureDiagramEditor;
import com.change_vision.jude.api.inf.editor.CompositeStructureModelEditor;
import com.change_vision.jude.api.inf.editor.ERModelEditor;
import com.change_vision.jude.api.inf.editor.IDiagramEditorFactory;
import com.change_vision.jude.api.inf.editor.ITransactionManager;
import com.change_vision.jude.api.inf.editor.RequirementDiagramEditor;
import com.change_vision.jude.api.inf.editor.SequenceDiagramEditor;
import com.change_vision.jude.api.inf.editor.StateMachineDiagramEditor;
import com.change_vision.jude.api.inf.editor.UseCaseModelEditor;
import com.change_vision.jude.api.inf.model.AggregationKind;
import com.change_vision.jude.api.inf.model.IActivityDiagram;
import com.change_vision.jude.api.inf.model.IAssociation;
import com.change_vision.jude.api.inf.model.IAttribute;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.model.IClassDiagram;
import com.change_vision.jude.api.inf.model.ICompositeStructureDiagram;
import com.change_vision.jude.api.inf.model.IDependency;
import com.change_vision.jude.api.inf.model.IERModel;
import com.change_vision.jude.api.inf.model.IERSchema;
import com.change_vision.jude.api.inf.model.IEREntity;
import com.change_vision.jude.api.inf.model.ILifeline;
import com.change_vision.jude.api.inf.model.ILink;
import com.change_vision.jude.api.inf.model.IMatrixDiagram;
import com.change_vision.jude.api.inf.model.IPort;
import com.change_vision.jude.api.inf.model.IStateMachineDiagram;
import com.change_vision.jude.api.inf.model.IModel;
import com.change_vision.jude.api.inf.model.INamedElement;
import com.change_vision.jude.api.inf.model.IPackage;
import com.change_vision.jude.api.inf.model.IRequirement;
import com.change_vision.jude.api.inf.model.IRequirementDiagram;
import com.change_vision.jude.api.inf.model.IRequirementTable;
import com.change_vision.jude.api.inf.model.ISequenceDiagram;
import com.change_vision.jude.api.inf.model.ITestCase;
import com.change_vision.jude.api.inf.model.IUseCase;
import com.change_vision.jude.api.inf.presentation.ILinkPresentation;
import com.change_vision.jude.api.inf.presentation.INodePresentation;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.geom.Point2D;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static com.astahpromcp.tool.astah.pro.common.MatrixRelationshipKind.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class RelationshipMatrixToolTest {
    
    private static final String TOOL_NAME = "retrieve_relationship_matrix";
    
    @TempDir
    Path tempDir;
    
    private ProjectAccessor projectAccessor;
    private TransactionSupport transactionSupport;
    private RelationshipMatrixTool tool;
    private Method retrieveRelationshipMatrix;
    
    // Packages
    private IPackage requirements;
    private IPackage legacy;
    private IPackage design;
    private IPackage chassis;
    private IPackage tests;
    private IPackage useCases;
    
    // Requirements, with Wet road nested under Stopping distance, and Legacy limit in a subpackage
    private IRequirement noiseLevel;
    private IRequirement outputPower;
    private IRequirement stoppingDistance;
    private IRequirement wetRoad;
    private IRequirement weight;
    private IRequirement legacyLimit;
    
    // Classes of Design: three blocks, an interface, and a class in the subsystem Chassis
    private IClass brakeSystem;
    private IClass engine;
    private IClass wheel;
    private IClass caliper;
    private IClass pad;
    private IClass braking;
    private IClass vehicle;
    private IClass car;
    private IClass logger;
    private IClass sensor;
    
    // Test cases, with Wet brake test nested under Brake test
    private ITestCase brakeTest;
    private ITestCase wetBrakeTest;
    
    // Use cases, beside an actor named Driver
    private IUseCase drive;
    private IUseCase brake;
    private IUseCase park;
    
    private IAssociation carWheel;
    private IDependency satisfyStoppingDistance;
    
    private IClassDiagram brakeOverview;
    private IRequirementDiagram brakingRequirements;
    private ISequenceDiagram brakingSequence;
    private ICompositeStructureDiagram brakeStructure;
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        projectAccessor.create();
        transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        AstahProToolSupport astahProToolSupport = new AstahProToolSupport(projectAccessor);
        
        // Tool
        tool = new RelationshipMatrixTool(
            projectAccessor,
            astahProToolSupport);
        
        // retrieveRelationshipMatrix() method
        retrieveRelationshipMatrix = TestSupport.getAccessibleMethod(
            RelationshipMatrixTool.class,
            "retrieveRelationshipMatrix",
            RelationshipMatrixDTO.class);
        
        buildModel();
    }
    
    @AfterEach
    void tearDown() throws Exception {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    // The model each test reads, built through the Astah API, holding every kind of relationship the tool shows
    private void buildModel() throws Exception {
        BasicModelEditor basic = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        UseCaseModelEditor useCase = projectAccessor.getModelEditorFactory().getUseCaseModelEditor();
        IDiagramEditorFactory diagrams = projectAccessor.getDiagramEditorFactory();
        ITransactionManager transactionManager = projectAccessor.getTransactionManager();
        
        transactionManager.beginTransaction();
        try {
            IModel root = projectAccessor.getProject();
            
            requirements = basic.createPackage(root, "Requirements");
            noiseLevel = requirement(basic.createRequirement(requirements, "Noise level"), "REQ-001");
            outputPower = requirement(basic.createRequirement(requirements, "Output power"), "REQ-002");
            stoppingDistance = requirement(basic.createRequirement(requirements, "Stopping distance"), "REQ-003");
            wetRoad = requirement(basic.createRequirement(stoppingDistance, "Wet road"), "REQ-003-1");
            weight = requirement(basic.createRequirement(requirements, "Weight"), "REQ-004");
            legacy = basic.createPackage(requirements, "Legacy");
            legacyLimit = requirement(basic.createRequirement(legacy, "Legacy limit"), "REQ-900");
            
            design = basic.createPackage(root, "Design");
            brakeSystem = block(basic, "BrakeSystem");
            engine = block(basic, "Engine");
            wheel = block(basic, "Wheel");
            caliper = basic.createClass(design, "Caliper");
            pad = basic.createClass(design, "Pad");
            braking = basic.createInterface(design, "Braking");
            vehicle = basic.createClass(design, "Vehicle");
            car = basic.createClass(design, "Car");
            logger = basic.createClass(design, "Logger");
            sensor = basic.createClass(design, "Sensor");
            chassis = basic.createSubsystem(design, "Chassis");
            basic.createClass(chassis, "Frame");
            basic.createEnumeration(design, "Mode");
            basic.createComponent(design, "ECU");
            basic.createNode(design, "Server");
            basic.createArtifact(design, "firmware.bin");
            
            // Associations: by default, navigable one way, navigable both ways, to itself, a composition and an aggregation, the whole on end A of the last two
            carWheel = basic.createAssociation(car, wheel, "", "", "");
            IAssociation carEngine = basic.createAssociation(car, engine, "", "", "");
            carEngine.getMemberEnds()[1].setNavigability("Navigable");
            IAssociation carBrakeSystem = basic.createAssociation(car, brakeSystem, "", "", "");
            carBrakeSystem.getMemberEnds()[0].setNavigability("Navigable");
            carBrakeSystem.getMemberEnds()[1].setNavigability("Navigable");
            basic.createAssociation(engine, engine, "", "", "");
            IAssociation brakeSystemCaliper = basic.createAssociation(brakeSystem, caliper, "", "", "");
            brakeSystemCaliper.getMemberEnds()[0].setAggregationKind(AggregationKind.COMPOSITE);
            IAssociation caliperPad = basic.createAssociation(caliper, pad, "", "", "");
            caliperPad.getMemberEnds()[0].setAggregationKind(AggregationKind.AGGREGATE);
            
            basic.createGeneralization(car, vehicle, "");
            basic.createRealization(brakeSystem, braking, "");
            basic.createUsage(car, sensor, "");
            // createDependency takes the supplier first: Car depends on Logger, and Design on Requirements
            basic.createDependency(logger, car, "");
            basic.createDependency(requirements, design, "");
            
            tests = basic.createPackage(root, "Tests");
            brakeTest = basic.createTestCase(tests, "Brake test");
            brakeTest.setTestCaseID("TC-1");
            wetBrakeTest = basic.createTestCase(brakeTest, "Wet brake test");
            wetBrakeTest.setTestCaseID("TC-1-1");
            
            useCases = basic.createPackage(root, "UseCases");
            drive = useCase.createUseCase(useCases, "Drive");
            brake = useCase.createUseCase(useCases, "Brake");
            park = useCase.createUseCase(useCases, "Park");
            useCase.createActor(useCases, "Driver");
            useCase.createInclude(drive, brake, "");
            useCase.createExtend(park, drive, "");
            
            // Requirement relationships, as the tools that create them make them: a dependency with a stereotype, from the client to the supplier
            satisfyStoppingDistance = requirementRelationship(basic, brakeSystem, stoppingDistance, "satisfy");
            requirementRelationship(basic, brakeSystem, wetRoad, "satisfy");
            requirementRelationship(basic, engine, outputPower, "satisfy");
            requirementRelationship(basic, wheel, noiseLevel, "satisfy", "trace");
            requirementRelationship(basic, brakeTest, stoppingDistance, "verify");
            requirementRelationship(basic, wetBrakeTest, wetRoad, "verify");
            requirementRelationship(basic, caliper, stoppingDistance, "refine");
            requirementRelationship(basic, wetRoad, stoppingDistance, "deriveReqt");
            requirementRelationship(basic, legacyLimit, weight, "copy");
            
            ClassDiagramEditor classDiagramEditor = diagrams.getClassDiagramEditor();
            brakeOverview = classDiagramEditor.createClassDiagram(design, "Brake overview");
            classDiagramEditor.setDiagram(brakeOverview);
            classDiagramEditor.createNodePresentation(brakeSystem, new Point2D.Double(0, 0));
            classDiagramEditor.createNodePresentation(caliper, new Point2D.Double(300, 0));
            
            RequirementDiagramEditor requirementDiagramEditor = diagrams.getRequirementDiagramEditor();
            brakingRequirements = requirementDiagramEditor.createRequirementDiagram(requirements, "Braking requirements");
            requirementDiagramEditor.setDiagram(brakingRequirements);
            requirementDiagramEditor.createNodePresentation(stoppingDistance, new Point2D.Double(0, 0));
            requirementDiagramEditor.createNodePresentation(wetRoad, new Point2D.Double(300, 0));
            
            // A lifeline whose base class is Engine
            SequenceDiagramEditor sequenceDiagramEditor = diagrams.getSequenceDiagramEditor();
            brakingSequence = sequenceDiagramEditor.createSequenceDiagram(design, "Braking sequence");
            sequenceDiagramEditor.setDiagram(brakingSequence);
            INodePresentation lifeline = sequenceDiagramEditor.createLifeline("engine", 0);
            ((ILifeline) lifeline.getModel()).setBase(engine);
            
            // BrakeSystem with a part typed by Caliper: the end of the composition that BrakeSystem owns
            CompositeStructureDiagramEditor compositeStructureDiagramEditor = diagrams.getCompositeStructureDiagramEditor();
            brakeStructure = compositeStructureDiagramEditor.createCompositeStructureDiagram(design, "Brake structure");
            compositeStructureDiagramEditor.setDiagram(brakeStructure);
            INodePresentation structuredClass = compositeStructureDiagramEditor.createStructuredClassPresentation(brakeSystem, new Point2D.Double(0, 0));
            compositeStructureDiagramEditor.createStructuredClassPresentation(brakeSystemCaliper.getMemberEnds()[1], structuredClass, new Point2D.Double(20, 60));
            
            transactionManager.endTransaction();
        } catch (Exception e) {
            transactionManager.abortTransaction();
            throw e;
        }
    }
    
    private static IRequirement requirement(IRequirement requirement, String requirementId) throws Exception {
        requirement.setRequirementID(requirementId);
        return requirement;
    }
    
    private IClass block(BasicModelEditor basic, String name) throws Exception {
        IClass block = basic.createClass(design, name);
        block.addStereotype("block");
        return block;
    }
    
    private static IDependency requirementRelationship(BasicModelEditor basic, INamedElement client, INamedElement supplier, String... stereotypes) throws Exception {
        IDependency dependency = basic.createDependency(supplier, client, "");
        for (String stereotype : stereotypes) {
            dependency.addStereotype(stereotype);
        }
        return dependency;
    }
    
    private static List<String> names(MatrixMarkdown markdown, String section) {
        if (!markdown.section(section).get(0).startsWith("|")) {
            return List.of();
        }
        return markdown.table(section).values().stream().map(row -> row.get("Name")).toList();
    }
    
    private static Map<String, String> rowOf(MatrixMarkdown markdown, String section, INamedElement element) {
        return markdown.table(section).values().stream()
                .filter(row -> row.get("ID").equals(element.getId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError(element.getName() + " is not listed in " + section + ":\n" + markdown.text()));
    }
    
    // The Related cell of the row of the element, with the key of each other element replaced by its name, such as "Engine ←satisfy; Wheel ←satisfy"
    private static String related(MatrixMarkdown markdown, INamedElement element) {
        Map<String, String> namesByKey = new HashMap<>();
        for (Map.Entry<String, Map<String, String>> column : markdown.table("Columns").entrySet()) {
            namesByKey.put(column.getKey(), column.getValue().get("Name"));
        }
        
        List<String> parts = new ArrayList<>();
        for (String part : rowOf(markdown, "Rows", element).get("Related").split("; ")) {
            if (part.isEmpty()) {
                continue;
            }
            int space = part.indexOf(' ');
            String key = part.substring(0, space);
            parts.add(namesByKey.containsKey(key) ? namesByKey.get(key) + part.substring(space) : part);
        }
        return String.join("; ", parts);
    }
    
    // The numbers a line is made of, in order, as the counts of elements and packages in the criteria
    private static List<Integer> numbersIn(String text) {
        return Pattern.compile("\\d+").matcher(text).results()
            .map(match -> Integer.parseInt(match.group()))
            .toList();
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_listsTheBlocksThatSatisfyEachRequirement() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(SATISFY),
            MatrixDirection.COLUMN_TO_ROW,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            inputDTO);
        
        // Check the contents
        assertEquals(1, contents.size());
        MatrixMarkdown markdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, contents.get(0)).text());
        // The criteria name the element type, the stereotype and the scope, and count the elements
        String rowCriteria = markdown.item("Criteria", "Rows");
        assertTrue(rowCriteria.contains("Requirement"), rowCriteria);
        assertTrue(rowCriteria.contains("\"Requirements\""), rowCriteria);
        assertEquals(List.of(6), numbersIn(rowCriteria));
        String columnCriteria = markdown.item("Criteria", "Columns");
        assertTrue(columnCriteria.contains("Class"), columnCriteria);
        assertTrue(columnCriteria.contains("block"), columnCriteria);
        assertEquals(List.of(3), numbersIn(columnCriteria));
        assertEquals("satisfy", markdown.item("Criteria", "Relationship kinds"));
        assertEquals("column_to_row", markdown.item("Criteria", "Direction"));
        
        assertEquals(List.of("Legacy limit", "Noise level", "Output power", "Stopping distance", "Wet road", "Weight"), names(markdown, "Rows"));
        assertEquals(List.of("BrakeSystem", "Engine", "Wheel"), names(markdown, "Columns"));
        
        assertEquals("", related(markdown, legacyLimit));
        assertEquals("Wheel ←satisfy", related(markdown, noiseLevel), "the dependency that is also a trace shows only the kind asked for");
        assertEquals("Engine ←satisfy", related(markdown, outputPower));
        assertEquals("BrakeSystem ←satisfy", related(markdown, stoppingDistance));
        assertEquals("BrakeSystem ←satisfy", related(markdown, wetRoad));
        assertEquals("", related(markdown, weight));
        
        assertEquals("4", markdown.item("Summary", "Relationships matching the criteria"));
        assertEquals("4 / 6 (67%)", markdown.item("Summary", "Rows with relationships"));
        assertEquals("3 / 3 (100%)", markdown.item("Summary", "Columns with relationships"));
        
        Map<String, String> wetRoadRow = rowOf(markdown, "Rows", wetRoad);
        assertEquals("Requirements.Stopping distance", wetRoadRow.get("Namespace"));
        assertEquals("Requirement", wetRoadRow.get("Type"));
        assertEquals("REQ-003-1", wetRoadRow.get("Req/Test ID"));
        assertEquals("1", wetRoadRow.get("Count"));
        assertEquals("Design", rowOf(markdown, "Columns", brakeSystem).get("Namespace"));
        assertEquals("2", rowOf(markdown, "Columns", brakeSystem).get("Count"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_listsTheRequirementsNoBlockSatisfiesWithEveryBlockToRelateThemTo() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(SATISFY),
            MatrixDirection.COLUMN_TO_ROW,
            MatrixShowElements.ROWS_WITHOUT_RELATIONSHIPS,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            inputDTO);
        
        // Check the contents
        assertEquals(1, contents.size());
        MatrixMarkdown markdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, contents.get(0)).text());
        assertEquals(List.of("Legacy limit", "Weight"), names(markdown, "Rows"));
        assertEquals(List.of("BrakeSystem", "Engine", "Wheel"), names(markdown, "Columns"));
        assertEquals(brakeSystem.getId(), rowOf(markdown, "Columns", brakeSystem).get("ID"));
        assertEquals("(+2 not listed)", rowOf(markdown, "Columns", brakeSystem).get("Related"));
        assertEquals(MatrixMarkdownRenderer.NO_RELATIONSHIP_BETWEEN_LISTED, markdown.line("Matrix"));
        assertEquals("R1, R6", markdown.item("Summary", "Rows without relationships"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_showsOnlyTheRelationshipsThatGoTheWayAsked() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO rowToColumnInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(SATISFY),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> rowToColumnContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            rowToColumnInputDTO);
        
        // Check the contents
        assertEquals(1, rowToColumnContents.size());
        MatrixMarkdown rowToColumnMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, rowToColumnContents.get(0)).text());
        // A block satisfies a requirement, so a satisfy goes from a column to a row here
        assertEquals("0", rowToColumnMarkdown.item("Summary", "Relationships matching the criteria"));
        
        // Create input DTO
        RelationshipMatrixDTO columnToRowInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(SATISFY),
            MatrixDirection.COLUMN_TO_ROW,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> columnToRowContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            columnToRowInputDTO);
        
        // Check the contents
        assertEquals(1, columnToRowContents.size());
        MatrixMarkdown columnToRowMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, columnToRowContents.get(0)).text());
        assertEquals("4", columnToRowMarkdown.item("Summary", "Relationships matching the criteria"));
        
        // Create input DTO
        RelationshipMatrixDTO bothInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> bothContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            bothInputDTO);
        
        // Check the contents
        assertEquals(1, bothContents.size());
        MatrixMarkdown bothMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, bothContents.get(0)).text());
        assertEquals("4", bothMarkdown.item("Summary", "Relationships matching the criteria"));
        
        // Create input DTO
        RelationshipMatrixDTO swappedRowToColumnInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            new MatrixColumnCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            List.of(SATISFY),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> swappedRowToColumnContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            swappedRowToColumnInputDTO);
        
        // Check the contents
        assertEquals(1, swappedRowToColumnContents.size());
        MatrixMarkdown swappedRowToColumnMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, swappedRowToColumnContents.get(0)).text());
        // With the axes swapped, the same relationships go from a row to a column
        assertEquals("Stopping distance →satisfy; Wet road →satisfy", related(swappedRowToColumnMarkdown, brakeSystem));
        assertEquals("4", swappedRowToColumnMarkdown.item("Summary", "Relationships matching the criteria"));
        
        // Create input DTO
        RelationshipMatrixDTO swappedColumnToRowInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            new MatrixColumnCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            List.of(SATISFY),
            MatrixDirection.COLUMN_TO_ROW,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> swappedColumnToRowContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            swappedColumnToRowInputDTO);
        
        // Check the contents
        assertEquals(1, swappedColumnToRowContents.size());
        MatrixMarkdown swappedColumnToRowMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, swappedColumnToRowContents.get(0)).text());
        assertEquals("0", swappedColumnToRowMarkdown.item("Summary", "Relationships matching the criteria"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_tellsTheRequirementRelationshipsApartByTheirStereotypes() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO verifyInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(tests.getId()), true, List.of("TestCase"), List.of()),
            List.of(VERIFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> verifyContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            verifyInputDTO);
        
        // Check the contents
        assertEquals(1, verifyContents.size());
        MatrixMarkdown verifyMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, verifyContents.get(0)).text());
        assertEquals("Brake test ←verify", related(verifyMarkdown, stoppingDistance));
        assertEquals("Wet brake test ←verify", related(verifyMarkdown, wetRoad));
        assertEquals("2", verifyMarkdown.item("Summary", "Relationships matching the criteria"));
        
        // Create input DTO
        RelationshipMatrixDTO refineInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(design.getId()), true, List.of("Class"), List.of()),
            List.of(REFINE),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> refineContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            refineInputDTO);
        
        // Check the contents
        assertEquals(1, refineContents.size());
        MatrixMarkdown refineMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, refineContents.get(0)).text());
        assertEquals("Caliper ←refine", related(refineMarkdown, stoppingDistance));
        assertEquals("1", refineMarkdown.item("Summary", "Relationships matching the criteria"));
        
        // Create input DTO
        RelationshipMatrixDTO deriveReqtAndCopyInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            List.of(DERIVE_REQT, COPY),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> deriveReqtAndCopyContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            deriveReqtAndCopyInputDTO);
        
        // Check the contents
        assertEquals(1, deriveReqtAndCopyContents.size());
        MatrixMarkdown deriveReqtAndCopyMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, deriveReqtAndCopyContents.get(0)).text());
        assertEquals("Stopping distance →derive_reqt", related(deriveReqtAndCopyMarkdown, wetRoad));
        assertEquals("Weight →copy", related(deriveReqtAndCopyMarkdown, legacyLimit));
        assertEquals("2", deriveReqtAndCopyMarkdown.item("Summary", "Relationships matching the criteria"));
        
        // Create input DTO
        RelationshipMatrixDTO traceInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(TRACE),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> traceContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            traceInputDTO);
        
        // Check the contents
        assertEquals(1, traceContents.size());
        MatrixMarkdown traceMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, traceContents.get(0)).text());
        assertEquals("Wheel ←trace", related(traceMarkdown, noiseLevel));
        assertEquals("1", traceMarkdown.item("Summary", "Relationships matching the criteria"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_showsADependencyWithTwoRequirementStereotypesAsOneRelationship() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(SATISFY, TRACE),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            inputDTO);
        
        // Check the contents
        assertEquals(1, contents.size());
        MatrixMarkdown markdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, contents.get(0)).text());
        assertEquals("Wheel ←satisfy+trace", related(markdown, noiseLevel));
        assertEquals("1", rowOf(markdown, "Rows", noiseLevel).get("Count"));
        assertEquals("4", markdown.item("Summary", "Relationships matching the criteria"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_leavesTheRequirementRelationshipsOutOfTheDependencies() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO elementsInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(DEPENDENCY),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> elementsContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            elementsInputDTO);
        
        // Check the contents
        assertEquals(1, elementsContents.size());
        MatrixMarkdown elementsMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, elementsContents.get(0)).text());
        assertEquals("1", elementsMarkdown.item("Summary", "Relationships matching the criteria"));
        assertEquals("Logger →dependency", related(elementsMarkdown, car));
        
        // Create input DTO
        RelationshipMatrixDTO packagesInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Package"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Package"), List.of()),
            List.of(DEPENDENCY),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> packagesContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            packagesInputDTO);
        
        // Check the contents
        assertEquals(1, packagesContents.size());
        MatrixMarkdown packagesMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, packagesContents.get(0)).text());
        // Between packages, which are rows and columns only when named
        assertEquals("Requirements →dependency", related(packagesMarkdown, design));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_givesAnAssociationTheDirectionOfItsNavigableEnds() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO rowToColumnInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(car.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(design.getId()), true, List.of("Class"), List.of()),
            List.of(ASSOCIATION),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> rowToColumnContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            rowToColumnInputDTO);
        
        // Check the contents
        assertEquals(1, rowToColumnContents.size());
        MatrixMarkdown rowToColumnMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, rowToColumnContents.get(0)).text());
        assertEquals("BrakeSystem ↔association; Engine →association; Wheel —association", related(rowToColumnMarkdown, car));
        
        // Create input DTO
        RelationshipMatrixDTO columnToRowInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(car.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(design.getId()), true, List.of("Class"), List.of()),
            List.of(ASSOCIATION),
            MatrixDirection.COLUMN_TO_ROW,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> columnToRowContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            columnToRowInputDTO);
        
        // Check the contents
        assertEquals(1, columnToRowContents.size());
        MatrixMarkdown columnToRowMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, columnToRowContents.get(0)).text());
        assertEquals("BrakeSystem ↔association; Wheel —association", related(columnToRowMarkdown, car));
        
        // Create input DTO
        RelationshipMatrixDTO bothInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(car.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(design.getId()), true, List.of("Class"), List.of()),
            List.of(ASSOCIATION),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> bothContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            bothInputDTO);
        
        // Check the contents
        assertEquals(1, bothContents.size());
        MatrixMarkdown bothMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, bothContents.get(0)).text());
        assertEquals("BrakeSystem ↔association; Engine →association; Wheel —association", related(bothMarkdown, car));
        
        // Create input DTO
        RelationshipMatrixDTO engineInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(engine.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(design.getId()), true, List.of("Class"), List.of()),
            List.of(ASSOCIATION),
            MatrixDirection.COLUMN_TO_ROW,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> engineContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            engineInputDTO);
        
        // Check the contents
        assertEquals(1, engineContents.size());
        MatrixMarkdown engineMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, engineContents.get(0)).text());
        // From the other end, with the association of Engine to itself
        assertEquals("Car ←association; Engine —association", related(engineMarkdown, engine));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_directsAggregationAndCompositionFromTheWholeToThePart() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO aggregationAndCompositionInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(caliper.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(design.getId()), true, List.of("Class"), List.of()),
            List.of(AGGREGATION, COMPOSITION),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> aggregationAndCompositionContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            aggregationAndCompositionInputDTO);
        
        // Check the contents
        assertEquals(1, aggregationAndCompositionContents.size());
        MatrixMarkdown aggregationAndCompositionMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, aggregationAndCompositionContents.get(0)).text());
        assertEquals("BrakeSystem ←composition; Pad →aggregation", related(aggregationAndCompositionMarkdown, caliper));
        
        // Create input DTO
        RelationshipMatrixDTO compositionInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(brakeSystem.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(design.getId()), true, List.of("Class"), List.of()),
            List.of(COMPOSITION),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> compositionContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            compositionInputDTO);
        
        // Check the contents
        assertEquals(1, compositionContents.size());
        MatrixMarkdown compositionMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, compositionContents.get(0)).text());
        assertEquals("Caliper →composition", related(compositionMarkdown, brakeSystem));
        
        // Create input DTO
        RelationshipMatrixDTO associationInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(caliper.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(design.getId()), true, List.of("Class"), List.of()),
            List.of(ASSOCIATION),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> associationContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            associationInputDTO);
        
        // Check the contents
        assertEquals(1, associationContents.size());
        MatrixMarkdown associationMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, associationContents.get(0)).text());
        // They are not plain associations
        assertEquals("0", associationMarkdown.item("Summary", "Relationships matching the criteria"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_directsTheOtherKindsFromTheElementThatHasThem() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO classInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(design.getId()), true, List.of("Class"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(design.getId()), true, List.of("Class"), List.of()),
            List.of(GENERALIZATION, REALIZATION, USAGE),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> classContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            classInputDTO);
        
        // Check the contents
        assertEquals(1, classContents.size());
        MatrixMarkdown classMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, classContents.get(0)).text());
        assertEquals("Sensor →usage; Vehicle →generalization", related(classMarkdown, car));
        assertEquals("Braking →realization", related(classMarkdown, brakeSystem));
        assertEquals("3", classMarkdown.item("Summary", "Relationships matching the criteria"));
        
        // Create input DTO
        RelationshipMatrixDTO useCaseInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(useCases.getId()), true, List.of("UseCase"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(useCases.getId()), true, List.of("UseCase"), List.of()),
            List.of(INCLUDE, EXTEND),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> useCaseContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            useCaseInputDTO);
        
        // Check the contents
        assertEquals(1, useCaseContents.size());
        MatrixMarkdown useCaseMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, useCaseContents.get(0)).text());
        assertEquals("Brake →include", related(useCaseMarkdown, drive));
        assertEquals("Drive →extend", related(useCaseMarkdown, park));
        assertEquals("", related(useCaseMarkdown, brake));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_showsTheContainmentOfAPackageAndOfANestedElement() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO packageInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Package"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            List.of(CONTAINMENT),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> packageContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            packageInputDTO);
        
        // Check the contents
        assertEquals(1, packageContents.size());
        MatrixMarkdown packageMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, packageContents.get(0)).text());
        assertEquals("Noise level →containment; Output power →containment; Stopping distance →containment; Weight →containment", related(packageMarkdown, requirements));
        assertEquals("Legacy limit →containment", related(packageMarkdown, legacy));
        assertEquals("5", packageMarkdown.item("Summary", "Relationships matching the criteria"));
        
        // Create input DTO
        RelationshipMatrixDTO requirementInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            List.of(CONTAINMENT),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> requirementContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            requirementInputDTO);
        
        // Check the contents
        assertEquals(1, requirementContents.size());
        MatrixMarkdown requirementMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, requirementContents.get(0)).text());
        assertEquals("Wet road →containment", related(requirementMarkdown, stoppingDistance));
        
        // Create input DTO
        RelationshipMatrixDTO testCaseInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(tests.getId()), true, List.of("TestCase"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(tests.getId()), true, List.of("TestCase"), List.of()),
            List.of(CONTAINMENT),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> testCaseContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            testCaseInputDTO);
        
        // Check the contents
        assertEquals(1, testCaseContents.size());
        MatrixMarkdown testCaseMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, testCaseContents.get(0)).text());
        assertEquals("Wet brake test →containment", related(testCaseMarkdown, brakeTest));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_listsAContainmentOnceWithoutAnId() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Package"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            List.of(CONTAINMENT),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            true);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            inputDTO);
        
        // Check the contents
        assertEquals(1, contents.size());
        MatrixMarkdown markdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, contents.get(0)).text());
        List<String> relationships = markdown.section("Relationships");
        assertEquals(2 + 5, relationships.size(), String.join("\n", relationships));
        for (String line : relationships.subList(2, relationships.size())) {
            assertTrue(line.endsWith("| →containment | | " + MatrixMarkdownRenderer.NO_ID + " |"), line);
        }
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_listsEachRelationshipWithItsId() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            true);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            inputDTO);
        
        // Check the contents
        assertEquals(1, contents.size());
        MatrixMarkdown markdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, contents.get(0)).text());
        List<String> relationships = markdown.section("Relationships");
        assertEquals(2 + 4, relationships.size(), String.join("\n", relationships));
        assertTrue(relationships.stream().anyMatch(line -> line.endsWith("| ←satisfy | | " + satisfyStoppingDistance.getId() + " |")), String.join("\n", relationships));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_placesARelationshipBetweenElementsThatAreRowsAndColumnsInTwoCells() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            List.of(DERIVE_REQT),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            inputDTO);
        
        // Check the contents
        assertEquals(1, contents.size());
        MatrixMarkdown markdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, contents.get(0)).text());
        assertEquals("Stopping distance →derive_reqt", related(markdown, wetRoad));
        assertEquals("Wet road ←derive_reqt", related(markdown, stoppingDistance));
        assertEquals("1", markdown.item("Summary", "Relationships matching the criteria"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_placesTheAssociationOfAnElementWithItselfOnceWithoutADirection() throws Exception {
        for (MatrixDirection direction : MatrixDirection.values()) {
            // Create input DTO
            RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
                new MatrixRowCriteriaDTO(List.of(engine.getId()), true, List.of(), List.of()),
                new MatrixColumnCriteriaDTO(List.of(engine.getId()), true, List.of(), List.of()),
                List.of(ASSOCIATION),
                direction,
                MatrixShowElements.ALL,
                false,
                false,
                false);
            
            // ----------------------------------------
            // Call retrieveRelationshipMatrix()
            // ----------------------------------------
            List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
                retrieveRelationshipMatrix,
                tool,
                inputDTO);
            
            // Check the contents
            assertEquals(1, contents.size());
            MatrixMarkdown markdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, contents.get(0)).text());
            assertEquals("Engine —association", related(markdown, engine), direction.label());
            assertEquals("1", rowOf(markdown, "Rows", engine).get("Count"), direction.label());
            assertEquals("1", markdown.item("Summary", "Relationships matching the criteria"), direction.label());
        }
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_takesWhatAPackageOwnsAndWithNestedElementsWhatLiesDeeper() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO ownedInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), false, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> ownedContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            ownedInputDTO);
        
        // Check the contents
        assertEquals(1, ownedContents.size());
        MatrixMarkdown ownedMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, ownedContents.get(0)).text());
        assertEquals(List.of("Noise level", "Output power", "Stopping distance", "Weight"), names(ownedMarkdown, "Rows"));
        
        // Create input DTO
        RelationshipMatrixDTO nestedInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> nestedContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            nestedInputDTO);
        
        // Check the contents
        assertEquals(1, nestedContents.size());
        MatrixMarkdown nestedMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, nestedContents.get(0)).text());
        assertEquals(List.of("Legacy limit", "Noise level", "Output power", "Stopping distance", "Wet road", "Weight"), names(nestedMarkdown, "Rows"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_takesAnElementAndWithNestedElementsWhatIsNestedUnderIt() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO elementInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(stoppingDistance.getId()), false, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> elementContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            elementInputDTO);
        
        // Check the contents
        assertEquals(1, elementContents.size());
        MatrixMarkdown elementMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, elementContents.get(0)).text());
        assertEquals(List.of("Stopping distance"), names(elementMarkdown, "Rows"));
        
        // Create input DTO
        RelationshipMatrixDTO nestedInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(stoppingDistance.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> nestedContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            nestedInputDTO);
        
        // Check the contents
        assertEquals(1, nestedContents.size());
        MatrixMarkdown nestedMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, nestedContents.get(0)).text());
        assertEquals(List.of("Stopping distance", "Wet road"), names(nestedMarkdown, "Rows"));
        
        // Create input DTO
        RelationshipMatrixDTO testCaseInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(brakeTest.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> testCaseContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            testCaseInputDTO);
        
        // Check the contents
        assertEquals(1, testCaseContents.size());
        MatrixMarkdown testCaseMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, testCaseContents.get(0)).text());
        assertEquals(List.of("Brake test", "Wet brake test"), names(testCaseMarkdown, "Rows"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_takesTheElementsDrawnOnADiagram() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO classDiagramInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(brakeOverview.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> classDiagramContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            classDiagramInputDTO);
        
        // Check the contents
        assertEquals(1, classDiagramContents.size());
        MatrixMarkdown classDiagramMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, classDiagramContents.get(0)).text());
        assertEquals(List.of("BrakeSystem", "Caliper"), names(classDiagramMarkdown, "Rows"));
        String rowCriteria = classDiagramMarkdown.item("Criteria", "Rows");
        for (AstahElementType type : MatrixElementCollector.DEFAULT_TYPES) {
            assertTrue(rowCriteria.contains(type.typeName), rowCriteria);
        }
        assertTrue(rowCriteria.contains("\"Design.Brake overview\""), rowCriteria);
        assertEquals(List.of(2), numbersIn(rowCriteria));
        
        // Create input DTO
        RelationshipMatrixDTO withoutNestedElementsInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(brakeOverview.getId()), false, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> withoutNestedElementsContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            withoutNestedElementsInputDTO);
        
        // Check the contents
        assertEquals(1, withoutNestedElementsContents.size());
        MatrixMarkdown withoutNestedElementsMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, withoutNestedElementsContents.get(0)).text());
        assertEquals(List.of("BrakeSystem", "Caliper"), names(withoutNestedElementsMarkdown, "Rows"), "includeNestedElements does nothing for a diagram");
        
        // Create input DTO
        RelationshipMatrixDTO requirementDiagramInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(brakingRequirements.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> requirementDiagramContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            requirementDiagramInputDTO);
        
        // Check the contents
        assertEquals(1, requirementDiagramContents.size());
        MatrixMarkdown requirementDiagramMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, requirementDiagramContents.get(0)).text());
        assertEquals(List.of("Stopping distance", "Wet road"), names(requirementDiagramMarkdown, "Rows"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_takesNoClassOfALifelineOrOfAPart() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO sequenceDiagramInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(brakingSequence.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> sequenceDiagramContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            sequenceDiagramInputDTO);
        
        // Check the contents
        assertEquals(1, sequenceDiagramContents.size());
        MatrixMarkdown sequenceDiagramMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, sequenceDiagramContents.get(0)).text());
        assertEquals("No element matched the row criteria.", sequenceDiagramMarkdown.line("Rows"));
        
        // Create input DTO
        RelationshipMatrixDTO compositeStructureDiagramInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(brakeStructure.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> compositeStructureDiagramContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            compositeStructureDiagramInputDTO);
        
        // Check the contents
        assertEquals(1, compositeStructureDiagramContents.size());
        MatrixMarkdown compositeStructureDiagramMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, compositeStructureDiagramContents.get(0)).text());
        assertEquals(List.of("BrakeSystem"), names(compositeStructureDiagramMarkdown, "Rows"), "the structured class is drawn as itself, its part is not");
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_combinesScopesAndTakesASubsystemAsAPackage() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO combinedInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(tests.getId(), brakingRequirements.getId()), false, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> combinedContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            combinedInputDTO);
        
        // Check the contents
        assertEquals(1, combinedContents.size());
        MatrixMarkdown combinedMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, combinedContents.get(0)).text());
        assertEquals(List.of("Stopping distance", "Wet road", "Brake test"), names(combinedMarkdown, "Rows"));
        
        // Create input DTO
        RelationshipMatrixDTO subsystemInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(chassis.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> subsystemContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            subsystemInputDTO);
        
        // Check the contents
        assertEquals(1, subsystemContents.size());
        MatrixMarkdown subsystemMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, subsystemContents.get(0)).text());
        assertEquals(List.of("Frame"), names(subsystemMarkdown, "Rows"));
        
        // Create input DTO
        RelationshipMatrixDTO projectInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> projectContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            projectInputDTO);
        
        // Check the contents
        assertEquals(1, projectContents.size());
        MatrixMarkdown projectMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, projectContents.get(0)).text());
        assertEquals(List.of("Legacy limit", "Noise level", "Output power", "Stopping distance", "Wet road", "Weight"), names(projectMarkdown, "Rows"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_neverTakesARequirementATestCaseOrAUseCaseAsAClass() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Class"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            inputDTO);
        
        // Check the contents
        assertEquals(1, contents.size());
        MatrixMarkdown markdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, contents.get(0)).text());
        List<String> rowNames = names(markdown, "Rows");
        assertTrue(rowNames.containsAll(List.of("Braking", "Driver", "Frame", "BrakeSystem")), rowNames.toString());
        assertTrue(rowNames.stream().noneMatch(List.of("Stopping distance", "Brake test", "Drive")::contains), rowNames.toString());
        assertEquals(Set.of("Class"), Set.copyOf(markdown.table("Rows").values().stream().map(row -> row.get("Type")).toList()));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_takesPackagesOnlyWhenTheirTypesAreNamed() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO everythingInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> everythingContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            everythingInputDTO);
        
        // Check the contents
        assertEquals(1, everythingContents.size());
        MatrixMarkdown everythingMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, everythingContents.get(0)).text());
        Set<String> typeNames = new TreeSet<>(everythingMarkdown.table("Rows").values().stream().map(row -> row.get("Type")).toList());
        assertEquals(new TreeSet<>(Set.of("Artifact", "Class", "Component", "Enumeration", "Node", "Requirement", "TestCase", "UseCase")), typeNames);
        
        // Create input DTO
        RelationshipMatrixDTO packageInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Package", "Subsystem"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> packageContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            packageInputDTO);
        
        // Check the contents
        assertEquals(1, packageContents.size());
        MatrixMarkdown packageMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, packageContents.get(0)).text());
        // The project itself is a Model, not a Package
        assertEquals(List.of("Design", "Chassis", "Requirements", "Legacy", "Tests", "UseCases"), names(packageMarkdown, "Rows"));
        
        // Create input DTO
        RelationshipMatrixDTO otherTypeInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Component", "Node", "Artifact", "Enumeration"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> otherTypeContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            otherTypeInputDTO);
        
        // Check the contents
        assertEquals(1, otherTypeContents.size());
        MatrixMarkdown otherTypeMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, otherTypeContents.get(0)).text());
        assertEquals(List.of("ECU", "Mode", "Server", "firmware.bin"), names(otherTypeMarkdown, "Rows"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_comparesStereotypesCaseSensitively() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO capitalizedBlockInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Class"), List.of("Block")),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> capitalizedBlockContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            capitalizedBlockInputDTO);
        
        // Check the contents
        assertEquals(1, capitalizedBlockContents.size());
        MatrixMarkdown capitalizedBlockMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, capitalizedBlockContents.get(0)).text());
        assertEquals(List.of(), names(capitalizedBlockMarkdown, "Rows"));
        
        // Create input DTO
        RelationshipMatrixDTO blockInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> blockContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            blockInputDTO);
        
        // Check the contents
        assertEquals(1, blockContents.size());
        MatrixMarkdown blockMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, blockContents.get(0)).text());
        assertEquals(List.of("BrakeSystem", "Engine", "Wheel"), names(blockMarkdown, "Rows"));
        
        // Create input DTO
        RelationshipMatrixDTO interfaceInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Class"), List.of("interface")),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> interfaceContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            interfaceInputDTO);
        
        // Check the contents
        assertEquals(1, interfaceContents.size());
        MatrixMarkdown interfaceMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, interfaceContents.get(0)).text());
        assertEquals(List.of("Braking"), names(interfaceMarkdown, "Rows"));
        
        // Create input DTO
        RelationshipMatrixDTO actorInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Class"), List.of("actor")),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> actorContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            actorInputDTO);
        
        // Check the contents
        assertEquals(1, actorContents.size());
        MatrixMarkdown actorMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, actorContents.get(0)).text());
        assertEquals(List.of("Driver"), names(actorMarkdown, "Rows"));
        
        // Create input DTO
        RelationshipMatrixDTO interfaceAndActorInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Class"), List.of("interface", "actor")),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> interfaceAndActorContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            interfaceAndActorInputDTO);
        
        // Check the contents
        assertEquals(1, interfaceAndActorContents.size());
        MatrixMarkdown interfaceAndActorMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, interfaceAndActorContents.get(0)).text());
        assertEquals(List.of("Braking", "Driver"), names(interfaceAndActorMarkdown, "Rows"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_leavesTheProjectUnmodified() throws Exception {
        // Save project
        projectAccessor.saveAs(tempDir.resolve("RelationshipMatrixToolTest.asta").toString());
        assertFalse(projectAccessor.isProjectModified());
        
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(MatrixRelationshipKind.values()),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            true);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            inputDTO);
        
        // Check the contents
        assertEquals(1, contents.size());
        
        // Check that the project is not modified
        assertFalse(projectAccessor.isProjectModified());
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_keepsTheKeysWhateverShowElementsIs() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO allInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> allContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            allInputDTO);
        
        // Check the contents
        assertEquals(1, allContents.size());
        MatrixMarkdown allMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, allContents.get(0)).text());
        
        // Create input DTO
        RelationshipMatrixDTO rowsWithoutRelationshipsInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ROWS_WITHOUT_RELATIONSHIPS,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> rowsWithoutRelationshipsContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            rowsWithoutRelationshipsInputDTO);
        
        // Check the contents
        assertEquals(1, rowsWithoutRelationshipsContents.size());
        MatrixMarkdown rowsWithoutRelationshipsMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, rowsWithoutRelationshipsContents.get(0)).text());
        for (Map.Entry<String, Map<String, String>> row : rowsWithoutRelationshipsMarkdown.table("Rows").entrySet()) {
            assertEquals(allMarkdown.table("Rows").get(row.getKey()).get("ID"), row.getValue().get("ID"), row.getKey());
        }
    }
    
    @Test
    void retrieveRelationshipMatrix_ng_unknownElementType() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Interface"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningContents(
                retrieveRelationshipMatrix,
                tool,
                inputDTO);
        });
        
        // Check exception
        // An argument the caller got wrong, which ToolSupport logs as a warning rather than as a fault of the server
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("Unknown element type 'Interface' in rows.elementTypes."));
        // Every element type a row or a column can take is named
        for (AstahElementType type : MatrixElementCollector.ELEMENT_TYPES) {
            assertTrue(exception.getCause().getMessage().contains(type.typeName));
        }
        
        // Create input DTO
        RelationshipMatrixDTO lowerCaseInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("class"), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        Exception lowerCaseException = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningContents(
                retrieveRelationshipMatrix,
                tool,
                lowerCaseInputDTO);
        });
        
        // Check exception
        // Compared exactly
        assertInstanceOf(IllegalArgumentException.class, lowerCaseException.getCause());
        assertTrue(lowerCaseException.getCause().getMessage().contains("Unknown element type 'class' in columns.elementTypes."));
    }
    
    @Test
    void retrieveRelationshipMatrix_ng_elementTypeThatCannotBeARowOrAColumn() throws Exception {
        for (String typeName : List.of("Operation", "ClassDiagram", "AssociationClass", "Model", "StateMachine")) {
            // Create input DTO
            RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
                new MatrixRowCriteriaDTO(List.of(), true, List.of(typeName), List.of()),
                new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
                List.of(SATISFY),
                MatrixDirection.BOTH,
                MatrixShowElements.ALL,
                false,
                false,
                false);
            
            // ----------------------------------------
            // Call retrieveRelationshipMatrix()
            // ----------------------------------------
            Exception exception = assertThrows(Exception.class, () -> {
                TestSupport.instance().invokeToolMethodReturningContents(
                    retrieveRelationshipMatrix,
                    tool,
                    inputDTO);
            });
            
            // Check exception
            assertInstanceOf(IllegalArgumentException.class, exception.getCause());
            assertTrue(exception.getCause().getMessage().contains("The element type '" + typeName + "' in rows.elementTypes cannot be a row or a column."));
        }
    }
    
    @Test
    void retrieveRelationshipMatrix_ng_scopeIdThatNamesNothing() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of("no-such-id"), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningContents(
                retrieveRelationshipMatrix,
                tool,
                inputDTO);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertEquals("Failed to get named element (ID: no-such-id) due to an incorrect ID.", exception.getCause().getMessage());
    }
    
    @Test
    void retrieveRelationshipMatrix_ng_scopeThatCannotBoundAnAxis() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(carWheel.getId()), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningContents(
                retrieveRelationshipMatrix,
                tool,
                inputDTO);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The Association (ID: " + carWheel.getId() + ") in columns.scopeIds cannot bound the columns."));
        
        // Create input DTO
        RelationshipMatrixDTO dependencyInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(satisfyStoppingDistance.getId()), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        Exception dependencyException = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningContents(
                retrieveRelationshipMatrix,
                tool,
                dependencyInputDTO);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, dependencyException.getCause());
        assertTrue(dependencyException.getCause().getMessage().contains("The Dependency (ID: " + satisfyStoppingDistance.getId() + ") in rows.scopeIds cannot bound the rows."));
    }
    
    // The API cannot create a requirement table or a CRUD, so mocks stand in for them
    @Test
    void retrieveRelationshipMatrix_ng_tableAsAScope() throws Exception {
        IRequirementTable requirementTable = mock(IRequirementTable.class);
        when(requirementTable.getId()).thenReturn("requirementTable");
        when(requirementTable.getName()).thenReturn("Requirement Table0");
        IMatrixDiagram crud = mock(IMatrixDiagram.class);
        when(crud.getId()).thenReturn("crud");
        when(crud.getName()).thenReturn("CRUD0");
        
        AstahProToolSupport mockedSupport = mock(AstahProToolSupport.class);
        when(mockedSupport.getNamedElement("requirementTable")).thenReturn(requirementTable);
        when(mockedSupport.getNamedElement("crud")).thenReturn(crud);
        RelationshipMatrixTool mockedTool = new RelationshipMatrixTool(projectAccessor, mockedSupport);
        
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of("requirementTable"), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningContents(
                retrieveRelationshipMatrix,
                mockedTool,
                inputDTO);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("The requirement table \"Requirement Table0\" (ID: requirementTable) in rows.scopeIds cannot bound the rows"));
        
        // Create input DTO
        RelationshipMatrixDTO crudInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of("crud"), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        Exception crudException = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningContents(
                retrieveRelationshipMatrix,
                mockedTool,
                crudInputDTO);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, crudException.getCause());
        assertTrue(crudException.getCause().getMessage().contains("The CRUD \"CRUD0\" (ID: crud) in columns.scopeIds cannot bound the columns"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ng_noRelationshipKind() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningContents(
                retrieveRelationshipMatrix,
                tool,
                inputDTO);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertEquals("relationshipKinds is empty. Specify at least one kind of relationship, such as satisfy.", exception.getCause().getMessage());
    }
    
    @Test
    void retrieveRelationshipMatrix_ng_noDirection() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            null,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningContents(
                retrieveRelationshipMatrix,
                tool,
                inputDTO);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertEquals("direction is missing. Specify row_to_column, column_to_row or both.", exception.getCause().getMessage());
    }
    
    // A response cut short could make the caller take a relationship it does not see for one that does not exist
    @Test
    void retrieveRelationshipMatrix_ng_responseOverTheLimit() throws Exception {
        RelationshipMatrixTool smallTool = new RelationshipMatrixTool(projectAccessor, new AstahProToolSupport(projectAccessor), 50, 20, 1_000);
        
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningContents(
                retrieveRelationshipMatrix,
                smallTool,
                inputDTO);
        });
        
        // Check exception
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        // The limit the tool was given, 1_000 bytes
        assertTrue(exception.getCause().getMessage().contains("1,000"));
    }
    
    private McpSchema.CallToolResult call(Map<String, Object> arguments) {
        List<ToolDefinition> definitions = tool.createToolDefinitions();
        assertEquals(1, definitions.size());
        assertEquals(TOOL_NAME, definitions.get(0).toolSchema().name());
        assertEquals(ToolDefinition.ResultKind.CONTENTS, definitions.get(0).resultKind());
        return definitions.get(0).toolHandler().apply(null, new McpSchema.CallToolRequest(TOOL_NAME, arguments, null));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_returnsTheMatrixAsOneTextContent() throws Exception {
        // ----------------------------------------
        // Call retrieve_relationship_matrix through its tool handler
        // ----------------------------------------
        McpSchema.CallToolResult result = call(Map.of(
            "rows", Map.of("scopeIds", List.of(requirements.getId()), "includeNestedElements", true, "elementTypes", List.of("Requirement"), "stereotypes", List.of()),
            "columns", Map.of("scopeIds", List.of(), "includeNestedElements", true, "elementTypes", List.of("Class"), "stereotypes", List.of("block")),
            "relationshipKinds", List.of("satisfy"),
            "direction", "column_to_row",
            "showElements", "rows_without_relationships",
            "includeImpliedRelationships", false,
            "groupByPackage", false,
            "listRelationships", false));
        
        // Check the result
        assertNotEquals(Boolean.TRUE, result.isError());
        assertEquals(1, result.content().size());
        String text = assertInstanceOf(McpSchema.TextContent.class, result.content().get(0)).text();
        assertTrue(text.startsWith("# Relationship Matrix\n"), text);
        assertEquals(List.of("Legacy limit", "Weight"), names(new MatrixMarkdown(text), "Rows"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ng_returnsTheMessageOfAnArgumentGivenWrongly() throws Exception {
        // ----------------------------------------
        // Call retrieve_relationship_matrix through its tool handler
        // ----------------------------------------
        McpSchema.CallToolResult result = call(Map.of(
            "rows", Map.of("scopeIds", List.of(requirements.getId()), "includeNestedElements", true, "elementTypes", List.of("Interface"), "stereotypes", List.of()),
            "columns", Map.of("scopeIds", List.of(), "includeNestedElements", true, "elementTypes", List.of("Class"), "stereotypes", List.of("block")),
            "relationshipKinds", List.of("satisfy"),
            "direction", "column_to_row",
            "showElements", "rows_without_relationships",
            "includeImpliedRelationships", false,
            "groupByPackage", false,
            "listRelationships", false));
        
        // Check the result
        assertEquals(Boolean.TRUE, result.isError());
        String text = assertInstanceOf(McpSchema.TextContent.class, result.content().get(0)).text();
        // The error names the tool function, the element type given and where it was given
        assertTrue(text.contains(TOOL_NAME), text);
        assertTrue(text.contains("'Interface'"), text);
        assertTrue(text.contains("rows.elementTypes"), text);
    }
    
    // A composition whose whole is the first class, marked on the end typed by the whole as Astah does, with the part, the other end, named
    private static IAssociation composition(BasicModelEditor basic, IClass whole, IClass part, String partName) throws Exception {
        IAssociation association = basic.createAssociation(whole, part, "", "", "");
        association.getMemberEnds()[0].setAggregationKind(AggregationKind.COMPOSITE);
        association.getMemberEnds()[1].setName(partName);
        return association;
    }
    
    private static boolean anyLineMatches(List<String> lines, String regex) {
        return lines.stream().anyMatch(line -> line.matches(regex));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_takesAClassToSatisfyWhatItsPartsSatisfyWhenAsked() throws Exception {
        // Create class
        BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        IClass piston = transactionSupport.call(() -> basicModelEditor.createClass(design, "Piston"));
        
        // Create relationships
        // Caliper, a part of BrakeSystem, satisfies Weight, and Piston, a part of Caliper, satisfies Noise level
        transactionSupport.call(() -> composition(basicModelEditor, caliper, piston, "piston"));
        transactionSupport.call(() -> requirementRelationship(basicModelEditor, caliper, weight, "satisfy"));
        transactionSupport.call(() -> requirementRelationship(basicModelEditor, piston, noiseLevel, "satisfy"));
        
        // Create input DTO
        RelationshipMatrixDTO explicitInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(SATISFY),
            MatrixDirection.COLUMN_TO_ROW,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> explicitContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            explicitInputDTO);
        
        // Check the contents
        assertEquals(1, explicitContents.size());
        MatrixMarkdown explicitMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, explicitContents.get(0)).text());
        assertEquals("", related(explicitMarkdown, weight));
        
        // Create input DTO
        RelationshipMatrixDTO impliedInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(SATISFY),
            MatrixDirection.COLUMN_TO_ROW,
            MatrixShowElements.ALL,
            true,
            false,
            true);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> impliedContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            impliedInputDTO);
        
        // Check the contents
        assertEquals(1, impliedContents.size());
        MatrixMarkdown impliedMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, impliedContents.get(0)).text());
        assertEquals("BrakeSystem ←satisfy (implied)", related(impliedMarkdown, weight));
        // Wheel satisfies Noise level itself, and BrakeSystem through Piston, two compositions down
        assertEquals("BrakeSystem ←satisfy (implied); Wheel ←satisfy", related(impliedMarkdown, noiseLevel));
        // BrakeSystem satisfies Stopping distance itself, which leaves no implied relationship beside it
        assertEquals("BrakeSystem ←satisfy", related(impliedMarkdown, stoppingDistance));
        assertEquals("6", impliedMarkdown.item("Summary", "Relationships matching the criteria"));
        assertEquals(MatrixMarkdownRenderer.IMPLIED_RELATIONSHIPS, impliedMarkdown.item("Criteria", "Implied relationships"));
        
        List<String> relationships = impliedMarkdown.section("Relationships");
        assertTrue(anyLineMatches(relationships, "\\| R\\d+ Weight \\| C1 BrakeSystem \\| ←satisfy \\(implied\\) \\| via Caliper \\| — \\|"), String.join("\n", relationships));
        assertTrue(anyLineMatches(relationships, "\\| R\\d+ Noise level \\| C1 BrakeSystem \\| ←satisfy \\(implied\\) \\| via Piston \\| — \\|"), String.join("\n", relationships));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_impliesNothingUnlessSatisfyIsAskedFor() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(requirements.getId()), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(TRACE),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            true,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            inputDTO);
        
        // Check the contents
        assertEquals(1, contents.size());
        MatrixMarkdown markdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, contents.get(0)).text());
        assertFalse(markdown.text().contains("- Implied relationships:"), markdown.text());
        assertEquals("1", markdown.item("Summary", "Relationships matching the criteria"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_showsHowThePackagesThatHoldTheElementsRelate() throws Exception {
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("Requirement"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("Class"), List.of("block")),
            List.of(SATISFY),
            MatrixDirection.COLUMN_TO_ROW,
            MatrixShowElements.ALL,
            false,
            true,
            true);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            inputDTO);
        
        // Check the contents
        assertEquals(1, contents.size());
        MatrixMarkdown markdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, contents.get(0)).text());
        // The criteria count the elements and the packages that hold them
        String rowCriteria = markdown.item("Criteria", "Rows");
        assertTrue(rowCriteria.contains("Requirement"), rowCriteria);
        assertEquals(List.of(6, 2), numbersIn(rowCriteria));
        String columnCriteria = markdown.item("Criteria", "Columns");
        assertTrue(columnCriteria.contains("Class"), columnCriteria);
        assertTrue(columnCriteria.contains("block"), columnCriteria);
        assertEquals(List.of(3, 1), numbersIn(columnCriteria));
        assertEquals(MatrixMarkdownRenderer.GROUPED_BY_PACKAGE, markdown.item("Criteria", "Grouped by package"));
        // Wet road, nested under Stopping distance, belongs to the package Requirements as well
        assertEquals(List.of(
            "| | C1 Design |",
            "|---|---|",
            "| R1 Requirements | ←satisfy ×4 |",
            "| R2 Legacy | |"),
            markdown.section("Matrix"));
        assertEquals(requirements.getId(), rowOf(markdown, "Rows", requirements).get("ID"));
        assertEquals("4", markdown.item("Summary", "Relationships matching the criteria"));
        assertTrue(anyLineMatches(markdown.section("Relationships"), "\\| R1 Requirements \\| C1 Design \\| ←satisfy \\| Wet road ← BrakeSystem \\| .+ \\|"),
            String.join("\n", markdown.section("Relationships")));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_leavesOutTheRelationshipsWithinOnePackage() throws Exception {
        // Get class
        IClass frame = (IClass) TestSupport.instance().getNamedElementByClassAndName(
            IClass.class,
            "Frame");
        
        // Create dependency
        BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        transactionSupport.call(() -> basicModelEditor.createDependency(engine, frame, ""));
        
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(design.getId()), true, List.of("Class"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(design.getId()), true, List.of("Class"), List.of()),
            List.of(ASSOCIATION, COMPOSITION, GENERALIZATION, REALIZATION, USAGE, DEPENDENCY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            true,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            inputDTO);
        
        // Check the contents
        assertEquals(1, contents.size());
        MatrixMarkdown markdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, contents.get(0)).text());
        // Frame belongs to the subsystem Chassis, a package of its own, and only its dependency on Engine crosses packages
        assertEquals(List.of("Design", "Chassis"), names(markdown, "Rows"));
        assertEquals("1", markdown.item("Summary", "Relationships matching the criteria"));
        assertEquals("C1 →dependency", markdown.table("Rows").get("R2").get("Related"));
        assertEquals("C2 ←dependency", markdown.table("Rows").get("R1").get("Related"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_showsTheTransitionsBetweenStates() throws Exception {
        // Create state machine diagram
        StateMachineDiagramEditor stateMachineDiagramEditor = projectAccessor.getDiagramEditorFactory().getStateMachineDiagramEditor();
        IStateMachineDiagram stateMachineDiagram = transactionSupport.call(() ->
            stateMachineDiagramEditor.createStatemachineDiagram(car, "Car states"));
        stateMachineDiagramEditor.setDiagram(stateMachineDiagram);
        
        // Create initial pseudostate
        INodePresentation initialPseudostate = transactionSupport.call(() -> stateMachineDiagramEditor.createInitialPseudostate(null, new Point2D.Double(0, 0)));
        
        // Create states
        INodePresentation parked = transactionSupport.call(() -> stateMachineDiagramEditor.createState("Parked", null, new Point2D.Double(100, 0)));
        INodePresentation driving = transactionSupport.call(() -> stateMachineDiagramEditor.createState("Driving", null, new Point2D.Double(300, 0)));
        
        // Create transitions
        transactionSupport.call(() -> stateMachineDiagramEditor.createTransition(initialPseudostate, parked));
        transactionSupport.call(() -> stateMachineDiagramEditor.createTransition(parked, driving));
        transactionSupport.call(() -> stateMachineDiagramEditor.createTransition(driving, parked));
        
        // Create input DTO
        RelationshipMatrixDTO transitionInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(stateMachineDiagram.getId()), true, List.of("State", "Pseudostate"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(stateMachineDiagram.getId()), true, List.of("State", "Pseudostate"), List.of()),
            List.of(TRANSITION),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> transitionContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            transitionInputDTO);
        
        // Check the contents
        assertEquals(1, transitionContents.size());
        MatrixMarkdown transitionMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, transitionContents.get(0)).text());
        assertEquals("Parked →transition", related(transitionMarkdown, (INamedElement) initialPseudostate.getModel()));
        assertEquals("Driving →transition", related(transitionMarkdown, (INamedElement) parked.getModel()));
        assertEquals("Parked →transition", related(transitionMarkdown, (INamedElement) driving.getModel()));
        assertEquals("3", transitionMarkdown.item("Summary", "Relationships matching the criteria"));
        
        // Create input DTO
        RelationshipMatrixDTO stateInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(car.getId()), true, List.of("State"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> stateContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            stateInputDTO);
        
        // Check the contents
        assertEquals(1, stateContents.size());
        MatrixMarkdown stateMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, stateContents.get(0)).text());
        // A state has no owner, and belongs to Car, which the diagram it is drawn on belongs to
        assertEquals(List.of("Driving", "Parked"), names(stateMarkdown, "Rows"));
        
        // Create input DTO
        RelationshipMatrixDTO groupedByPackageInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(stateMachineDiagram.getId()), true, List.of("State", "Pseudostate"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(stateMachineDiagram.getId()), true, List.of("State", "Pseudostate"), List.of()),
            List.of(TRANSITION),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            true,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> groupedByPackageContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            groupedByPackageInputDTO);
        
        // Check the contents
        assertEquals(1, groupedByPackageContents.size());
        MatrixMarkdown groupedByPackageMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, groupedByPackageContents.get(0)).text());
        assertEquals(List.of("Design"), names(groupedByPackageMarkdown, "Rows"));
        
        // Create input DTO
        RelationshipMatrixDTO everythingInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of(), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> everythingContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            everythingInputDTO);
        
        // Check the contents
        assertEquals(1, everythingContents.size());
        MatrixMarkdown everythingMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, everythingContents.get(0)).text());
        assertFalse(names(everythingMarkdown, "Rows").contains("Parked"), "a state is taken only when elementTypes names its type");
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_showsTheFlowsBetweenActivityNodes() throws Exception {
        // Create activity diagram
        ActivityDiagramEditor activityDiagramEditor = projectAccessor.getDiagramEditorFactory().getActivityDiagramEditor();
        IActivityDiagram activityDiagram = transactionSupport.call(() ->
            activityDiagramEditor.createActivityDiagram(design, "Braking flow"));
        activityDiagramEditor.setDiagram(activityDiagram);
        
        // Create initial node
        INodePresentation initialNode = transactionSupport.call(() -> activityDiagramEditor.createInitialNode("start", new Point2D.Double(0, 0)));
        
        // Create actions
        INodePresentation pressPedal = transactionSupport.call(() -> activityDiagramEditor.createAction("Press pedal", new Point2D.Double(0, 100)));
        INodePresentation applyBrake = transactionSupport.call(() -> activityDiagramEditor.createAction("Apply brake", new Point2D.Double(0, 200)));
        
        // Create flows
        transactionSupport.call(() -> activityDiagramEditor.createFlow(initialNode, pressPedal));
        transactionSupport.call(() -> activityDiagramEditor.createFlow(pressPedal, applyBrake));
        
        // Create input DTO
        RelationshipMatrixDTO flowInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(activityDiagram.getId()), true, List.of("Action", "ControlNode"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(activityDiagram.getId()), true, List.of("Action", "ControlNode"), List.of()),
            List.of(FLOW),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> flowContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            flowInputDTO);
        
        // Check the contents
        assertEquals(1, flowContents.size());
        MatrixMarkdown flowMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, flowContents.get(0)).text());
        assertEquals("Press pedal →flow", related(flowMarkdown, (INamedElement) initialNode.getModel()));
        assertEquals("Apply brake →flow", related(flowMarkdown, (INamedElement) pressPedal.getModel()));
        assertEquals("", related(flowMarkdown, (INamedElement) applyBrake.getModel()));
        
        // Create input DTO
        RelationshipMatrixDTO actionInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(design.getId()), false, List.of("Action"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of(), List.of()),
            List.of(SATISFY),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> actionContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            actionInputDTO);
        
        // Check the contents
        assertEquals(1, actionContents.size());
        MatrixMarkdown actionMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, actionContents.get(0)).text());
        // An action has no owner, and belongs to the package Design, which the diagram it is drawn on belongs to
        assertEquals(List.of("Apply brake", "Press pedal"), names(actionMarkdown, "Rows"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_showsTheConnectorsBetweenPartsAndPorts() throws Exception {
        // Create classes
        BasicModelEditor basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        IClass hub = transactionSupport.call(() -> basicModelEditor.createClass(design, "Hub"));
        IClass rotor = transactionSupport.call(() -> basicModelEditor.createClass(design, "Rotor"));
        IClass shoe = transactionSupport.call(() -> basicModelEditor.createClass(design, "Shoe"));
        
        // Create parts
        IAttribute rotorPart = transactionSupport.call(() -> composition(basicModelEditor, hub, rotor, "rotor").getMemberEnds()[1]);
        IAttribute shoePart = transactionSupport.call(() -> composition(basicModelEditor, hub, shoe, "shoe").getMemberEnds()[1]);
        
        // Create port
        IPort out = transactionSupport.call(() -> basicModelEditor.createPort(rotor, "out"));
        
        // Create connectors
        CompositeStructureModelEditor compositeStructureModelEditor = projectAccessor.getModelEditorFactory().getCompositeStructureModelEditor();
        transactionSupport.call(() -> compositeStructureModelEditor.createConnector(rotorPart, null, shoePart, null));
        transactionSupport.call(() -> compositeStructureModelEditor.createConnector(rotorPart, out, shoePart, null));
        
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(hub.getId(), rotor.getId()), true, List.of("Attribute", "Port"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(hub.getId(), rotor.getId()), true, List.of("Attribute", "Port"), List.of()),
            List.of(CONNECTOR),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            inputDTO);
        
        // Check the contents
        assertEquals(1, contents.size());
        MatrixMarkdown markdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, contents.get(0)).text());
        // A connector has no direction, and its end on a port is the port rather than the part
        assertEquals("shoe —connector", related(markdown, rotorPart));
        assertEquals("rotor —connector; out —connector", related(markdown, shoePart));
        assertEquals("shoe —connector", related(markdown, out));
        assertEquals("2", markdown.item("Summary", "Relationships matching the criteria"));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_showsTheLinksBetweenInstanceSpecifications() throws Exception {
        // Create instance specifications
        ClassDiagramEditor classDiagramEditor = projectAccessor.getDiagramEditorFactory().getClassDiagramEditor();
        classDiagramEditor.setDiagram(brakeOverview);
        INodePresentation frontWheel = transactionSupport.call(() -> classDiagramEditor.createInstanceSpecification("frontWheel", new Point2D.Double(0, 300)));
        INodePresentation frontBrake = transactionSupport.call(() -> classDiagramEditor.createInstanceSpecification("frontBrake", new Point2D.Double(300, 300)));
        
        // Create link
        transactionSupport.run(() -> {
            ILinkPresentation link = classDiagramEditor.createInstanceSpecificationLink(frontWheel, frontBrake);
            ((ILink) link.getModel()).getMemberEnds()[1].setNavigability("Navigable");
        });
        
        // Create input DTO
        RelationshipMatrixDTO rowToColumnInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("InstanceSpecification"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("InstanceSpecification"), List.of()),
            List.of(LINK),
            MatrixDirection.ROW_TO_COLUMN,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> rowToColumnContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            rowToColumnInputDTO);
        
        // Check the contents
        assertEquals(1, rowToColumnContents.size());
        MatrixMarkdown rowToColumnMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, rowToColumnContents.get(0)).text());
        // The link goes the way its navigable end does, as an association does
        assertEquals("frontBrake →link", related(rowToColumnMarkdown, (INamedElement) frontWheel.getModel()));
        assertEquals("", related(rowToColumnMarkdown, (INamedElement) frontBrake.getModel()));
        
        // Create input DTO
        RelationshipMatrixDTO columnToRowInputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("InstanceSpecification"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("InstanceSpecification"), List.of()),
            List.of(LINK),
            MatrixDirection.COLUMN_TO_ROW,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> columnToRowContents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            columnToRowInputDTO);
        
        // Check the contents
        assertEquals(1, columnToRowContents.size());
        MatrixMarkdown columnToRowMarkdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, columnToRowContents.get(0)).text());
        assertEquals("frontWheel ←link", related(columnToRowMarkdown, (INamedElement) frontBrake.getModel()));
    }
    
    @Test
    void retrieveRelationshipMatrix_ok_showsTheERRelationshipsFromTheParentToTheChild() throws Exception {
        // Create ER model
        ERModelEditor erModelEditor = projectAccessor.getModelEditorFactory().getERModelEditor();
        IERModel erModel = transactionSupport.call(() -> erModelEditor.createERModel(projectAccessor.getProject(), "ER Model"));
        
        // Get ER schema
        IERSchema erSchema = erModel.getSchemata()[0];
        
        // Create ER entities
        IEREntity customer = transactionSupport.call(() -> erModelEditor.createEREntity(erSchema, "Customer", "CUSTOMER"));
        IEREntity order = transactionSupport.call(() -> erModelEditor.createEREntity(erSchema, "Order", "ORDER"));
        
        // Create ER relationship
        transactionSupport.call(() -> erModelEditor.createNonIdentifyingRelationship(customer, order, "places", "PLACES"));
        
        // Create input DTO
        RelationshipMatrixDTO inputDTO = new RelationshipMatrixDTO(
            new MatrixRowCriteriaDTO(List.of(), true, List.of("EREntity"), List.of()),
            new MatrixColumnCriteriaDTO(List.of(), true, List.of("EREntity"), List.of()),
            List.of(ER_RELATIONSHIP),
            MatrixDirection.BOTH,
            MatrixShowElements.ALL,
            false,
            false,
            false);
        
        // ----------------------------------------
        // Call retrieveRelationshipMatrix()
        // ----------------------------------------
        List<McpSchema.Content> contents = TestSupport.instance().invokeToolMethodReturningContents(
            retrieveRelationshipMatrix,
            tool,
            inputDTO);
        
        // Check the contents
        assertEquals(1, contents.size());
        MatrixMarkdown markdown = new MatrixMarkdown(assertInstanceOf(McpSchema.TextContent.class, contents.get(0)).text());
        assertEquals("Order →er_relationship", related(markdown, customer));
        assertEquals("Customer ←er_relationship", related(markdown, order));
        assertEquals("1", markdown.item("Summary", "Relationships matching the criteria"));
    }
}

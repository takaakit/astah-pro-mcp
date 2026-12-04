package com.astahpromcp.tool.astah.pro.presentation;

import com.astahpromcp.tool.JsonSupport;
import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.common.LineStyleKind;
import com.astahpromcp.tool.astah.pro.common.inputdto.IdDTO;
import com.astahpromcp.tool.astah.pro.common.inputdto.PointIntDTO;
import com.astahpromcp.tool.astah.pro.image.ImageCaptureSupport;
import com.astahpromcp.tool.astah.pro.presentation.inputdto.LinkPresentationWithLineStyleDTO;
import com.astahpromcp.tool.astah.pro.presentation.inputdto.LinkPresentationWithPointsDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.LinkPresentationDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.LinkPresentationGeometryDTO;
import com.astahpromcp.tool.astah.pro.presentation.outputdto.assembler.LinkPresentationGeometryDTOAssembler;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.editor.BasicModelEditor;
import com.change_vision.jude.api.inf.editor.ClassDiagramEditor;
import com.change_vision.jude.api.inf.editor.SequenceDiagramEditor;
import com.change_vision.jude.api.inf.editor.UseCaseDiagramEditor;
import com.change_vision.jude.api.inf.editor.UseCaseModelEditor;
import com.change_vision.jude.api.inf.exception.InvalidEditingException;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.model.IClassDiagram;
import com.change_vision.jude.api.inf.model.IUseCase;
import com.change_vision.jude.api.inf.model.IUseCaseDiagram;
import com.change_vision.jude.api.inf.presentation.ILinkPresentation;
import com.change_vision.jude.api.inf.presentation.INodePresentation;
import com.change_vision.jude.api.inf.presentation.PresentationPropertyConstants.Key;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class LinkPresentationToolTest {
    
    private ProjectAccessor projectAccessor;
    private TransactionSupport transactionSupport;
    private BasicModelEditor basicModelEditor;
    private ClassDiagramEditor classDiagramEditor;
    private LinkPresentationTool tool;
    private Method getInfo;
    private Method setAllPoints;
    private Method setLineStyle;
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        basicModelEditor = projectAccessor.getModelEditorFactory().getBasicModelEditor();
        classDiagramEditor = projectAccessor.getDiagramEditorFactory().getClassDiagramEditor();
        projectAccessor.open("src/test/resources/modelfile/presentation/LinkPresentationToolTest.asta");
        AstahProToolSupport astahProToolSupport = new AstahProToolSupport(projectAccessor);
        ImageCaptureSupport imageCaptureSupport = mock(ImageCaptureSupport.class);
        when(imageCaptureSupport.createThumbnailContent(anyString()))
            .thenReturn(McpSchema.ImageContent.builder("", "image/png").build());
        
        // Tool
        tool = new LinkPresentationTool(
            projectAccessor,
            transactionSupport,
            astahProToolSupport,
            imageCaptureSupport);
        
        // getInfo() method
        getInfo = TestSupport.getAccessibleMethod(
            LinkPresentationTool.class,
            "getInfo",
            IdDTO.class);
        
        // setAllPoints() method
        setAllPoints = TestSupport.getAccessibleMethod(
            LinkPresentationTool.class,
            "setAllPoints",
            LinkPresentationWithPointsDTO.class);
        
        // setLineStyle() method
        setLineStyle = TestSupport.getAccessibleMethod(
            LinkPresentationTool.class,
            "setLineStyle",
            LinkPresentationWithLineStyleDTO.class);
    }
    
    @AfterEach
    void tearDown() throws Exception {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    @Test
    void getInfo_ok() throws Exception {
        // Get link presentation
        ILinkPresentation linkPresentation = (ILinkPresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Association",
            "");
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(linkPresentation.getID());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(linkPresentation.getID(), outputDTO.presentation().id());
    }
    
    @Test
    void getInfo_ok_lineStyle() throws Exception {
        // Get link presentation
        ILinkPresentation linkPresentation = (ILinkPresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Dependency",
            "line style");
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(linkPresentation.getID());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(LineStyleKind.LINE, outputDTO.lineStyle());
        
        // Check link presentation
        assertEquals(LineStyleKind.LINE.astahValue, linkPresentation.getProperty(Key.LINE_SHAPE));
    }
    
    @Test
    void getInfo_ok_lineRightAngleStyle() throws Exception {
        // Get link presentation
        ILinkPresentation linkPresentation = (ILinkPresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Dependency",
            "line right angle style");
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(linkPresentation.getID());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(LineStyleKind.LINE_RIGHT_ANGLE, outputDTO.lineStyle());
        
        // Check link presentation
        assertEquals(LineStyleKind.LINE_RIGHT_ANGLE.astahValue, linkPresentation.getProperty(Key.LINE_SHAPE));
    }
    
    @Test
    void getInfo_ok_curveStyle() throws Exception {
        // Get link presentation
        ILinkPresentation linkPresentation = (ILinkPresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Dependency",
            "curve style");
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(linkPresentation.getID());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(LineStyleKind.CURVE, outputDTO.lineStyle());
        
        // Check link presentation
        assertEquals(LineStyleKind.CURVE.astahValue, linkPresentation.getProperty(Key.LINE_SHAPE));
    }
    
    @Test
    void getInfo_ok_curveRightAngleStyle() throws Exception {
        // Get link presentation
        ILinkPresentation linkPresentation = (ILinkPresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Dependency",
            "curve right angle style");
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(linkPresentation.getID());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(LineStyleKind.CURVE_RIGHT_ANGLE, outputDTO.lineStyle());
        
        // Check link presentation
        assertEquals(LineStyleKind.CURVE_RIGHT_ANGLE.astahValue, linkPresentation.getProperty(Key.LINE_SHAPE));
    }
    
    @Test
    void setAllPoints_ok() throws Exception {
        // Get link presentation
        ILinkPresentation linkPresentation = (ILinkPresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Association",
            "");
        
        // Get points
        Point2D[] allPoints = linkPresentation.getAllPoints();
        PointIntDTO startPoint = new PointIntDTO((int)allPoints[0].getX(), (int)allPoints[0].getY());
        PointIntDTO endPoint = new PointIntDTO((int)allPoints[allPoints.length - 1].getX(), (int)allPoints[allPoints.length - 1].getY());
        
        // Check points before setting
        assertNotEquals(5, linkPresentation.getPoints().length);
        
        // Under a right-angle line style Astah moves the points next to the ends into line with them, so the points are set on a straight line, where Astah keeps every point as given
        transactionSupport.run(() -> linkPresentation.setProperty(Key.LINE_SHAPE, LineStyleKind.LINE.astahValue));
        
        // Create input DTO
        PointIntDTO[] points = {
            startPoint,
            new PointIntDTO(10, 20),
            new PointIntDTO(30, 40),
            new PointIntDTO(50, 60),
            endPoint};
        LinkPresentationWithPointsDTO inputDTO = new LinkPresentationWithPointsDTO(linkPresentation.getID(), List.of(points));
        
        // ----------------------------------------
        // Call setAllPoints()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setAllPoints,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check that the link is drawn through the points given, in their order or its reverse
        Point2D[] stored = linkPresentation.getPoints();
        assertEquals(points.length, stored.length);
        assertTrue(
            matches(points, stored, false) || matches(points, stored, true),
            "The stored points follow neither the given order nor its reverse."
                + " given=" + List.of(points) + " stored=" + Arrays.toString(stored));
        assertDrawnPointsAre(stored, outputDTO);
    }
    
    @Test
    void setLineStyle_ok_lineToCurve() throws Exception {
        // Get link presentation
        ILinkPresentation linkPresentation = (ILinkPresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Dependency",
            "line style");
        
        // Create input DTO
        LinkPresentationWithLineStyleDTO inputDTO = new LinkPresentationWithLineStyleDTO(
            linkPresentation.getID(),
            LineStyleKind.CURVE);
        
        // Check line style before setting
        assertEquals(LineStyleKind.LINE.astahValue, linkPresentation.getProperty(Key.LINE_SHAPE));
        
        // ----------------------------------------
        // Call setLineStyle()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setLineStyle,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(LineStyleKind.CURVE, outputDTO.lineStyle());
        
        // Check link presentation
        assertEquals(LineStyleKind.CURVE.astahValue, linkPresentation.getProperty(Key.LINE_SHAPE));
    }
    
    @Test
    void setLineStyle_ok_curveToLineRightAngle() throws Exception {
        // Get link presentation
        ILinkPresentation linkPresentation = (ILinkPresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Dependency",
            "curve style");
        
        // Create input DTO
        LinkPresentationWithLineStyleDTO inputDTO = new LinkPresentationWithLineStyleDTO(
            linkPresentation.getID(),
            LineStyleKind.LINE_RIGHT_ANGLE);
        
        // Check line style before setting
        assertEquals(LineStyleKind.CURVE.astahValue, linkPresentation.getProperty(Key.LINE_SHAPE));
        
        // ----------------------------------------
        // Call setLineStyle()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setLineStyle,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(LineStyleKind.LINE_RIGHT_ANGLE, outputDTO.lineStyle());
        
        // Check link presentation
        assertEquals(LineStyleKind.LINE_RIGHT_ANGLE.astahValue, linkPresentation.getProperty(Key.LINE_SHAPE));
    }
    
    @Test
    void setLineStyle_ok_lineRightAngleToCurveRightAngle() throws Exception {
        // Get link presentation
        ILinkPresentation linkPresentation = (ILinkPresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Dependency",
            "line right angle style");
        
        // Create input DTO
        LinkPresentationWithLineStyleDTO inputDTO = new LinkPresentationWithLineStyleDTO(
            linkPresentation.getID(),
            LineStyleKind.CURVE_RIGHT_ANGLE);
        
        // Check line style before setting
        assertEquals(LineStyleKind.LINE_RIGHT_ANGLE.astahValue, linkPresentation.getProperty(Key.LINE_SHAPE));
        
        // ----------------------------------------
        // Call setLineStyle()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setLineStyle,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(LineStyleKind.CURVE_RIGHT_ANGLE, outputDTO.lineStyle());
        
        // Check link presentation
        assertEquals(LineStyleKind.CURVE_RIGHT_ANGLE.astahValue, linkPresentation.getProperty(Key.LINE_SHAPE));
    }
    
    @Test
    void setLineStyle_ok_curveRightAngleToLine() throws Exception {
        // Get link presentation
        ILinkPresentation linkPresentation = (ILinkPresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Dependency",
            "curve right angle style");
        
        // Create input DTO
        LinkPresentationWithLineStyleDTO inputDTO = new LinkPresentationWithLineStyleDTO(
            linkPresentation.getID(),
            LineStyleKind.LINE);
        
        // Check line style before setting
        assertEquals(LineStyleKind.CURVE_RIGHT_ANGLE.astahValue, linkPresentation.getProperty(Key.LINE_SHAPE));
        
        // ----------------------------------------
        // Call setLineStyle()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setLineStyle,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        assertEquals(LineStyleKind.LINE, outputDTO.lineStyle());
        
        // Check link presentation
        assertEquals(LineStyleKind.LINE.astahValue, linkPresentation.getProperty(Key.LINE_SHAPE));
    }
    
    @Test
    void setLineStyle_ng_unknown() throws Exception {
        // Get link presentation
        ILinkPresentation linkPresentation = (ILinkPresentation) TestSupport.instance().getPresentationByTypeAndLabel(
            "Dependency",
            "line style");
        
        // ----------------------------------------
        // Call setLineStyle()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                setLineStyle,
                tool,
                new LinkPresentationWithLineStyleDTO(linkPresentation.getID(), LineStyleKind.UNKNOWN),
                LinkPresentationDTO.class);
        });
        
        // Check it was rejected with the line styles that can be set
        String message = rootCauseMessageOf(exception);
        for (LineStyleKind kind : LineStyleKind.values()) {
            if (kind == LineStyleKind.UNKNOWN) {
                continue;
            }
            assertTrue(message.contains(JsonSupport.OBJ_MAPPER.convertValue(kind, String.class)), message);
        }
        
        // Check link presentation was left as it was
        assertEquals(LineStyleKind.LINE.astahValue, linkPresentation.getProperty(Key.LINE_SHAPE));
    }
    
    @Test
    void setLineStyle_ng_messageOnSequenceDiagram() throws Exception {
        // Draw a message, which keeps its line style whatever is set to it
        SequenceDiagramEditor sequenceDiagramEditor = projectAccessor.getDiagramEditorFactory().getSequenceDiagramEditor();
        ILinkPresentation message = transactionSupport.call(() -> {
            sequenceDiagramEditor.setDiagram(sequenceDiagramEditor.createSequenceDiagram(projectAccessor.getProject(), "Sequence Diagram for line style"));
            INodePresentation sender = sequenceDiagramEditor.createLifeline("sender", 0);
            INodePresentation receiver = sequenceDiagramEditor.createLifeline("receiver", 200);
            return sequenceDiagramEditor.createMessage("request", sender, receiver, 150);
        });
        
        // A message drawn through the API has no line style (null) at all, so only check it is left as it was
        String lineStyleBefore = message.getProperty(Key.LINE_SHAPE);
        
        // ----------------------------------------
        // Call setLineStyle()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                setLineStyle,
                tool,
                new LinkPresentationWithLineStyleDTO(message.getID(), LineStyleKind.CURVE),
                LinkPresentationDTO.class);
        });
        
        // Check it was rejected rather than reported as set
        String errorMessage = rootCauseMessageOf(exception);
        assertTrue(errorMessage.contains("cannot take the line style 'curve'"), errorMessage);
        
        // Check link presentation was left as it was
        assertEquals(lineStyleBefore, message.getProperty(Key.LINE_SHAPE));
    }
    
    @Test
    void getInfo_ok_sourceEndOfUsageIsWhereTheArrowStarts() throws Exception {
        // Create class diagram
        IClassDiagram classDiagram = transactionSupport.call(() ->
            classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "LinkEnds"));
        classDiagramEditor.setDiagram(classDiagram);
        
        // Draw classes
        INodePresentation clientNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Client"), new Point2D.Double(300, 200)));
        INodePresentation usedNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "UsedClass"), new Point2D.Double(600, 100)));
        
        // Draw usage
        ILinkPresentation usage = transactionSupport.call(() -> classDiagramEditor.createLinkPresentation(
            basicModelEditor.createUsage((IClass) clientNode.getModel(), (IClass) usedNode.getModel(), ""), clientNode, usedNode));
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(usage.getID());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        LinkPresentationGeometryDTO geometryDTO = LinkPresentationGeometryDTOAssembler.toDTO(usage);
        
        // Check output DTO
        assertEquals(clientNode.getID(), outputDTO.sourceNodeEnd().id());
        assertEquals(usedNode.getID(), outputDTO.targetNodeEnd().id());
        assertEquals(clientNode.getID(), geometryDTO.sourceNodeEnd().id());
        assertEquals(usedNode.getID(), geometryDTO.targetNodeEnd().id());
    }
    
    @Test
    void getInfo_ok_sourceEndOfDependencyIsWhereTheArrowStarts() throws Exception {
        // Create class diagram
        IClassDiagram classDiagram = transactionSupport.call(() ->
            classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "LinkEnds"));
        classDiagramEditor.setDiagram(classDiagram);
        
        // Draw classes
        INodePresentation clientNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Client"), new Point2D.Double(300, 200)));
        INodePresentation dependedNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "DependedClass"), new Point2D.Double(600, 300)));
        
        // Draw dependency
        // Unlike createUsage and createRealization, createDependency takes the supplier first
        ILinkPresentation dependency = transactionSupport.call(() -> classDiagramEditor.createLinkPresentation(
            basicModelEditor.createDependency((IClass) dependedNode.getModel(), (IClass) clientNode.getModel(), ""), clientNode, dependedNode));
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(dependency.getID());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        LinkPresentationGeometryDTO geometryDTO = LinkPresentationGeometryDTOAssembler.toDTO(dependency);
        
        // Check output DTO
        assertEquals(clientNode.getID(), outputDTO.sourceNodeEnd().id());
        assertEquals(dependedNode.getID(), outputDTO.targetNodeEnd().id());
        assertEquals(clientNode.getID(), geometryDTO.sourceNodeEnd().id());
        assertEquals(dependedNode.getID(), geometryDTO.targetNodeEnd().id());
    }
    
    @Test
    void getInfo_ok_sourceEndOfRealizationIsWhereTheArrowStarts() throws Exception {
        // Create class diagram
        IClassDiagram classDiagram = transactionSupport.call(() ->
            classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "LinkEnds"));
        classDiagramEditor.setDiagram(classDiagram);
        
        // Draw class
        INodePresentation clientNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Client"), new Point2D.Double(300, 200)));
        
        // Draw interface
        INodePresentation realizedNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createInterface(projectAccessor.getProject(), "RealizedInterface"), new Point2D.Double(300, 0)));
        
        // Draw realization
        ILinkPresentation realization = transactionSupport.call(() -> classDiagramEditor.createLinkPresentation(
            basicModelEditor.createRealization((IClass) clientNode.getModel(), (IClass) realizedNode.getModel(), ""), clientNode, realizedNode));
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(realization.getID());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        LinkPresentationGeometryDTO geometryDTO = LinkPresentationGeometryDTOAssembler.toDTO(realization);
        
        // Check output DTO
        assertEquals(clientNode.getID(), outputDTO.sourceNodeEnd().id());
        assertEquals(realizedNode.getID(), outputDTO.targetNodeEnd().id());
        assertEquals(clientNode.getID(), geometryDTO.sourceNodeEnd().id());
        assertEquals(realizedNode.getID(), geometryDTO.targetNodeEnd().id());
    }
    
    @Test
    void getInfo_ok_sourceEndOfGeneralizationIsWhereTheArrowStarts() throws Exception {
        // Create class diagram
        IClassDiagram classDiagram = transactionSupport.call(() ->
            classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "LinkEnds"));
        classDiagramEditor.setDiagram(classDiagram);
        
        // Draw classes
        INodePresentation clientNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Client"), new Point2D.Double(300, 200)));
        INodePresentation subNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "SubClass"), new Point2D.Double(300, 400)));
        
        // Draw generalization
        ILinkPresentation generalization = transactionSupport.call(() -> classDiagramEditor.createLinkPresentation(
            basicModelEditor.createGeneralization((IClass) subNode.getModel(), (IClass) clientNode.getModel(), ""), subNode, clientNode));
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(generalization.getID());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        LinkPresentationGeometryDTO geometryDTO = LinkPresentationGeometryDTOAssembler.toDTO(generalization);
        
        // Check output DTO
        assertEquals(subNode.getID(), outputDTO.sourceNodeEnd().id());
        assertEquals(clientNode.getID(), outputDTO.targetNodeEnd().id());
        assertEquals(subNode.getID(), geometryDTO.sourceNodeEnd().id());
        assertEquals(clientNode.getID(), geometryDTO.targetNodeEnd().id());
    }
    
    @Test
    void getInfo_ok_sourceEndOfIncludeIsWhereTheArrowStarts() throws Exception {
        UseCaseModelEditor useCaseModelEditor = projectAccessor.getModelEditorFactory().getUseCaseModelEditor();
        UseCaseDiagramEditor useCaseDiagramEditor = projectAccessor.getDiagramEditorFactory().getUseCaseDiagramEditor();
        
        // Create use case diagram
        IUseCaseDiagram useCaseDiagram = transactionSupport.call(() ->
            useCaseDiagramEditor.createUseCaseDiagram(projectAccessor.getProject(), "LinkEndsUseCases"));
        useCaseDiagramEditor.setDiagram(useCaseDiagram);
        
        // Draw use cases
        INodePresentation baseNode = transactionSupport.call(() -> useCaseDiagramEditor.createNodePresentation(
            useCaseModelEditor.createUseCase(projectAccessor.getProject(), "BaseUseCase"), new Point2D.Double(0, 100)));
        INodePresentation includedNode = transactionSupport.call(() -> useCaseDiagramEditor.createNodePresentation(
            useCaseModelEditor.createUseCase(projectAccessor.getProject(), "IncludedUseCase"), new Point2D.Double(400, 0)));
        
        // Draw include
        ILinkPresentation include = transactionSupport.call(() -> useCaseDiagramEditor.createLinkPresentation(
            useCaseModelEditor.createInclude((IUseCase) baseNode.getModel(), (IUseCase) includedNode.getModel(), ""), baseNode, includedNode));
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(include.getID());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        LinkPresentationGeometryDTO geometryDTO = LinkPresentationGeometryDTOAssembler.toDTO(include);
        
        // Check output DTO
        assertEquals(baseNode.getID(), outputDTO.sourceNodeEnd().id());
        assertEquals(includedNode.getID(), outputDTO.targetNodeEnd().id());
        assertEquals(baseNode.getID(), geometryDTO.sourceNodeEnd().id());
        assertEquals(includedNode.getID(), geometryDTO.targetNodeEnd().id());
    }
    
    @Test
    void getInfo_ok_sourceEndOfExtendIsWhereTheArrowStarts() throws Exception {
        UseCaseModelEditor useCaseModelEditor = projectAccessor.getModelEditorFactory().getUseCaseModelEditor();
        UseCaseDiagramEditor useCaseDiagramEditor = projectAccessor.getDiagramEditorFactory().getUseCaseDiagramEditor();
        
        // Create use case diagram
        IUseCaseDiagram useCaseDiagram = transactionSupport.call(() ->
            useCaseDiagramEditor.createUseCaseDiagram(projectAccessor.getProject(), "LinkEndsUseCases"));
        useCaseDiagramEditor.setDiagram(useCaseDiagram);
        
        // Draw use cases
        INodePresentation baseNode = transactionSupport.call(() -> useCaseDiagramEditor.createNodePresentation(
            useCaseModelEditor.createUseCase(projectAccessor.getProject(), "BaseUseCase"), new Point2D.Double(0, 100)));
        INodePresentation extendingNode = transactionSupport.call(() -> useCaseDiagramEditor.createNodePresentation(
            useCaseModelEditor.createUseCase(projectAccessor.getProject(), "ExtendingUseCase"), new Point2D.Double(400, 200)));
        
        // Draw extend
        ILinkPresentation extend = transactionSupport.call(() -> useCaseDiagramEditor.createLinkPresentation(
            useCaseModelEditor.createExtend((IUseCase) extendingNode.getModel(), (IUseCase) baseNode.getModel(), ""), extendingNode, baseNode));
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(extend.getID());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        LinkPresentationGeometryDTO geometryDTO = LinkPresentationGeometryDTOAssembler.toDTO(extend);
        
        // Check output DTO
        assertEquals(extendingNode.getID(), outputDTO.sourceNodeEnd().id());
        assertEquals(baseNode.getID(), outputDTO.targetNodeEnd().id());
        assertEquals(extendingNode.getID(), geometryDTO.sourceNodeEnd().id());
        assertEquals(baseNode.getID(), geometryDTO.targetNodeEnd().id());
    }
    
    private static PointIntDTO centreOf(INodePresentation nodePresentation) {
        Rectangle2D rectangle = nodePresentation.getRectangle();
        return new PointIntDTO(
            (int) (rectangle.getX() + rectangle.getWidth() / 2),
            (int) (rectangle.getY() + rectangle.getHeight() / 2));
    }
    
    // The returned link presentation must show the points the link was left with, not the ones it had before the call
    private static void assertDrawnPointsAre(Point2D[] stored, LinkPresentationDTO outputDTO) {
        assertEquals(stored.length, outputDTO.drawnPoints().size(), "drawnPoints=" + outputDTO.drawnPoints());
        for (int i = 0; i < stored.length; i++) {
            assertEquals(stored[i].getX(), outputDTO.drawnPoints().get(i).x(), 0.0, "x of point " + i);
            assertEquals(stored[i].getY(), outputDTO.drawnPoints().get(i).y(), 0.0, "y of point " + i);
        }
    }
    
    private static boolean matches(PointIntDTO[] given, Point2D[] stored, boolean reversed) {
        for (int i = 0; i < given.length; i++) {
            Point2D point = stored[reversed ? stored.length - 1 - i : i];
            if (Math.abs(point.getX() - given[i].x()) > 0.5 || Math.abs(point.getY() - given[i].y()) > 0.5) {
                return false;
            }
        }
        return true;
    }
    
    private static String rootCauseMessageOf(Throwable throwable) {
        Throwable cause = throwable;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        StringBuilder messages = new StringBuilder();
        for (Throwable each = throwable; each != null && each != each.getCause(); each = each.getCause()) {
            messages.append(each.getMessage()).append(' ');
        }
        return messages.toString();
    }
    
    @Test
    void setAllPoints_ok_generalizationInSourceToTargetOrder() throws Exception {
        // Create class diagram
        IClassDiagram classDiagram = transactionSupport.call(() ->
            classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "PointOrder"));
        classDiagramEditor.setDiagram(classDiagram);
        
        // Draw classes
        INodePresentation superNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Super"), new Point2D.Double(400, 60)));
        INodePresentation subNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Sub"), new Point2D.Double(400, 300)));
        
        // Draw generalization
        ILinkPresentation generalization = transactionSupport.call(() -> classDiagramEditor.createLinkPresentation(
            basicModelEditor.createGeneralization((IClass) subNode.getModel(), (IClass) superNode.getModel(), ""), subNode, superNode));
        
        // Create input DTO
        // The order reported for a generalization: the sub class end first. Astah rejects this order, so the tool has to retry it reversed.
        PointIntDTO[] points = {
            centreOf(subNode),
            new PointIntDTO(250, 200),
            centreOf(superNode)};
        LinkPresentationWithPointsDTO inputDTO = new LinkPresentationWithPointsDTO(generalization.getID(), List.of(points));
        
        // ----------------------------------------
        // Call setAllPoints()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setAllPoints,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check that the link is drawn through the points given, in their order or its reverse
        Point2D[] stored = generalization.getPoints();
        assertEquals(points.length, stored.length);
        assertTrue(
            matches(points, stored, false) || matches(points, stored, true),
            "The stored points follow neither the given order nor its reverse."
                + " given=" + List.of(points) + " stored=" + Arrays.toString(stored));
        assertDrawnPointsAre(stored, outputDTO);
    }
    
    @Test
    void setAllPoints_ok_generalizationInReverseOrder() throws Exception {
        // Create class diagram
        IClassDiagram classDiagram = transactionSupport.call(() ->
            classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "PointOrder"));
        classDiagramEditor.setDiagram(classDiagram);
        
        // Draw classes
        INodePresentation superNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Super"), new Point2D.Double(400, 60)));
        INodePresentation subNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Sub"), new Point2D.Double(400, 300)));
        
        // Draw generalization
        ILinkPresentation generalization = transactionSupport.call(() -> classDiagramEditor.createLinkPresentation(
            basicModelEditor.createGeneralization((IClass) subNode.getModel(), (IClass) superNode.getModel(), ""), subNode, superNode));
        
        // Create input DTO
        // The order Astah itself holds for a generalization: the super class end first.
        PointIntDTO[] points = {
            centreOf(superNode),
            new PointIntDTO(250, 200),
            centreOf(subNode)};
        LinkPresentationWithPointsDTO inputDTO = new LinkPresentationWithPointsDTO(generalization.getID(), List.of(points));
        
        // ----------------------------------------
        // Call setAllPoints()
        // ----------------------------------------
        LinkPresentationDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setAllPoints,
            tool,
            inputDTO,
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check that the link is drawn through the points given, in their order or its reverse
        Point2D[] stored = generalization.getPoints();
        assertEquals(points.length, stored.length);
        assertTrue(
            matches(points, stored, false) || matches(points, stored, true),
            "The stored points follow neither the given order nor its reverse."
                + " given=" + List.of(points) + " stored=" + Arrays.toString(stored));
        assertDrawnPointsAre(stored, outputDTO);
    }
    
    @Test
    void setAllPoints_ok_associationInBothOrders() throws Exception {
        // Create class diagram
        IClassDiagram classDiagram = transactionSupport.call(() ->
            classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "PointOrder"));
        classDiagramEditor.setDiagram(classDiagram);
        
        // Draw classes
        INodePresentation superNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Super"), new Point2D.Double(400, 60)));
        INodePresentation subNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Sub"), new Point2D.Double(400, 300)));
        
        // Draw association
        ILinkPresentation association = transactionSupport.call(() -> classDiagramEditor.createLinkPresentation(
            basicModelEditor.createAssociation((IClass) subNode.getModel(), (IClass) superNode.getModel(), "", "", ""), subNode, superNode));
        
        // Create input DTOs
        PointIntDTO[] subToSuperPoints = {
            centreOf(subNode),
            new PointIntDTO(600, 200),
            centreOf(superNode)};
        PointIntDTO[] superToSubPoints = {
            centreOf(superNode),
            new PointIntDTO(650, 200),
            centreOf(subNode)};
        
        // ----------------------------------------
        // Call setAllPoints() from the sub class end
        // ----------------------------------------
        LinkPresentationDTO subToSuperOutputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setAllPoints,
            tool,
            new LinkPresentationWithPointsDTO(association.getID(), List.of(subToSuperPoints)),
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(subToSuperOutputDTO);
        
        // Check that the link is drawn through the points given, in their order or its reverse
        Point2D[] subToSuperStored = association.getPoints();
        assertEquals(subToSuperPoints.length, subToSuperStored.length);
        assertTrue(
            matches(subToSuperPoints, subToSuperStored, false) || matches(subToSuperPoints, subToSuperStored, true),
            "The stored points follow neither the given order nor its reverse."
                + " given=" + List.of(subToSuperPoints) + " stored=" + Arrays.toString(subToSuperStored));
        assertDrawnPointsAre(subToSuperStored, subToSuperOutputDTO);
        
        // ----------------------------------------
        // Call setAllPoints() from the super class end
        // ----------------------------------------
        LinkPresentationDTO superToSubOutputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setAllPoints,
            tool,
            new LinkPresentationWithPointsDTO(association.getID(), List.of(superToSubPoints)),
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(superToSubOutputDTO);
        
        // Check that the link is drawn through the points given, in their order or its reverse
        Point2D[] superToSubStored = association.getPoints();
        assertEquals(superToSubPoints.length, superToSubStored.length);
        assertTrue(
            matches(superToSubPoints, superToSubStored, false) || matches(superToSubPoints, superToSubStored, true),
            "The stored points follow neither the given order nor its reverse."
                + " given=" + List.of(superToSubPoints) + " stored=" + Arrays.toString(superToSubStored));
        assertDrawnPointsAre(superToSubStored, superToSubOutputDTO);
    }
    
    @Test
    void setAllPoints_ok_endsWithOverlappingRectangles() throws Exception {
        // Create class diagram
        IClassDiagram classDiagram = transactionSupport.call(() ->
            classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "PointOrder"));
        classDiagramEditor.setDiagram(classDiagram);
        
        // Draw classes
        // Placed so that the two rectangles overlap, which leaves the order undecidable from geometry alone.
        INodePresentation superNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Super"), new Point2D.Double(100, 100)));
        INodePresentation subNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Sub"), new Point2D.Double(130, 110)));
        
        // Draw generalization
        ILinkPresentation generalization = transactionSupport.call(() -> classDiagramEditor.createLinkPresentation(
            basicModelEditor.createGeneralization((IClass) subNode.getModel(), (IClass) superNode.getModel(), ""), subNode, superNode));
        
        // Create input DTOs
        PointIntDTO[] subToSuperPoints = {
            centreOf(subNode),
            new PointIntDTO(60, 250),
            centreOf(superNode)};
        PointIntDTO[] superToSubPoints = {
            centreOf(superNode),
            new PointIntDTO(80, 260),
            centreOf(subNode)};
        
        // ----------------------------------------
        // Call setAllPoints() from the sub class end
        // ----------------------------------------
        LinkPresentationDTO subToSuperOutputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setAllPoints,
            tool,
            new LinkPresentationWithPointsDTO(generalization.getID(), List.of(subToSuperPoints)),
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(subToSuperOutputDTO);
        
        // Check that the link is drawn through the points given, in their order or its reverse
        Point2D[] subToSuperStored = generalization.getPoints();
        assertEquals(subToSuperPoints.length, subToSuperStored.length);
        assertTrue(
            matches(subToSuperPoints, subToSuperStored, false) || matches(subToSuperPoints, subToSuperStored, true),
            "The stored points follow neither the given order nor its reverse."
                + " given=" + List.of(subToSuperPoints) + " stored=" + Arrays.toString(subToSuperStored));
        assertDrawnPointsAre(subToSuperStored, subToSuperOutputDTO);
        
        // ----------------------------------------
        // Call setAllPoints() from the super class end
        // ----------------------------------------
        LinkPresentationDTO superToSubOutputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setAllPoints,
            tool,
            new LinkPresentationWithPointsDTO(generalization.getID(), List.of(superToSubPoints)),
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(superToSubOutputDTO);
        
        // Check that the link is drawn through the points given, in their order or its reverse
        Point2D[] superToSubStored = generalization.getPoints();
        assertEquals(superToSubPoints.length, superToSubStored.length);
        assertTrue(
            matches(superToSubPoints, superToSubStored, false) || matches(superToSubPoints, superToSubStored, true),
            "The stored points follow neither the given order nor its reverse."
                + " given=" + List.of(superToSubPoints) + " stored=" + Arrays.toString(superToSubStored));
        assertDrawnPointsAre(superToSubStored, superToSubOutputDTO);
    }
    
    @Test
    void setAllPoints_ok_selfLink() throws Exception {
        // Create class diagram
        IClassDiagram classDiagram = transactionSupport.call(() ->
            classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "SelfLink"));
        classDiagramEditor.setDiagram(classDiagram);
        
        // Draw class
        INodePresentation selfNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Self"), new Point2D.Double(500, 300)));
        
        // Draw association
        // Both ends of the link are one and the same node presentation.
        ILinkPresentation selfLink = transactionSupport.call(() -> classDiagramEditor.createLinkPresentation(
            basicModelEditor.createAssociation((IClass) selfNode.getModel(), (IClass) selfNode.getModel(), "", "", ""), selfNode, selfNode));
        assertEquals(selfLink.getSourceEnd().getID(), selfLink.getTargetEnd().getID());
        
        // Create input DTOs
        // Both ends have to sit inside the one rectangle, so they are taken from it.
        Rectangle2D rectangle = selfNode.getRectangle();
        int insideY = (int) (rectangle.getY() + rectangle.getHeight() / 2);
        PointIntDTO left = new PointIntDTO((int) (rectangle.getX() + rectangle.getWidth() * 0.3), insideY);
        PointIntDTO right = new PointIntDTO((int) (rectangle.getX() + rectangle.getWidth() * 0.7), insideY);
        int aboveY = (int) rectangle.getY() - 30;
        PointIntDTO[] leftToRightPoints = {
            left,
            new PointIntDTO(left.x(), aboveY),
            new PointIntDTO(right.x(), aboveY),
            right};
        PointIntDTO[] rightToLeftPoints = {
            right,
            new PointIntDTO(right.x(), aboveY - 5),
            new PointIntDTO(left.x(), aboveY - 5),
            left};
        
        // ----------------------------------------
        // Call setAllPoints() from the left end
        // ----------------------------------------
        LinkPresentationDTO leftToRightOutputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setAllPoints,
            tool,
            new LinkPresentationWithPointsDTO(selfLink.getID(), List.of(leftToRightPoints)),
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(leftToRightOutputDTO);
        
        // Check that both ends are inside the rectangle, and the loop at the height given
        // Astah works the ends of a self loop out for itself and moves them along the rectangle, so the stored ends are checked against the rectangle, and only the points between them against the exact points given.
        // When Astah slides an end along the rectangle, the point next to it slides with it, so only the height of the loop is kept as given.
        Point2D[] leftToRightStored = selfLink.getPoints();
        assertEquals(leftToRightPoints.length, leftToRightStored.length);
        assertTrue(rectangle.contains(leftToRightStored[0]), "The first point is outside the rectangle: " + leftToRightStored[0]);
        assertTrue(rectangle.contains(leftToRightStored[leftToRightStored.length - 1]), "The last point is outside the rectangle: " + leftToRightStored[leftToRightStored.length - 1]);
        for (int i = 1; i < leftToRightStored.length - 1; i++) {
            assertEquals(leftToRightPoints[i].y(), leftToRightStored[i].getY(), 0.5,
                "The loop is not at the height given. given=" + List.of(leftToRightPoints) + " stored=" + Arrays.toString(leftToRightStored));
        }
        assertDrawnPointsAre(leftToRightStored, leftToRightOutputDTO);
        
        // ----------------------------------------
        // Call setAllPoints() from the right end
        // ----------------------------------------
        LinkPresentationDTO rightToLeftOutputDTO = TestSupport.instance().invokeToolMethodReturningDtoAndContents(
            setAllPoints,
            tool,
            new LinkPresentationWithPointsDTO(selfLink.getID(), List.of(rightToLeftPoints)),
            LinkPresentationDTO.class);
        
        // Check output DTO
        assertNotNull(rightToLeftOutputDTO);
        
        // Check that both ends are inside the rectangle, and the loop at the height given
        // The calls give their loops different heights, so a point left from an earlier call is noticed here.
        Point2D[] rightToLeftStored = selfLink.getPoints();
        assertEquals(rightToLeftPoints.length, rightToLeftStored.length);
        assertTrue(rectangle.contains(rightToLeftStored[0]), "The first point is outside the rectangle: " + rightToLeftStored[0]);
        assertTrue(rectangle.contains(rightToLeftStored[rightToLeftStored.length - 1]), "The last point is outside the rectangle: " + rightToLeftStored[rightToLeftStored.length - 1]);
        for (int i = 1; i < rightToLeftStored.length - 1; i++) {
            assertEquals(rightToLeftPoints[i].y(), rightToLeftStored[i].getY(), 0.5,
                "The loop is not at the height given. given=" + List.of(rightToLeftPoints) + " stored=" + Arrays.toString(rightToLeftStored));
        }
        assertDrawnPointsAre(rightToLeftStored, rightToLeftOutputDTO);
    }
    
    @Test
    void setAllPoints_ng_pointsOutsideBothRectangles() throws Exception {
        // Create class diagram
        IClassDiagram classDiagram = transactionSupport.call(() ->
            classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "PointOrder"));
        classDiagramEditor.setDiagram(classDiagram);
        
        // Draw classes
        INodePresentation superNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Super"), new Point2D.Double(400, 60)));
        INodePresentation subNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Sub"), new Point2D.Double(400, 300)));
        
        // Draw generalization
        ILinkPresentation generalization = transactionSupport.call(() -> classDiagramEditor.createLinkPresentation(
            basicModelEditor.createGeneralization((IClass) subNode.getModel(), (IClass) superNode.getModel(), ""), subNode, superNode));
        
        // ----------------------------------------
        // Call setAllPoints()
        // ----------------------------------------
        // Neither order can place these inside the end rectangles, so both attempts fail. The message must not name an order, because both of them were tried.
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                setAllPoints,
                tool,
                new LinkPresentationWithPointsDTO(
                    generalization.getID(),
                    List.of(new PointIntDTO(9000, 9000), new PointIntDTO(9500, 9500))),
                LinkPresentationDTO.class);
        });
        
        // Check exception
        String message = rootCauseMessageOf(exception);
        assertTrue(message.contains("must be inside the rectangles"), message);
        assertFalse(message.contains("must be ordered from the source end"), message);
    }
    
    @Test
    void setAllPoints_ng_messageOnSequenceDiagram() throws Exception {
        // Draw a message, whose points Astah does not let be set
        SequenceDiagramEditor sequenceDiagramEditor = projectAccessor.getDiagramEditorFactory().getSequenceDiagramEditor();
        ILinkPresentation message = transactionSupport.call(() -> {
            sequenceDiagramEditor.setDiagram(sequenceDiagramEditor.createSequenceDiagram(projectAccessor.getProject(), "Sequence Diagram for points"));
            INodePresentation sender = sequenceDiagramEditor.createLifeline("sender", 0);
            INodePresentation receiver = sequenceDiagramEditor.createLifeline("receiver", 200);
            return sequenceDiagramEditor.createMessage("request", sender, receiver, 150);
        });
        Point2D[] pointsBefore = copyOf(message.getPoints());
        
        // Get points
        Point2D[] points = message.getAllPoints();
        PointIntDTO startPoint = new PointIntDTO((int)points[0].getX(), (int)points[0].getY() + 20);
        PointIntDTO endPoint = new PointIntDTO((int)points[points.length - 1].getX(), (int)points[points.length - 1].getY() + 20);
        
        // ----------------------------------------
        // Call setAllPoints()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                setAllPoints,
                tool,
                new LinkPresentationWithPointsDTO(message.getID(), List.of(startPoint, endPoint)),
                LinkPresentationDTO.class);
        });
        
        // Check it was rejected with the reason Astah gave, without advice on where the points go
        String errorMessage = rootCauseMessageOf(exception);
        assertTrue(errorMessage.contains(InvalidEditingException.UNSUPPORTED_ELEMENT_ERROR_MESSAGE), errorMessage);
        assertFalse(errorMessage.contains("must be inside the rectangles"), errorMessage);
        
        // Check link presentation was left as it was
        Point2D[] pointsAfter = message.getPoints();
        assertEquals(pointsBefore.length, pointsAfter.length);
        for (int i = 0; i < pointsBefore.length; i++) {
            assertEquals(pointsBefore[i].getX(), pointsAfter[i].getX(), 0.0001);
            assertEquals(pointsBefore[i].getY(), pointsAfter[i].getY(), 0.0001);
        }
    }
    
    @Test
    void setAllPoints_ng_onePoint() throws Exception {
        // Create class diagram
        IClassDiagram classDiagram = transactionSupport.call(() ->
            classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "PointOrder"));
        classDiagramEditor.setDiagram(classDiagram);
        
        // Draw classes
        INodePresentation superNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Super"), new Point2D.Double(400, 60)));
        INodePresentation subNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Sub"), new Point2D.Double(400, 300)));
        
        // Draw generalization
        ILinkPresentation generalization = transactionSupport.call(() -> classDiagramEditor.createLinkPresentation(
            basicModelEditor.createGeneralization((IClass) subNode.getModel(), (IClass) superNode.getModel(), ""), subNode, superNode));
        Point2D[] pointsBefore = copyOf(generalization.getPoints());
        
        // ----------------------------------------
        // Call setAllPoints()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDtoAndContents(
                setAllPoints,
                tool,
                new LinkPresentationWithPointsDTO(
                    generalization.getID(),
                    List.of(centreOf(superNode))),
                LinkPresentationDTO.class);
        });
        
        // Check that the points are rejected before Astah is asked
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("must be at least two"), exception.getCause().getMessage());
        
        // Check link presentation was left as it was
        Point2D[] pointsAfter = generalization.getPoints();
        assertEquals(pointsBefore.length, pointsAfter.length);
        for (int i = 0; i < pointsBefore.length; i++) {
            assertEquals(pointsBefore[i].getX(), pointsAfter[i].getX(), 0.0001);
            assertEquals(pointsBefore[i].getY(), pointsAfter[i].getY(), 0.0001);
        }
    }
    
    @Test
    void setAllPoints_ok_rejectedAttemptLeavesThePointsUntouched() throws Exception {
        // Create class diagram
        IClassDiagram classDiagram = transactionSupport.call(() ->
            classDiagramEditor.createClassDiagram(projectAccessor.getProject(), "PointOrder"));
        classDiagramEditor.setDiagram(classDiagram);
        
        // Draw classes
        INodePresentation superNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Super"), new Point2D.Double(400, 60)));
        INodePresentation subNode = transactionSupport.call(() -> classDiagramEditor.createNodePresentation(
            basicModelEditor.createClass(projectAccessor.getProject(), "Sub"), new Point2D.Double(400, 300)));
        
        // Draw generalization
        ILinkPresentation generalization = transactionSupport.call(() -> classDiagramEditor.createLinkPresentation(
            basicModelEditor.createGeneralization((IClass) subNode.getModel(), (IClass) superNode.getModel(), ""), subNode, superNode));
        
        // The retry of the reversed order rests on this: within one transaction, a rejected setAllPoints must leave the presentation as it was, so that the second attempt starts from the original state.
        transactionSupport.run(() -> {
            Point2D[] before = copyOf(generalization.getPoints());
            
            assertThrows(Exception.class, () -> generalization.setAllPoints(
                new Point2D.Double[] { new Point2D.Double(9000, 9000), new Point2D.Double(9500, 9500) }));
            
            Point2D[] after = copyOf(generalization.getPoints());
            
            assertEquals(before.length, after.length);
            for (int i = 0; i < before.length; i++) {
                assertEquals(before[i].getX(), after[i].getX(), 0.0001);
                assertEquals(before[i].getY(), after[i].getY(), 0.0001);
            }
        });
    }
    
    private static Point2D[] copyOf(Point2D[] points) {
        Point2D[] copy = new Point2D[points.length];
        for (int i = 0; i < points.length; i++) {
            copy[i] = new Point2D.Double(points[i].getX(), points[i].getY());
        }
        return copy;
    }
}

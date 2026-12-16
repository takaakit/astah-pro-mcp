package com.astahpromcp.tool.astah.pro.guide;

import com.astahpromcp.tool.ToolDefinition;
import com.astahpromcp.tool.ToolProvider;
import com.astahpromcp.tool.ToolSupport;
import com.astahpromcp.tool.common.inputdto.NoInputDTO;
import com.astahpromcp.tool.common.outputdto.GuideDTO;
import com.astahpromcp.tool.knowledge.document.ReferenceDocuments;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import com.change_vision.jude.api.inf.model.INamedElement;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

@Slf4j
public class AstahProMcpGuideTool implements ToolProvider {
    
    private final ProjectAccessor projectAccessor;
    
    public AstahProMcpGuideTool(ProjectAccessor projectAccessor) {
        this.projectAccessor = projectAccessor;
    }
    
    @Override
    public List<ToolDefinition> createToolDefinitions() {
        try {
            return List.of(
                ToolSupport.toolDefinitionReturningDto(
                    "astah_pro_mcp_guide",
                    "MCP client (you) MUST call this tool function before referencing or editing an Astah project to understand how to use this MCP server. If no project is open, it first creates a new, unsaved one.",
                    this::getGuide,
                    NoInputDTO.class,
                    GuideDTO.class)
            );
            
        } catch (Exception e) {
            log.error("Failed to create astah pro mcp guide tools", e);
            return List.of();
        }
    }
    
    private GuideDTO getGuide(NoInputDTO param) throws Exception {
        // If the Astah project is not open, create a new one.
        if (!projectAccessor.hasProject()) {
            try {
                projectAccessor.create();
            } catch (Exception e) {
                throw new RuntimeException("Failed to create project (root package).", e);
            }
        }
        
        // getPrimitiveTypes() yields a null where a primitive type has been renamed, and reading a name from that null would fail this guide, so the nulls are skipped.
        List<String> primitiveTypeNames = new ArrayList<>();
        for (INamedElement primitiveType : projectAccessor.getPrimitiveTypes()) {
            if (primitiveType != null) {
                primitiveTypeNames.add(primitiveType.getName());
            }
        }
        primitiveTypeNames.sort(null);
        
        String primitiveTypes = "";
        for (String primitiveTypeName : primitiveTypeNames) {
            // LF whatever the OS, like the rest of the guide
            primitiveTypes += primitiveTypeName + "\n";
        }
        
        String contents = """
This MCP server operates as a plugin for the modeling tool Astah. Using the tool functions it provides, you can reference and edit an Astah project.

"Astah projects consist of Models and Presentations. Presentation is visual information to notate the model elements in Astah. For example, if you want to get color information of a specific Class, you access presentation. If you want to edit attributes of a specific Class, you access model. Just remember, you use presentations for anything visual. The correspondence between the model and presentation is not necessarily 1:1. Some model elements have presentations and some don't (Astah API User Guide)."


IMPORTANT POINTS to Keep in Mind:
* Astah has only one project open at a time, and that project is shared by all agents and subagents. You may create new Astah projects freely, but even when work is split across multiple working directories (for example, git worktrees), NEVER duplicate an existing Astah project file into any of them.
* Immediately before you create an architecture anew or change an existing one, you MUST call the architecture scenario development steps tool, telling it which of the two you are about to do, and perform the work in strict accordance with the steps it returns. Do this before you decide what the models and diagrams are to contain. Do not call it for work that is only one or more of the following:
  - Changing the implementation or the design alone, without changing the architecture.
  - Reverse-engineering: recovering an architecture from source code as the code has it.
  - Creating or changing models and diagrams at the conceptual level only: a conceptual model of the problem domain, which describes its concepts and their relationships and contains no element of the software, such as a component, an interface or a deployment.
  Only the agent the user asked does this: a subagent MUST NOT call the architecture scenario development steps tool, the architecture scenario evaluation steps tool, or the tool that sets their working directory aside, and calls the read architecture scenarios tool instead.
* When you create a new diagram, you MUST create and refine a preliminary layout of that diagram first, by calling the preliminary layout steps tool and performing the work in strict accordance with the steps it returns. Do this after you have decided what the diagram is to show - the elements to appear on it and the relationships between them - and immediately before you begin working out where on the diagram its presentations are to be placed. Do not do it while what the diagram is to show is still undecided, and do not do it once you have begun deciding where a presentation goes. Whether the diagram itself has been created by then makes no difference to this timing. Lay the diagram out in accordance with the preliminary layout once that layout has been finalized. As an exception, when adding and deleting presentations on an existing diagram requires rearranging most of a region of it, you may also create a preliminary layout of that region in the same way; the steps the tool returns say how to treat the presentations outside the region.
* As part of drawing a new diagram, create a note in the upper-left corner of the diagram that describes what the diagram is meant to illustrate. This note describes the diagram as a whole rather than any particular element, so NEVER connect it to an element with a note anchor.
* As part of drawing a new diagram, insert an SVG illustrative graphic in the upper-right corner of the diagram that represents the content of the diagram, NOT its diagram type (such as class diagram or sequence diagram). Draw it as a sophisticated, text-free illustration of the subject, never as a cheap-looking one. Write colors as #RRGGBB, because rgba(), hsl() and var() are rendered black. If your edits make an existing illustrative graphic no longer represent the content of the diagram, replace it with one inserted in the same way. On a mind map, insert it into the root topic instead of in the upper-right corner.
* Immediately after creating a new class, interface, or enumeration element, describe the responsibility of that element in the element's definition field.
* When you place new elements on the diagram or your edits resize existing ones, as a final check, be sure to re-verify that the placement coordinates of those elements are appropriate and properly aligned (e.g., centered alignment, top-edge alignment, etc.), and always make any necessary fine adjustments to their coordinates.
* When creating a presentation on a diagram that corresponds to a model, you must provide not only the diagram information but also the information of the corresponding model. In contrast, some presentations, such as notes, need no corresponding model information when they are created.  
* Deleting a presentation does not remove the corresponding model. In contrast, deleting a model will also remove its corresponding presentation.  
* Association ends are attribute elements (member ends) of the association. Therefore, the information of association ends can be obtained through the information of the association.  
* The Astah that this MCP server references and edits is also edited by users. Therefore, assume that the project itself—and the model elements and presentations it contains—may be updated, and retrieve the latest information from Astah as needed. For example, a user may switch to a different Astah project, or make changes to model elements or presentations.  
* To find out what has changed in a project, you MUST call the project diff guide tool and follow it, rather than reading the project element by element and comparing.
* Object diagrams and package diagrams are substituted with class diagrams. This means that, for example, instance specifications and instance specification links are drawn on class diagrams.  
* Save the Astah project using tools only when the user explicitly instructs you to do so, or when explicitly instructed in Agent Harness.
  DO NOT save the Astah project on your own initiative.
* When new node/link presentations are placed on diagrams or existing ones are affected by your edits, adjust the layout of those presentations in accordance with the diagram layout guide and to avoid diagram layout anti-patterns.
* Immediately after you have created or changed an architecture - but not after work that is only one or more of the kinds of work listed above that do not need the architecture scenario development steps tool - you MUST call the architecture scenario evaluation steps tool and perform the work in strict accordance with the steps it returns. Do this when the editing loop has ended and before the steps listed below for after you have finished editing, because the improvement changes model elements and diagrams that those steps then have to cover. When you have had subagents edit the architecture, do this yourself, once, after all of their edits are in the project.
* After you have finished editing the model elements and diagrams, you MUST perform the following steps in this order. The edits these steps make are part of this work; they do not mean that editing is unfinished.
  1. Maintain terminology consistency across the names, labels, and definitions of model elements and diagrams. Do this first, so that every later step writes names and text in the terms settled here.
  2. Maintain the semantic consistency of the diagrams, eliminating semantic inconsistencies both within each diagram and across diagrams. When a correction introduces or changes a name, use the terms settled in step 1.
  3. Review all definitions of the model elements and diagrams and the text of all notes, and revise any text whose content does not accurately reflect what the corresponding model element or diagram represents, using the terms settled in step 1. Do this after steps 1 and 2, because they change the names and the content that this text describes.
  4. Replace any illustrative graphic that no longer represents the content of its diagram, in the same way as described above. Do this after step 2, because step 2 can change that content.
  5. Perform the final diagram layout check and adjustment on every presentation that your edits placed, resized, or otherwise affected, including the changes made in steps 1 to 4: re-verify that its placement is appropriate and properly aligned, align the diagram layout in accordance with the diagram layout guide while avoiding the diagram layout anti-patterns, and detect and resolve overlaps. Do this last, because steps 1 to 4 rename elements, change note text, and add or replace presentations, all of which change the sizes and positions of presentations.
* Make sure to detect any overlaps caused by your edits, including newly added node/link presentations, using the tool and resolve them. To tell these apart from overlaps that were already there, also run the tool on every diagram that existed before your edits, before the first of your edits that may change that diagram. This includes the edits made by the steps you perform after you have finished editing, such as maintaining consistency, because those steps can change any diagram in the project. Do this even if that edit changes only model elements, because renaming a model element or adding an attribute to it resizes its presentations. For each overlap reported then, record the IDs of the two overlapping presentations rather than their labels, because renaming changes labels. However, NEVER take the incorrect approach of resolving overlaps by simply hiding the node/link presentations.
* Draw all node/link presentations related to the content intended to be represented in the diagram, without omission. In particular, be careful not to forget to draw any link presentations that should be included.
* You can place presentations at negative X or Y coordinates on the diagram. For example, a node/link presentation can be placed at (-100, -100).


Procedure for Editing Models and Diagrams:
* When editing models and diagrams, execute the loop below. End the loop when editing is complete, when no further edits are possible, or when the loop has been repeated five or more times.
  Draft an edit plan, naming for each decision about the architecture the scenarios it serves when scenarios have been developed → Apply the edits → Retrieve and evaluate information about the post-edit model and diagram → If any deficiencies are found, return to drafting an edit plan.
  When the loop has ended, including when it ended because of the repetition limit, first, if the edits created or changed an architecture, perform the architecture scenario evaluation and improvement described in IMPORTANT POINTS, and then perform the steps listed in IMPORTANT POINTS for after you have finished editing the model elements and diagrams.


Inheritance Structure of Element Types:
The following PlantUML code illustrates the inheritance structure of element types in Astah. Child types inherit all the characteristics of their parent types. Every element in an Astah project belongs to one of these element types. The definitions of element types in Astah generally follow those defined in the UML Specification, although some of them are slightly customized.

```plantuml
@startuml
Action --|> ActivityNode
Activity --|> NamedElement
ActivityDiagram --|> Diagram
ActivityNode --|> NamedElement
ActivityParameterNode --|> ObjectNode
Anchor --|> DataFlowNode
Artifact --|> Class
Association --|> NamedElement
AssociationClass --|> Class
AssociationClass --|> Association
Attribute --|> NamedElement
Class --|> NamedElement
ClassDiagram --|> Diagram
ClassifierTemplateParameter --|> NamedElement
CombinedFragment --|> InteractionFragment
Comment --|> NamedElement
CommunicationDiagram --|> Diagram
Component --|> Class
ComponentDiagram --|> Diagram
CompositeStructureDiagram --|> Diagram
Connector --|> NamedElement
Constraint --|> NamedElement
ControlNode --|> ActivityNode
DataFlow --|> NamedElement
DataFlowDiagram --|> Diagram
DataFlowNode --|> NamedElement
DataStore --|> DataFlowNode
Dependency --|> NamedElement
DeploymentDiagram --|> Diagram
Diagram --|> NamedElement
DurationConstraint --|> Constraint
ERAttribute --|> NamedElement
ERDatatype --|> NamedElement
ERDiagram --|> Diagram
ERDomain --|> NamedElement
EREntity --|> NamedElement
ERIndex --|> NamedElement
ERModel --|> Model
ERPackage --|> Package
ERRelationship --|> NamedElement
ERSchema --|> ERPackage
ERSubtypeRelationship --|> NamedElement
Element --|> Entity
Enumeration --|> Class
EnumerationLiteral --|> InstanceSpecification
Extend --|> NamedElement
ExtentionPoint --|> NamedElement
ExternalEntity --|> DataFlowNode
FinalState --|> State
Flow --|> NamedElement
Gate --|> NamedElement
Generalization --|> NamedElement
Include --|> NamedElement
InputPin --|> Pin
InstanceSpecification --|> NamedElement
Interaction --|> NamedElement
InteractionFragment --|> NamedElement
InteractionOperand --|> NamedElement
InteractionUse --|> InteractionFragment
Lifeline --|> NamedElement
LifelineLink --|> NamedElement
Link --|> NamedElement
LinkEnd --|> NamedElement
MatrixDiagram --|> Diagram
Message --|> NamedElement
MindMapDiagram --|> Diagram
Model --|> Package
NamedElement --|> Element
Node --|> Class
ObjectNode --|> ActivityNode
Operation --|> NamedElement
OutputPin --|> Pin
Package --|> NamedElement
Parameter --|> NamedElement
Partition --|> NamedElement
Pin --|> ObjectNode
Port --|> Attribute
ProcessBox --|> DataFlowNode
Pseudostate --|> Vertex
Realization --|> NamedElement
Requirement --|> Class
RequirementDiagram --|> Diagram
RequirementTable --|> Diagram
SequenceDiagram --|> Diagram
Slot --|> NamedElement
State --|> Vertex
StateInvariant --|> InteractionFragment
StateMachine --|> NamedElement
StateMachineDiagram --|> Diagram
Subsystem --|> Package
Subsystem --|> Class
TaggedValue --|> Element
TemplateBinding --|> NamedElement
Termination --|> Message
TestCase --|> Class
TimeConstraint --|> Constraint
TimingDiagram --|> Diagram
TraceabilityMap --|> MindMapDiagram
Transition --|> NamedElement
Usage --|> NamedElement
UseCase --|> Class
UseCaseDiagram --|> Diagram
Vertex --|> NamedElement
Cell --|> Presentation
HeaderCell --|> Cell
LinkPresentation --|> Presentation
NodePresentation --|> Presentation
Presentation --|> Entity
TopicPresentation --|> Presentation
ValueCell --|> Cell
@enduml
```


Relationships between Element Types:
The following PlantUML code illustrates the relationships between the main element types in Astah. The definitions of element types in Astah generally follow those defined in the UML Specification, although some of them are slightly customized.

```plantuml
@startuml
Element ---> "owner element" Element
Element ---> "corresponding presentations" Presentation
Element ---> "tagged values" TaggedValue
Element ---> "comments" Comment
NamedElement ---> "client dependencies" Dependency
NamedElement ---> "supplier dependencies" Dependency
NamedElement ---> "client realizations" Realization
NamedElement ---> "supplier realizations" Realization
NamedElement ---> "client usages" Usage
NamedElement ---> "supplier usages" Usage
NamedElement ---> "drawing targets" Diagram
Package ---> "owned elements" NamedElement
Class ---> "attributes" Attribute
Class ---> "operations" Operation
Class ---> "generalizations" Generalization
Class ---> "nested classes" Class
Attribute ---> "type" Class
Operation ---> "return type" Class
Operation ---> "parameters" Parameter
Parameter ---> "type" Class
Enumeration ---> "literals" EnumerationLiteral
Association ---> "member ends" Attribute
Generalization ---> "super type" Class
Generalization ---> "sub type" Class
Realization ---> "client" NamedElement
Realization ---> "supplier" NamedElement
Dependency ---> "client" NamedElement
Dependency ---> "supplier" NamedElement
Usage ---> "client" NamedElement
Usage ---> "supplier" NamedElement
Comment ---> "annotated elements" Element
InstanceSpecification ---> "corresponding classifier" Class
InstanceSpecification ---> "link ends" LinkEnd
Link ---> "link ends" LinkEnd
LinkEnd ---> "type" InstanceSpecification
Diagram ---> "drawn presentations" Presentation
NodePresentation ---> "links" LinkPresentation
LinkPresentation ---> "source end" Presentation
LinkPresentation ---> "target end" Presentation
@enduml
```


Primitive Types:
The following types are defined by default in the Astah project, so you can use them without adding model elements for those types. Note that names are case-sensitive when using them.
%s


Reference Documents:
Read a reference document with the 'get_info_of_document' tool function, naming it in 'documentType', and read the rest of it with 'get_chunk_of_document'. Consult each one in the situation stated for it.
%s
""".formatted(primitiveTypes, ReferenceDocuments.bulletListOfAll());
        
        return new GuideDTO(contents);
    }
}

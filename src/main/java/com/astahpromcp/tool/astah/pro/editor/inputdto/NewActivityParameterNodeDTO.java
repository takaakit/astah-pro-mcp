package com.astahpromcp.tool.astah.pro.editor.inputdto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record NewActivityParameterNodeDTO(
    @JsonPropertyDescription("Target activity diagram identifier")
    String targetActivityDiagramId,
    
    @JsonPropertyDescription("Base class identifier")
    String baseClassId,
    
    @JsonPropertyDescription("New activity parameter node name. Set this to an empty string when the activity parameter node has no name.")
    String newActivityParameterNodeName,
    
    @JsonPropertyDescription("Location X coordinate. The node is snapped from this point onto the nearest edge of the diagram frame.")
    int locationX,
    
    @JsonPropertyDescription("Location Y coordinate. The node is snapped from this point onto the nearest edge of the diagram frame.")
    int locationY
) {
}

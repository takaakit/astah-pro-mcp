package com.astahpromcp.tool.astah.pro.editor.inputdto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record NewObjectNodeDTO(
    @JsonPropertyDescription("Target activity diagram identifier")
    String targetActivityDiagramId,
    
    @JsonPropertyDescription("Base class identifier")
    String baseClassId,
    
    @JsonPropertyDescription("New object node name. Set this to an empty string when the object node has no name.")
    String newObjectNodeName,
    
    @JsonPropertyDescription("Location X coordinate")
    int locationX,
    
    @JsonPropertyDescription("Location Y coordinate")
    int locationY
) {
}

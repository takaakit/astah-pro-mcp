package com.astahpromcp.tool.astah.pro.editor.inputdto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record NewStateMachineDiagramDTO(
    @JsonPropertyDescription("Identifier of the owner of the new diagram: a package, a class (an actor or any other kind of class), or an operation whose behavior the state machine describes")
    String parentNamedElementId,
    
    @JsonPropertyDescription("New state machine diagram name")
    String newStateMachineDiagramName
) {
}

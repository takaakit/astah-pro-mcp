package com.astahpromcp.tool.astah.pro.model.inputdto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record AssociationEndWithInitialValueDTO(
    @JsonPropertyDescription("Target association end identifier")
    String targetAssociationEndId,
    
    @JsonPropertyDescription("Initial value")
    String initialValue
) {
}

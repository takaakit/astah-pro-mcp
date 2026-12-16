package com.astahpromcp.tool.astah.pro.model.inputdto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record AssociationEndWithStaticDTO(
    @JsonPropertyDescription("Target association end identifier")
    String targetAssociationEndId,
    
    @JsonPropertyDescription("Is Static")
    boolean isStatic
) {
}

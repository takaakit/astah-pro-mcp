package com.astahpromcp.tool.astah.pro.model.inputdto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record AssociationEndWithMultiplicityDTO(
    @JsonPropertyDescription("Target association end identifier")
    String targetAssociationEndId,
    
    @JsonPropertyDescription("Lower multiplicity")
    String lowerMultiplicity,
    
    @JsonPropertyDescription("Upper multiplicity")
    String upperMultiplicity
) {
}

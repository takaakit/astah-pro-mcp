package com.astahpromcp.tool.astah.pro.model.outputdto;

import com.astahpromcp.tool.astah.pro.common.outputdto.NameIdTypeDTO;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

public record ERDatatypeDTO(
    @JsonPropertyDescription("Named element info")
    NamedElementDTO namedElement,
    
    @JsonPropertyDescription("Length/Precision as default. An empty string in case there is none.")
    String defaultLengthPrecision,
    
    @JsonPropertyDescription("Description")
    String description,
    
    @JsonPropertyDescription("Length constraint: \"None\"/\"Required\"/\"Optional\"")
    String lengthConstraint,
    
    @JsonPropertyDescription("Precision constraint: \"None\"/\"Required\"/\"Optional\"")
    String precisionConstraint
) {
}

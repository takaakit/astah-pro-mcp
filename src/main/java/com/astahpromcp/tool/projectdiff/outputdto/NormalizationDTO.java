package com.astahpromcp.tool.projectdiff.outputdto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

public record NormalizationDTO(
    @JsonPropertyDescription("True if the normalization rules were applied")
    boolean applied,
    
    @JsonPropertyDescription("Number of parts each rule matched or left out")
    List<RuleCountDTO> counts
) {
}

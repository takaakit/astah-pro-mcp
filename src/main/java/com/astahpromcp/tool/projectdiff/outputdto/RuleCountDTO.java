package com.astahpromcp.tool.projectdiff.outputdto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record RuleCountDTO(
    @JsonPropertyDescription("Rule name")
    String rule,
    
    @JsonPropertyDescription("Number of parts the rule matched or left out")
    int count
) {
}

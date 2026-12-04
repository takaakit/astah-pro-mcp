package com.astahpromcp.tool.mcptoolscript.outputdto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;
import java.util.Map;

public record CallableToolInfoListDTO(
    @JsonProperty("$defs")
    @JsonPropertyDescription("The definitions that the result schemas in 'tools' share, each given once")
    Map<String, Object> defs,
    
    @JsonPropertyDescription("The tool functions that were described, in the order they were asked for")
    List<CallableToolInfoDTO> tools,
    
    @JsonPropertyDescription("One line for every name that was not described, saying why. Ask again for the ones that were left out for room.")
    List<String> problems
) {
}

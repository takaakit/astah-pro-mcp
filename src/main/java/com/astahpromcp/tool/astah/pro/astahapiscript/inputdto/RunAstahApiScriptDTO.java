package com.astahpromcp.tool.astah.pro.astahapiscript.inputdto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record RunAstahApiScriptDTO(
    @JsonPropertyDescription("Source code of the astah api script: JavaScript (Nashorn, ECMAScript 5.1) run inside Astah.")
    String script
) {
}

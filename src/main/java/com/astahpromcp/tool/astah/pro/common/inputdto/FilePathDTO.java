package com.astahpromcp.tool.astah.pro.common.inputdto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record FilePathDTO(
    @JsonPropertyDescription("Absolute path of the Astah project file (.asta)")
    String filePath
) {
}

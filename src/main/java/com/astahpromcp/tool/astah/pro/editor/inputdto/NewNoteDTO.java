package com.astahpromcp.tool.astah.pro.editor.inputdto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record NewNoteDTO(
    @JsonPropertyDescription("Target diagram identifier")
    String targetDiagramId,
    
    @JsonPropertyDescription("Note content. The content is normally wrapped automatically at the right edge of the note, so there is usually no need to insert line breaks in the middle of a sentence to fit the note's display width. On some diagrams, however, the width of a note cannot be adjusted, and the tool function then fails with an error asking for line breaks.")
    String noteContent,
    
    @JsonPropertyDescription("Location X coordinate")
    int locationX,
    
    @JsonPropertyDescription("Location Y coordinate")
    int locationY
) {
}

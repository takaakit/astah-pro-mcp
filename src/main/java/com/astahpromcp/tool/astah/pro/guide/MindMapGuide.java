package com.astahpromcp.tool.astah.pro.guide;

final class MindMapGuide {
    
    private MindMapGuide() {
    }
    
    static String contents() {
        String contents = """
IMPORTANT POINTS to Keep in Mind:
* For newly created topics other than the root topic, create and insert a 32px x 32px SVG icon that visually represents the topic. The root topic holds the illustrative graphic of the diagram.
* The topic label may contain not only a title but also a description.
        """;
        
        return contents;
    }
}

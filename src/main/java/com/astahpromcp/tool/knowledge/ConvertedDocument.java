package com.astahpromcp.tool.knowledge;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// A loaded reference document: its text, the PNG images that the text marks as [Image <number>].
public record ConvertedDocument(
    String markdown,
    List<byte[]> images,
    String notice
) {
    
    // The marker [Image <number>] that stands for an image in the text
    static final Pattern IMAGE_MARKER = Pattern.compile("\\[Image (\\d{1,9})\\]");
    
    // The lines a notice starts and ends with, so that a reader tells the notice apart from the text and a saved file can be split back into the two
    static final String NOTICE_BEGIN = "<!-- BEGIN COPYRIGHT NOTICE AND PERMISSION NOTICE -->";
    static final String NOTICE_END = "<!-- END COPYRIGHT NOTICE AND PERMISSION NOTICE -->";
    
    // What separates the notice from the text after it
    private static final String NOTICE_SEPARATOR = "\n\n";
    
    public ConvertedDocument {
        images = List.copyOf(images);
        Objects.requireNonNull(notice, "notice");
    }
    
    // A document without a notice
    public ConvertedDocument(String markdown, List<byte[]> images) {
        this(markdown, images, "");
    }
    
    // A document without images
    public static ConvertedDocument textOnly(String markdown) {
        return new ConvertedDocument(markdown, List.of());
    }
    
    // The given text with the notice in front of it, as every copy of the document or of a part of it holds it
    String withNotice(String text) {
        return notice.isEmpty() ? text : notice + NOTICE_SEPARATOR + text;
    }
    
    // How many characters the notice adds in front of a text
    int noticeLength() {
        return notice.isEmpty() ? 0 : notice.length() + NOTICE_SEPARATOR.length();
    }
    
    // The whole document as a file keeps it: the notice, then the text
    String fileText() {
        return withNotice(markdown);
    }
    
    // The document a file kept with fileText, or empty when the file does not start with a whole notice
    static Optional<ConvertedDocument> fromFileTextWithNotice(String fileText, List<byte[]> images) {
        if (!fileText.startsWith(NOTICE_BEGIN)) {
            return Optional.empty();
        }
        int end = fileText.indexOf(NOTICE_END);
        if (end < 0) {
            return Optional.empty();
        }
        int textStart = end + NOTICE_END.length();
        if (!fileText.startsWith(NOTICE_SEPARATOR, textStart)) {
            return Optional.empty();
        }
        return Optional.of(new ConvertedDocument(fileText.substring(textStart + NOTICE_SEPARATOR.length()), images, fileText.substring(0, textStart)));
    }
    
    // The notice that names where the text comes from and holds the notice text of its source as that source states it
    static String notice(String sourceStatement, String noticeText) {
        return NOTICE_BEGIN + "\n" + sourceStatement.strip() + "\n\n" + noticeText.strip() + "\n" + NOTICE_END;
    }
    
    // The marker the text holds in place of the image with the given number, counted from 1
    static String imageMarker(int number) {
        return "[Image " + number + "]";
    }
    
    // The highest image number the text marks, or 0 when it marks none
    static int highestImageNumberIn(String text) {
        int highest = 0;
        Matcher matcher = IMAGE_MARKER.matcher(text);
        while (matcher.find()) {
            highest = Math.max(highest, Integer.parseInt(matcher.group(1)));
        }
        return highest;
    }
}

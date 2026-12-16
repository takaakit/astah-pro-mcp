package com.astahpromcp.tool.knowledge;

import com.astahpromcp.tool.knowledge.document.DocumentSource;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

public class PdfConversionTest {
    
    // The heading of the copyright notice and the permission notice of an OMG specification
    private static final String NOTICE_HEADING = "USE OF SPECIFICATION - TERMS, CONDITIONS & NOTICES";
    
    @TempDir
    Path directory;
    
    @Test
    void convertPdfToMarkdown_ok_preservesPageOrderAndRequestedFileName() throws Exception {
        Path pdf = directory.resolve("input.pdf");
        Files.write(pdf, documentBytes());
        
        String markdown = KnowledgeToolSupport.convertPdfToMarkdown(pdf, directory, "guide");
        
        assertContent(markdown);
        assertEquals(markdown, Files.readString(directory.resolve("guide.md")));
        assertFalse(Files.exists(directory.resolve("input.md")));
        assertTrue(Files.exists(pdf), "The file overload must preserve the caller's PDF");
    }
    
    @Test
    void convertPdfToMarkdown_ok_convertsBytesAndRemovesTemporaryPdf() throws Exception {
        Path output = directory.resolve("nested");
        
        String markdown = KnowledgeToolSupport.convertPdfToMarkdown(documentBytes(), output, "guide");
        
        assertContent(markdown);
        assertEquals(markdown, Files.readString(output.resolve("guide.md")));
        try (Stream<Path> files = Files.list(output)) {
            assertEquals(List.of("guide.md"), files.map(file -> file.getFileName().toString()).toList(),
                    "Only the Markdown may be left: the temporary PDF and the file the converter named after it must be gone");
        }
    }
    
    @Test
    void convertPdfToMarkdown_ng_removesTheTemporaryPdfWhenWritingItFails() throws Exception {
        Path output = directory.resolve("nested");

        // Files.write rejects null only after the temporary PDF has been created, which stands in for a write that fails partway, on a full disk for example
        assertThrows(NullPointerException.class, () -> KnowledgeToolSupport.convertPdfToMarkdown((byte[]) null, output, "guide"));

        assertEquals(List.of(), fileNamesIn(output), "The temporary PDF must be gone although it was never converted");
    }

    @Test
    void convertPdfToMarkdown_ok_preservesOclOperators() throws Exception {
        String ocl = "self.employees->size() <> 0 and a <= b & c";
        
        String markdown = KnowledgeToolSupport.convertPdfToMarkdown(documentBytes(ocl), directory, "ocl");
        
        assertTrue(markdown.contains(ocl), () -> "The OCL expression was altered: " + markdown);
        assertFalse(Stream.of("&lt;", "&gt;", "&amp;").anyMatch(markdown::contains), () -> "HTML entities left in: " + markdown);
        assertEquals(markdown, Files.readString(directory.resolve("ocl.md")));
    }
    
    @Test
    void convertPdfToMarkdown_ok_convertsOnlyTheSelectedPages() throws Exception {
        byte[] pdf = documentBytes("Alpha page content", "Bravo page content", "Charlie page content");
        
        String markdown = KnowledgeToolSupport.convertPdfToMarkdown(pdf, directory, "excerpt", "1-1,3-3");
        
        int alpha = markdown.indexOf("Alpha page content");
        int charlie = markdown.indexOf("Charlie page content");
        assertTrue(alpha >= 0, () -> "Missing the first selected page: " + markdown);
        assertTrue(charlie > alpha, () -> "Missing or reordered the second selected page: " + markdown);
        assertFalse(markdown.contains("Bravo page content"), () -> "A page that was not selected was converted: " + markdown);
        assertEquals(markdown, Files.readString(directory.resolve("excerpt.md")));
    }
    
    @Test
    void convertPdfToMarkdown_ng_rejectsPagesBeyondTheLastPage() throws Exception {
        IOException e = assertThrows(IOException.class,
                () -> KnowledgeToolSupport.convertPdfToMarkdown(documentBytes(), directory, "excerpt", "3-4"));
        
        assertTrue(e.getMessage().contains("3-4"), e.getMessage());
    }

    @Test
    void convertPdfToMarkdown_ng_keepsTheEarlierMarkdownWhenThePagesAreBeyondTheLastPage() throws Exception {
        KnowledgeToolSupport.convertPdfToMarkdown(documentBytes(), directory, "excerpt", "1-2");
        byte[] earlier = Files.readAllBytes(directory.resolve("excerpt.md"));

        assertThrows(IOException.class, () -> KnowledgeToolSupport.convertPdfToMarkdown(documentBytes(), directory, "excerpt", "3-4"));

        assertArrayEquals(earlier, Files.readAllBytes(directory.resolve("excerpt.md")));
        assertEquals(List.of("excerpt.md"), fileNamesIn(directory), "Nothing the failed conversion made may be left");
    }

    @Test
    void convertPdfToMarkdown_ng_leavesNoMarkdownWhenThereWasNone() throws Exception {
        assertThrows(IOException.class, () -> KnowledgeToolSupport.convertPdfToMarkdown(documentBytes(), directory, "excerpt", "3-4"));

        assertEquals(List.of(), fileNamesIn(directory), "Neither an empty Markdown nor anything else the failed conversion made may be left");
    }

    @Test
    void convertPdfToMarkdown_ng_keepsTheEarlierMarkdownOfAPdfWithTheSameBaseName() throws Exception {
        Path pdf = directory.resolve("guide.pdf");
        Files.write(pdf, documentBytes());
        KnowledgeToolSupport.convertPdfToMarkdown(pdf, directory, "guide");
        byte[] earlier = Files.readAllBytes(directory.resolve("guide.md"));

        assertThrows(IOException.class, () -> KnowledgeToolSupport.convertPdfToMarkdown(pdf, directory, "guide", "3-4"));

        assertArrayEquals(earlier, Files.readAllBytes(directory.resolve("guide.md")));
        assertEquals(List.of("guide.md", "guide.pdf"), fileNamesIn(directory));
    }

    @Test
    void convertPdf_ok_keepsOnlyTheSectionAndMarksItsImages() throws Exception {
        Path output = directory.resolve("nested");
        DocumentSource.Pdf pdf = new DocumentSource.Pdf("https://example.com/guide.pdf", "guide")
                .withSection("2 Design", "3 Implementation").withImages();
        
        ConvertedDocument converted = KnowledgeToolSupport.convertPdf(
                documentBytesWithHeadings("1 Introduction", "2 Design", "2.1 Structure", "3 Implementation"), output, pdf);
        
        String markdown = converted.markdown();
        assertTrue(markdown.contains("2 Design content"), () -> "Missing the first page of the section: " + markdown);
        assertTrue(markdown.contains("2.1 Structure content"), () -> "Missing the second page of the section: " + markdown);
        assertFalse(markdown.contains("1 Introduction content"), () -> "A page before the section was kept: " + markdown);
        assertFalse(markdown.contains("3 Implementation content"), () -> "A page after the section was kept: " + markdown);
        assertTrue(markdown.contains("[Image 1]") && markdown.contains("[Image 2]"), () -> "The images of the section should be marked: " + markdown);
        assertFalse(markdown.contains("[Image 3]"), () -> "An image outside the section was kept: " + markdown);
        assertEquals(2, converted.images().size(), "Only the images of the section should be kept");
        assertEquals(markdown, Files.readString(output.resolve("guide.md")));
        assertEquals(List.of("guide-image-1.png", "guide-image-2.png", "guide.md"), fileNamesIn(output),
                "Only the Markdown and its images may be left: the temporary PDF and the conversion directory must be gone");
    }
    
    @Test
    void convertPdf_ok_leavesTheImagesOutUnlessTheDocumentAsksForThem() throws Exception {
        DocumentSource.Pdf pdf = new DocumentSource.Pdf("https://example.com/guide.pdf", "guide").withSection("2 Design", "3 Implementation");
        
        ConvertedDocument converted = KnowledgeToolSupport.convertPdf(documentBytesWithHeadings("1 Introduction", "2 Design", "3 Implementation"), directory, pdf);
        
        assertTrue(converted.markdown().contains("2 Design content"), converted.markdown());
        assertFalse(converted.markdown().contains("[Image"), converted.markdown());
        assertEquals(List.of(), converted.images());
        assertEquals(List.of("guide.md"), fileNamesIn(directory));
    }
    
    @Test
    void convertPdf_ng_leavesNothingWhenAHeadingOfTheSectionIsNotOnThePages() throws Exception {
        DocumentSource.Pdf pdf = new DocumentSource.Pdf("https://example.com/guide.pdf", "guide").withSection("2 Design", "4 Testing").withImages();
        
        IOException e = assertThrows(IOException.class,
                () -> KnowledgeToolSupport.convertPdf(documentBytesWithHeadings("1 Introduction", "2 Design", "3 Implementation"), directory, pdf));
        
        assertTrue(e.getMessage().contains("'4 Testing'"), e.getMessage());
        assertEquals(List.of(), fileNamesIn(directory), "Nothing the failed conversion made may be left, the temporary PDF included");
    }
    
    @Test
    void convertPdf_ok_putsTheNoticeInFrontOfTheTextAndOfTheSavedFile() throws Exception {
        Path output = directory.resolve("nested");
        DocumentSource.Pdf pdf = new DocumentSource.Pdf("https://example.com/spec.pdf", "spec", List.of(new DocumentSource.PageRange(4, 4)))
                .withNotice(new DocumentSource.PageRange(2, 3), NOTICE_HEADING);
        
        ConvertedDocument converted = KnowledgeToolSupport.convertPdf(
                documentBytes("Title page", NOTICE_HEADING, "DISCLAIMER OF WARRANTY", "Body page content"), output, pdf);
        
        assertTrue(converted.markdown().contains("Body page content"), converted.markdown());
        assertFalse(converted.markdown().contains(NOTICE_HEADING), () -> "The notice must not be repeated in the text: " + converted.markdown());
        String notice = converted.notice();
        assertTrue(notice.startsWith(ConvertedDocument.NOTICE_BEGIN) && notice.endsWith(ConvertedDocument.NOTICE_END), notice);
        assertTrue(notice.contains(NOTICE_HEADING) && notice.contains("DISCLAIMER OF WARRANTY"), () -> "Both pages of the notice must be kept: " + notice);
        assertFalse(notice.contains("Title page"), () -> "A page outside the notice was kept in it: " + notice);
        assertTrue(notice.contains("https://example.com/spec.pdf") && notice.contains("pages 4-4"), () -> "The notice must name the PDF and the pages the text holds: " + notice);
        assertEquals(converted.fileText(), Files.readString(output.resolve("spec.md")), "The saved file is a copy too, so it must hold the notice in front of the text");
        assertEquals(List.of("spec.md"), fileNamesIn(output));
    }
    
    @Test
    void convertPdf_ng_leavesNothingWhenTheNoticePagesDoNotHoldTheNotice() throws Exception {
        DocumentSource.Pdf pdf = new DocumentSource.Pdf("https://example.com/spec.pdf", "spec", List.of(new DocumentSource.PageRange(4, 4)))
                .withNotice(new DocumentSource.PageRange(2, 3), NOTICE_HEADING);
        
        IOException e = assertThrows(IOException.class,
                () -> KnowledgeToolSupport.convertPdf(documentBytes("Title page", "Table of contents", "Foreword", "Body page content"), directory, pdf));
        
        assertTrue(e.getMessage().contains(NOTICE_HEADING), e.getMessage());
        assertEquals(List.of(), fileNamesIn(directory), "Nothing the failed conversion made may be left, the temporary PDF included");
    }
    
    private static List<String> fileNamesIn(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        }
    }

    private static void assertContent(String markdown) {
        int first = markdown.indexOf("First page content");
        int second = markdown.indexOf("Second page content");
        assertTrue(first >= 0, () -> "Missing first page: " + markdown);
        assertTrue(second > first, () -> "Missing or reordered second page: " + markdown);
    }
    
    private static byte[] documentBytes() throws Exception {
        return documentBytes("First page content", "Second page content");
    }
    
    // One page per text
    static byte[] documentBytes(String... pageTexts) throws Exception {
        try (PDDocument document = new PDDocument();
                ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            for (String text : pageTexts) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    content.newLineAtOffset(72, 700);
                    content.showText(text);
                    content.endText();
                }
            }
            document.save(bytes);
            return bytes.toByteArray();
        }
    }
    
    // One page per heading: the heading in a larger, bold font, which OpenDataLoader PDF reads as a heading, then a line of text and an image under it
    static byte[] documentBytesWithHeadings(String... headings) throws Exception {
        try (PDDocument document = new PDDocument();
                ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            for (String heading : headings) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 20);
                    content.newLineAtOffset(72, 700);
                    content.showText(heading);
                    content.endText();
                    content.beginText();
                    content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    content.newLineAtOffset(72, 670);
                    content.showText(heading + " content");
                    content.endText();
                    content.drawImage(LosslessFactory.createFromImage(document, new BufferedImage(240, 120, BufferedImage.TYPE_INT_RGB)), 72, 520, 240, 120);
                }
            }
            document.save(bytes);
            return bytes.toByteArray();
        }
    }
}

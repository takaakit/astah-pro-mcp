package com.astahpromcp.tool.knowledge.document;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class DocumentSourceTest {
    
    @Test
    void pageSelection_ok_isEmptyForTheWholeDocument() {
        DocumentSource.Pdf pdf = new DocumentSource.Pdf("https://example.com/document.pdf", "document");
        
        assertTrue(pdf.pages().isEmpty());
        assertEquals("", pdf.pageSelection());
    }
    
    @Test
    void pageSelection_ok_joinsTheRangesInTheFormOpenDataLoaderPdfReads() {
        DocumentSource.Pdf pdf = new DocumentSource.Pdf("https://example.com/document.pdf", "document",
                List.of(new DocumentSource.PageRange(145, 226), new DocumentSource.PageRange(307, 354)));
        
        assertEquals("145-226,307-354", pdf.pageSelection());
    }
    
    @Test
    void pageSelection_ok_writesASinglePageAsARange() {
        DocumentSource.Pdf pdf = new DocumentSource.Pdf("https://example.com/document.pdf", "document",
                List.of(new DocumentSource.PageRange(5, 5)));
        
        assertEquals("5-5", pdf.pageSelection());
    }
    
    @Test
    void pageRange_ng_rejectsARangeThatNamesNoPage() {
        assertThrows(IllegalArgumentException.class, () -> new DocumentSource.PageRange(0, 3));
        assertThrows(IllegalArgumentException.class, () -> new DocumentSource.PageRange(5, 4));
    }
    
    @Test
    void pdf_ok_keepsTheWholeTextAndNoImageByDefault() {
        DocumentSource.Pdf pdf = new DocumentSource.Pdf("https://example.com/document.pdf", "document");

        assertEquals(Optional.empty(), pdf.section());
        assertFalse(pdf.images());
    }

    @Test
    void withSection_ok_keepsThePagesAndNamesTheSection() {
        DocumentSource.Pdf pdf = new DocumentSource.Pdf("https://example.com/document.pdf", "document",
                List.of(new DocumentSource.PageRange(5, 9))).withSection("2 Design", "3 Implementation");

        assertEquals("5-9", pdf.pageSelection());
        assertEquals(Optional.of(new DocumentSource.Section("2 Design", "3 Implementation")), pdf.section());
        assertFalse(pdf.images());
    }

    @Test
    void withImages_ok_keepsTheSection() {
        DocumentSource.Pdf pdf = new DocumentSource.Pdf("https://example.com/document.pdf", "document")
                .withSection("2 Design", "3 Implementation").withImages();

        assertEquals(Optional.of(new DocumentSource.Section("2 Design", "3 Implementation")), pdf.section());
        assertTrue(pdf.images());
    }

    @Test
    void pdf_ok_hasNoNoticeByDefault() {
        assertEquals(Optional.empty(), new DocumentSource.Pdf("https://example.com/document.pdf", "document").notice());
    }

    @Test
    void withNotice_ok_keepsThePagesTheSectionAndTheImages() {
        DocumentSource.Pdf pdf = new DocumentSource.Pdf("https://example.com/document.pdf", "document", List.of(new DocumentSource.PageRange(5, 9)))
                .withSection("2 Design", "3 Implementation").withImages().withNotice(new DocumentSource.PageRange(2, 3), "TERMS AND CONDITIONS");

        assertEquals("5-9", pdf.pageSelection());
        assertEquals(Optional.of(new DocumentSource.Section("2 Design", "3 Implementation")), pdf.section());
        assertTrue(pdf.images());
        assertEquals("2-3", pdf.notice().orElseThrow().pageSelection());
        assertEquals("TERMS AND CONDITIONS", pdf.notice().orElseThrow().requiredText());
    }

    @Test
    void withSectionAndWithImages_ok_keepTheNotice() {
        DocumentSource.Pdf pdf = new DocumentSource.Pdf("https://example.com/document.pdf", "document")
                .withNotice(new DocumentSource.PageRange(2, 3), "TERMS AND CONDITIONS").withSection("2 Design", "3 Implementation").withImages();

        assertTrue(pdf.notice().isPresent());
    }

    @Test
    void notice_ng_rejectsANoticeWithoutATextItsPagesMustHold() {
        DocumentSource.PageRange pages = new DocumentSource.PageRange(2, 3);

        assertThrows(IllegalArgumentException.class, () -> new DocumentSource.Notice(pages, " "));
        assertThrows(IllegalArgumentException.class, () -> new DocumentSource.Notice(pages, null));
        assertThrows(NullPointerException.class, () -> new DocumentSource.Notice(null, "TERMS AND CONDITIONS"));
    }

    @Test
    void section_ng_rejectsAHeadingThatIsMissingOrTheSameAsTheOther() {
        assertThrows(IllegalArgumentException.class, () -> new DocumentSource.Section(" ", "3 Implementation"));
        assertThrows(IllegalArgumentException.class, () -> new DocumentSource.Section("2 Design", null));
        assertThrows(IllegalArgumentException.class, () -> new DocumentSource.Section("2 Design", "2 Design"));
    }
}

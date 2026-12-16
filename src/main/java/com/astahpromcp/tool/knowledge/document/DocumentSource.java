package com.astahpromcp.tool.knowledge.document;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public sealed interface DocumentSource {
    
    // A PDF, converted to Markdown and saved as <outputBaseName>.md.
    // When pages is not empty, only those pages are converted. When section is present, only that section of them is kept.
    // When images is true, the images on the kept text reach the MCP client as images; otherwise they are left out.
    // When notice is present, the copyright notice and the permission notice of the PDF go in front of the text in every copy: the saved files and each chunk.
    record Pdf(
        String url,
        String outputBaseName,
        List<PageRange> pages,
        Optional<Section> section,
        boolean images,
        Optional<Notice> notice
    ) implements DocumentSource {
        
        public Pdf {
            pages = List.copyOf(pages);
            Objects.requireNonNull(section, "section");
            Objects.requireNonNull(notice, "notice");
        }
        
        // The whole document
        public Pdf(String url, String outputBaseName) {
            this(url, outputBaseName, List.of());
        }
        
        // The given pages, all of their text and none of their images
        public Pdf(String url, String outputBaseName, List<PageRange> pages) {
            this(url, outputBaseName, pages, Optional.empty(), false, Optional.empty());
        }
        
        // The same pages, of which only the section from the heading named first up to the heading named next is kept
        public Pdf withSection(String firstHeading, String nextHeading) {
            return new Pdf(url, outputBaseName, pages, Optional.of(new Section(firstHeading, nextHeading)), images, notice);
        }
        
        // The same text, with its images
        public Pdf withImages() {
            return new Pdf(url, outputBaseName, pages, section, true, notice);
        }
        
        // The same text, with the copyright notice and the permission notice that the given pages of the PDF hold in front of it
        public Pdf withNotice(PageRange noticePages, String requiredText) {
            return new Pdf(url, outputBaseName, pages, section, images, Optional.of(new Notice(noticePages, requiredText)));
        }
        
        // In the form OpenDataLoader PDF reads, such as "145-226,307-354"; empty for the whole document
        public String pageSelection() {
            return pages.stream().map(PageRange::selection).collect(Collectors.joining(","));
        }
    }
    
    // Physical pages of the PDF file counted from 1, not the page numbers printed on the pages
    record PageRange(
        int first,
        int last
    ) {
        
        public PageRange {
            if (first < 1 || last < first) {
                throw new IllegalArgumentException("Invalid page range: " + first + "-" + last + ". Pages are counted from 1 and the last page must not come before the first.");
            }
        }
        
        String selection() {
            return first + "-" + last;
        }
    }
    
    // The text from the heading named first up to, but not including, the heading named next.
    record Section(
        String firstHeading,
        String nextHeading
    ) {
        
        public Section {
            if (firstHeading == null || firstHeading.isBlank() || nextHeading == null || nextHeading.isBlank()) {
                throw new IllegalArgumentException("A section needs the text of its first heading and of the heading that follows it.");
            }
            if (firstHeading.strip().equals(nextHeading.strip())) {
                throw new IllegalArgumentException("A section cannot end at the heading it starts at: " + firstHeading);
            }
        }
    }
    
    // The pages of a PDF that hold its copyright notice and permission notice
    record Notice(
        PageRange pages,
        String requiredText
    ) {
        
        public Notice {
            Objects.requireNonNull(pages, "pages");
            if (requiredText == null || requiredText.isBlank()) {
                throw new IllegalArgumentException("A notice needs a text its pages must hold, so that pages that do not hold it are found.");
            }
        }
        
        // In the form OpenDataLoader PDF reads, such as "2-3"
        public String pageSelection() {
            return pages.selection();
        }
    }
    
    // Web pages, whose URLs are listed one per line in a resource, joined and saved as <outputFileName>
    record WebPages(
        String urlListResource,
        String outputFileName
    ) implements DocumentSource {
    }
}

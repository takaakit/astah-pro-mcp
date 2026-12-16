package com.astahpromcp.tool.knowledge;

import com.astahpromcp.tool.knowledge.document.DocumentSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.LongPredicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

public class ConvertedDocumentCacheTest {
    
    private static final DocumentSource.Pdf OCL = new DocumentSource.Pdf("https://example.org/ocl.pdf", "ocl");
    private static final DocumentSource.Pdf EXCERPT = new DocumentSource.Pdf("https://example.org/odm.pdf", "odm", List.of(new DocumentSource.PageRange(2, 3)));
    private static final DocumentSource.Pdf SECTION = new DocumentSource.Pdf("https://example.org/guide.pdf", "guide").withSection("2 Design", "3 Implementation").withImages();
    private static final DocumentSource.Pdf NOTICED = new DocumentSource.Pdf("https://example.org/spec.pdf", "spec", List.of(new DocumentSource.PageRange(4, 9)))
            .withNotice(new DocumentSource.PageRange(2, 3), "USE OF SPECIFICATION");
    private static final List<DocumentSource.Pdf> DOCUMENTS = List.of(OCL, EXCERPT, SECTION, NOTICED);
    
    private static final ConvertedDocument WITH_NOTICE = new ConvertedDocument("# 7 Language\n", List.of(), ConvertedDocument.notice("Excerpt of the spec", "USE OF SPECIFICATION"));
    
    private static final ConvertedDocument SECTION_WITH_IMAGES = new ConvertedDocument("# 2 Design\n\n[Image 1]\n\n[Image 2]\n", List.of(new byte[] {1, 2, 3}, new byte[] {4, 5}));
    
    private static final LongPredicate NO_PROCESS_ALIVE = pid -> false;
    
    @TempDir
    Path directory;
    
    private ConvertedDocumentCache cacheOf(String buildId) {
        return ConvertedDocumentCache.open(directory, Optional.of(buildId), DOCUMENTS, NO_PROCESS_ALIVE);
    }
    
    private Set<String> fileNames() throws Exception {
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(file -> file.getFileName().toString()).collect(Collectors.toSet());
        }
    }
    
    @Test
    void write_ok_isReadBackInALaterSessionOfTheSameBuild() throws Exception {
        cacheOf("0.3.6+1").write(OCL, ConvertedDocument.textOnly("# OCL"));
        
        assertEquals(Optional.of("# OCL"), cacheOf("0.3.6+1").read(OCL).map(ConvertedDocument::markdown));
        
        Set<String> names = fileNames();
        assertEquals(1, names.size(), () -> "Only the entry may be left, not a temporary file: " + names);
        assertTrue(names.iterator().next().matches("ocl-[0-9a-f]{16}\\.md"), () -> "The entry should be named after the document: " + names);
    }
    
    @Test
    void write_ok_isReadBackWithItsImages() throws Exception {
        cacheOf("0.3.6+1").write(SECTION, SECTION_WITH_IMAGES);
        
        ConvertedDocument read = cacheOf("0.3.6+1").read(SECTION).orElseThrow();
        
        assertEquals(SECTION_WITH_IMAGES.markdown(), read.markdown());
        assertEquals(2, read.images().size());
        assertArrayEquals(SECTION_WITH_IMAGES.images().get(0), read.images().get(0));
        assertArrayEquals(SECTION_WITH_IMAGES.images().get(1), read.images().get(1));
        assertEquals(3, fileNames().size(), "Only the entry and its two images may be left, not a temporary file");
    }
    
    @Test
    void read_ng_treatsAnEntryWhoseImageIsGoneAsMissing() throws Exception {
        ConvertedDocumentCache cache = cacheOf("0.3.6+1");
        cache.write(SECTION, SECTION_WITH_IMAGES);
        Files.delete(cache.imageEntryOf(SECTION, 2));
        
        assertEquals(Optional.empty(), cache.read(SECTION));
    }
    
    @Test
    void read_ok_isEmptyForADocumentNotWrittenYet() {
        assertEquals(Optional.empty(), cacheOf("0.3.6+1").read(OCL));
    }
    
    @Test
    void read_ok_isEmptyForAnotherBuild() {
        cacheOf("0.3.6+1").write(OCL, ConvertedDocument.textOnly("# OCL"));
        
        assertEquals(Optional.empty(), cacheOf("0.3.6+2").read(OCL), "A new build must convert again, since its conversion may differ");
    }
    
    @Test
    void entryOf_ok_differsForAnotherPdfOrOtherPages() {
        ConvertedDocumentCache cache = cacheOf("0.3.6+1");
        Path entry = cache.entryOf(EXCERPT);
        
        assertEquals(entry, cacheOf("0.3.6+1").entryOf(EXCERPT));
        assertNotEquals(entry, cache.entryOf(new DocumentSource.Pdf("https://example.org/odm-1.2.pdf", "odm", EXCERPT.pages())));
        assertNotEquals(entry, cache.entryOf(new DocumentSource.Pdf(EXCERPT.url(), "odm", List.of(new DocumentSource.PageRange(2, 4)))));
    }
    
    @Test
    void write_ok_keepsTheNoticeInFrontOfTheTextAndReadsItBack() throws Exception {
        cacheOf("0.3.6+1").write(NOTICED, WITH_NOTICE);
        
        ConvertedDocument read = cacheOf("0.3.6+1").read(NOTICED).orElseThrow();
        
        assertEquals(WITH_NOTICE.markdown(), read.markdown());
        assertEquals(WITH_NOTICE.notice(), read.notice());
        assertTrue(Files.readString(cacheOf("0.3.6+1").entryOf(NOTICED)).startsWith(WITH_NOTICE.notice()),
                "The entry is a copy of the document too, so it must hold the notice in front of the text");
    }
    
    @Test
    void read_ng_ignoresAnEntryWithoutTheNoticeTheDocumentNeeds() {
        ConvertedDocumentCache cache = cacheOf("0.3.6+1");
        cache.write(NOTICED, ConvertedDocument.textOnly("# 7 Language\n"));
        
        assertEquals(Optional.empty(), cache.read(NOTICED), "A document with a notice must never be handed out without it");
    }
    
    @Test
    void entryOf_ok_differsWithoutTheNoticeOrWithOtherNoticePages() {
        ConvertedDocumentCache cache = cacheOf("0.3.6+1");
        Path entry = cache.entryOf(NOTICED);
        
        assertNotEquals(entry, cache.entryOf(new DocumentSource.Pdf(NOTICED.url(), "spec", NOTICED.pages())));
        assertNotEquals(entry, cache.entryOf(new DocumentSource.Pdf(NOTICED.url(), "spec", NOTICED.pages()).withNotice(new DocumentSource.PageRange(2, 4), "USE OF SPECIFICATION")));
    }
    
    @Test
    void entryOf_ok_differsForAnotherSectionOrWithoutImages() {
        ConvertedDocumentCache cache = cacheOf("0.3.6+1");
        Path entry = cache.entryOf(SECTION);
        
        assertEquals(entry, cacheOf("0.3.6+1").entryOf(SECTION));
        assertNotEquals(entry, cache.entryOf(new DocumentSource.Pdf(SECTION.url(), "guide").withSection("1 Introduction", "2 Design").withImages()));
        assertNotEquals(entry, cache.entryOf(new DocumentSource.Pdf(SECTION.url(), "guide").withSection("2 Design", "3 Implementation")));
        assertNotEquals(entry, cache.entryOf(new DocumentSource.Pdf(SECTION.url(), "guide").withImages()));
    }
    
    @Test
    void read_ng_treatsAnEmptyEntryAsMissing() throws Exception {
        ConvertedDocumentCache cache = cacheOf("0.3.6+1");
        Files.writeString(cache.entryOf(OCL), " \n");
        
        assertEquals(Optional.empty(), cache.read(OCL));
    }
    
    @Test
    void read_ng_treatsAnEntryThatIsNotUtf8AsMissing() throws Exception {
        ConvertedDocumentCache cache = cacheOf("0.3.6+1");
        Files.write(cache.entryOf(OCL), new byte[] {(byte) 0xC3, (byte) 0x28});
        
        assertEquals(Optional.empty(), cache.read(OCL));
    }
    
    @Test
    void open_ok_deletesTheEntriesOfOtherBuildsAndLeavesOtherFilesAlone() throws Exception {
        cacheOf("0.3.6+1").write(OCL, ConvertedDocument.textOnly("# old build"));
        Files.writeString(directory.resolve("notes.txt"), "not an entry");
        Files.writeString(directory.resolve("ocl.md"), "not an entry either");
        
        ConvertedDocumentCache cache = cacheOf("0.3.6+2");
        cache.write(OCL, ConvertedDocument.textOnly("# new build"));
        
        assertEquals(Set.of(cache.entryOf(OCL).getFileName().toString(), "notes.txt", "ocl.md"), fileNames());
    }
    
    @Test
    void open_ok_deletesTheImagesOfOtherBuildsAndLeavesOtherFilesAlone() throws Exception {
        cacheOf("0.3.6+1").write(SECTION, SECTION_WITH_IMAGES);
        Files.writeString(directory.resolve("guide-image-1.png"), "not an image of an entry");
        
        ConvertedDocumentCache cache = cacheOf("0.3.6+2");
        cache.write(SECTION, SECTION_WITH_IMAGES);
        
        assertEquals(Set.of(cache.entryOf(SECTION).getFileName().toString(), cache.imageEntryOf(SECTION, 1).getFileName().toString(),
                cache.imageEntryOf(SECTION, 2).getFileName().toString(), "guide-image-1.png"), fileNames());
    }
    
    @Test
    void open_ok_deletesTheTemporaryFilesOfEndedProcessesOnly() throws Exception {
        Files.writeString(directory.resolve("tmp-100-1.part"), "being written by a running process");
        Files.writeString(directory.resolve("tmp-200-2.part"), "left behind by an ended process");
        
        ConvertedDocumentCache.open(directory, Optional.of("0.3.6+1"), DOCUMENTS, pid -> pid == 100);
        
        assertEquals(Set.of("tmp-100-1.part"), fileNames());
    }
    
    @Test
    void open_ok_neitherReadsNorWritesWithoutABuildId() throws Exception {
        Path cacheDirectory = directory.resolve("documents");
        ConvertedDocumentCache cache = ConvertedDocumentCache.open(cacheDirectory, Optional.empty(), DOCUMENTS, NO_PROCESS_ALIVE);
        
        cache.write(OCL, ConvertedDocument.textOnly("# OCL"));
        
        assertEquals(Optional.empty(), cache.read(OCL));
        assertFalse(Files.exists(cacheDirectory), "Without a build ID, different builds would share the entries, so nothing may be written");
    }
    
    @Test
    void open_ok_deletesNothingWithoutABuildId() throws Exception {
        cacheOf("0.3.6+1").write(OCL, ConvertedDocument.textOnly("# OCL"));
        Set<String> before = fileNames();
        
        ConvertedDocumentCache.open(directory, Optional.empty(), DOCUMENTS, NO_PROCESS_ALIVE);
        
        assertEquals(before, fileNames(), "Without a build ID, no entry can be told to belong to another build");
    }
    
    @Test
    void write_ng_keepsGoingWhenTheDirectoryCannotBeMade() throws Exception {
        Path file = Files.writeString(directory.resolve("a-file"), "");
        ConvertedDocumentCache cache = ConvertedDocumentCache.open(file.resolve("documents"), Optional.of("0.3.6+1"), DOCUMENTS, NO_PROCESS_ALIVE);
        
        assertDoesNotThrow(() -> cache.write(OCL, ConvertedDocument.textOnly("# OCL")), "The caller already has the document, so a cache that cannot be written must not fail the load");
        assertEquals(Optional.empty(), cache.read(OCL));
    }
}

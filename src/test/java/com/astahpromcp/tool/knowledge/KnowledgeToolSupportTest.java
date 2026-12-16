package com.astahpromcp.tool.knowledge;

import com.astahpromcp.info.McpServerInfo;
import com.astahpromcp.tool.knowledge.document.DocumentSource;
import com.astahpromcp.tool.knowledge.outputdto.DocumentDTO;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class KnowledgeToolSupportTest {
    
    // U+1F600, a character outside the BMP: a surrogate pair of two UTF-16 chars
    private static final String EMOJI = "😀";
    
    @Test
    void splitText_ok_leavesASurrogatePairThatMeetsTheLimitToTheNextChunk() {
        String text = "a".repeat(9) + EMOJI + "b";
        
        List<String> chunks = KnowledgeToolSupport.splitText(text, 10);
        
        assertEquals(List.of("a".repeat(9), EMOJI + "b"), chunks);
    }
    
    @Test
    void splitText_ng_rejectsAChunkSizeThatCannotHoldASurrogatePair() {
        assertThrows(IllegalArgumentException.class, () -> KnowledgeToolSupport.splitText("abc", 1));
        assertThrows(IllegalArgumentException.class, () -> KnowledgeToolSupport.splitText("abc", 0));
    }
    
    @Test
    void splitTextWithOverlap_ok_startsACappedOverlapPrefixAfterASurrogatePair() {
        // No line breaks, so the prefix is the tail of the first chunk, and its cap falls between the two chars of the pair
        int cap = KnowledgeToolSupport.CHUNK_OVERLAP_MAX_CHARS;
        String text = "a".repeat(cap - 1) + EMOJI + "b".repeat(cap - 1) + "X";
        
        List<String> chunks = KnowledgeToolSupport.splitTextWithOverlap(text, 2 * cap, 3);
        
        assertEquals(2, chunks.size());
        assertEquals("b".repeat(cap - 1) + "X", chunks.get(1));
    }
    
    @Test
    void chunkAndCache_ok_keepsEveryChunkWellFormedWhereAPairMeetsAChunkBoundary() {
        int chunkSize = KnowledgeToolSupport.MAX_CHUNK_CHARS - KnowledgeToolSupport.CHUNK_OVERLAP_MAX_CHARS;
        int cap = KnowledgeToolSupport.CHUNK_OVERLAP_MAX_CHARS;
        
        // The pair meets the end of the first chunk in one text, and the start of the capped overlap prefix in the other
        for (String text : List.of(
                "a".repeat(chunkSize - 1) + EMOJI + "b",
                "a".repeat(chunkSize - cap - 1) + EMOJI + "b".repeat(cap - 1) + "c")) {
            KnowledgeToolSupport.ContentCache contentCache = new KnowledgeToolSupport.ContentCache();
            
            DocumentDTO result = KnowledgeToolSupport.chunkAndCache(ConvertedDocument.textOnly(text), contentCache);
            
            assertEquals(2, result.totalChunks());
            for (int i = 0; i < result.totalChunks(); i++) {
                String chunk = contentCache.chunk(i).text();
                assertTrue(StandardCharsets.UTF_8.newEncoder().canEncode(chunk), "chunk " + i + " holds half of a surrogate pair");
                assertTrue(text.contains(chunk), "chunk " + i + " should be a continuous part of the document");
                assertTrue(chunk.length() <= KnowledgeToolSupport.MAX_CHUNK_CHARS, "chunk " + i + " is over the budget");
            }
        }
    }
    
    @Test
    void newHttpClient_ok_hasConnectTimeout() {
        HttpClient httpClient = KnowledgeToolSupport.newHttpClient();
        
        assertTrue(httpClient.connectTimeout().isPresent(), "Connect timeout should be configured");
        assertTrue(httpClient.connectTimeout().get().compareTo(Duration.ZERO) > 0,
                "Connect timeout should be a positive duration");
    }
    
    @Test
    void fetchAndParse_ok_setsRequestTimeout() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        @SuppressWarnings("unchecked")
        HttpResponse<String> response = (HttpResponse<String>) mock(HttpResponse.class);
        doReturn(200).when(response).statusCode();
        doReturn("<html><body>guide text</body></html>").when(response).body();
        doReturn(response).when(httpClient).send(any(), any());
        
        KnowledgeToolSupport.FetchResult result = KnowledgeToolSupport.fetchAndParse(httpClient, "http://example.com/guide").join();
        
        ArgumentCaptor<HttpRequest> requestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(requestCaptor.capture(), any());
        assertTrue(requestCaptor.getValue().timeout().isPresent(), "Request timeout should be configured");
        assertTrue(requestCaptor.getValue().timeout().get().compareTo(Duration.ZERO) > 0,
                "Request timeout should be a positive duration");
        
        assertFalse(result.isError(), "A page that was fetched is not a failure");
        assertEquals("guide text", result.text().trim(), "The page body should be converted to Markdown");
    }
    
    @Test
    void fetchAndParse_ng_reportsFailureWithoutTextOnTimeout() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        doThrow(new HttpTimeoutException("request timed out")).when(httpClient).send(any(), any());
        
        KnowledgeToolSupport.FetchResult result = KnowledgeToolSupport.fetchAndParse(httpClient, "http://example.com/guide").join();
        
        assertTrue(result.isError(), "A timed out page is a failure, not content");
        assertNull(result.text(), "A failed page carries no text that could be cached as the document");
        assertTrue(result.error().contains("HTTP timeout"), "The failure should tell the reason");
    }
    
    @Test
    void convertHtmlToMarkdown_ok_keepsMainContentAsMarkdown() {
        String html = "<html><body><nav><a href='/'>menu</a></nav>"
                + "<main><h2>Title</h2><p>Some <b>bold</b> text.</p>"
                + "<textarea>@startuml\nA -> B\n@enduml</textarea></main>"
                + "<footer>copyright</footer></body></html>";
        
        String markdown = KnowledgeToolSupport.convertHtmlToMarkdown(html);
        
        assertTrue(markdown.contains("## Title"), "Headings should be converted to Markdown");
        assertTrue(markdown.contains("**bold**"), "Emphasis should be converted to Markdown");
        assertTrue(markdown.contains("@startuml"), "Textarea content should be kept as a code block");
        assertFalse(markdown.contains("menu"), "Navigation should be removed");
        assertFalse(markdown.contains("copyright"), "Footer should be removed");
    }
    
    @Test
    void unescapeHtmlSpecialChars_ok_restoresOclOperators() {
        String markdown = KnowledgeToolSupport.unescapeHtmlSpecialChars("self.employer-&gt;size() &lt;&gt; 0 &amp;&amp; a &lt;= b");
        
        assertEquals("self.employer->size() <> 0 && a <= b", markdown);
    }
    
    @Test
    void unescapeHtmlSpecialChars_ok_keepsAnEscapedEntityLiteral() {
        String markdown = KnowledgeToolSupport.unescapeHtmlSpecialChars("write &amp;lt; for &lt;");
        
        assertEquals("write &lt; for <", markdown);
    }
    
    @Test
    void sectionOf_ok_keepsTheLinesFromTheFirstHeadingUpToTheNext() throws Exception {
        String markdown = "# 1 Introduction\n\nIntroduction text.\n\n"
                + "# 2 Design\n\nDesign text.\n\n## 2.1 Structure\n\nStructure text.\n\n"
                + "# 3 Implementation\n\nImplementation text.\n";
        
        String section = KnowledgeToolSupport.sectionOf(markdown, new DocumentSource.Section("2 Design", "3 Implementation"), "guide.pdf");
        
        assertEquals("# 2 Design\n\nDesign text.\n\n## 2.1 Structure\n\nStructure text.\n", section);
    }
    
    @Test
    void sectionOf_ok_findsAHeadingOfAnyLevelButNotTheSameTextOutsideAHeading() throws Exception {
        // The table of contents names both headings too, but not as headings
        String markdown = "Contents\n\n2 Design\n\n3 Implementation\n\n"
                + "### 2 Design ###\n\nDesign text.\n\n"
                + "## 3 Implementation\n\nImplementation text.\n";
        
        String section = KnowledgeToolSupport.sectionOf(markdown, new DocumentSource.Section("2 Design", "3 Implementation"), "guide.pdf");
        
        assertEquals("### 2 Design ###\n\nDesign text.\n", section);
    }
    
    @Test
    void sectionOf_ng_failsWhenEitherHeadingIsMissing() {
        DocumentSource.Section section = new DocumentSource.Section("2 Design", "3 Implementation");
        
        IOException noFirst = assertThrows(IOException.class,
                () -> KnowledgeToolSupport.sectionOf("# 3 Implementation\n\nText.\n", section, "guide.pdf"));
        IOException noNext = assertThrows(IOException.class,
                () -> KnowledgeToolSupport.sectionOf("# 2 Design\n\nText.\n", section, "guide.pdf"));
        
        assertTrue(noFirst.getMessage().contains("'2 Design'"), "The failure should name the missing heading");
        assertTrue(noNext.getMessage().contains("'3 Implementation'"), "The failure should name the missing heading");
    }
    
    @Test
    void replaceImageLinksWithMarkers_ok_numbersTheImagesInTheOrderTheTextShowsThem(@TempDir Path conversionDirectory) throws Exception {
        Files.createDirectories(conversionDirectory.resolve("guide_images"));
        Files.write(conversionDirectory.resolve("guide_images/imageFile7.png"), new byte[] {7});
        Files.write(conversionDirectory.resolve("guide_images/imageFile8.png"), new byte[] {8});
        String markdown = "Text.\n\n![](<guide_images/imageFile7.png>)\n\nMore text.\n\n![](guide_images/imageFile8.png)\n";
        
        ConvertedDocument marked = KnowledgeToolSupport.replaceImageLinksWithMarkers(markdown, conversionDirectory);
        
        assertEquals("Text.\n\n[Image 1]\n\nMore text.\n\n[Image 2]\n", marked.markdown());
        assertEquals(2, marked.images().size());
        assertArrayEquals(new byte[] {7}, marked.images().get(0), "The first image the text shows should be image 1");
        assertArrayEquals(new byte[] {8}, marked.images().get(1), "The second image the text shows should be image 2");
    }
    
    @Test
    void replaceImageLinksWithMarkers_ng_rejectsALinkToAFileTheConversionDidNotWrite(@TempDir Path directory) throws Exception {
        Path conversionDirectory = Files.createDirectories(directory.resolve("conversion"));
        Files.write(directory.resolve("outside.png"), new byte[] {1});
        
        assertThrows(IOException.class, () -> KnowledgeToolSupport.replaceImageLinksWithMarkers("![](<../outside.png>)", conversionDirectory),
                "A link out of the conversion directory must not be read");
        assertThrows(IOException.class, () -> KnowledgeToolSupport.replaceImageLinksWithMarkers("![](<guide_images/missing.png>)", conversionDirectory),
                "A marker must not be left without its image");
    }
    
    @Test
    void splitTextWithOverlap_ok_returnsSingleChunkUnchangedWhenTextFitsInOneChunk() {
        String text = "line1\nline2\nline3";
        
        List<String> chunks = KnowledgeToolSupport.splitTextWithOverlap(text, 100, 3);
        
        assertEquals(List.of(text), chunks);
    }
    
    @Test
    void splitTextWithOverlap_ok_prefixesEachChunkWithLastLinesOfPreviousChunk() {
        // 10 lines of 10 characters each (including the newline); chunk size 30 -> base chunks of exactly 3 lines
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            sb.append(String.format("L%d_xxxxxx", i)).append('\n');
        }
        String text = sb.toString();
        
        List<String> chunks = KnowledgeToolSupport.splitTextWithOverlap(text, 30, 3);
        List<String> baseChunks = KnowledgeToolSupport.splitText(text, 30);
        
        assertEquals(baseChunks.size(), chunks.size(), "Overlap should not change the number of chunks");
        assertEquals(baseChunks.get(0), chunks.get(0), "The first chunk should have no overlap prefix");
        for (int i = 1; i < chunks.size(); i++) {
            // Each base chunk is exactly 3 lines, so the overlap is the whole previous base chunk
            assertEquals(baseChunks.get(i - 1) + baseChunks.get(i), chunks.get(i),
                    "Each chunk should start with the last 3 lines of the previous chunk");
        }
    }
    
    @Test
    void splitTextWithOverlap_ok_keepsTextContinuousAcrossMidLineSplit() {
        // Chunk size 25 cuts the 10-character lines mid-line
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            sb.append(String.format("L%d_xxxxxx", i)).append('\n');
        }
        String text = sb.toString();
        
        List<String> chunks = KnowledgeToolSupport.splitTextWithOverlap(text, 25, 3);
        List<String> baseChunks = KnowledgeToolSupport.splitText(text, 25);
        
        for (int i = 1; i < chunks.size(); i++) {
            // The overlap ends exactly where the current base chunk begins, so each chunk
            // must appear verbatim in the original document even when a line was cut mid-way
            assertTrue(text.contains(chunks.get(i)), "Chunk " + i + " should be a continuous part of the document");
            assertTrue(chunks.get(i).endsWith(baseChunks.get(i)), "Chunk " + i + " should end with its own content");
        }
    }
    
    @Test
    void splitTextWithOverlap_ok_usesWholePreviousChunkWhenItHasFewerLinesThanOverlap() {
        String text = "0123456789abcdefghij"; // No newlines, chunk size 10 -> 2 chunks
        
        List<String> chunks = KnowledgeToolSupport.splitTextWithOverlap(text, 10, 3);
        
        assertEquals(2, chunks.size());
        assertEquals("0123456789", chunks.get(0));
        assertEquals("0123456789abcdefghij", chunks.get(1));
    }
    
    @Test
    void splitTextWithOverlap_ok_doesNotCountTrailingNewlineAsALine() {
        String text = "aa\nbb\ncc\ndd\n" // 12 characters -> the first chunk ends exactly at a line break
                + "ee\nff\n";
        
        List<String> chunks = KnowledgeToolSupport.splitTextWithOverlap(text, 12, 3);
        
        assertEquals(2, chunks.size());
        assertEquals("aa\nbb\ncc\ndd\n", chunks.get(0));
        assertEquals("bb\ncc\ndd\nee\nff\n", chunks.get(1));
    }
    
    @Test
    void chunkAndCache_ok_keepsEveryChunkWithinTheResponseBudget() {
        KnowledgeToolSupport.ContentCache contentCache = new KnowledgeToolSupport.ContentCache();
        
        DocumentDTO result = KnowledgeToolSupport.chunkAndCache(ConvertedDocument.textOnly("a".repeat(300000)), contentCache);
        
        assertTrue(result.totalChunks() > 1, "the document has to be large enough to split");
        for (int i = 0; i < result.totalChunks(); i++) {
            int length = contentCache.chunk(i).text().length();
            assertTrue(length <= KnowledgeToolSupport.MAX_CHUNK_CHARS,
                    "chunk " + i + " is " + length + " characters, over the " + KnowledgeToolSupport.MAX_CHUNK_CHARS + " budget");
        }
    }
    
    @Test
    void splitTextWithOverlap_ok_capsTheOverlapPrefixToItsTail() {
        // No line breaks, so the last 3 lines of the first chunk are the whole first chunk
        String text = "a".repeat(4000) + "b".repeat(4000);
        
        List<String> chunks = KnowledgeToolSupport.splitTextWithOverlap(text, 4000, 3);
        
        assertEquals(2, chunks.size());
        assertEquals(KnowledgeToolSupport.CHUNK_OVERLAP_MAX_CHARS + 4000, chunks.get(1).length(),
                "The overlap prefix should be capped");
        assertTrue(text.contains(chunks.get(1)),
                "The capped prefix should be the tail of the previous chunk, so the chunk stays a continuous part of the document");
    }
    
    @Test
    void chunkAndCache_ok_splitsTextAndReplacesContentCache() {
        KnowledgeToolSupport.ContentCache contentCache = new KnowledgeToolSupport.ContentCache();
        KnowledgeToolSupport.chunkAndCache(ConvertedDocument.textOnly("stale chunk"), contentCache);
        String text = "a".repeat(60000); // Larger than the default chunk size, so it splits into two chunks
        
        DocumentDTO result = KnowledgeToolSupport.chunkAndCache(ConvertedDocument.textOnly(text), contentCache);
        
        KnowledgeToolSupport.Chunk cached = contentCache.chunk(0);
        assertEquals(2, cached.totalChunks(), "Stale content should be replaced by the new chunks");
        assertEquals(cached.totalChunks(), result.totalChunks());
        assertEquals(cached.text(), result.firstChunk());
    }
    
    @Test
    void chunkAndCache_ok_storesASingleEmptyChunkForEmptyText() {
        KnowledgeToolSupport.ContentCache contentCache = new KnowledgeToolSupport.ContentCache();
        
        DocumentDTO result = KnowledgeToolSupport.chunkAndCache(ConvertedDocument.textOnly(""), contentCache);
        
        assertEquals(1, result.totalChunks());
        assertEquals("", result.firstChunk());
        assertEquals("", contentCache.chunk(0).text());
    }
    
    @Test
    void contentCache_ok_returnsNoChunkBeforeAnythingIsLoaded() {
        KnowledgeToolSupport.ContentCache contentCache = new KnowledgeToolSupport.ContentCache();
        
        assertFalse(contentCache.isLoaded());
        assertThrows(IllegalStateException.class, () -> contentCache.chunk(0));
    }
    
    @Test
    void contentCache_ng_rejectsAChunkIndexOutsideTheDocument() {
        KnowledgeToolSupport.ContentCache contentCache = new KnowledgeToolSupport.ContentCache();
        KnowledgeToolSupport.chunkAndCache(ConvertedDocument.textOnly("only one chunk"), contentCache);
        
        assertThrows(IllegalArgumentException.class, () -> contentCache.chunk(-1));
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> contentCache.chunk(1));
        
        // The message tells the valid range, so that the caller can correct the index
        assertTrue(exception.getMessage().contains("totalChunks=1"), exception.getMessage());
    }
    
    @Test
    void contentCache_ok_returnsTheImagesAChunkMarksEvenWhereAChunkBoundaryCutsAMarker() {
        int chunkSize = KnowledgeToolSupport.MAX_CHUNK_CHARS - KnowledgeToolSupport.CHUNK_OVERLAP_MAX_CHARS;
        // The first chunk ends in the middle of the marker of image 2, which the overlap prefix of the second chunk makes whole again
        String text = "[Image 1] " + "a".repeat(chunkSize - "[Image 1] ".length() - "[Ima".length()) + "[Image 2] and [Image 3] and [Image 2]";
        KnowledgeToolSupport.ContentCache contentCache = new KnowledgeToolSupport.ContentCache();
        
        DocumentDTO result = KnowledgeToolSupport.chunkAndCache(new ConvertedDocument(text, List.of(new byte[] {1}, new byte[] {2}, new byte[] {3})), contentCache);
        
        assertEquals(2, result.totalChunks());
        assertEquals(List.of(1), contentCache.chunk(0).images().stream().map(KnowledgeToolSupport.DocumentImage::number).toList());
        assertEquals(List.of(2, 3), contentCache.chunk(1).images().stream().map(KnowledgeToolSupport.DocumentImage::number).toList(),
                "Each image should be returned once, in the order the chunk first shows its marker");
        assertArrayEquals(new byte[] {2}, contentCache.chunk(1).images().get(0).png());
    }
    
    @Test
    void contentCache_ok_returnsNoImageForAMarkerWithoutOne() {
        KnowledgeToolSupport.ContentCache withImages = new KnowledgeToolSupport.ContentCache();
        KnowledgeToolSupport.chunkAndCache(new ConvertedDocument("[Image 0] [Image 1] [Image 2]", List.of(new byte[] {1})), withImages);
        KnowledgeToolSupport.ContentCache textOnly = new KnowledgeToolSupport.ContentCache();
        KnowledgeToolSupport.chunkAndCache(ConvertedDocument.textOnly("[Image 1] written as text"), textOnly);
        
        assertEquals(List.of(1), withImages.chunk(0).images().stream().map(KnowledgeToolSupport.DocumentImage::number).toList());
        assertEquals(List.of(), textOnly.chunk(0).images(), "A document without images has no image to return");
    }
    
    // The two profiles share one provider instance and these tools take no Astah lock, so a reload has to be
    // visible as a whole. Reading while another thread reloads must never see an empty or half-filled cache.
    @Test
    void contentCache_ok_staysReadableWhileAnotherThreadReloadsIt() throws Exception {
        KnowledgeToolSupport.ContentCache contentCache = new KnowledgeToolSupport.ContentCache();
        KnowledgeToolSupport.chunkAndCache(ConvertedDocument.textOnly("a".repeat(60000)), contentCache);
        
        AtomicBoolean running = new AtomicBoolean(true);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        
        Thread reader = new Thread(() -> {
            while (running.get()) {
                try {
                    // Each call reads one snapshot. Two calls may land on different reloads, so what has to hold is that neither ever sees the cache empty or half-filled, which is what clearing and refilling a shared list would expose.
                    // chunk throws when it finds the cache empty, so the cache must never be observed empty once it has been loaded
                    KnowledgeToolSupport.Chunk seen = contentCache.chunk(0);
                    assertFalse(seen.text().isEmpty(), "a chunk must never be observed half-written");
                    assertEquals(1, seen.text().chars().distinct().count(),
                            "the first chunk must come from a single reload, not a mix of two");
                    assertFalse(contentCache.chunk(0).text().isEmpty());
                } catch (Throwable t) {
                    failure.compareAndSet(null, t);
                    return;
                }
            }
        });
        reader.start();
        
        for (int i = 0; i < 200; i++) {
            KnowledgeToolSupport.chunkAndCache(ConvertedDocument.textOnly("b".repeat(60000)), contentCache);
            KnowledgeToolSupport.chunkAndCache(ConvertedDocument.textOnly("c".repeat(120000)), contentCache);
        }
        running.set(false);
        reader.join(10_000);
        
        assertNull(failure.get(), () -> "reader observed a broken cache: " + failure.get());
    }
    
    @Test
    void fetchAndParse_ng_reportsFailureWithoutTextOnHttpErrorStatus() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        @SuppressWarnings("unchecked")
        HttpResponse<String> response = (HttpResponse<String>) mock(HttpResponse.class);
        doReturn(403).when(response).statusCode();
        doReturn(response).when(httpClient).send(any(), any());
        
        KnowledgeToolSupport.FetchResult result = KnowledgeToolSupport.fetchAndParse(httpClient, "http://example.com/guide").join();
        
        assertTrue(result.isError(), "A rejected page is a failure, not content");
        assertNull(result.text(), "A failed page carries no text that could be cached as the document");
        assertTrue(result.error().contains("403"), "The failure should tell the status code");
    }
    
    @Test
    void fetchAllOrFail_ok_joinsEveryPage() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        @SuppressWarnings("unchecked")
        HttpResponse<String> response = (HttpResponse<String>) mock(HttpResponse.class);
        doReturn(200).when(response).statusCode();
        doReturn("<html><body>page text</body></html>").when(response).body();
        doReturn(response).when(httpClient).send(any(), any());
        
        String document = KnowledgeToolSupport.fetchAllOrFail(httpClient,
                List.of("http://example.com/a", "http://example.com/b"), "test guide");
        
        assertEquals(2, document.split("page text", -1).length - 1, "Every page should be part of the document");
    }
    
    @Test
    void fetchAllOrFail_ng_failsWithoutTextWhenOnePageFails() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        @SuppressWarnings("unchecked")
        HttpResponse<String> ok = (HttpResponse<String>) mock(HttpResponse.class);
        doReturn(200).when(ok).statusCode();
        doReturn("<html><body>page text</body></html>").when(ok).body();
        @SuppressWarnings("unchecked")
        HttpResponse<String> unavailable = (HttpResponse<String>) mock(HttpResponse.class);
        doReturn(503).when(unavailable).statusCode();
        // Answered by URL: the pages are fetched in parallel, so the order the stub is called in is not fixed.
        doAnswer(invocation -> {
            HttpRequest request = invocation.getArgument(0);
            return request.uri().toString().endsWith("/b") ? unavailable : ok;
        }).when(httpClient).send(any(), any());
        
        IOException failure = assertThrows(IOException.class, () -> KnowledgeToolSupport.fetchAllOrFail(httpClient,
                List.of("http://example.com/a", "http://example.com/b"), "test guide"));
        
        assertTrue(failure.getMessage().contains("503"), "The failure should tell why the page could not be fetched");
        assertTrue(failure.getMessage().contains("http://example.com/b"), "The failure should name the failed page");
    }
    
    @Test
    void fetchAllOrFail_ng_failsWhenThereIsNoUrl() {
        HttpClient httpClient = mock(HttpClient.class);
        
        assertThrows(IOException.class, () -> KnowledgeToolSupport.fetchAllOrFail(httpClient, List.of(" "), "test guide"),
                "An empty URL list must not be loaded as an empty document");
    }
    
    @Test
    void chunkAndCache_ok_putsTheNoticeInFrontOfEveryChunkWithinTheBudget() {
        String notice = ConvertedDocument.notice("Excerpt of https://example.com/spec.pdf", "n".repeat(8000));
        String text = "line of the specification\n".repeat(10000);
        KnowledgeToolSupport.ContentCache contentCache = new KnowledgeToolSupport.ContentCache();
        
        DocumentDTO result = KnowledgeToolSupport.chunkAndCache(new ConvertedDocument(text, List.of(), notice), contentCache);
        
        assertTrue(result.totalChunks() > 1, "The text should need more than one chunk");
        for (int i = 0; i < result.totalChunks(); i++) {
            String chunk = contentCache.chunk(i).text();
            assertTrue(chunk.startsWith(notice + "\n\n"), "chunk " + i + " does not start with the notice");
            assertTrue(chunk.length() <= KnowledgeToolSupport.MAX_CHUNK_CHARS, "chunk " + i + " is " + chunk.length() + " characters, over the budget");
            assertTrue(chunk.length() > notice.length() + 2, "chunk " + i + " holds nothing but the notice");
        }
    }
    
    @Test
    void chunkAndCache_ng_rejectsANoticeThatWouldTakeUpTooMuchOfEachChunk() {
        String notice = ConvertedDocument.notice("Excerpt", "n".repeat(KnowledgeToolSupport.MAX_NOTICE_CHARS));
        
        assertThrows(IllegalArgumentException.class,
                () -> KnowledgeToolSupport.chunkAndCache(new ConvertedDocument("text", List.of(), notice), new KnowledgeToolSupport.ContentCache()));
    }
    
    @Test
    void openUrlStream_ok_namesThisServerAsTheUserAgent() throws Exception {
        // www.omg.org answers Java's default User-Agent with HTTP 403, so the PDF download must name this server instead
        AtomicReference<String> userAgent = new AtomicReference<>();
        byte[] body = "%PDF-".getBytes(StandardCharsets.ISO_8859_1);
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/spec.pdf", exchange -> {
            userAgent.set(exchange.getRequestHeaders().getFirst("User-Agent"));
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        try {
            String url = "http://" + InetAddress.getLoopbackAddress().getHostAddress() + ":" + server.getAddress().getPort() + "/spec.pdf";
            
            try (InputStream in = KnowledgeToolSupport.openUrlStream(url)) {
                assertArrayEquals(body, in.readAllBytes());
            }
            
            assertEquals(McpServerInfo.userAgent(), userAgent.get());
        
        } finally {
            server.stop(0);
        }
    }
}

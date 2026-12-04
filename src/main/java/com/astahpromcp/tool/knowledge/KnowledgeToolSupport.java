package com.astahpromcp.tool.knowledge;

import com.astahpromcp.config.McpServerConfig;
import com.astahpromcp.tls.emudhra.EmudhraWorkaround;
import com.astahpromcp.tool.knowledge.outputdto.DocumentDTO;
import com.vladsch.flexmark.html2md.converter.FlexmarkHtmlConverter;
import com.vladsch.flexmark.util.data.MutableDataSet;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.opendataloader.pdf.api.Config;
import org.opendataloader.pdf.api.OpenDataLoaderPDF;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URLConnection;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

@Slf4j
public class KnowledgeToolSupport {
    
    static final int MAX_CHUNK_CHARS = 49152; // Characters 48KB (48 * 1024)
    
    static final int CHUNK_OVERLAP_MAX_CHARS = 2048; // Characters 2KB (2 * 1024)
    
    private static final int CHUNK_SIZE = MAX_CHUNK_CHARS - CHUNK_OVERLAP_MAX_CHARS; // Characters, before the overlap prefix is added
    private static final int CHUNK_OVERLAP_LINES = 3; // Lines of the previous chunk repeated at the start of the next chunk
    
    // Reusable, thread-safe HTML-to-Markdown converter
    private static final FlexmarkHtmlConverter HTML_TO_MARKDOWN_CONVERTER = FlexmarkHtmlConverter.builder(
            new MutableDataSet().set(FlexmarkHtmlConverter.SETEXT_HEADINGS, false)).build();
    
    // Creates an HttpClient for fetching knowledge documents, with a bounded connect timeout
    public static HttpClient newHttpClient() {
        HttpClient.Builder builder = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(McpServerConfig.KNOWLEDGE_FETCH_CONNECT_TIMEOUT_SECONDS))
                .followRedirects(HttpClient.Redirect.NORMAL);
        EmudhraWorkaround.apply(builder); // EMUDHRA-WORKAROUND
        return builder.build();
    }
    
    // Opens a stream to the given URL with bounded connect and read timeouts
    public static InputStream openUrlStream(String urlString) throws IOException {
        URLConnection connection = URI.create(urlString).toURL().openConnection();
        EmudhraWorkaround.apply(connection); // EMUDHRA-WORKAROUND
        connection.setConnectTimeout((int) TimeUnit.SECONDS.toMillis(McpServerConfig.KNOWLEDGE_FETCH_CONNECT_TIMEOUT_SECONDS));
        connection.setReadTimeout((int) TimeUnit.SECONDS.toMillis(McpServerConfig.KNOWLEDGE_FETCH_REQUEST_TIMEOUT_SECONDS));
        return connection.getInputStream();
    }
    
    // Converts a PDF file to Markdown using OpenDataLoader PDF and saves it as <outputBaseName>.md in the output directory.
    public static String convertPdfToMarkdown(Path pdfFile, Path outputDirectory, String outputBaseName) throws IOException {
        return convertPdfToMarkdown(pdfFile, outputDirectory, outputBaseName, "");
    }
    
    // As above, but converts only the pages in pageSelection, such as "145-226,307-354" (physical pages counted from 1).
    public static synchronized String convertPdfToMarkdown(Path pdfFile, Path outputDirectory, String outputBaseName, String pageSelection) throws IOException {
        Files.createDirectories(outputDirectory);
        // The converter writes into a directory of its own, so that it never overwrites <outputBaseName>.md itself, as it would if the PDF were named <outputBaseName>.pdf
        Path conversionDirectory = Files.createTempDirectory(outputDirectory, outputBaseName + "-conversion-");
        try {
            Config config = new Config();
            config.setOutputFolder(conversionDirectory.toString());
            config.setGenerateMarkdown(true);
            config.setGenerateJSON(false);
            config.setImageOutput(Config.IMAGE_OUTPUT_OFF);
            if (!pageSelection.isEmpty()) {
                config.setPages(pageSelection);
            }
            OpenDataLoaderPDF.processFile(pdfFile.toString(), config);

            // OpenDataLoader PDF names the output <pdfBaseName>.md
            String pdfFileName = pdfFile.getFileName().toString();
            String generatedName = pdfFileName.replaceAll("(?i)\\.pdf$", "") + ".md";
            Path generatedPath = conversionDirectory.resolve(generatedName);
            String markdown = unescapeHtmlSpecialChars(Files.readString(generatedPath, StandardCharsets.UTF_8));

            // OpenDataLoader PDF skips selected pages that the PDF does not have without telling, so an empty result is the only sign of a wrong selection
            if (!pageSelection.isEmpty() && markdown.isBlank()) {
                throw new IOException("No text was extracted from pages " + pageSelection + " of " + pdfFileName + ". The pages may be beyond the last page of the PDF.");
            }

            // Written back so that the saved file holds the same text this method returns, and only then renamed to <outputBaseName>.md, so that a reader of that file never sees half of it
            Files.writeString(generatedPath, markdown, StandardCharsets.UTF_8);
            Path outputPath = outputDirectory.resolve(outputBaseName + ".md");
            Files.move(generatedPath, outputPath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            log.info("Markdown saved to file: {}", outputPath.toAbsolutePath());

            return markdown;

        } finally {
            deleteDirectoryQuietly(conversionDirectory);
        }
    }

    // Deletes the directory and everything in it. A failure is logged and not thrown, so that it never hides the outcome of the conversion.
    private static void deleteDirectoryQuietly(Path directory) {
        try (Stream<Path> paths = Files.walk(directory)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        } catch (IOException e) {
            log.warn("Failed to delete the conversion directory {}", directory, e);
        }
    }
    
    // Reverts the escaping OpenDataLoader PDF applies to '<', '>' and '&' for HTML renderers.
    // The Markdown reaches the MCP client as plain text, where the entities would corrupt expressions such as OCL's '->'.
    // '&amp;' goes last, so that an escaped entity such as "&amp;lt;" comes back as the literal "&lt;" rather than '<'.
    static String unescapeHtmlSpecialChars(String markdown) {
        return markdown.replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
    }
    
    // Converts PDF bytes to Markdown via a temporary PDF file in the output directory
    public static String convertPdfToMarkdown(byte[] pdfBytes, Path outputDirectory, String outputBaseName) throws IOException {
        return convertPdfToMarkdown(pdfBytes, outputDirectory, outputBaseName, "");
    }
    
    // As above, but converts only the pages in pageSelection; an empty pageSelection converts the whole document
    public static String convertPdfToMarkdown(byte[] pdfBytes, Path outputDirectory, String outputBaseName, String pageSelection) throws IOException {
        Files.createDirectories(outputDirectory);
        // A name of its own, so that two conversions into the same directory never overwrite or delete each other's PDF
        Path pdfPath = Files.createTempFile(outputDirectory, outputBaseName + "-", ".pdf");
        try {
            Files.write(pdfPath, pdfBytes);
            return convertPdfToMarkdown(pdfPath, outputDirectory, outputBaseName, pageSelection);
        } finally {
            deleteFileQuietly(pdfPath);
        }
    }

    // Deletes the file if it exists. A failure is logged and not thrown, so that it never hides the outcome of the conversion.
    private static void deleteFileQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            log.warn("Failed to delete the temporary file {}", file, e);
        }
    }
    
    // Splits the text into chunks of at most chunkSize UTF-16 chars, never between the two chars of a surrogate pair.
    public static List<String> splitText(String text, int chunkSize) {
        // A chunk of one char could not hold a pair, and a chunk of none would never get past the start of the text
        if (chunkSize < 2) {
            throw new IllegalArgumentException("The chunk size must be at least 2, but was " + chunkSize + ".");
        }
        if (text == null || text.isEmpty()) {
            return new ArrayList<>();
        }
        
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(text.length(), start + chunkSize);
            if (splitsSurrogatePair(text, end)) {
                end--;
            }
            chunks.add(text.substring(start, end));
            start = end;
        }
        
        return chunks;
    }
    
    // Splits the text into chunks with overlap
    public static List<String> splitTextWithOverlap(String text, int chunkSize, int overlapLines) {
        List<String> chunks = splitText(text, chunkSize);
        if (chunks.size() <= 1 || overlapLines <= 0) {
            return chunks;
        }
        
        List<String> overlappedChunks = new ArrayList<>(chunks.size());
        overlappedChunks.add(chunks.get(0));
        for (int i = 1; i < chunks.size(); i++) {
            overlappedChunks.add(overlapPrefix(chunks.get(i - 1), overlapLines) + chunks.get(i));
        }
        
        return overlappedChunks;
    }
    
    // Returns the overlap to put in front of the next chunk: the last `overlapLines` lines of the previous chunk,
    private static String overlapPrefix(String previousChunk, int overlapLines) {
        String overlap = lastLines(previousChunk, overlapLines);
        if (overlap.length() <= CHUNK_OVERLAP_MAX_CHARS) {
            return overlap;
        }
        
        // A cap that falls inside a surrogate pair starts the prefix after the pair rather than before it, so the prefix stays within the cap
        int start = overlap.length() - CHUNK_OVERLAP_MAX_CHARS;
        if (splitsSurrogatePair(overlap, start)) {
            start++;
        }
        return overlap.substring(start);
    }
    
    // Whether cutting the text in front of the char at index would separate the two chars of a surrogate pair
    private static boolean splitsSurrogatePair(String text, int index) {
        return index > 0 && index < text.length() && Character.isSurrogatePair(text.charAt(index - 1), text.charAt(index));
    }
    
    // Returns the last `lineCount` lines of the text
    private static String lastLines(String text, int lineCount) {
        int index = text.endsWith("\n") ? text.length() - 1 : text.length();
        for (int i = 0; i < lineCount; i++) {
            int newlineIndex = text.lastIndexOf('\n', index - 1);
            if (newlineIndex < 0) {
                return text;
            }
            index = newlineIndex;
        }
        return text.substring(index + 1);
    }
    
    // A loaded document, held as one immutable list that is replaced as a whole.
    public static final class ContentCache {
        
        private volatile List<String> chunks = List.of();
        
        // Whether the document has been loaded yet
        public boolean isLoaded() {
            return !chunks.isEmpty();
        }
        
        // The shape of the loaded document, or null when nothing is loaded.
        // Read from a single snapshot, so the count and the first chunk always describe the same document.
        public DocumentDTO describe() {
            List<String> snapshot = chunks;
            if (snapshot.isEmpty()) {
                return null;
            }
            return new DocumentDTO(snapshot.size(), snapshot.get(0));
        }
        
        // One chunk of the loaded document, read from a single snapshot
        public String chunkAt(int index) {
            List<String> snapshot = chunks;
            if (snapshot.isEmpty()) {
                throw new IllegalStateException("The document has not been loaded yet.");
            }
            if (index < 0 || index >= snapshot.size()) {
                throw new IllegalArgumentException("Invalid chunk index: " + index + ". The valid range is 0 to " + (snapshot.size() - 1) + " (totalChunks=" + snapshot.size() + ").");
            }
            return snapshot.get(index);
        }
        
        private void replace(List<String> newChunks) {
            chunks = List.copyOf(newChunks);
        }
    }
    
    // Splits text into overlapping chunks and replaces the contents of contentCache with them.
    public static DocumentDTO chunkAndCache(String text, ContentCache contentCache) {
        List<String> chunks = splitTextWithOverlap(text, CHUNK_SIZE, CHUNK_OVERLAP_LINES);
        if (chunks.isEmpty()) {
            chunks.add(""); // Ensure there is at least one empty chunk
        }
        
        contentCache.replace(chunks);
        
        return new DocumentDTO(chunks.size(), chunks.get(0));
    }
    
    public static List<String> readUrlsFromResource(Class<?> clazz, String resourceName) throws IOException {
        List<String> urls = new ArrayList<>();
        try (InputStream is = clazz.getClassLoader().getResourceAsStream(resourceName)) {
            if (is == null) {
                throw new IOException("Resource not found: " + resourceName);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String url = line.trim();
                    if (!url.isEmpty()) {
                        urls.add(url);
                    }
                }
            }
        }
        
        return urls;
    }
    
    public static String convertHtmlToMarkdown(String html) {
        Document document = Jsoup.parse(html);
        document.select("script, style, nav, header, footer, aside").remove();
        // Documentation pages often present code examples in editable textareas; treat them as code blocks
        for (Element textarea : document.select("textarea")) {
            textarea.tagName("pre");
        }
        Element content = document.selectFirst("main");
        if (content == null) {
            content = document.selectFirst("article");
        }
        if (content == null) {
            content = document.body();
        }
        String contentHtml = content != null ? content.outerHtml() : html;
        
        try {
            return HTML_TO_MARKDOWN_CONVERTER.convert(contentHtml);
        } catch (Throwable e) {
            log.warn("Failed to convert HTML to Markdown, falling back to plain text extraction: {}", e.toString());
            return Jsoup.parse(contentHtml).text();
        }
    }
    
    // The outcome of fetching one page: either its text or the reason it could not be fetched.
    // Kept apart so that a failure can never travel on as page content and be cached as a loaded document.
    public record FetchResult(String url, String text, String error) {
        
        static FetchResult ok(String url, String text) {
            return new FetchResult(url, text, null);
        }
        
        static FetchResult error(String url, String reason) {
            return new FetchResult(url, null, reason);
        }
        
        public boolean isError() {
            return error != null;
        }
    }
    
    public static CompletableFuture<FetchResult> fetchAndParse(HttpClient httpClient, String urlString) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(urlString))
                        .timeout(Duration.ofSeconds(McpServerConfig.KNOWLEDGE_FETCH_REQUEST_TIMEOUT_SECONDS))
                        .header("User-Agent", "Java HttpClient Bot")
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                
                // Check HTTP status code
                int statusCode = response.statusCode();
                if (statusCode == 403) {
                    log.warn("HTTP 403 Forbidden error when fetching {}: Access denied", urlString);
                    return FetchResult.error(urlString, "HTTP 403 Forbidden");
                } else if (statusCode == 429) {
                    log.warn("HTTP 429 Too Many Requests error when fetching {}: Rate limit exceeded", urlString);
                    return FetchResult.error(urlString, "HTTP 429 Too Many Requests");
                } else if (statusCode >= 400) {
                    log.warn("HTTP error when fetching {}: Status code {}", urlString, statusCode);
                    return FetchResult.error(urlString, "HTTP " + statusCode);
                }
                
                return FetchResult.ok(urlString, convertHtmlToMarkdown(response.body()));
                
            } catch (ConnectException e) {
                log.warn("Connection error when fetching {}: {}", urlString, e.getMessage());
                return FetchResult.error(urlString, "Connection failed");
            } catch (SocketTimeoutException e) {
                log.warn("Socket timeout error when fetching {}: {}", urlString, e.getMessage());
                return FetchResult.error(urlString, "Socket timeout");
            } catch (HttpTimeoutException e) {
                log.warn("HTTP timeout error when fetching {}: {}", urlString, e.getMessage());
                return FetchResult.error(urlString, "HTTP timeout");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("Request interrupted when fetching {}: {}", urlString, e.getMessage());
                return FetchResult.error(urlString, "Request interrupted");
            } catch (Exception e) {
                log.warn("Failed to fetch or parse {}: {}", urlString, e.getMessage());
                return FetchResult.error(urlString, String.valueOf(e));
            }
        });
    }
    
    // Fetches every page in parallel and joins them into one document.
    // All or nothing: a single failed page fails the whole load, so a transient network failure is never kept as a loaded
    // document and the next call to the tool fetches again. Returning here means every page was fetched.
    public static String fetchAllOrFail(HttpClient httpClient, List<String> urls, String documentName) throws IOException {
        List<CompletableFuture<FetchResult>> futures = urls.stream()
                .filter(url -> !url.trim().isEmpty())
                .map(url -> fetchAndParse(httpClient, url))
                .toList();
        
        List<FetchResult> results = CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> futures.stream().map(CompletableFuture::join).toList())
                .join();
        
        if (results.isEmpty()) {
            throw new IOException(String.format("No page to fetch for %s: the URL list is empty.", documentName));
        }
        
        List<String> failures = results.stream()
                .filter(FetchResult::isError)
                .map(result -> result.url() + " (" + result.error() + ")")
                .toList();
        
        if (!failures.isEmpty()) {
            String message = String.format(
                    "Failed to fetch %d of %d pages of %s, so none of it was loaded. Call this tool again once the connection is back. Failed pages: %s",
                    failures.size(), results.size(), documentName, String.join(", ", failures));
            log.warn(message);
            throw new IOException(message);
        }
        
        StringBuilder allTextContent = new StringBuilder();
        for (FetchResult result : results) {
            allTextContent.append(result.text()).append(System.lineSeparator()).append(System.lineSeparator());
        }
        
        return allTextContent.toString();
    }
}

package com.astahpromcp.tool.knowledge;

import com.astahpromcp.config.McpServerConfig;
import com.astahpromcp.info.McpServerInfo;
import com.astahpromcp.tls.emudhra.EmudhraWorkaround;
import com.astahpromcp.tool.knowledge.document.DocumentSource;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Slf4j
public class KnowledgeToolSupport {
    
    static final int MAX_CHUNK_CHARS = 49152; // Characters 48KB (48 * 1024)
    
    static final int CHUNK_OVERLAP_MAX_CHARS = 2048; // Characters 2KB (2 * 1024)
    
    private static final int CHUNK_SIZE = MAX_CHUNK_CHARS - CHUNK_OVERLAP_MAX_CHARS; // Characters, before the overlap prefix is added
    private static final int CHUNK_OVERLAP_LINES = 3; // Lines of the previous chunk repeated at the start of the next chunk
    
    static final int MAX_NOTICE_CHARS = 16384; // Characters 16KB (16 * 1024) that the notice of a document may take up in each chunk
    
    // Reusable, thread-safe HTML-to-Markdown converter
    private static final FlexmarkHtmlConverter HTML_TO_MARKDOWN_CONVERTER = FlexmarkHtmlConverter.builder(
            new MutableDataSet().set(FlexmarkHtmlConverter.SETEXT_HEADINGS, false)).build();
    
    // A Markdown heading line, such as "## 6.6.1 Module": its text is group 1, without the '#' marks around it
    private static final Pattern MARKDOWN_HEADING = Pattern.compile("^ {0,3}#{1,6}[ \\t]+(.*?)(?:[ \\t]+#+)?[ \\t]*$");
    
    // An image link as OpenDataLoader PDF writes it, such as ![](<document_images/imageFile1.png>): its target is group 1 or group 2
    private static final Pattern MARKDOWN_IMAGE_LINK = Pattern.compile("!\\[[^\\]\\n]*\\]\\((?:<([^>\\n]+)>|([^)\\s]+))\\)");
    
    private static final int LEAKED_STREAM_RELEASE_ATTEMPTS = 5; // Garbage collections tried before the temporary PDF is left undeleted
    private static final long LEAKED_STREAM_RELEASE_WAIT_MILLIS = 100; // Milliseconds waited after each garbage collection
    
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
        connection.setRequestProperty("User-Agent", McpServerInfo.userAgent());
        connection.setConnectTimeout((int) TimeUnit.SECONDS.toMillis(McpServerConfig.KNOWLEDGE_FETCH_CONNECT_TIMEOUT_SECONDS));
        connection.setReadTimeout((int) TimeUnit.SECONDS.toMillis(McpServerConfig.KNOWLEDGE_FETCH_REQUEST_TIMEOUT_SECONDS));
        return connection.getInputStream();
    }
    
    // Converts a PDF file to Markdown using OpenDataLoader PDF and saves it as <outputBaseName>.md in the output directory.
    public static String convertPdfToMarkdown(Path pdfFile, Path outputDirectory, String outputBaseName) throws IOException {
        return convertPdfToMarkdown(pdfFile, outputDirectory, outputBaseName, "");
    }
    
    // As above, but converts only the pages in pageSelection, such as "145-226,307-354" (physical pages counted from 1).
    public static String convertPdfToMarkdown(Path pdfFile, Path outputDirectory, String outputBaseName, String pageSelection) throws IOException {
        return convertPdf(pdfFile, outputDirectory, outputBaseName, pageSelection, Optional.empty(), false, Optional.empty()).markdown();
    }
    
    // Converts the pages the document names, keeps only its section when it names one, keeps its images when it asks for them,
    // and puts its notice in front of the text when it names the pages of one.
    public static ConvertedDocument convertPdf(byte[] pdfBytes, Path outputDirectory, DocumentSource.Pdf pdf) throws IOException {
        Files.createDirectories(outputDirectory);
        // A name of its own, so that two conversions into the same directory never overwrite or delete each other's PDF
        Path pdfPath = Files.createTempFile(outputDirectory, pdf.outputBaseName() + "-", ".pdf");
        try {
            Files.write(pdfPath, pdfBytes);
            Optional<NoticeRequest> noticeRequest = pdf.notice().map(notice -> new NoticeRequest(notice, sourceStatementOf(pdf, notice)));
            return convertPdf(pdfPath, outputDirectory, pdf.outputBaseName(), pdf.pageSelection(), pdf.section(), pdf.images(), noticeRequest);
        } finally {
            if (pdf.images()) {
                deleteFileHeldByALeakedStream(pdfPath);
            } else {
                deleteFileQuietly(pdfPath);
            }
        }
    }
    
    // Deletes the PDF of a conversion that wrote images
    private static void deleteFileHeldByALeakedStream(Path file) {
        IOException lastFailure = null;
        for (int attempt = 0; attempt <= LEAKED_STREAM_RELEASE_ATTEMPTS; attempt++) {
            if (attempt > 0) {
                System.gc();
                try {
                    Thread.sleep(LEAKED_STREAM_RELEASE_WAIT_MILLIS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            try {
                Files.deleteIfExists(file);
                return;
            } catch (IOException e) {
                lastFailure = e;
            }
        }
        log.warn("Failed to delete the temporary file {}", file, lastFailure);
    }
    
    // The pages of the notice of a PDF, with the statement of where the text comes from that goes in front of the notice
    private record NoticeRequest(DocumentSource.Notice notice, String sourceStatement) {
    }
    
    // Names the PDF and the pages the text comes from, so that a reader of any copy can find the document it is a part of
    private static String sourceStatementOf(DocumentSource.Pdf pdf, DocumentSource.Notice notice) {
        String pages = pdf.pages().isEmpty() ? "" : " (pages " + pdf.pageSelection() + ")";
        return "This text is an excerpt" + pages + " of the PDF at " + pdf.url() + ", converted to Markdown" + (pdf.images() ? "" : " without its figures") + "."
                + " The copyright notice and the permission notice of that PDF, on its pages " + notice.pageSelection() + ", are reproduced below as the PDF states them.";
    }
    
    private static synchronized ConvertedDocument convertPdf(
            Path pdfFile,
            Path outputDirectory,
            String outputBaseName,
            String pageSelection,
            Optional<DocumentSource.Section> section,
            boolean withImages,
            Optional<NoticeRequest> noticeRequest) throws IOException {
        
        Files.createDirectories(outputDirectory);
        // The converter writes into a directory of its own, so that it never overwrites <outputBaseName>.md itself, as it would if the PDF were named <outputBaseName>.pdf
        Path conversionDirectory = Files.createTempDirectory(outputDirectory, outputBaseName + "-conversion-");
        try {
            // The notice first, so that a PDF whose notice is not where the document says fails before its long text is converted
            String notice = "";
            if (noticeRequest.isPresent()) {
                notice = noticeOf(pdfFile, Files.createDirectories(conversionDirectory.resolve("notice")), noticeRequest.get());
            }
            ConvertedDocument text = extract(pdfFile, Files.createDirectories(conversionDirectory.resolve("text")), pageSelection, section, withImages);
            ConvertedDocument document = new ConvertedDocument(text.markdown(), text.images(), notice);

            // The images before the Markdown, so that a reader who finds the Markdown also finds the images it marks
            for (int i = 0; i < document.images().size(); i++) {
                Files.write(outputDirectory.resolve(outputBaseName + "-image-" + (i + 1) + ".png"), document.images().get(i));
            }
            // Written in the conversion directory and only then renamed to <outputBaseName>.md, so that a reader of that file never sees half of it.
            // The file holds the notice in front of the text, since it is a copy of the document too.
            Path generatedPath = conversionDirectory.resolve(outputBaseName + ".md");
            Files.writeString(generatedPath, document.fileText(), StandardCharsets.UTF_8);
            Path outputPath = outputDirectory.resolve(outputBaseName + ".md");
            Files.move(generatedPath, outputPath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            log.info("Markdown saved to file: {}", outputPath.toAbsolutePath());

            return document;

        } finally {
            deleteDirectoryQuietly(conversionDirectory);
        }
    }

    // The notice of the PDF: the statement of where the text comes from, then the text of the pages that hold the notice.
    private static String noticeOf(Path pdfFile, Path conversionDirectory, NoticeRequest request) throws IOException {
        DocumentSource.Notice notice = request.notice();
        String text = extract(pdfFile, conversionDirectory, notice.pageSelection(), Optional.empty(), false).markdown();
        if (!normalizeSpaces(text).contains(normalizeSpaces(notice.requiredText()))) {
            throw new IOException("Pages " + notice.pageSelection() + " of " + pdfFile.getFileName() + " do not hold '" + notice.requiredText()
                    + "', so they are not the copyright notice and permission notice of the document. The pages may be wrong, or the PDF may not be the document.");
        }
        return ConvertedDocument.notice(request.sourceStatement(), text);
    }
    
    // The text of the selected pages, only the section of them when one is named, with the images they show when they are asked for
    private static ConvertedDocument extract(
            Path pdfFile,
            Path conversionDirectory,
            String pageSelection,
            Optional<DocumentSource.Section> section,
            boolean withImages) throws IOException {
        
        Config config = new Config();
        config.setOutputFolder(conversionDirectory.toString());
        config.setGenerateMarkdown(true);
        config.setGenerateJSON(false);
        if (withImages) {
            // Each image is written to a file of its own and linked from the Markdown where it appears
            config.setImageOutput(Config.IMAGE_OUTPUT_EXTERNAL);
            config.setImageFormat(Config.IMAGE_FORMAT_PNG);
        } else {
            config.setImageOutput(Config.IMAGE_OUTPUT_OFF);
        }
        if (!pageSelection.isEmpty()) {
            config.setPages(pageSelection);
        }
        OpenDataLoaderPDF.processFile(pdfFile.toString(), config);
        
        // OpenDataLoader PDF names the output <pdfBaseName>.md
        String pdfFileName = pdfFile.getFileName().toString();
        String generatedName = pdfFileName.replaceAll("(?i)\\.pdf$", "") + ".md";
        String markdown = unescapeHtmlSpecialChars(Files.readString(conversionDirectory.resolve(generatedName), StandardCharsets.UTF_8));
        
        // OpenDataLoader PDF skips selected pages that the PDF does not have without telling, so an empty result is the only sign of a wrong selection
        if (!pageSelection.isEmpty() && markdown.isBlank()) {
            throw new IOException("No text was extracted from pages " + pageSelection + " of " + pdfFileName + ". The pages may be beyond the last page of the PDF.");
        }
        
        // The section first, so that the images outside it are neither read nor numbered
        if (section.isPresent()) {
            markdown = sectionOf(markdown, section.get(), pdfFileName);
        }
        if (withImages) {
            return replaceImageLinksWithMarkers(markdown, conversionDirectory);
        }
        return ConvertedDocument.textOnly(markdown);
    }
    
    // The lines from the heading the section names first up to, but not including, the heading it names next.
    static String sectionOf(String markdown, DocumentSource.Section section, String pdfFileName) throws IOException {
        List<String> lines = markdown.lines().toList();
        
        int first = indexOfHeading(lines, section.firstHeading(), 0);
        if (first < 0) {
            throw new IOException("The heading '" + section.firstHeading() + "' was not found in the converted pages of " + pdfFileName + ". The pages or the heading may be wrong.");
        }
        int next = indexOfHeading(lines, section.nextHeading(), first + 1);
        if (next < 0) {
            throw new IOException("The heading '" + section.nextHeading() + "' was not found after the heading '" + section.firstHeading() + "' in the converted pages of " + pdfFileName + ". The pages or the heading may be wrong.");
        }
        
        // LF whatever the OS, so that a document reads, and is chunked, the same everywhere
        return String.join("\n", lines.subList(first, next)).stripTrailing() + "\n";
    }
    
    // The index of the first line at or after start that is a heading with the given text, or -1 when there is none
    private static int indexOfHeading(List<String> lines, String headingText, int start) {
        String wanted = normalizeSpaces(headingText);
        for (int i = start; i < lines.size(); i++) {
            Matcher heading = MARKDOWN_HEADING.matcher(lines.get(i));
            if (heading.matches() && normalizeSpaces(heading.group(1)).equals(wanted)) {
                return i;
            }
        }
        return -1;
    }
    
    private static String normalizeSpaces(String text) {
        return text.strip().replaceAll("\\s+", " ");
    }
    
    // Replaces each image link with the marker [Image <number>], numbering the images in the order the text shows them, and reads the image each link names.
    static ConvertedDocument replaceImageLinksWithMarkers(String markdown, Path conversionDirectory) throws IOException {
        Path root = conversionDirectory.toAbsolutePath().normalize();
        List<byte[]> images = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        Matcher link = MARKDOWN_IMAGE_LINK.matcher(markdown);
        while (link.find()) {
            String target = link.group(1) != null ? link.group(1) : link.group(2);
            Path image = root.resolve(target).normalize();
            if (!image.startsWith(root) || !Files.isRegularFile(image)) {
                throw new IOException("The converted Markdown links an image that the conversion did not write: " + target);
            }
            images.add(Files.readAllBytes(image));
            link.appendReplacement(text, Matcher.quoteReplacement(ConvertedDocument.imageMarker(images.size())));
        }
        link.appendTail(text);
        
        return new ConvertedDocument(text.toString(), images);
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
    
    // An image of a loaded document, with the number of the marker [Image <number>] that stands for it in the text
    public record DocumentImage(int number, byte[] png) {
    }
    
    // One chunk of a loaded document, with the images whose markers it holds, in the order the chunk first shows them
    public record Chunk(int totalChunks, String text, List<DocumentImage> images) {
    }
    
    // A loaded document, held as one immutable snapshot that is replaced as a whole.
    public static final class ContentCache {
        
        // The chunks and the images of one document, so that a chunk is never read together with the images of another
        private record Contents(List<String> chunks, List<byte[]> images) {
        }
        
        private volatile Contents contents = new Contents(List.of(), List.of());
        
        // Whether the document has been loaded yet
        public boolean isLoaded() {
            return !contents.chunks().isEmpty();
        }
        
        // One chunk of the loaded document with the images it marks, read from a single snapshot
        public Chunk chunk(int index) {
            Contents snapshot = contents;
            List<String> chunks = snapshot.chunks();
            if (chunks.isEmpty()) {
                throw new IllegalStateException("The document has not been loaded yet.");
            }
            if (index < 0 || index >= chunks.size()) {
                throw new IllegalArgumentException("Invalid chunk index: " + index + ". The valid range is 0 to " + (chunks.size() - 1) + " (totalChunks=" + chunks.size() + ").");
            }
            String text = chunks.get(index);
            return new Chunk(chunks.size(), text, imagesMarkedIn(text, snapshot.images()));
        }
        
        private void replace(List<String> newChunks, List<byte[]> newImages) {
            contents = new Contents(List.copyOf(newChunks), List.copyOf(newImages));
        }
    }
    
    // The images whose markers the text holds, each once, in the order the text first shows them.
    private static List<DocumentImage> imagesMarkedIn(String text, List<byte[]> images) {
        if (images.isEmpty()) {
            return List.of();
        }
        
        Set<Integer> numbers = new LinkedHashSet<>();
        Matcher marker = ConvertedDocument.IMAGE_MARKER.matcher(text);
        while (marker.find()) {
            int number = Integer.parseInt(marker.group(1));
            if (number >= 1 && number <= images.size()) {
                numbers.add(number);
            }
        }
        return numbers.stream()
                .map(number -> new DocumentImage(number, images.get(number - 1)))
                .toList();
    }
    
    // Splits the text of the document into overlapping chunks and replaces the contents of contentCache with them and the images of the document.
    public static DocumentDTO chunkAndCache(ConvertedDocument document, ContentCache contentCache) {
        int noticeLength = document.noticeLength();
        if (noticeLength > MAX_NOTICE_CHARS) {
            throw new IllegalArgumentException("The notice of the document is " + noticeLength + " characters, more than the " + MAX_NOTICE_CHARS + " it may take up in each chunk.");
        }
        
        List<String> texts = splitTextWithOverlap(document.markdown(), CHUNK_SIZE - noticeLength, CHUNK_OVERLAP_LINES);
        if (texts.isEmpty()) {
            texts.add(""); // Ensure there is at least one empty chunk
        }
        List<String> chunks = texts.stream().map(document::withNotice).toList();
        
        contentCache.replace(chunks, document.images());
        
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
            // LF whatever the OS, so that a document reads, and is chunked, the same everywhere
            allTextContent.append(result.text()).append("\n\n");
        }
        
        return allTextContent.toString();
    }
}

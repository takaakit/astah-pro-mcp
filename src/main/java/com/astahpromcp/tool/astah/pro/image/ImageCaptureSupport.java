package com.astahpromcp.tool.astah.pro.image;

import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.SystemPropertySupport;
import com.astahpromcp.tool.astah.pro.common.ImageRegion;
import com.change_vision.jude.api.inf.model.IDiagram;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.Collections;
import java.util.Iterator;
import java.util.Locale;

@Slf4j
public class ImageCaptureSupport {
    
    // Target size for the PNG payload before Base64 encoding.
    public enum PngSizeTarget {
        LARGE(50L * 1024),    // 50 KB
        SMALL(5L * 1024);     // 5 KB
        
        private final long targetBytes;
        
        PngSizeTarget(long targetBytes) {
            this.targetBytes = targetBytes;
        }
        
        public long targetBytes() {
            return targetBytes;
        }
    }
    
    private final AstahProToolSupport astahProToolSupport;
    private final SystemPropertySupport systemPropertySupport;
    private final Path imageOutputDir;
    
    public ImageCaptureSupport(AstahProToolSupport astahProToolSupport, SystemPropertySupport systemPropertySupport, Path imageOutputDir) {
        this.astahProToolSupport = astahProToolSupport;
        this.systemPropertySupport = systemPropertySupport;
        this.imageOutputDir = imageOutputDir;
    }
    
    // Bundles an exported diagram image with the metadata needed to map diagram coordinates onto the image's pixel coordinates.
    record ExportedImage(
        BufferedImage image,
        String relativeImagePath,
        Rectangle2D boundRect
    ) {
    }
    
    // An exported diagram image file and its size in pixels.
    public record ExportedImageFile(
        Path path,
        int width,
        int height
    ) {
    }
    
    // Exports the specified diagram to a PNG file and reads it back into memory
    ExportedImage exportDiagramImage(String diagramId) throws Exception {
        IDiagram astahDiagram = astahProToolSupport.getDiagram(diagramId);
        String relativeImagePath = exportPng(astahDiagram);
        Path absoluteImagePath = imageOutputDir.resolve(relativeImagePath);
        
        // Read the exported image file
        BufferedImage image;
        try {
            image = ImageIO.read(absoluteImagePath.toFile());
        } catch (Exception e) {
            throw new Exception("Failed to read exported image file: " + e.getMessage(), e);
        }
        if (image == null) {
            throw new Exception("Failed to read image file: " + absoluteImagePath.toString());
        }
        
        Rectangle2D boundRect = astahDiagram.getBoundRect();
        
        return new ExportedImage(image, relativeImagePath, boundRect);
    }
    
    // Exports the specified diagram to a PNG file without reading its pixels: at a high export dpi they decode into hundreds of megabytes.
    public ExportedImageFile exportDiagramImageFile(String diagramId) throws Exception {
        return exportDiagramImageFile(astahProToolSupport.getDiagram(diagramId));
    }
    
    // As above, for a diagram the caller has already looked up
    private ExportedImageFile exportDiagramImageFile(IDiagram astahDiagram) throws Exception {
        Path absoluteImagePath = imageOutputDir.resolve(exportPng(astahDiagram));
        
        Dimension size = readImageSize(absoluteImagePath);
        
        return new ExportedImageFile(absoluteImagePath, size.width, size.height);
    }
    
    // Exports the diagram with the Astah API and returns the PNG file's path relative to the output directory
    private String exportPng(IDiagram astahDiagram) throws Exception {
        // Ensure the output directory exists and create it when needed
        log.debug("Create output directory: {}", imageOutputDir);
        try {
            Files.createDirectories(imageOutputDir);
        } catch (Exception e) {
            throw new Exception("Failed to create output directory: " + e.getMessage(), e);
        }
        
        // Verify that the directory is writable
        if (!Files.isWritable(imageOutputDir)) {
            throw new Exception("Output directory is not writable: " + imageOutputDir);
        }
        
        // Export an image using the Astah API
        String relativeImagePath;
        try {
            relativeImagePath = astahDiagram.exportImage(imageOutputDir.toString(), "png", systemPropertySupport.imageExportDpi());
        } catch (Exception e) {
            throw new Exception("Astah API exportImage method failed: " + e.getMessage(), e);
        }
        
        if (relativeImagePath == null || relativeImagePath.trim().isEmpty()) {
            throw new Exception("exportImage returned null or empty file path");
        }
        
        Path absoluteImagePath = imageOutputDir.resolve(relativeImagePath);
        if (!Files.exists(absoluteImagePath)) {
            throw new Exception("Exported image file does not exist: " + absoluteImagePath.toString());
        }
        
        return relativeImagePath;
    }
    
    // Reads the size from the image header, leaving the pixels undecoded
    static Dimension readImageSize(Path imagePath) throws Exception {
        return readImage(imagePath, reader -> new Dimension(reader.getWidth(0), reader.getHeight(0)));
    }
    
    // Reads the given region of the image alone, which has to lie within it.
    static BufferedImage readImageRegion(Path imagePath, Rectangle region) throws Exception {
        return readImage(imagePath, reader -> {
            ImageReadParam param = reader.getDefaultReadParam();
            param.setSourceRegion(region);
            return reader.read(0, param);
        });
    }
    
    // What is read from an image through its reader
    @FunctionalInterface
    private interface ImageReading<T> {
        T read(ImageReader reader) throws IOException;
    }
    
    // Opens the image with a reader for its format, reads from it, and closes both
    private static <T> T readImage(Path imagePath, ImageReading<T> reading) throws Exception {
        try (ImageInputStream imageInputStream = ImageIO.createImageInputStream(imagePath.toFile())) {
            Iterator<ImageReader> readers = imageInputStream == null
                    ? Collections.emptyIterator()
                    : ImageIO.getImageReaders(imageInputStream);
            if (!readers.hasNext()) {
                throw new Exception("Failed to read image file: " + imagePath.toString());
            }
            
            ImageReader reader = readers.next();
            try {
                reader.setInput(imageInputStream, true, true);
                return reading.read(reader);
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new Exception("Failed to read exported image file: " + e.getMessage(), e);
        }
    }
    
    private McpSchema.ImageContent createImageContent(String diagramId, ImageRegion region, PngSizeTarget sizeTarget) throws Exception {
        log.debug("Capture diagram image as PNG: {}", diagramId);
        
        ExportedImage exported = exportDiagramImage(diagramId);
        BufferedImage image = exported.image();
        String relativeImagePath = exported.relativeImagePath();
        
        // Calculate the cropped region
        Rectangle crop = cropRectangleOf(region, image.getWidth(), image.getHeight());
        
        try {
            EncodedPng encoded = encodeDownscaledPng(image, crop, sizeTarget.targetBytes());
            byte[] pngBytes = encoded.bytes();
            
            log.info("PNG conversion succeeded ({} bytes, scale={}, region={}, cropSize={}x{})",
                    pngBytes.length, encoded.scale(), region, crop.width, crop.height);
            
            saveScaledImage(imageOutputDir, relativeImagePath, encoded.scale(), pngBytes);
            
            String base64 = Base64.getEncoder().encodeToString(pngBytes);
            return McpSchema.ImageContent.builder(base64, "image/png").build();
            
        } catch (OutOfMemoryError e) {
            throw new RuntimeException("Insufficient memory to process screenshot", e);
        } catch (Exception e) {
            throw new RuntimeException("Failed to convert screenshot to PNG", e);
        }
    }
    
    public McpSchema.ImageContent createLargeImageContent(String diagramId, ImageRegion region) throws Exception {
        return createImageContent(diagramId, region, PngSizeTarget.LARGE);
    }
    
    // The picture an editing tool returns of the diagram it has just changed. The edit is already committed when this runs, so a failure here must not become a tool error.
    public McpSchema.Content createThumbnailContent(String diagramId) {
        try {
            return createImageContent(diagramId, ImageRegion.FULL, PngSizeTarget.SMALL);
            
        } catch (Throwable t) {
            log.error("The edit was committed, but its thumbnail of diagram {} could not be generated", diagramId, t);
            // toString rather than getMessage: an Error caught here, such as an OutOfMemoryError, is recognizable only by its type.
            return McpSchema.TextContent.builder(String.format(
                    "The edit was applied and committed, so do not repeat it. Only the preview image of the diagram could not be generated: %s. "
                    + "Once the cause is resolved, 'capture_dgm_img' returns the image.",
                    t)).build();
        }
    }
    
    // Places the scaled PNG next to the image it was encoded from.
    static Path scaledImagePathOf(Path imageOutputDir, String relativeImagePath, double scale) {
        String baseName = relativeImagePath.endsWith(".png")
                ? relativeImagePath.substring(0, relativeImagePath.length() - ".png".length())
                : relativeImagePath;
        
        Path exportedRelative = Paths.get(baseName);
        Path parent = exportedRelative.getParent();
        // Locale.ROOT keeps the decimal point a dot: a comma-decimal locale would write "_scale1,00.png".
        String scaledFileName = "scaled_" + exportedRelative.getFileName()
                + "_scale" + String.format(Locale.ROOT, "%.2f", scale) + ".png";
        
        return (parent == null ? imageOutputDir : imageOutputDir.resolve(parent)).resolve(scaledFileName);
    }
    
    // Saves the encoded PNG next to the exported image for troubleshooting; failures are non-fatal.
    static void saveScaledImage(Path imageOutputDir, String relativeImagePath, double scale, byte[] pngBytes) {
        try {
            Path scaledImagePath = scaledImagePathOf(imageOutputDir, relativeImagePath, scale);
            Files.createDirectories(scaledImagePath.getParent());
            Files.write(scaledImagePath, pngBytes);
            log.info("Scaled image saved to: {}", scaledImagePath);
            
        } catch (Exception e) {
            // toString rather than getMessage: NoSuchFileException.getMessage() is the bare path, which reads
            // as if the file were missing rather than as the directory not existing.
            log.warn("Failed to save scaled image file: {}", e.toString());
            // Continue even if writing the file fails
        }
    }
    
    // Maps an image region onto the crop rectangle in the image's pixel coordinates (FULL covers the whole image).
    static Rectangle cropRectangleOf(ImageRegion region, int width, int height) {
        int halfWidth = width / 2;
        int halfHeight = height / 2;
        return switch (region) {
            case FULL -> new Rectangle(0, 0, width, height);
            case TOP_LEFT -> new Rectangle(0, 0, halfWidth, halfHeight);
            case TOP_RIGHT -> new Rectangle(halfWidth, 0, width - halfWidth, halfHeight);
            case BOTTOM_LEFT -> new Rectangle(0, halfHeight, halfWidth, height - halfHeight);
            case BOTTOM_RIGHT -> new Rectangle(halfWidth, halfHeight, width - halfWidth, height - halfHeight);
        };
    }
    
    public McpSchema.ImageContent createCroppedImageContent(String diagramId, int x, int y, int width, int height) throws Exception {
        log.debug("Crop diagram image as PNG: {} (x={}, y={}, width={}, height={})", diagramId, x, y, width, height);
        
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Crop width and height must be positive: width=" + width + ", height=" + height);
        }
        
        IDiagram astahDiagram = astahProToolSupport.getDiagram(diagramId);
        Rectangle2D boundRect = astahDiagram.getBoundRect();
        
        double boundX = boundRect.getX();
        double boundY = boundRect.getY();
        double boundWidth = boundRect.getWidth();
        double boundHeight = boundRect.getHeight();
        
        // The crop area is given in the diagram coordinate system.
        // Reject any crop area that extends outside the diagram, even partially.
        // The check is performed in diagram coordinates (not pixel coordinates) so that rounding during the pixel conversion below cannot cause a false rejection at the edges.
        if (x < boundX || y < boundY
                || x + (double) width > boundX + boundWidth
                || y + (double) height > boundY + boundHeight) {
            throw new IllegalArgumentException(String.format(Locale.ROOT,
                "The specified crop area extends outside the diagram bounds. The diagram bound rectangle is x=%.1f, y=%.1f, width=%.1f, height=%.1f, but the requested crop area (x=%d, y=%d, width=%d, height=%d) does not fit within it. Specify a crop area that lies inside the diagram bound rectangle (obtainable via the get_dgm_rectangle tool).",
                boundX, boundY, boundWidth, boundHeight, x, y, width, height));
        }
        
        // Only the size of the exported image is read here
        ExportedImageFile exported = exportDiagramImageFile(astahDiagram);
        int imageWidth = exported.width();
        int imageHeight = exported.height();
        
        // The exported image spans the diagram bound rectangle, so the image's top-left pixel (0,0) in pixel coordinates corresponds to the top-left corner of the bound rectangle (diagram coordinates boundX, boundY, which may be negative).
        // Translate the crop edges into the image's pixel coordinates.
        // The right and bottom edges are mapped from the absolute coordinates (x + width, y + height) and then clamped to the image, so independent rounding can never push the region past the image bounds.
        double scaleX = imageWidth / boundWidth;
        double scaleY = imageHeight / boundHeight;
        
        int pixelLeft = (int) Math.round((x - boundX) * scaleX);
        int pixelTop = (int) Math.round((y - boundY) * scaleY);
        int pixelRight = (int) Math.round((x + (double) width - boundX) * scaleX);
        int pixelBottom = (int) Math.round((y + (double) height - boundY) * scaleY);
        
        pixelLeft = Math.max(0, Math.min(pixelLeft, imageWidth));
        pixelTop = Math.max(0, Math.min(pixelTop, imageHeight));
        pixelRight = Math.max(pixelLeft, Math.min(pixelRight, imageWidth));
        pixelBottom = Math.max(pixelTop, Math.min(pixelBottom, imageHeight));
        
        int pixelX = pixelLeft;
        int pixelY = pixelTop;
        int pixelWidth = pixelRight - pixelLeft;
        int pixelHeight = pixelBottom - pixelTop;
        
        if (pixelWidth <= 0 || pixelHeight <= 0) {
            throw new IllegalArgumentException(String.format(
                "The specified crop area is too small to produce an image. The requested crop area (x=%d, y=%d, width=%d, height=%d) maps to an empty pixel region.", x, y, width, height));
        }
        
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            BufferedImage cropped = readImageRegion(exported.path(), new Rectangle(pixelX, pixelY, pixelWidth, pixelHeight));
            Thumbnails.of(cropped)
                    .scale(1.0)               // Keep full resolution; do not downscale.
                    .outputFormat("png")
                    .toOutputStream(outputStream);
            
            byte[] pngBytes = outputStream.toByteArray();
            
            if (pngBytes.length == 0) {
                throw new RuntimeException("PNG conversion produced empty result");
            }
            
            log.info("PNG crop succeeded ({} bytes, pixel area x={}, y={}, {}x{})", pngBytes.length, pixelX, pixelY, pixelWidth, pixelHeight);
            
            String encoded = Base64.getEncoder().encodeToString(pngBytes);
            return McpSchema.ImageContent.builder(encoded, "image/png").build();
            
        } catch (OutOfMemoryError e) {
            throw new RuntimeException("Insufficient memory to process cropped image", e);
        }
    }
    
    public McpSchema.ImageContent createWindowImageContent(JFrame frame) throws Exception {
        log.debug("Capture Astah main window as PNG");
        
        if (frame == null) {
            throw new Exception("The Astah main window is not available");
        }
        
        BufferedImage image = captureWindowImage(frame);
        
        int width = image.getWidth();
        int height = image.getHeight();
        
        try {
            EncodedPng encoded = encodeDownscaledPng(image, null, PngSizeTarget.LARGE.targetBytes());
            byte[] pngBytes = encoded.bytes();
            
            log.info("PNG conversion succeeded ({} bytes, scale={}, size={}x{})", pngBytes.length, encoded.scale(), width, height);
            
            saveScaledImage(imageOutputDir, "astah_window.png", encoded.scale(), pngBytes);
            
            String base64 = Base64.getEncoder().encodeToString(pngBytes);
            return McpSchema.ImageContent.builder(base64, "image/png").build();
            
        } catch (OutOfMemoryError e) {
            throw new RuntimeException("Insufficient memory to process screenshot", e);
        } catch (Exception e) {
            throw new RuntimeException("Failed to convert screenshot to PNG", e);
        }
    }
    
    // PNG bytes plus the linear scale factor actually applied (1.0 when no downscaling was needed).
    record EncodedPng(byte[] bytes, double scale) {
    }
    
    // Encodes (a region of) the image to PNG, downscaling only when the full-resolution PNG actually exceeds the target size.
    static EncodedPng encodeDownscaledPng(BufferedImage image, Rectangle sourceRegion, long targetPngSizeBytes) throws Exception {
        // Encode at full resolution first and measure the real compressed size.
        byte[] fullBytes = encodePng(image, sourceRegion, 1.0);
        if (fullBytes.length <= targetPngSizeBytes) {
            return new EncodedPng(fullBytes, 1.0);  // Common case: figures compress well, no downscale needed
        }
        
        // Too large: derive the scale from the measured PNG size (bytes ~ pixel area ~ scale^2) and re-encode once.
        double scale = Math.max(0.1, Math.min(1.0,
                Math.sqrt((double) targetPngSizeBytes / (double) fullBytes.length)));
        byte[] scaledBytes = encodePng(image, sourceRegion, scale);
        return new EncodedPng(scaledBytes, scale);
    }
    
    // Encodes (a region of) the image to PNG at the given linear scale.
    private static byte[] encodePng(BufferedImage image, Rectangle sourceRegion, double scale) throws Exception {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Thumbnails.Builder<BufferedImage> builder = Thumbnails.of(image);
            if (sourceRegion != null) {
                builder.sourceRegion(sourceRegion.x, sourceRegion.y, sourceRegion.width, sourceRegion.height);
            }
            builder.scale(scale)
                    .outputFormat("png")
                    .toOutputStream(outputStream);
            
            byte[] pngBytes = outputStream.toByteArray();
            if (pngBytes.length == 0) {
                throw new RuntimeException("PNG conversion produced empty result");
            }
            return pngBytes;
        }
    }
    
    private BufferedImage captureWindowImage(JFrame frame) throws Exception {
        final BufferedImage[] captured = new BufferedImage[1];
        final Exception[] error = new Exception[1];
        
        // Swing components must be accessed on the Event Dispatch Thread.
        Runnable paintTask = () -> {
            try {
                int width = frame.getWidth();
                int height = frame.getHeight();
                if (width <= 0 || height <= 0) {
                    throw new Exception("The Astah main window has no visible area (width=" + width + ", height=" + height + "). Make sure Astah is running and not minimized.");
                }
                
                BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
                Graphics2D graphics = image.createGraphics();
                try {
                    // printAll paints the whole component tree, honoring Swing double buffering (unlike paint).
                    frame.printAll(graphics);
                } finally {
                    graphics.dispose();
                }
                captured[0] = image;
                
            } catch (Exception e) {
                error[0] = e;
            }
        };
        
        if (SwingUtilities.isEventDispatchThread()) {
            paintTask.run();
        } else {
            SwingUtilities.invokeAndWait(paintTask);
        }
        
        if (error[0] != null) {
            throw error[0];
        }
        if (captured[0] == null) {
            throw new Exception("Failed to render the Astah main window image");
        }
        
        return captured[0];
    }
}

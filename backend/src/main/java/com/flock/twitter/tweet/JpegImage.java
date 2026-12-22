package com.flock.twitter.tweet;

import com.flock.twitter.common.InvalidFieldException;
import org.springframework.core.io.InputStreamSource;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Set;

/**
 * An image that is safe to store and show. Uploads are decoded and encoded again, so only their pixels
 * survive: not the place a photo was taken, nor anything else hidden in the file.
 */
record JpegImage(byte[] data, int width, int height) {

    static final int MAX_SIDE = 4096;

    private static final Set<String> FORMATS = Set.of("JPEG", "png");
    private static final float QUALITY = 0.85f;

    static JpegImage from(InputStreamSource upload) {
        try (ImageInputStream input = new MemoryCacheImageInputStream(upload.getInputStream())) {
            return encode(decode(input));
        } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException ex) { // all mean a damaged file
            throw invalid("That image can't be read. Try another one");
        }
    }

    private static BufferedImage decode(ImageInputStream input) throws IOException {
        Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
        if (!readers.hasNext()) {
            throw invalid("Choose a JPEG or PNG image");
        }
        ImageReader reader = readers.next();
        try {
            if (!FORMATS.contains(reader.getFormatName())) {
                throw invalid("Choose a JPEG or PNG image");
            }
            reader.setInput(input, true, true);
            // Checked before decoding, because a tiny file can claim a size that would fill the memory.
            if (reader.getWidth(0) > MAX_SIDE || reader.getHeight(0) > MAX_SIDE) {
                throw invalid("Choose an image up to %d pixels wide and high".formatted(MAX_SIDE));
            }
            return reader.read(0);
        } finally {
            reader.dispose();
        }
    }

    private static JpegImage encode(BufferedImage image) throws IOException {
        // JPEG has no transparency, so anything see-through gets a white background.
        BufferedImage opaque = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = opaque.createGraphics();
        graphics.drawImage(image, 0, 0, Color.WHITE, null);
        graphics.dispose();

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try (ImageOutputStream output = new MemoryCacheImageOutputStream(bytes)) {
            ImageWriteParam settings = writer.getDefaultWriteParam();
            settings.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            settings.setCompressionQuality(QUALITY);
            writer.setOutput(output);
            writer.write(null, new IIOImage(opaque, null, null), settings);
        } finally {
            writer.dispose();
        }
        return new JpegImage(bytes.toByteArray(), opaque.getWidth(), opaque.getHeight());
    }

    private static InvalidFieldException invalid(String message) {
        return new InvalidFieldException("image", message);
    }
}

package com.flock.twitter.tweet;

import com.flock.twitter.common.InvalidFieldException;
import com.flock.twitter.support.TestImages;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ByteArrayResource;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class JpegImageTest {

    private static final String JPEG_START = "\u00ff\u00d8\u00ff";

    @ParameterizedTest
    @ValueSource(strings = {"jpeg", "png"})
    void turnsEveryUploadIntoAJpegOfTheSameSize(String format) {
        JpegImage image = read(TestImages.blue(format, 30, 20));

        assertThat(text(image.data())).startsWith(JPEG_START);
        assertThat(image.width()).isEqualTo(30);
        assertThat(image.height()).isEqualTo(20);
        assertThat(new Color(TestImages.decode(image.data()).getRGB(15, 10)).getBlue()).isGreaterThan(200);
    }

    @Test
    void givesTransparentImagesAWhiteBackground() {
        byte[] jpeg = read(TestImages.transparentPng()).data();

        assertThat(new Color(TestImages.decode(jpeg).getRGB(4, 4))).isEqualTo(Color.WHITE);
    }

    @Test
    void removesWhatPhonesHideInPhotos() {
        byte[] photo = withExif(TestImages.blue("jpeg", 8, 8), "GPS 31.4201 S, 64.1888 W");
        assertThat(text(photo)).contains("GPS");

        assertThat(text(read(photo).data())).doesNotContain("GPS", "Exif");
    }

    @Test
    void acceptsOnlyJpegAndPng() {
        assertThat(errorFor("<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)))
                .isEqualTo("Choose a JPEG or PNG image");
        assertThat(errorFor(TestImages.blue("gif", 8, 8))).isEqualTo("Choose a JPEG or PNG image");
    }

    @Test
    void rejectsADamagedFile() {
        byte[] png = TestImages.blue("png", 100, 100);

        assertThat(errorFor(Arrays.copyOf(png, 40))).isEqualTo("That image can't be read. Try another one");
    }

    @Test
    void rejectsAnImageThatWouldTakeTooMuchMemory() {
        assertThat(errorFor(TestImages.blue("png", JpegImage.MAX_SIDE + 1, 1)))
                .isEqualTo("Choose an image up to 4096 pixels wide and high");
        assertThat(errorFor(TestImages.blue("png", 1, JpegImage.MAX_SIDE + 1)))
                .isEqualTo("Choose an image up to 4096 pixels wide and high");
        assertThat(read(TestImages.blue("png", JpegImage.MAX_SIDE, 1)).width()).isEqualTo(JpegImage.MAX_SIDE);
    }

    private static JpegImage read(byte[] upload) {
        return JpegImage.from(new ByteArrayResource(upload));
    }

    private static Object errorFor(byte[] upload) {
        InvalidFieldException thrown = assertThatExceptionOfType(InvalidFieldException.class)
                .isThrownBy(() -> read(upload)).actual();
        return ((Map<?, ?>) thrown.getBody().getProperties().get("errors")).get("image");
    }

    /** Adds the block that cameras use for metadata, right after the two bytes that start a JPEG. */
    private static byte[] withExif(byte[] jpeg, String metadata) {
        byte[] content = ("Exif\0\0" + metadata).getBytes(StandardCharsets.ISO_8859_1);
        int length = content.length + 2;
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        result.write(jpeg, 0, 2);
        result.writeBytes(new byte[]{(byte) 0xff, (byte) 0xe1, (byte) (length >> 8), (byte) length});
        result.writeBytes(content);
        result.write(jpeg, 2, jpeg.length - 2);
        return result.toByteArray();
    }

    private static String text(byte[] bytes) {
        return new String(bytes, StandardCharsets.ISO_8859_1);
    }
}

package cn.edu.hebtu.publicity.utils;

import java.nio.charset.StandardCharsets;

/** Identifies the supported raster image containers from a bounded file header. */
public final class ImageFileTypeDetector {
    private ImageFileTypeDetector() {}

    public static String detect(byte[] header) {
        if (header == null) {
            return null;
        }
        if (matches(header, 0, new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff})) {
            return "image/jpeg";
        }
        if (matches(header, 0, new byte[] {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a})) {
            return "image/png";
        }
        if (ascii(header, 0, "GIF87a") || ascii(header, 0, "GIF89a")) {
            return "image/gif";
        }
        if (ascii(header, 0, "RIFF") && ascii(header, 8, "WEBP")) {
            return "image/webp";
        }
        return null;
    }

    private static boolean ascii(byte[] header, int offset, String expected) {
        return matches(header, offset, expected.getBytes(StandardCharsets.US_ASCII));
    }

    private static boolean matches(byte[] header, int offset, byte[] expected) {
        if (header.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (header[offset + i] != expected[i]) {
                return false;
            }
        }
        return true;
    }
}

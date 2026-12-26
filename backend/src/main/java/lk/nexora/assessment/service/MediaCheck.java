package lk.nexora.assessment.service;

import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * Finds the real kind of a file from its first bytes. The name and type sent by the browser are not trusted.
 * This shows what kind of file it is, not that the whole file is undamaged.
 */
final class MediaCheck {

    /** MP4 files say which variant they are. Other variants, such as HEIC photos, are not accepted. */
    private static final Set<String> MP4_BRANDS =
            Set.of("isom", "iso2", "iso3", "iso4", "iso5", "iso6", "mp41", "mp42", "avc1", "M4V ", "MSNV", "dash");

    private MediaCheck() {
    }

    /** The content type, or null when the file is not an accepted photo or video. */
    static String detect(byte[] data) {
        if (startsWith(data, 0, 0xFF, 0xD8, 0xFF)) {
            return "image/jpeg";
        }
        if (startsWith(data, 0, 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n')) {
            return "image/png";
        }
        if (text(data, 0, 4).equals("RIFF") && text(data, 8, 4).equals("WEBP")) {
            return "image/webp";
        }
        if (text(data, 4, 4).equals("ftyp")) {
            String brand = text(data, 8, 4);
            if (brand.equals("qt  ")) {
                return "video/quicktime";
            }
            return MP4_BRANDS.contains(brand) ? "video/mp4" : null;
        }
        // WEBM starts like other Matroska files, so its name must also appear in the header.
        if (startsWith(data, 0, 0x1A, 0x45, 0xDF, 0xA3)
                && text(data, 0, Math.min(data.length, 64)).contains("webm")) {
            return "video/webm";
        }
        return null;
    }

    private static boolean startsWith(byte[] data, int offset, int... expected) {
        if (data.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((data[offset + i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }

    private static String text(byte[] data, int offset, int length) {
        return data.length < offset + length
                ? ""
                : new String(data, offset, length, StandardCharsets.ISO_8859_1);
    }
}

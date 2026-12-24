package me.rainma22.Raymond.Utils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPOutputStream;

public class GzipUtils {
    public static byte[] encode(String s) throws IOException {
        return encode(s.getBytes(StandardCharsets.UTF_8));
    }

    public static byte[] encode(byte[] ba) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(ba.length / 16);
        try (GZIPOutputStream gos = new GZIPOutputStream(baos)) {
            gos.write(ba);
        }
        return baos.toByteArray();
    }
}

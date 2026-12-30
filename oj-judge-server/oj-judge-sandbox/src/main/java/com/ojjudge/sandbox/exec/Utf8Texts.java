package com.ojjudge.sandbox.exec;

import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/**
 * 按 UTF-8 解码，非法字节替换为 U+FFFD。
 *
 * @author jacobzp
 */
public final class Utf8Texts {

    private Utf8Texts() {}

    public static String decode(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        try {
            return StandardCharsets.UTF_8
                    .newDecoder()
                    .onMalformedInput(CodingErrorAction.REPLACE)
                    .onUnmappableCharacter(CodingErrorAction.REPLACE)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (Exception ex) {
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    public static String truncateChars(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, maxChars);
    }

    public static byte[] truncateBytes(byte[] bytes, int maxBytes) {
        if (bytes == null) {
            return new byte[0];
        }
        if (bytes.length <= maxBytes) {
            return bytes;
        }
        byte[] copy = new byte[maxBytes];
        System.arraycopy(bytes, 0, copy, 0, maxBytes);
        return copy;
    }
}

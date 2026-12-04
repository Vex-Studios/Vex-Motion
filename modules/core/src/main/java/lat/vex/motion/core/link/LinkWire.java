package lat.vex.motion.core.link;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/**
 * The Vex Client protocol's wire primitives — Minecraft's own VarInt and length-prefixed UTF-8
 * — mirroring the client's {@code battle_plugin_protocol::wire}. Every length is checked
 * before it is believed, so nothing a client sends can make the server allocate past a limit.
 */
final class LinkWire {

    /** The longest text, in characters (Unicode code points). */
    static final int MAX_TEXT = 256;
    /** The longest list, in items. */
    static final int MAX_LIST = 64;
    /** The longest opaque blob, in bytes. */
    static final int MAX_BLOB = 1024;

    private LinkWire() {}

    /** Why a message was refused. Carries no stack trace: it is an expected outcome. */
    static final class Malformed extends Exception {
        private static final long serialVersionUID = 1L;

        Malformed(String reason) {
            super(reason, null, false, false);
        }
    }

    /** Reads a message from its start; bytes left unread at the end are fine. */
    static final class Reader {

        private final byte[] bytes;
        private int position;

        Reader(byte[] bytes) {
            this.bytes = bytes;
        }

        int remaining() {
            return bytes.length - position;
        }

        int u8() throws Malformed {
            if (position >= bytes.length) {
                throw new Malformed("truncated message");
            }
            return bytes[position++] & 0xFF;
        }

        boolean bool() throws Malformed {
            int value = u8();
            if (value > 1) {
                throw new Malformed("value out of range");
            }
            return value == 1;
        }

        /** A VarInt as Minecraft writes it: at most five bytes. */
        int varInt() throws Malformed {
            int value = 0;
            for (int index = 0; index < 5; index++) {
                int b = u8();
                // The fifth byte holds the top four bits only.
                if (index == 4 && (b & 0xF0) != 0) {
                    throw new Malformed("malformed VarInt");
                }
                value |= (b & 0x7F) << (7 * index);
                if ((b & 0x80) == 0) {
                    return value;
                }
            }
            throw new Malformed("malformed VarInt");
        }

        /** A VarInt that counts something: never negative. */
        int count() throws Malformed {
            int value = varInt();
            if (value < 0) {
                throw new Malformed("malformed VarInt");
            }
            return value;
        }

        /** A text of at most {@code maxChars} characters, its byte length checked first. */
        String text(int maxChars) throws Malformed {
            int length = count();
            if (length > maxChars * 4L) {
                throw new Malformed("text too long");
            }
            if (length > remaining()) {
                throw new Malformed("truncated message");
            }
            String text;
            try {
                text = StandardCharsets.UTF_8.newDecoder()
                        .onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT)
                        .decode(ByteBuffer.wrap(bytes, position, length))
                        .toString();
            } catch (CharacterCodingException notUtf8) {
                throw new Malformed("text is not UTF-8");
            }
            position += length;
            if (text.codePointCount(0, text.length()) > maxChars) {
                throw new Malformed("text too long");
            }
            return text;
        }

        /** The length of a list, at most {@link #MAX_LIST}. */
        int listLength() throws Malformed {
            int length = count();
            if (length > MAX_LIST) {
                throw new Malformed("list too long");
            }
            return length;
        }

        /** An opaque blob of at most {@link #MAX_BLOB} bytes. */
        byte[] blob() throws Malformed {
            int length = count();
            if (length > MAX_BLOB) {
                throw new Malformed("blob too long");
            }
            if (length > remaining()) {
                throw new Malformed("truncated message");
            }
            byte[] blob = new byte[length];
            System.arraycopy(bytes, position, blob, 0, length);
            position += length;
            return blob;
        }
    }

    /** Writes a message. */
    static final class Writer {

        private final ByteArrayOutputStream out = new ByteArrayOutputStream();

        Writer u8(int value) {
            out.write(value & 0xFF);
            return this;
        }

        Writer bool(boolean value) {
            return u8(value ? 1 : 0);
        }

        Writer varInt(int value) {
            int remaining = value;
            while (true) {
                if ((remaining & ~0x7F) == 0) {
                    out.write(remaining);
                    return this;
                }
                out.write((remaining & 0x7F) | 0x80);
                remaining >>>= 7;
            }
        }

        Writer text(String text) {
            byte[] utf8 = text.getBytes(StandardCharsets.UTF_8);
            varInt(utf8.length);
            out.write(utf8, 0, utf8.length);
            return this;
        }

        Writer blob(byte[] blob) {
            varInt(blob.length);
            out.write(blob, 0, blob.length);
            return this;
        }

        byte[] finish() {
            return out.toByteArray();
        }
    }

    /**
     * A text made safe to show, as the client cleans it: control characters and the legacy
     * formatting sign ({@code §}) dropped, ends trimmed.
     */
    static String clean(String text) {
        StringBuilder kept = new StringBuilder(text.length());
        text.codePoints()
                .filter(cp -> !Character.isISOControl(cp) && cp != '§')
                .forEach(kept::appendCodePoint);
        // Trim the same set as Rust's str::trim (Unicode White_Space): Java's isWhitespace
        // misses the no-break spaces, which isSpaceChar covers.
        int start = 0;
        int end = kept.length();
        while (start < end && isWhiteSpace(kept.codePointAt(start))) {
            start += Character.charCount(kept.codePointAt(start));
        }
        while (end > start && isWhiteSpace(kept.codePointBefore(end))) {
            end -= Character.charCount(kept.codePointBefore(end));
        }
        return kept.substring(start, end);
    }

    private static boolean isWhiteSpace(int codePoint) {
        return Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint);
    }

    /** {@code text} cut to at most {@code maxChars} characters, never splitting a character. */
    static String cut(String text, int maxChars) {
        if (text.codePointCount(0, text.length()) <= maxChars) {
            return text;
        }
        return text.substring(0, text.offsetByCodePoints(0, maxChars));
    }
}

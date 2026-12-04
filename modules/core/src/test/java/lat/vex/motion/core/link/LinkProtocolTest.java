package lat.vex.motion.core.link;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import lat.vex.motion.api.client.NotifyTone;
import lat.vex.motion.api.client.VexClientCapability;
import lat.vex.motion.api.client.VexClientMatch;
import lat.vex.motion.core.link.LinkProtocol.Grant;
import lat.vex.motion.core.link.LinkProtocol.Hello;
import lat.vex.motion.core.link.LinkWire.Malformed;
import lat.vex.motion.core.link.LinkWire.Reader;
import lat.vex.motion.core.link.LinkWire.Writer;
import org.junit.jupiter.api.Test;

/**
 * The Vex Client protocol byte for byte. The messages are the ones Horizon's
 * {@code battle-plugin-protocol/tests/protocol.rs} builds, so the bytes here are the bytes the
 * client writes and reads (project/docs/VEX-CLIENT-LINK.md §4).
 */
class LinkProtocolTest {

    private static final Set<VexClientCapability> ALL = EnumSet.allOf(VexClientCapability.class);

    private static byte[] hex(String spaced) {
        return HexFormat.of().parseHex(spaced.replace(" ", ""));
    }

    @Test
    void varIntsMatchMinecraftsExamplesAndRefuseOverlongOnes() throws Malformed {
        assertArrayEquals(hex("dd c7 01"), new Writer().varInt(25_565).finish());
        assertArrayEquals(hex("ff ff ff ff 0f"), new Writer().varInt(-1).finish());
        assertEquals(25_565, new Reader(hex("dd c7 01")).varInt());
        assertEquals(-1, new Reader(hex("ff ff ff ff 0f")).varInt());
        for (int value : new int[] {0, 1, 127, 128, 255, 25_565, 2_097_151, Integer.MAX_VALUE, -1, Integer.MIN_VALUE}) {
            assertEquals(value, new Reader(new Writer().varInt(value).finish()).varInt(), "round trip " + value);
        }
        // Six bytes, and a fifth byte with bits past 32.
        assertThrows(Malformed.class, () -> new Reader(hex("80 80 80 80 80 01")).varInt());
        assertThrows(Malformed.class, () -> new Reader(hex("ff ff ff ff 1f")).varInt());
        assertThrows(Malformed.class, () -> new Reader(hex("80")).varInt());
        // A negative count is not a count.
        assertThrows(Malformed.class, () -> new Reader(hex("ff ff ff ff 0f")).count());
    }

    @Test
    void readsTheClientsHello() throws Malformed {
        // Hello { proto_min: 1, proto_max: 3, [Notify, RulesClassic], "0.1.0" }
        Hello hello = LinkProtocol.decodeHello(hex(
                "01 03 02 06 6e6f74696679 0d 72756c65732e636c6173736963 05 302e312e30"));
        assertEquals(1, hello.protoMin());
        assertEquals(3, hello.protoMax());
        assertEquals(List.of(VexClientCapability.NOTIFY, VexClientCapability.RULES), hello.capabilities());
        assertEquals("0.1.0", hello.clientVersion());
    }

    @Test
    void writesTheWelcomeTheClientReads() {
        // welcome(&[RulesClassic, Notify], b"") with PROTO_MAX = 1 and server_id "arena-1".
        assertArrayEquals(
                hex("01 02 0d 72756c65732e636c6173736963 06 6e6f74696679 07 6172656e612d31 00"),
                LinkProtocol.encodeWelcome(1, List.of(VexClientCapability.RULES, VexClientCapability.NOTIFY), "arena-1"));
    }

    @Test
    void writesRulesNotifyAndMatchAsTheClientReadsThem() {
        assertArrayEquals(hex("01"), LinkProtocol.encodeRules(true));
        assertArrayEquals(hex("00"), LinkProtocol.encodeRules(false));
        // Notify { Warning, "Partida", "Começa em 10 s", 100 }
        assertArrayEquals(
                hex("02 07 50617274696461 0f 436f6d65c3a76120656d2031302073 64"),
                LinkProtocol.encodeNotify(NotifyTone.WARNING, "Partida", "Começa em 10 s", 100).orElseThrow());
        // Match { "Round 2", Some(93), [("Azul", "3"), ("Vermelho", "1")] }
        assertArrayEquals(
                hex("07 526f756e642032 01 5d 02 04 417a756c 01 33 08 5665726d656c686f 01 31"),
                LinkProtocol.encodeMatch(VexClientMatch.of("Round 2").clock(93)
                        .line("Azul", "3").line("Vermelho", "1")).orElseThrow());
        // No match: empty phase, no clock, no lines — the client hides the panel.
        assertArrayEquals(hex("00 00 00"), LinkProtocol.encodeMatch(VexClientMatch.empty()).orElseThrow());
    }

    @Test
    void unknownAndRepeatedCapabilitiesAreSkipped() throws Malformed {
        byte[] bytes = new Writer().varInt(1).varInt(1).varInt(4)
                .text("screen").text("notify").text("teleport").text("notify")
                .text("1.2").finish();
        assertEquals(List.of(VexClientCapability.NOTIFY), LinkProtocol.decodeHello(bytes).capabilities());
    }

    @Test
    void aNewerClientsExtraFieldsAreSkipped() throws Malformed {
        byte[] hello = hex("01 01 00 03 312e30 09 09 09");
        assertEquals("1.0", LinkProtocol.decodeHello(hello).clientVersion());
    }

    @Test
    void theHelloIsCheckedBeforeItIsBelieved() {
        // Larger than the channel takes.
        assertThrows(Malformed.class, () -> LinkProtocol.decodeHello(new byte[LinkProtocol.MAX_MESSAGE + 1]));
        // "I am 2 GB of text" with three bytes behind it.
        byte[] huge = new Writer().varInt(1).varInt(1).varInt(0).varInt(Integer.MAX_VALUE).finish();
        assertThrows(Malformed.class, () -> LinkProtocol.decodeHello(huge));
        // 65 capabilities.
        assertThrows(Malformed.class, () -> LinkProtocol.decodeHello(hex("01 01 41")));
        // A version of 257 characters.
        byte[] longVersion = new Writer().varInt(1).varInt(1).varInt(0).text("é".repeat(257)).finish();
        assertThrows(Malformed.class, () -> LinkProtocol.decodeHello(longVersion));
        // Not UTF-8.
        assertThrows(Malformed.class, () -> LinkProtocol.decodeHello(hex("01 01 00 02 c3 28")));
        // A negative version count.
        assertThrows(Malformed.class, () -> LinkProtocol.decodeHello(hex("ff ff ff ff 0f 01 00 00")));
    }

    @Test
    void theClientVersionIsCleanedForTheLogs() throws Malformed {
        byte[] bytes = new Writer().varInt(1).varInt(1).varInt(0).text("  §c0.1\n.0\u0000 ").finish();
        assertEquals("c0.1.0", LinkProtocol.decodeHello(bytes).clientVersion());
    }

    /** Every prefix and every single-byte corruption of a hello is decoded or refused, never thrown past. */
    @Test
    void truncatedAndCorruptedHellosNeverEscape() {
        byte[] hello = hex("01 03 02 06 6e6f74696679 0d 72756c65732e636c6173736963 05 302e312e30");
        for (int cut = 0; cut < hello.length; cut++) {
            byte[] prefix = java.util.Arrays.copyOf(hello, cut);
            assertThrows(Malformed.class, () -> LinkProtocol.decodeHello(prefix), "cut at " + cut);
        }
        for (int at = 0; at < hello.length; at++) {
            for (int flip : new int[] {0x01, 0x80, 0xff}) {
                byte[] corrupted = hello.clone();
                corrupted[at] ^= (byte) flip;
                try {
                    LinkProtocol.decodeHello(corrupted);
                } catch (Malformed refused) {
                    // refused is fine
                }
            }
        }
    }

    @Test
    void negotiationPicksVersionOneAndOnlyWhatWasOfferedAndEnabled() {
        Hello hello = new Hello(1, 3, List.of(VexClientCapability.RULES, VexClientCapability.NOTIFY), "0.1.0");
        Grant grant = LinkProtocol.negotiate(hello, ALL).orElseThrow();
        assertEquals(1, grant.protocol());
        assertEquals(List.of(VexClientCapability.RULES, VexClientCapability.NOTIFY), grant.capabilities());
        // The server turned notifications off: not granted even though offered.
        assertEquals(List.of(VexClientCapability.RULES),
                LinkProtocol.negotiate(hello, EnumSet.of(VexClientCapability.RULES, VexClientCapability.MATCH))
                        .orElseThrow().capabilities());
        // No version in common: no welcome at all.
        assertTrue(LinkProtocol.negotiate(new Hello(2, 3, List.of(), "x"), ALL).isEmpty());
        assertTrue(LinkProtocol.negotiate(new Hello(0, 0, List.of(), "x"), ALL).isEmpty());
    }

    @Test
    void screensAreNeverGranted() throws Malformed {
        byte[] bytes = new Writer().varInt(1).varInt(1).varInt(2).text("screen").text("match").text("v").finish();
        Grant grant = LinkProtocol.negotiate(LinkProtocol.decodeHello(bytes), ALL).orElseThrow();
        assertEquals(List.of(VexClientCapability.MATCH), grant.capabilities());
    }

    @Test
    void notificationsAreCleanedCutAndClamped() throws Malformed {
        byte[] bytes = LinkProtocol.encodeNotify(NotifyTone.INFO, "§aWin", "x".repeat(300), 1_000_000).orElseThrow();
        Reader reader = new Reader(bytes);
        assertEquals(0, reader.u8());
        assertEquals("aWin", reader.text(LinkWire.MAX_TEXT));
        assertEquals(256, reader.text(LinkWire.MAX_TEXT).length());
        assertEquals(LinkProtocol.MAX_NOTIFY_TICKS, reader.varInt());
        // Nothing left to show: not sent (the client would refuse it and count it).
        assertTrue(LinkProtocol.encodeNotify(NotifyTone.INFO, "§", "  ", 20).isEmpty());
        // A negative time is zero.
        Reader zero = new Reader(LinkProtocol.encodeNotify(NotifyTone.SUCCESS, "t", "", -5).orElseThrow());
        zero.u8();
        zero.text(256);
        zero.text(256);
        assertEquals(0, zero.varInt());
    }

    @Test
    void aMatchTheClientWouldRefuseUnreadIsNotSent() {
        VexClientMatch big = VexClientMatch.of("Final");
        for (int i = 0; i < VexClientMatch.MAX_LINES; i++) {
            big = big.line("é".repeat(256), "é".repeat(256));
        }
        assertTrue(LinkProtocol.encodeMatch(big).isEmpty(), "64 lines of 1 KiB each pass 32 KiB");
        VexClientMatch full = VexClientMatch.of("Final");
        for (int i = 0; i < VexClientMatch.MAX_LINES; i++) {
            full = full.line("Player " + i, String.valueOf(i));
        }
        assertTrue(LinkProtocol.encodeMatch(full).isPresent());
        VexClientMatch lines = full;
        assertThrows(IllegalStateException.class, () -> lines.line("one", "too many"));
    }

    @Test
    void serverIdsFollowTheClientsRules() {
        assertTrue(LinkProtocol.validServerId("vexmotion"));
        assertTrue(LinkProtocol.validServerId("a".repeat(64)));
        assertFalse(LinkProtocol.validServerId(""));
        assertFalse(LinkProtocol.validServerId("a".repeat(65)));
        assertFalse(LinkProtocol.validServerId("§carena"));
        assertFalse(LinkProtocol.validServerId(" arena"));
    }

    @Test
    void channelNamesFitEveryServerVersion() {
        // Bukkit before 1.13 caps a channel name at 20 characters.
        for (String channel : List.of(LinkProtocol.HELLO, LinkProtocol.WELCOME, LinkProtocol.RULES,
                LinkProtocol.NOTIFY, LinkProtocol.MATCH)) {
            assertTrue(channel.length() <= 20, channel);
        }
        assertEquals("battleclient:welcome", LinkProtocol.WELCOME);
    }
}

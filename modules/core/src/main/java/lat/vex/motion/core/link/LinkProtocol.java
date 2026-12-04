package lat.vex.motion.core.link;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lat.vex.motion.api.client.NotifyTone;
import lat.vex.motion.api.client.VexClientCapability;
import lat.vex.motion.api.client.VexClientMatch;
import lat.vex.motion.core.link.LinkWire.Malformed;
import lat.vex.motion.core.link.LinkWire.Reader;
import lat.vex.motion.core.link.LinkWire.Writer;

/**
 * The Vex Client server-plugin protocol, version 1, as the client implements it in Horizon's
 * {@code battle-plugin-protocol} crate (see project/docs/VEX-CLIENT-LINK.md): the channels,
 * the limits, the capability names, the hello the client sends and the messages the server
 * answers with. No Bukkit here, so every byte is unit-testable.
 */
public final class LinkProtocol {

    /** The channels' namespace. Still the client's original one; a rename is one constant. */
    public static final String NAMESPACE = "battleclient";
    public static final String HELLO = NAMESPACE + ":hello";
    public static final String WELCOME = NAMESPACE + ":welcome";
    public static final String RULES = NAMESPACE + ":rules";
    public static final String NOTIFY = NAMESPACE + ":notify";
    public static final String MATCH = NAMESPACE + ":match";
    /** Every channel the server sends on. */
    public static final List<String> OUTGOING = List.of(WELCOME, RULES, NOTIFY, MATCH);

    /** The protocol version this server speaks. */
    public static final int PROTOCOL = 1;

    /** The largest message on a channel, in bytes (the client refuses anything larger). */
    public static final int MAX_MESSAGE = 8 * 1024;
    public static final int MAX_MATCH_MESSAGE = 32 * 1024;
    /** The longest server id, in characters. */
    public static final int MAX_SERVER_ID = 64;
    /** The longest notification, in ticks. */
    public static final int MAX_NOTIFY_TICKS = 600;
    /** The longest text the client shows, in characters. */
    public static final int MAX_TEXT = LinkWire.MAX_TEXT;

    private LinkProtocol() {}

    /** The capability's name on the wire. */
    public static String wireName(VexClientCapability capability) {
        return switch (capability) {
            case RULES -> "rules.classic";
            case NOTIFY -> "notify";
            case MATCH -> "match";
        };
    }

    /** The capability a wire name stands for; empty for one this server does not grant ("screen"). */
    public static Optional<VexClientCapability> capability(String wireName) {
        for (VexClientCapability capability : VexClientCapability.values()) {
            if (wireName(capability).equals(wireName)) {
                return Optional.of(capability);
            }
        }
        return Optional.empty();
    }

    /** The channel a granted capability opens. */
    public static String channel(VexClientCapability capability) {
        return switch (capability) {
            case RULES -> RULES;
            case NOTIFY -> NOTIFY;
            case MATCH -> MATCH;
        };
    }

    /**
     * Client to server: what the client speaks.
     *
     * @param capabilities the known capabilities offered, in the client's order, each once
     */
    public record Hello(int protoMin, int protoMax, List<VexClientCapability> capabilities, String clientVersion) {

        public Hello {
            capabilities = List.copyOf(capabilities);
        }
    }

    /** Reads a hello, refusing anything larger or longer than the client itself may send. */
    public static Hello decodeHello(byte[] bytes) throws Malformed {
        if (bytes.length > MAX_MESSAGE) {
            throw new Malformed("message too large");
        }
        Reader reader = new Reader(bytes);
        int protoMin = reader.count();
        int protoMax = reader.count();
        int length = reader.listLength();
        List<VexClientCapability> offered = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            capability(reader.text(LinkWire.MAX_TEXT))
                    .filter(capability -> !offered.contains(capability))
                    .ifPresent(offered::add);
        }
        String clientVersion = LinkWire.clean(reader.text(LinkWire.MAX_TEXT));
        return new Hello(protoMin, protoMax, offered, clientVersion);
    }

    /** What the server answers a hello with: the version and capabilities it grants. */
    public record Grant(int protocol, List<VexClientCapability> capabilities) {

        public Grant {
            capabilities = Collections.unmodifiableList(new ArrayList<>(capabilities));
        }
    }

    /**
     * The answer to {@code hello}: version {@link #PROTOCOL} when the client speaks it, and the
     * capabilities the client offered that are also {@code enabled}. Empty when the versions do
     * not meet — then the server stays silent and the client plays as vanilla.
     */
    public static Optional<Grant> negotiate(Hello hello, Set<VexClientCapability> enabled) {
        if (hello.protoMin() > PROTOCOL || hello.protoMax() < PROTOCOL) {
            return Optional.empty();
        }
        List<VexClientCapability> granted = new ArrayList<>();
        for (VexClientCapability capability : hello.capabilities()) {
            if (enabled.contains(capability)) {
                granted.add(capability);
            }
        }
        return Optional.of(new Grant(PROTOCOL, granted));
    }

    /** Server to client: the version chosen, the capabilities granted, who the server is. */
    public static byte[] encodeWelcome(int protocol, Collection<VexClientCapability> capabilities, String serverId) {
        Writer writer = new Writer().varInt(protocol).varInt(capabilities.size());
        for (VexClientCapability capability : capabilities) {
            writer.text(wireName(capability));
        }
        // No partner attestation: the client's partner-only capability (screen) is never granted.
        return writer.text(serverId).blob(new byte[0]).finish();
    }

    /** Server to client: whether classic (1.7.10) combat is in force. */
    public static byte[] encodeRules(boolean classicCombat) {
        return new Writer().bool(classicCombat).finish();
    }

    /**
     * Server to client: a notification. Texts are cleaned and cut to {@link #MAX_TEXT} and the
     * time clamped to {@code [0, MAX_NOTIFY_TICKS]}; empty when nothing would be left to show
     * (the client refuses that and counts it against the server).
     */
    public static Optional<byte[]> encodeNotify(NotifyTone tone, String title, String body, int ticks) {
        String shownTitle = shown(title);
        String shownBody = shown(body);
        if (shownTitle.isEmpty() && shownBody.isEmpty()) {
            return Optional.empty();
        }
        int tone8 = switch (tone) {
            case INFO -> 0;
            case SUCCESS -> 1;
            case WARNING -> 2;
        };
        return Optional.of(new Writer()
                .u8(tone8)
                .text(shownTitle)
                .text(shownBody)
                .varInt(Math.max(0, Math.min(ticks, MAX_NOTIFY_TICKS)))
                .finish());
    }

    /**
     * Server to client: the state of a match. Texts are cleaned and cut; empty when the message
     * would exceed {@link #MAX_MATCH_MESSAGE} (the client refuses it unread).
     */
    public static Optional<byte[]> encodeMatch(VexClientMatch match) {
        Writer writer = new Writer().text(shown(match.phase()));
        writer.bool(match.secondsLeft().isPresent());
        match.secondsLeft().ifPresent(writer::varInt);
        writer.varInt(match.lines().size());
        for (VexClientMatch.Line line : match.lines()) {
            writer.text(shown(line.label())).text(shown(line.value()));
        }
        byte[] bytes = writer.finish();
        return bytes.length > MAX_MATCH_MESSAGE ? Optional.empty() : Optional.of(bytes);
    }

    /** A server id the client accepts: cleaned, 1 to {@link #MAX_SERVER_ID} characters. */
    public static boolean validServerId(String serverId) {
        String cleaned = LinkWire.clean(serverId);
        int length = cleaned.codePointCount(0, cleaned.length());
        return cleaned.equals(serverId) && length >= 1 && length <= MAX_SERVER_ID;
    }

    private static String shown(String text) {
        return LinkWire.cut(LinkWire.clean(text), MAX_TEXT);
    }
}

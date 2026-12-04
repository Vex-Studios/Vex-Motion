package lat.vex.motion.api.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import org.jetbrains.annotations.NotNull;

/**
 * The state of a match as the Vex Client shows it on its HUD: a phase name, an optional clock
 * and label/value lines. Immutable; every method returns a new instance.
 *
 * <pre>{@code
 * VexClientMatch.of("Round 2").clock(93).line("Blue", "3").line("Red", "1");
 * }</pre>
 */
public final class VexClientMatch {

    /** The most lines the client accepts. */
    public static final int MAX_LINES = 64;

    private static final VexClientMatch EMPTY = new VexClientMatch("", -1, List.of());

    private final String phase;
    private final int secondsLeft;
    private final List<Line> lines;

    private VexClientMatch(String phase, int secondsLeft, List<Line> lines) {
        this.phase = phase;
        this.secondsLeft = secondsLeft;
        this.lines = lines;
    }

    /** A match in {@code phase} ("Warmup", "Round 2"), with no clock and no lines yet. */
    public static @NotNull VexClientMatch of(@NotNull String phase) {
        return new VexClientMatch(Objects.requireNonNull(phase, "phase"), -1, List.of());
    }

    /** No match: sending it hides the match panel on the client. */
    public static @NotNull VexClientMatch empty() {
        return EMPTY;
    }

    /** The same match with a clock of {@code secondsLeft} (zero or more). */
    public @NotNull VexClientMatch clock(int secondsLeft) {
        if (secondsLeft < 0) {
            throw new IllegalArgumentException("secondsLeft must be zero or more: " + secondsLeft);
        }
        return new VexClientMatch(phase, secondsLeft, lines);
    }

    /** The same match without a clock. */
    public @NotNull VexClientMatch noClock() {
        return new VexClientMatch(phase, -1, lines);
    }

    /** The same match with one more line; at most {@link #MAX_LINES}. */
    public @NotNull VexClientMatch line(@NotNull String label, @NotNull String value) {
        if (lines.size() >= MAX_LINES) {
            throw new IllegalStateException("a match has at most " + MAX_LINES + " lines");
        }
        List<Line> more = new ArrayList<>(lines);
        more.add(new Line(label, value));
        return new VexClientMatch(phase, secondsLeft, Collections.unmodifiableList(more));
    }

    public @NotNull String phase() {
        return phase;
    }

    public @NotNull OptionalInt secondsLeft() {
        return secondsLeft < 0 ? OptionalInt.empty() : OptionalInt.of(secondsLeft);
    }

    /** The lines in order, unmodifiable. */
    public @NotNull List<Line> lines() {
        return lines;
    }

    /** Whether this is "no match": no phase and no lines. */
    public boolean isEmpty() {
        return phase.isEmpty() && lines.isEmpty();
    }

    /** One label/value line ("Blue", "3"). */
    public static final class Line {

        private final String label;
        private final String value;

        public Line(@NotNull String label, @NotNull String value) {
            this.label = Objects.requireNonNull(label, "label");
            this.value = Objects.requireNonNull(value, "value");
        }

        public @NotNull String label() {
            return label;
        }

        public @NotNull String value() {
            return value;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Line that && label.equals(that.label) && value.equals(that.value);
        }

        @Override
        public int hashCode() {
            return Objects.hash(label, value);
        }
    }
}

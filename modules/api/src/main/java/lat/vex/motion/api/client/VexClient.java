package lat.vex.motion.api.client;

import java.util.Objects;
import java.util.Optional;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The Vex Client link: which players joined with the Vex Client, and a way to reach their HUD.
 *
 * <pre>{@code
 * if (VexClient.isVexClient(player)) {
 *     VexClient.notify(player, NotifyTone.SUCCESS, "Victory", "You won the duel", 60);
 *     VexClient.match(player, VexClientMatch.of("Round 2").clock(93).line("Blue", "3"));
 * }
 * }</pre>
 *
 * <p>A player counts as a Vex Client once its hello was answered on this connection. The
 * hello is a declaration any client can imitate: never base a security decision (anticheat,
 * permissions, rewards) on it.</p>
 *
 * <p>Every method may be called from any thread and never throws for a missing plugin or a
 * vanilla player: without VexMotion, or with the link off in its config, nobody is a Vex
 * Client and every send answers {@code false}.</p>
 */
public final class VexClient {

    /** Implemented by the VexMotion plugin and published here while it is enabled. */
    public interface Link {

        /** Whether the link is on in VexMotion's config. */
        boolean enabled();

        boolean isVexClient(@NotNull Player player);

        @NotNull Optional<VexClientInfo> info(@NotNull Player player);

        boolean notify(@NotNull Player player, @NotNull NotifyTone tone,
                @NotNull String title, @NotNull String body, int ticks);

        boolean match(@NotNull Player player, @NotNull VexClientMatch match);
    }

    /** The longest notification, in ticks (30 s). A longer one is shortened. */
    public static final int MAX_NOTIFY_TICKS = 600;

    private static volatile Link link;

    private VexClient() {}

    /** Whether VexMotion is enabled with the Vex Client link on. */
    public static boolean available() {
        Link current = link;
        return current != null && current.enabled();
    }

    /** Whether {@code player} joined with the Vex Client and VexMotion answered its hello. */
    public static boolean isVexClient(@NotNull Player player) {
        Objects.requireNonNull(player, "player");
        Link current = link;
        return current != null && current.isVexClient(player);
    }

    /** What {@code player}'s client declared and was granted, or empty for anyone else. */
    public static @NotNull Optional<VexClientInfo> info(@NotNull Player player) {
        Objects.requireNonNull(player, "player");
        Link current = link;
        return current == null ? Optional.empty() : current.info(player);
    }

    /**
     * Shows a short notification on {@code player}'s HUD for {@code ticks} (at most
     * {@link #MAX_NOTIFY_TICKS}). Title and body are cut to 256 characters; formatting codes
     * ({@code §}) and control characters are removed; at least one of them must remain.
     *
     * @return whether it was sent: {@code false} for a player without the Vex Client, without
     *     the {@link VexClientCapability#NOTIFY} capability, whose client has not opened the
     *     channel yet, or after 10 notifications in the last second
     */
    public static boolean notify(@NotNull Player player, @NotNull NotifyTone tone,
            @NotNull String title, @NotNull String body, int ticks) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(tone, "tone");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(body, "body");
        Link current = link;
        return current != null && current.notify(player, tone, title, body, ticks);
    }

    /**
     * Shows {@code match} on {@code player}'s HUD, replacing the previous one.
     *
     * @return whether it was sent, under the same conditions as {@link #notify} (with the
     *     {@link VexClientCapability#MATCH} capability), and only while the message stays
     *     within the client's 32 KiB limit
     */
    public static boolean match(@NotNull Player player, @NotNull VexClientMatch match) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(match, "match");
        Link current = link;
        return current != null && current.match(player, match);
    }

    /** Hides the match panel on {@code player}'s HUD. */
    public static boolean clearMatch(@NotNull Player player) {
        return match(player, VexClientMatch.empty());
    }

    /** Internal: called by VexMotion on enable and disable. */
    public static void register(@Nullable Link implementation) {
        link = implementation;
    }
}

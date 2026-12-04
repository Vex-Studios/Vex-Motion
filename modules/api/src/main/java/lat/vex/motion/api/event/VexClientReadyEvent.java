package lat.vex.motion.api.event;

import java.util.Objects;
import lat.vex.motion.api.client.VexClientInfo;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when VexMotion has answered a Vex Client's hello: from now on
 * {@code VexClient.isVexClient(player)} is true. Fires on the player's own thread (the main
 * thread on Paper, the player's region on Folia), right after the welcome went out.
 *
 * <p>The notify and match channels open a moment later, when the client registers them, so a
 * send made from this handler may still answer {@code false}.</p>
 */
public final class VexClientReadyEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final VexClientInfo info;

    public VexClientReadyEvent(@NotNull Player player, @NotNull VexClientInfo info) {
        this.player = Objects.requireNonNull(player, "player");
        this.info = Objects.requireNonNull(info, "info");
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    /** What the client declared and was granted. */
    public @NotNull VexClientInfo getInfo() {
        return info;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}

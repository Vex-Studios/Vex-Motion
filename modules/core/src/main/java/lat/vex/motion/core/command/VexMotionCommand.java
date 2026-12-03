package lat.vex.motion.core.command;

import java.util.List;
import lat.vex.motion.core.VexMotionPlugin;
import lat.vex.motion.core.gui.MenuManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.permissions.Permissible;
import org.jetbrains.annotations.NotNull;

/**
 * The {@code /vexmotion} executor (spec §13). {@code reload} re-reads the
 * configuration (permission {@code vexmotion.command.reload}); {@code debug subscribe}
 * toggles streaming verbose debug lines to the caller's chat (permission {@code
 * vexmotion.command.debug}); a bare {@code /vexmotion} from a permitted player ({@code
 * vexmotion.command.use}) opens the in-game management menu, and from the console
 * prints the reload hint. plugin.yml already declares the command and its
 * permissions; this only supplies the executor.
 */
public final class VexMotionCommand implements CommandExecutor {

    static final String RELOAD_PERMISSION = "vexmotion.command.reload";
    static final String USE_PERMISSION = "vexmotion.command.use";
    static final String DEBUG_PERMISSION = "vexmotion.command.debug";
    /**
     * Earlier permission roots — Battle Motion ({@code battlemotion.*}) and upstream
     * Mental ({@code mental.*}). Still honoured so grants made before the rename keep
     * working, even where a permissions plugin does not expand plugin.yml children.
     */
    static final List<String> LEGACY_ROOTS = List.of("battlemotion.", "mental.");

    private final VexMotionPlugin plugin;
    private final MenuManager menus;

    public VexMotionCommand(@NotNull VexMotionPlugin plugin, @NotNull MenuManager menus) {
        this.plugin = plugin;
        this.menus = menus;
    }

    /**
     * Whether {@code permissible} holds {@code node} (a {@code vexmotion.*} node) or the
     * same node under one of the {@link #LEGACY_ROOTS}.
     */
    public static boolean allowed(@NotNull Permissible permissible, @NotNull String node) {
        if (permissible.hasPermission(node)) {
            return true;
        }
        String suffix = node.substring(node.indexOf('.') + 1);
        for (String root : LEGACY_ROOTS) {
            if (permissible.hasPermission(root + suffix)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender, @NotNull Command command,
            @NotNull String label, @NotNull String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!allowed(sender, RELOAD_PERMISSION)) {
                sender.sendMessage("§cYou lack the permission " + RELOAD_PERMISSION + ".");
                return true;
            }
            List<String> issues = plugin.reloadAll();
            if (issues.isEmpty()) {
                sender.sendMessage("§aVexMotion configuration reloaded.");
            } else {
                sender.sendMessage("§eVexMotion configuration reloaded with "
                        + issues.size() + " warning(s):");
                for (String issue : issues) {
                    sender.sendMessage("§7 - " + issue);
                }
            }
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("debug")) {
            return handleDebug(sender, args);
        }

        // A bare /vexmotion: a player opens the management menu; the console gets the hint.
        if (sender instanceof Player player) {
            if (!allowed(player, USE_PERMISSION)) {
                player.sendMessage("§cYou lack the permission " + USE_PERMISSION + ".");
                return true;
            }
            menus.openDashboard(player);
            return true;
        }

        sender.sendMessage("§7VexMotion v" + plugin.getDescription().getVersion()
                + " — the management menu is in-game only. Use §f/vexmotion reload§7 to reload the configuration.");
        return true;
    }

    /**
     * {@code /vexmotion debug subscribe} — toggles routing verbose debug lines to the
     * caller's own chat (the player-facing sink). Player-only (the lines are chat
     * output) and permission-gated; the subscription also clears on quit.
     */
    private boolean handleDebug(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§7/vexmotion debug subscribe streams debug output to a player's chat — run it in-game.");
            return true;
        }
        if (!allowed(player, DEBUG_PERMISSION)) {
            player.sendMessage("§cYou lack the permission " + DEBUG_PERMISSION + ".");
            return true;
        }
        if (args.length < 2 || !args[1].equalsIgnoreCase("subscribe")) {
            player.sendMessage("§7Usage: §f/vexmotion debug subscribe§7 — toggle streaming debug lines to your chat.");
            return true;
        }
        boolean nowSubscribed = plugin.playerDebugSink().toggle(player);
        if (nowSubscribed) {
            player.sendMessage("§aNow streaming VexMotion debug output to your chat. "
                    + "Run it again to stop; it clears automatically when you quit.");
            // A subscription is silent until the master switch and at least one
            // channel are live — say so, so an admin is not left wondering.
            if (!plugin.snapshot().debug().enabled() || plugin.snapshot().debug().categories().isEmpty()) {
                player.sendMessage("§7No debug channels are active yet — enable them in §f/vexmotion§7 › Debug.");
            }
        } else {
            player.sendMessage("§eStopped streaming VexMotion debug output to your chat.");
        }
        return true;
    }
}

package lat.vex.motion.tester.suite;

import java.util.List;
import lat.vex.motion.tester.Arena;
import lat.vex.motion.tester.VexMotionTesterPlugin;
import lat.vex.motion.tester.TestCase;
import lat.vex.motion.tester.fake.FakePlayer;
import lat.vex.motion.core.VexMotionPlugin;
import lat.vex.motion.core.gui.Menu;
import org.bukkit.Bukkit;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

/**
 * The {@code /vexmotion} command surface (spec §13): {@code reload} re-reads the
 * config with the {@code vexmotion.command.reload} permission; a bare {@code /vexmotion}
 * from a permitted player opens the descriptor-driven management menu (Phase 6),
 * and from the console prints the reload hint. Both the console and a permitted
 * player must see the command handled (the executor always returns true), and the
 * player's menu must actually open — the holder-identity contract the click router
 * routes on.
 */
public final class CommandSuite {

    private CommandSuite() {}

    public static @NotNull List<TestCase> tests(
            @NotNull VexMotionPlugin mental, @NotNull VexMotionTesterPlugin tester) {
        return List.of(
                new TestCase("command: console reload and bare hint are handled", context -> {
                    boolean reload = context.sync(() ->
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "vexmotion reload"));
                    context.expect(reload, "'vexmotion reload' was not handled");

                    boolean bare = context.sync(() ->
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "vexmotion"));
                    context.expect(bare, "bare 'vexmotion' from the console was not handled");
                }),
                new TestCase("command: the earlier names still work as aliases", context -> {
                    for (String alias : List.of("battlemotion", "mental", "mtl")) {
                        boolean handled = context.sync(() ->
                                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), alias));
                        context.expect(handled, "the '" + alias + "' alias was not handled");
                    }
                }),
                new TestCase("command: a permitted player opens the dashboard menu", context -> {
                    FakePlayer player = new FakePlayer(tester, mental.scheduling());
                    try {
                        context.syncRun(() ->
                                player.spawn(Arena.prepare(Bukkit.getWorlds().get(0))));
                        context.awaitTicks(3);
                        boolean handled = context.sync(() -> {
                            player.player().addAttachment(tester, "vexmotion.command.use", true);
                            return Bukkit.dispatchCommand(player.player(), "vexmotion");
                        });
                        context.expect(handled, "bare /vexmotion was not handled for a permitted player");
                        // open() defers the inventory work onto the player's region
                        // thread (a tick on Paper); give it a few ticks, then assert
                        // the holder-identity contract the click router routes on.
                        context.awaitTicks(3);
                        boolean menuOpen = context.sync(() -> menuOpen(player));
                        context.expect(menuOpen, "/vexmotion did not open the management menu");
                    } finally {
                        context.syncRun(() -> {
                            player.player().closeInventory();
                            player.remove();
                        });
                    }
                }));
    }

    private static boolean menuOpen(@NotNull FakePlayer player) {
        InventoryHolder holder = player.player().getOpenInventory().getTopInventory().getHolder();
        return holder instanceof Menu;
    }
}

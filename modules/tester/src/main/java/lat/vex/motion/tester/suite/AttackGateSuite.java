package lat.vex.motion.tester.suite;

import java.util.List;
import java.util.UUID;
import lat.vex.motion.core.VexMotionPlugin;
import lat.vex.motion.kernel.wire.AttackGate;
import lat.vex.motion.tester.Arena;
import lat.vex.motion.tester.TestCase;
import lat.vex.motion.tester.TestContext;
import lat.vex.motion.tester.VexMotionTesterPlugin;
import lat.vex.motion.tester.fake.FakePlayer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;

/**
 * The fast path's pre-hit gate on a real server: the presences it decides from
 * are the ones the live session service publishes for real players, so a swing
 * from far away, from a spectator, or at oneself is refused before any knock is
 * planned.
 *
 * <p>A clientless {@code FakePlayer} attacks through NMS {@code Player#attack},
 * which never crosses the PacketEvents INTERACT_ENTITY path the gate guards, so
 * this suite asserts the gate's decision against the published presences, not a
 * forged packet. The decision itself (worlds, NaN, edges) is pinned by the
 * kernel's {@code AttackGateTest}.</p>
 */
public final class AttackGateSuite {

    // The authoritative step's feet-to-feet bound: (6 vanilla + 1 leniency)².
    private static final double MAX_REACH_SQUARED = 7.0 * 7.0;

    private AttackGateSuite() {}

    public static @NotNull List<TestCase> tests(
            @NotNull VexMotionPlugin mental, @NotNull VexMotionTesterPlugin tester) {
        return List.of(new TestCase("attack gate: live presences refuse far, spectator and self swings",
                context -> run(mental, tester, context)));
    }

    private static void run(VexMotionPlugin mental, VexMotionTesterPlugin tester, TestContext context)
            throws Exception {
        FakePlayer attacker = new FakePlayer(tester, mental.scheduling());
        FakePlayer victim = new FakePlayer(tester, mental.scheduling());
        AttackGate gate = mental.sessions().attackGate();
        try {
            Location centre = context.sync(() -> Arena.prepare(Bukkit.getWorlds().get(0)));
            context.syncRun(() -> {
                attacker.spawn(Arena.offset(centre, 0, 0));
                victim.spawn(Arena.offset(centre, 0, 2.5));
            });
            UUID a = attacker.uuid();
            UUID v = victim.uuid();
            // Presences are republished every session tick, so wait for the spawn positions to land.
            context.awaitUntil(() -> gate.check(a, v, MAX_REACH_SQUARED) == null, 40,
                    () -> "a close same-world swing to pass the gate (got " + gate.check(a, v, MAX_REACH_SQUARED)
                            + "; attacker " + gate.presenceOf(a) + ", victim " + gate.presenceOf(v) + ")");
            context.expect(gate.check(a, a, MAX_REACH_SQUARED) == AttackGate.Refusal.SELF,
                    "attacking oneself must be refused");

            // Far away in the same world: refused once the move is published.
            context.syncRun(() -> victim.player().teleport(Arena.offset(centre, 0, 40)));
            context.awaitUntil(() -> gate.check(a, v, MAX_REACH_SQUARED) == AttackGate.Refusal.OUT_OF_REACH, 40,
                    "a victim 40 blocks away to be refused as out of reach");

            // Back in reach, but the attacker is a spectator.
            context.syncRun(() -> {
                victim.player().teleport(Arena.offset(centre, 0, 2.5));
                attacker.player().setGameMode(GameMode.SPECTATOR);
            });
            context.awaitUntil(
                    () -> gate.check(a, v, MAX_REACH_SQUARED) == AttackGate.Refusal.ATTACKER_CANNOT_FIGHT, 40,
                    "a spectator attacker to be refused");

            // Survival again, in reach: the legitimate swing passes once more.
            context.syncRun(() -> attacker.player().setGameMode(GameMode.SURVIVAL));
            context.awaitUntil(() -> gate.check(a, v, MAX_REACH_SQUARED) == null, 40,
                    "the legitimate swing to pass again");
        } finally {
            context.syncRun(() -> {
                attacker.remove();
                victim.remove();
            });
        }
    }
}

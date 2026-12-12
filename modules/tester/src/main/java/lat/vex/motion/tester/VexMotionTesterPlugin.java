package lat.vex.motion.tester;

import java.util.ArrayList;
import java.util.List;
import lat.vex.motion.platform.Scheduling;
import lat.vex.motion.platform.TaskHandle;
import lat.vex.motion.tester.suite.AttackGateSuite;
import lat.vex.motion.tester.suite.BlockingSuite;
import lat.vex.motion.tester.suite.BootSuite;
import lat.vex.motion.tester.suite.CombatTest8cSuite;
import lat.vex.motion.tester.suite.CommandSuite;
import lat.vex.motion.tester.suite.ConsumableRulesSuite;
import lat.vex.motion.tester.suite.ComboSuite;
import lat.vex.motion.tester.suite.CosmeticSmokeSuite;
import lat.vex.motion.tester.suite.DamageRulesSuite;
import lat.vex.motion.tester.suite.EraParitySuite;
import lat.vex.motion.tester.suite.FeedbackCoherenceSuite;
import lat.vex.motion.tester.suite.FeedbackSuite;
import lat.vex.motion.tester.suite.FishingSuite;
import lat.vex.motion.tester.suite.FoliaCombatSmoke;
import lat.vex.motion.tester.suite.HitboxSuite;
import lat.vex.motion.tester.suite.InventoryRulesSuite;
import lat.vex.motion.tester.suite.KnockbackSuite;
import lat.vex.motion.tester.suite.PotsSuite;
import lat.vex.motion.tester.suite.ProfileSuite;
import lat.vex.motion.tester.suite.ProjectileSuite;
import lat.vex.motion.tester.suite.ReloadSuite;
import lat.vex.motion.tester.suite.RulesBundleSuite;
import lat.vex.motion.tester.suite.TimingOverrideSuite;
import lat.vex.motion.tester.suite.ZeroTouchSuite;
import lat.vex.motion.core.VexMotionPlugin;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Boots inside a real server next to Mental, waits for the world to settle,
 * runs the suite, writes PASS/FAIL for the Gradle build, and shuts the
 * server down. On Folia the boot suite runs plus the Folia combat smoke — a
 * same-region pair driven entirely on their owning region threads (the
 * Paper-shaped era suites drive cross-region state from one global context,
 * which Folia forbids; see {@code FoliaCombatSmoke} and Task 5.6).
 *
 * <p>On a plain server the active list is
 * {@code Boot, Knockback, Profile, Fishing, Projectile, EraParity, DamageRules,
 * Blocking, ConsumableRules, CosmeticSmoke, Feedback, FeedbackCoherence, Hitbox,
 * InventoryRules, Pots, Command, Combo, Reload, ZeroTouch, CombatTest8c,
 * RulesBundle}.</p>
 */
public final class VexMotionTesterPlugin extends JavaPlugin {

    private static final long SETTLE_TICKS = 40L;

    @Override
    public void onEnable() {
        // The run task stamps every boot with a fresh freshness nonce; the
        // tester echoes it into the verdict line so a leftover test-results.txt
        // from an earlier boot can never masquerade as this run's answer.
        // Absent (a manual boot) it defaults to "0" — the check tasks then only
        // pass when they too expect "0", which they never do under the gate.
        String nonce = System.getProperty("vexmotion.tester.nonce", "0");

        VexMotionPlugin mental = (VexMotionPlugin) getServer().getPluginManager().getPlugin("VexMotion");
        if (mental == null) {
            getLogger().severe("VexMotion is not installed — cannot test");
            TestResultWriter.write(this, false, List.of("VexMotion plugin missing"), nonce);
            getServer().shutdown();
            return;
        }

        // The suite tier for this boot, from the integration harness (-Dvexmotion.tester.suites). "boot" is
        // the legacy-backport classload/boot-safety tier: run BootSuite ONLY, whatever else is detected —
        // feature correctness on those versions is promoted per-phase. Any other value (or absent, a manual
        // boot) keeps the historical behavior, so every modern/Folia entry is untouched.
        String suites = System.getProperty("vexmotion.tester.suites", "");
        boolean bootOnly = "boot".equals(suites);

        Scheduling scheduling = mental.scheduling();
        TaskHandle[] starter = new TaskHandle[1];
        starter[0] = scheduling.repeatGlobal(SETTLE_TICKS, 72_000L, () -> {
            starter[0].cancel();
            List<TestCase> suite = new ArrayList<>(BootSuite.tests(mental));
            if (bootOnly) {
                getLogger().info("vexmotion.tester.suites=boot — running the boot suite only "
                        + "(legacy classload/boot-safety tier).");
            } else if (mental.capabilities().folia()) {
                // The Paper-shaped era suites drive cross-region state from one
                // global context, which Folia forbids; the Folia smoke instead
                // drives a same-region pair with every action on its owning region
                // thread and asserts the journal-recorded desk delivery (Task 5.6).
                getLogger().info("Folia detected — running boot + the Folia combat smoke.");
                suite.addAll(FoliaCombatSmoke.tests(mental, this));
            } else {
                suite.addAll(KnockbackSuite.tests(mental, this));
                suite.addAll(ProfileSuite.tests(mental, this));
                suite.addAll(FishingSuite.tests(mental, this));
                suite.addAll(ProjectileSuite.tests(mental, this));
                suite.addAll(EraParitySuite.tests(mental, this));
                suite.addAll(DamageRulesSuite.tests(mental, this));
                suite.addAll(BlockingSuite.tests(mental, this));
                suite.addAll(ConsumableRulesSuite.tests(mental, this));
                suite.addAll(CosmeticSmokeSuite.tests(mental, this));
                suite.addAll(FeedbackSuite.tests(mental, this));
                suite.addAll(FeedbackCoherenceSuite.tests(mental, this));
                suite.addAll(HitboxSuite.tests(mental, this));
                suite.addAll(AttackGateSuite.tests(mental, this));
                suite.addAll(InventoryRulesSuite.tests(mental, this));
                suite.addAll(PotsSuite.tests(mental, this));
                suite.addAll(CommandSuite.tests(mental, this));
                suite.addAll(ComboSuite.tests(mental, this));
                suite.addAll(ReloadSuite.tests(mental));
                suite.addAll(ZeroTouchSuite.tests(mental, this));
                // The CT8c import suites run LAST: they enable/assert/teardown every
                // CT8c feature and apply whole rules bundles (the vanilla one turns the
                // delivery engine off), each self-restoring — kept last so the
                // established suites run first on the known-good default state.
                suite.addAll(CombatTest8cSuite.tests(mental, this));
                // The public timing-override service (gen-3 HitTimingOverrides):
                // enable/assert/teardown its own ct8c cases, so kept beside CT8c.
                suite.addAll(TimingOverrideSuite.tests(mental, this));
                suite.addAll(RulesBundleSuite.tests(mental, this));
            }
            new TestHarness(this, scheduling, nonce).run(suite);
        });
    }
}

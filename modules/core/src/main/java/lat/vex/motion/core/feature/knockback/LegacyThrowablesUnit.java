package lat.vex.motion.core.feature.knockback;

import java.util.concurrent.ThreadLocalRandom;
import lat.vex.motion.core.Vectors;
import lat.vex.motion.core.config.Snapshot;
import lat.vex.motion.core.feature.Feature;
import lat.vex.motion.core.feature.FeatureUnit;
import lat.vex.motion.core.feature.Scope;
import lat.vex.motion.kernel.math.ThrowLaunchMath;
import org.bukkit.Location;
import org.bukkit.entity.Egg;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.ThrownExpBottle;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileLaunchEvent;

/**
 * 1.7.10 thrown items ({@code legacy-throwables}): a snowball, egg, ender pearl, splash potion
 * or bottle o' enchanting a player throws leaves with 1.7.10's launch velocity
 * ({@link ThrowLaunchMath}): along the look, a gaussian spread, and none of the thrower's own
 * motion (the modern launch adds it). Gravity and drag are already the same on the modern
 * server, so only the launch is rewritten. Default OFF.
 *
 * <p>Runs at {@code LOW}, before the features that reshape a launch on purpose
 * ({@code fast-pots} at NORMAL, {@code ct8c-projectiles} at NORMAL), so they still act on the
 * 1.7.10 vector. {@code ct8c-projectiles} is another era's rule: the bundles never turn both
 * on.</p>
 */
public final class LegacyThrowablesUnit implements FeatureUnit, Listener {

    @Override
    public Feature descriptor() {
        return Feature.LEGACY_THROWABLES;
    }

    @Override
    public void assemble(Scope scope, Snapshot snapshot) {
        scope.listen(this);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent event) {
        Projectile projectile = event.getEntity();
        if (!(projectile.getShooter() instanceof Player thrower)) {
            return;
        }
        float pitchOffset;
        float speed;
        if (projectile instanceof Snowball || projectile instanceof Egg || projectile instanceof EnderPearl) {
            pitchOffset = 0.0f;
            speed = ThrowLaunchMath.THROWABLE_SPEED;
        } else if (projectile instanceof ThrownPotion) {
            pitchOffset = ThrowLaunchMath.LOBBED_PITCH_OFFSET;
            speed = ThrowLaunchMath.POTION_SPEED;
        } else if (projectile instanceof ThrownExpBottle) {
            pitchOffset = ThrowLaunchMath.LOBBED_PITCH_OFFSET;
            speed = ThrowLaunchMath.EXP_BOTTLE_SPEED;
        } else {
            return;
        }
        Location eyes = thrower.getLocation();
        projectile.setVelocity(Vectors.toBukkit(ThrowLaunchMath.launch(
                eyes.getYaw(), eyes.getPitch(), pitchOffset, speed, ThreadLocalRandom.current())));
    }
}

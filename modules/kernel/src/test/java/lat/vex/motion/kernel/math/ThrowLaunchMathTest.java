package lat.vex.motion.kernel.math;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.random.RandomGenerator;
import lat.vex.motion.kernel.model.KnockbackVector;
import org.junit.jupiter.api.Test;

/**
 * Expectations worked out by hand from 1.7.10's {@code EntityThrowable}: the direction times
 * 0.4, normalized, plus 0.0075 x gaussian per axis, times the item's speed; no motion of the
 * thrower in it.
 */
class ThrowLaunchMathTest {

    /** A gaussian source that always answers {@code value}. */
    private static RandomGenerator gaussian(double value) {
        return new RandomGenerator() {
            @Override
            public long nextLong() {
                return 0;
            }

            @Override
            public double nextGaussian() {
                return value;
            }
        };
    }

    @Test
    void aLevelThrowSouthIsTheSpeedAlongZ() {
        KnockbackVector v = ThrowLaunchMath.launch(0.0f, 0.0f, 0.0f,
                ThrowLaunchMath.THROWABLE_SPEED, gaussian(0.0));
        assertEquals(0.0, v.x(), 1e-9);
        assertEquals(0.0, v.y(), 1e-9);
        assertEquals(1.5, v.z(), 1e-6);
    }

    @Test
    void facingWestThrowsAlongNegativeX() {
        KnockbackVector v = ThrowLaunchMath.launch(90.0f, 0.0f, 0.0f,
                ThrowLaunchMath.THROWABLE_SPEED, gaussian(0.0));
        assertEquals(-1.5, v.x(), 1e-4);
        assertEquals(0.0, v.z(), 1e-4);
    }

    /** A potion thrown level leaves 20 degrees up, at 0.5: the vertical part is not normalized
     * away. Direction (0, sin 20, 1) * 0.4 normalized: y = sin20 / sqrt(1 + sin²20). */
    @Test
    void aPotionIsLobbedTwentyDegreesUp() {
        KnockbackVector v = ThrowLaunchMath.launch(0.0f, 0.0f, ThrowLaunchMath.LOBBED_PITCH_OFFSET,
                ThrowLaunchMath.POTION_SPEED, gaussian(0.0));
        double s = Math.sin(Math.toRadians(20));
        double n = Math.sqrt(1 + s * s);
        assertEquals(0.5 * s / n, v.y(), 1e-4);
        assertEquals(0.5 / n, v.z(), 1e-4);
    }

    /** The spread is 0.0075 per unit gaussian on each axis, before the speed. */
    @Test
    void theSpreadIsTheGaussianTimesZeroPointZeroZeroSevenFive() {
        KnockbackVector v = ThrowLaunchMath.launch(0.0f, 0.0f, 0.0f,
                ThrowLaunchMath.THROWABLE_SPEED, gaussian(2.0));
        double spread = 2.0 * 0.0075f;
        assertEquals(spread * 1.5, v.x(), 1e-9);
        assertEquals(spread * 1.5, v.y(), 1e-9);
        assertEquals((1.0 + spread) * 1.5, v.z(), 1e-6);
    }
}

package lat.vex.motion.kernel.math;

import java.util.random.RandomGenerator;
import lat.vex.motion.kernel.model.KnockbackVector;

/**
 * The 1.7.10 launch of a thrown item ({@code EntityThrowable}'s player constructor and its
 * {@code setThrowableHeading}): snowballs, eggs, ender pearls, splash potions and bottles o'
 * enchanting.
 *
 * <p>Direction from the thrower's yaw and pitch (pitch plus the item's offset) times 0.4 in
 * float, through 1.7.10's 65536-entry sine table ({@code MathHelper.sin}/{@code cos}); then
 * normalized by a float length, a gaussian of 0.0075 times the inaccuracy (1.0) added to each
 * axis, and the whole scaled by the item's speed. Unlike the modern launch, the thrower's own
 * motion is NOT added.</p>
 *
 * <p>Not reproduced: 1.7.10 also started the projectile 0.16 to the thrower's side
 * ({@code posX -= cos(yaw) * 0.16F}); moving a projectile as it spawns is not safe on every
 * platform (Folia), so it starts where the server puts it, 0.1 below the eyes.</p>
 */
public final class ThrowLaunchMath {

    /** {@code EntityThrowable.func_70182_d}: snowball, egg, ender pearl. */
    public static final float THROWABLE_SPEED = 1.5f;
    /** {@code EntityPotion.func_70182_d}. */
    public static final float POTION_SPEED = 0.5f;
    /** {@code EntityExpBottle.func_70182_d}. */
    public static final float EXP_BOTTLE_SPEED = 0.7f;
    /** {@code func_70183_g} of a splash potion and a bottle o' enchanting: thrown 20 degrees up. */
    public static final float LOBBED_PITCH_OFFSET = -20.0f;
    /** {@code setThrowableHeading}'s inaccuracy for a player's throw. */
    public static final float INACCURACY = 1.0f;

    private static final float[] SIN_TABLE = new float[65536];

    static {
        for (int i = 0; i < SIN_TABLE.length; i++) {
            SIN_TABLE[i] = (float) Math.sin(i * Math.PI * 2.0 / 65536.0);
        }
    }

    private ThrowLaunchMath() {}

    /** 1.7.10's {@code MathHelper.sin}. */
    static float sin(float radians) {
        return SIN_TABLE[(int) (radians * 10430.378f) & 65535];
    }

    /** 1.7.10's {@code MathHelper.cos}. */
    static float cos(float radians) {
        return SIN_TABLE[(int) (radians * 10430.378f + 16384.0f) & 65535];
    }

    /**
     * The launch velocity of an item thrown by a player facing {@code yaw}/{@code pitch}.
     *
     * @param pitchOffset the item's {@code func_70183_g} (0, or -20 for potions and bottles)
     * @param speed the item's {@code func_70182_d}
     */
    public static KnockbackVector launch(float yaw, float pitch, float pitchOffset, float speed,
            RandomGenerator random) {
        float yawRad = yaw / 180.0f * (float) Math.PI;
        float pitchRad = pitch / 180.0f * (float) Math.PI;
        float scale = 0.4f;
        double x = -sin(yawRad) * cos(pitchRad) * scale;
        double z = cos(yawRad) * cos(pitchRad) * scale;
        double y = -sin((pitch + pitchOffset) / 180.0f * (float) Math.PI) * scale;
        float length = (float) Math.sqrt(x * x + y * y + z * z);
        x /= length;
        y /= length;
        z /= length;
        x += random.nextGaussian() * 0.0075f * INACCURACY;
        y += random.nextGaussian() * 0.0075f * INACCURACY;
        z += random.nextGaussian() * 0.0075f * INACCURACY;
        return new KnockbackVector(x * speed, y * speed, z * speed);
    }
}

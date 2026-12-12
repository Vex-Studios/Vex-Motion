package lat.vex.motion.kernel.wire;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The server-side preconditions a player-on-player ATTACK must meet before the
 * netty fast path touches the victim at all (its pre-sent velocity burst
 * included).
 *
 * <p>The fast path cancels the vanilla attack packet, so vanilla's own checks
 * (same level, interaction range, a living non-spectator attacker, no
 * self-attack) never run for it. The authoritative step re-checks most of them
 * on the owning thread, but only AFTER the knock was already shipped to the
 * victim's client. This gate makes the same decision up front, on the netty
 * thread, from a frozen presence each player publishes on its own thread: where
 * it stands, in which world, and whether it can fight. A refused swing is left
 * to vanilla, which judges the packet with its own rules.</p>
 *
 * <p>Writes happen on each player's owning thread; the netty thread reads.
 * A presence is one immutable record, so a reader never sees a position from
 * one world paired with another world's id.</p>
 */
public final class AttackGate {

    /** Where a player stands and whether it can fight, as last published on its owning thread. */
    public record Presence(UUID world, boolean spectator, boolean dead, double x, double y, double z) {

        public Presence {
            Objects.requireNonNull(world, "world");
        }
    }

    /** Why a swing may not take the fast path. */
    public enum Refusal {
        /** The attacker targeted its own entity (vanilla disconnects for this). */
        SELF,
        /** No presence published yet for the attacker. */
        UNKNOWN_ATTACKER,
        /** No presence published yet for the victim. */
        UNKNOWN_VICTIM,
        /** The attacker is dead or a spectator. */
        ATTACKER_CANNOT_FIGHT,
        /** The victim is dead or a spectator. */
        VICTIM_CANNOT_BE_HIT,
        /** Attacker and victim are in different worlds. */
        OTHER_WORLD,
        /** The victim is farther than the allowed reach. */
        OUT_OF_REACH
    }

    private final ConcurrentHashMap<UUID, Presence> presences = new ConcurrentHashMap<>();

    /** Publishes {@code player}'s presence (owning thread). */
    public void publish(UUID player, Presence presence) {
        presences.put(Objects.requireNonNull(player, "player"), Objects.requireNonNull(presence, "presence"));
    }

    /** The last presence published for {@code player}, or null. */
    public Presence presenceOf(UUID player) {
        return presences.get(player);
    }

    public void forget(UUID player) {
        presences.remove(player);
    }

    public void clear() {
        presences.clear();
    }

    /**
     * Decides whether {@code attacker} may hit {@code victim} on the fast path.
     *
     * @param maxReachSquared the squared feet-to-feet distance the authoritative step allows
     * @return null when the swing may proceed, otherwise why it may not
     */
    public Refusal check(UUID attacker, UUID victim, double maxReachSquared) {
        if (attacker == null || victim == null) {
            return attacker == null ? Refusal.UNKNOWN_ATTACKER : Refusal.UNKNOWN_VICTIM;
        }
        if (attacker.equals(victim)) {
            return Refusal.SELF;
        }
        Presence a = presences.get(attacker);
        if (a == null) {
            return Refusal.UNKNOWN_ATTACKER;
        }
        Presence v = presences.get(victim);
        if (v == null) {
            return Refusal.UNKNOWN_VICTIM;
        }
        return judge(a, v, maxReachSquared);
    }

    /** The pure decision for two published presences; null when the swing may proceed. */
    public static Refusal judge(Presence attacker, Presence victim, double maxReachSquared) {
        if (attacker.dead() || attacker.spectator()) {
            return Refusal.ATTACKER_CANNOT_FIGHT;
        }
        if (victim.dead() || victim.spectator()) {
            return Refusal.VICTIM_CANNOT_BE_HIT;
        }
        if (!attacker.world().equals(victim.world())) {
            return Refusal.OTHER_WORLD;
        }
        double dx = attacker.x() - victim.x();
        double dy = attacker.y() - victim.y();
        double dz = attacker.z() - victim.z();
        double distanceSquared = dx * dx + dy * dy + dz * dz;
        // Written so that a NaN coordinate (a corrupt or forged position) is refused too.
        if (!(distanceSquared <= maxReachSquared)) {
            return Refusal.OUT_OF_REACH;
        }
        return null;
    }
}

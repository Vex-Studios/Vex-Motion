package lat.vex.motion.kernel.wire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.UUID;
import lat.vex.motion.kernel.wire.AttackGate.Presence;
import lat.vex.motion.kernel.wire.AttackGate.Refusal;
import org.junit.jupiter.api.Test;

class AttackGateTest {

    // The authoritative step's feet-to-feet bound: (6 vanilla + 1 leniency)².
    private static final double MAX_REACH_SQUARED = 7.0 * 7.0;

    private final AttackGate gate = new AttackGate();
    private final UUID attacker = UUID.randomUUID();
    private final UUID victim = UUID.randomUUID();
    private final UUID overworld = UUID.randomUUID();
    private final UUID nether = UUID.randomUUID();

    private static Presence standing(UUID world, double x, double z) {
        return new Presence(world, false, false, x, 64, z);
    }

    @Test
    void anOrdinaryCloseSwingIsAllowed() {
        gate.publish(attacker, standing(overworld, 0, 0));
        gate.publish(victim, standing(overworld, 0, 3));
        assertNull(gate.check(attacker, victim, MAX_REACH_SQUARED));
    }

    @Test
    void theEdgeOfTheAuthoritativeReachIsStillAllowed() {
        gate.publish(attacker, standing(overworld, 0, 0));
        gate.publish(victim, standing(overworld, 0, 7));
        assertNull(gate.check(attacker, victim, MAX_REACH_SQUARED));
    }

    @Test
    void aVictimFarAwayIsRefused() {
        gate.publish(attacker, standing(overworld, 0, 0));
        gate.publish(victim, standing(overworld, 0, 50));
        assertEquals(Refusal.OUT_OF_REACH, gate.check(attacker, victim, MAX_REACH_SQUARED));
    }

    @Test
    void aVictimJustPastTheReachIsRefused() {
        gate.publish(attacker, standing(overworld, 0, 0));
        gate.publish(victim, standing(overworld, 0, 7.01));
        assertEquals(Refusal.OUT_OF_REACH, gate.check(attacker, victim, MAX_REACH_SQUARED));
    }

    @Test
    void aVictimInAnotherWorldIsRefusedEvenAtTheSameCoordinates() {
        gate.publish(attacker, standing(overworld, 10, 10));
        gate.publish(victim, standing(nether, 10, 10));
        assertEquals(Refusal.OTHER_WORLD, gate.check(attacker, victim, MAX_REACH_SQUARED));
    }

    @Test
    void attackingYourselfIsRefused() {
        gate.publish(attacker, standing(overworld, 0, 0));
        assertEquals(Refusal.SELF, gate.check(attacker, attacker, MAX_REACH_SQUARED));
    }

    @Test
    void aSpectatorOrDeadAttackerIsRefused() {
        gate.publish(victim, standing(overworld, 0, 2));
        gate.publish(attacker, new Presence(overworld, true, false, 0, 64, 0));
        assertEquals(Refusal.ATTACKER_CANNOT_FIGHT, gate.check(attacker, victim, MAX_REACH_SQUARED));
        gate.publish(attacker, new Presence(overworld, false, true, 0, 64, 0));
        assertEquals(Refusal.ATTACKER_CANNOT_FIGHT, gate.check(attacker, victim, MAX_REACH_SQUARED));
    }

    @Test
    void aSpectatorOrDeadVictimIsRefused() {
        gate.publish(attacker, standing(overworld, 0, 0));
        gate.publish(victim, new Presence(overworld, true, false, 0, 64, 2));
        assertEquals(Refusal.VICTIM_CANNOT_BE_HIT, gate.check(attacker, victim, MAX_REACH_SQUARED));
        gate.publish(victim, new Presence(overworld, false, true, 0, 64, 2));
        assertEquals(Refusal.VICTIM_CANNOT_BE_HIT, gate.check(attacker, victim, MAX_REACH_SQUARED));
    }

    @Test
    void playersWithNoPublishedPresenceAreRefused() {
        assertEquals(Refusal.UNKNOWN_ATTACKER, gate.check(attacker, victim, MAX_REACH_SQUARED));
        gate.publish(attacker, standing(overworld, 0, 0));
        assertEquals(Refusal.UNKNOWN_VICTIM, gate.check(attacker, victim, MAX_REACH_SQUARED));
        gate.publish(victim, standing(overworld, 0, 1));
        gate.forget(victim);
        assertEquals(Refusal.UNKNOWN_VICTIM, gate.check(attacker, victim, MAX_REACH_SQUARED));
    }

    @Test
    void aNanPositionIsRefused() {
        gate.publish(attacker, standing(overworld, Double.NaN, 0));
        gate.publish(victim, standing(overworld, 0, 1));
        assertEquals(Refusal.OUT_OF_REACH, gate.check(attacker, victim, MAX_REACH_SQUARED));
    }

    @Test
    void theLatestPresenceWins() {
        gate.publish(attacker, standing(overworld, 0, 0));
        gate.publish(victim, standing(nether, 0, 1));
        assertEquals(Refusal.OTHER_WORLD, gate.check(attacker, victim, MAX_REACH_SQUARED));
        // The victim came back through a portal next to the attacker.
        gate.publish(victim, standing(overworld, 0, 1));
        assertNull(gate.check(attacker, victim, MAX_REACH_SQUARED));
    }
}

package lat.vex.motion.core.feature.cadence;

import lat.vex.motion.core.config.Snapshot;
import lat.vex.motion.core.feature.Feature;
import lat.vex.motion.core.feature.FeatureUnit;
import lat.vex.motion.core.feature.Scope;

/**
 * Suppresses the 1.9 attack-result sounds (the retired
 * {@code module.rules.sound.AttackSoundModule} on the v5 seam) — a single netty
 * packet half registered through the unit's scope, so it dies with the feature
 * (no split-brain). Purely cosmetic (clientPresentation facet HANDLED, the others
 * NONE): combat plays no sound on swing, as in 1.7/1.8.
 */
public final class AttackSoundsUnit implements FeatureUnit {

    @Override
    public Feature descriptor() {
        return Feature.ATTACK_SOUNDS;
    }

    @Override
    public void assemble(Scope scope, Snapshot snapshot) {
        scope.packets(new AttackSoundListener());
    }
}

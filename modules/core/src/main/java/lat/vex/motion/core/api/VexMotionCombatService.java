package lat.vex.motion.core.api;

import java.util.UUID;
import lat.vex.motion.api.ComboView;
import lat.vex.motion.api.VexMotionCombat;
import lat.vex.motion.kernel.model.TickStamp;
import lat.vex.motion.kernel.port.TickClock;
import lat.vex.motion.core.feature.combo.ComboViewBook;
import lat.vex.motion.core.session.SessionService;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * The gen-3 {@link VexMotionCombat} implementation. Held handles degrade to the
 * NONE/false shapes the moment combo detection stops (module toggle-off or
 * plugin disable) — never an exception, never stale ACTIVE state (§4).
 */
public final class VexMotionCombatService implements VexMotionCombat {

    private final SessionService sessions;
    private final ComboViewBook views;
    private final TickClock clock;

    public VexMotionCombatService(SessionService sessions, ComboViewBook views, TickClock clock) {
        this.sessions = sessions;
        this.views = views;
        this.clock = clock;
    }

    @Override
    public @NotNull ComboView comboOn(@NotNull UUID victim) {
        if (!sessions.comboDetectionLive()) {
            return ComboViewBook.NONE_VIEW;
        }
        return views.viewOf(victim);
    }

    @Override
    public boolean hurtWindowClear(@NotNull Player victim) {
        if (!sessions.comboDetectionLive()) {
            return false;   // the §4 defunct-handle shape
        }
        return WindowJudge.clear(victim.getNoDamageTicks(), victim.getMaximumNoDamageTicks());
    }

    @Override
    public long currentTick() {
        TickStamp now = clock.current();
        return now.known() ? now.value() : NO_TICK;
    }
}

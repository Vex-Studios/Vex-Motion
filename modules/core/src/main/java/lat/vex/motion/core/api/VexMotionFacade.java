package lat.vex.motion.core.api;

import java.util.OptionalDouble;
import java.util.Set;
import lat.vex.motion.api.VexMotion;
import lat.vex.motion.api.VexMotionCombat;
import lat.vex.motion.kernel.wire.LatencyModel;
import lat.vex.motion.core.VexMotionPlugin;
import lat.vex.motion.core.feature.Feature;
import lat.vex.motion.core.manage.Management;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The v5 implementation of the public {@link VexMotion.VexMotionApi} surface (spec
 * §11) — the successor to the retired {@code MentalApiImpl}. Registered in
 * {@code onEnable} both in the static {@link VexMotion} holder and the Bukkit
 * {@code ServicesManager}, and unregistered in {@code onDisable}.
 *
 * <p>Reads project onto the v5 seams: module enablement through the reconciler's
 * active state, the global profile through the config snapshot, ping through the
 * kernel {@link LatencyModel}. Profile mutation delegates to {@link Management},
 * so the API and the (Phase 6) GUI share one write-back path.</p>
 */
public record VexMotionFacade(
        @NotNull VexMotionPlugin plugin,
        @NotNull Management management,
        @NotNull LatencyModel latency) implements VexMotion.VexMotionApi {

    @Override
    public boolean moduleEnabled(@NotNull String moduleId) {
        return Feature.byModuleId(moduleId).map(plugin::featureActive).orElse(false);
    }

    @Override
    public @NotNull OptionalDouble pingMillis(@NotNull Player player) {
        Double ping = latency.forPlayer(player.getUniqueId()).pingMillis();
        return ping == null ? OptionalDouble.empty() : OptionalDouble.of(ping);
    }

    @Override
    public @NotNull String knockbackProfile(@NotNull Player player) {
        return plugin.snapshot().profileFor(player.getWorld().getName()).name();
    }

    @Override
    public @NotNull String knockbackProfile() {
        return plugin.snapshot().defaultProfile();
    }

    @Override
    public boolean setKnockbackProfile(@NotNull String profile) {
        return management.setGlobalProfile(profile);
    }

    @Override
    public @NotNull Set<String> knockbackProfiles() {
        return Set.copyOf(plugin.snapshot().profileNames());
    }

    @Override
    public @NotNull String version() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public int apiVersion() {
        return 3;
    }

    @Override
    public boolean has(@NotNull VexMotion.VexMotionApi.Capability capability) {
        return switch (capability) {
            case COMBO_EVENTS, COMBO_CHAIN_EVENTS, COMBO_HIT_EVENTS,
                 COMBO_QUERY, WINDOW_QUERY, KNOCKBACK_OUTCOMES -> true;
            case MITIGATION_PREVIEW -> false;   // deferred to 3.1 by ruling
        };
    }

    @Override
    public @Nullable VexMotionCombat combat() {
        return plugin.combatQuery();
    }
}

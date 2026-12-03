package lat.vex.motion.core.config.settings;

import java.util.List;
import lat.vex.motion.core.config.AnticheatMode;

/**
 * The plugin-wide anticheat-coexistence section (config.yml {@code anticheat}),
 * ported field-for-field from the retired {@code config.AnticheatSettings}.
 * Exposed by {@code Snapshot.anticheat()}, frozen into the fast path.
 */
public record AnticheatSettings(AnticheatMode mode, List<String> knownPlugins) {

    public static final AnticheatSettings DEFAULTS =
            new AnticheatSettings(AnticheatMode.AUTO, List.of("GrimAC", "Vulcan"));
}

package lat.vex.motion.core.config.settings;

import java.util.EnumSet;
import java.util.Set;
import lat.vex.motion.api.client.VexClientCapability;

/**
 * The Vex Client link (config.yml {@code client-link}, see project/docs/VEX-CLIENT-LINK.md):
 * whether the server answers the client's hello, how it introduces itself, and which
 * capabilities it grants.
 */
public record ClientLinkSettings(boolean enabled, String serverId, boolean rules, boolean notifications, boolean matches) {

    public static final String DEFAULT_SERVER_ID = "vexmotion";

    public static final ClientLinkSettings DEFAULTS =
            new ClientLinkSettings(true, DEFAULT_SERVER_ID, true, true, true);

    /** The capabilities this server grants a client that offers them. */
    public Set<VexClientCapability> capabilities() {
        EnumSet<VexClientCapability> granted = EnumSet.noneOf(VexClientCapability.class);
        if (rules) {
            granted.add(VexClientCapability.RULES);
        }
        if (notifications) {
            granted.add(VexClientCapability.NOTIFY);
        }
        if (matches) {
            granted.add(VexClientCapability.MATCH);
        }
        return granted;
    }
}

package lat.vex.motion.api.client;

/**
 * What a server may use on a Vex Client player: the client offers it in its hello and
 * VexMotion grants it in the welcome (only when it is on in {@code config.yml}).
 */
public enum VexClientCapability {

    /**
     * The server tells the client whether classic (1.7.10) combat is in force. VexMotion
     * sends it by itself; the client uses it for display and local prediction only.
     */
    RULES,

    /** Short notifications on the client's HUD ({@link VexClient#notify}). */
    NOTIFY,

    /** Match data on the client's HUD: phase, clock and score lines ({@link VexClient#match}). */
    MATCH
}

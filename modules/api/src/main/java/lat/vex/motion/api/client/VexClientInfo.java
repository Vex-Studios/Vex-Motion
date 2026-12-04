package lat.vex.motion.api.client;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import org.jetbrains.annotations.NotNull;

/** What one Vex Client player declared in its hello and what VexMotion granted it. */
public final class VexClientInfo {

    private final String clientVersion;
    private final int protocol;
    private final Set<VexClientCapability> capabilities;

    public VexClientInfo(@NotNull String clientVersion, int protocol, @NotNull Set<VexClientCapability> capabilities) {
        this.clientVersion = Objects.requireNonNull(clientVersion, "clientVersion");
        this.protocol = protocol;
        EnumSet<VexClientCapability> copy = EnumSet.noneOf(VexClientCapability.class);
        copy.addAll(Objects.requireNonNull(capabilities, "capabilities"));
        this.capabilities = Collections.unmodifiableSet(copy);
    }

    /** The client's version as it declared it, cleaned for display (may be empty). */
    public @NotNull String clientVersion() {
        return clientVersion;
    }

    /** The protocol version VexMotion chose in the welcome. */
    public int protocol() {
        return protocol;
    }

    /** The capabilities granted in the welcome, unmodifiable. */
    public @NotNull Set<VexClientCapability> capabilities() {
        return capabilities;
    }

    public boolean has(@NotNull VexClientCapability capability) {
        return capabilities.contains(capability);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof VexClientInfo that)) {
            return false;
        }
        return protocol == that.protocol
                && clientVersion.equals(that.clientVersion)
                && capabilities.equals(that.capabilities);
    }

    @Override
    public int hashCode() {
        return Objects.hash(clientVersion, protocol, capabilities);
    }

    @Override
    public String toString() {
        return "VexClientInfo{version=" + clientVersion + ", protocol=" + protocol
                + ", capabilities=" + capabilities + "}";
    }
}

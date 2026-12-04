package lat.vex.motion.core.link;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import lat.vex.motion.api.client.NotifyTone;
import lat.vex.motion.api.client.VexClient;
import lat.vex.motion.api.client.VexClientCapability;
import lat.vex.motion.api.client.VexClientInfo;
import lat.vex.motion.api.client.VexClientMatch;
import lat.vex.motion.api.event.VexClientReadyEvent;
import lat.vex.motion.core.config.Snapshot;
import lat.vex.motion.core.config.settings.ClientLinkSettings;
import lat.vex.motion.core.link.LinkProtocol.Grant;
import lat.vex.motion.core.link.LinkProtocol.Hello;
import lat.vex.motion.platform.Scheduling;
import lat.vex.motion.platform.debug.DebugLog;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.event.player.PlayerUnregisterChannelEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.jetbrains.annotations.NotNull;

/**
 * The server's end of the Vex Client link (project/docs/VEX-CLIENT-LINK.md): answers the
 * client's hello with a welcome, keeps the client informed of the rules in force, and carries
 * other plugins' notifications and match data through {@link VexClient}.
 *
 * <p>Only plugin messages: no game packet is read, changed or cancelled, and nothing here
 * touches combat. Everything a client sends is untrusted ({@link LinkProtocol#decodeHello}
 * checks every length first). Work that touches a player runs on that player's own thread
 * through {@link Scheduling}; the session table is concurrent, so the API may be called from
 * any thread.</p>
 */
public final class ClientLinkService implements VexClient.Link, PluginMessageListener, Listener {

    private final Plugin plugin;
    private final Scheduling scheduling;
    private final Supplier<Snapshot> snapshot;
    private final DebugLog.Scoped debug;

    /** Players whose hello was answered on this connection. */
    private final Map<UUID, LinkSession> sessions = new ConcurrentHashMap<>();
    /** Players who already said hello on this connection (answered or not): one hello each. */
    private final Set<UUID> greeted = ConcurrentHashMap.newKeySet();
    /** The link channels each client has registered, tracked here rather than read off Bukkit. */
    private final Map<UUID, Set<String>> registered = new ConcurrentHashMap<>();

    public ClientLinkService(@NotNull Plugin plugin, @NotNull Scheduling scheduling,
            @NotNull Supplier<Snapshot> snapshot, @NotNull DebugLog.Scoped debug) {
        this.plugin = plugin;
        this.scheduling = scheduling;
        this.snapshot = snapshot;
        this.debug = debug;
    }

    /** Opens the channels and the listeners. */
    public void start() {
        Messenger messenger = Bukkit.getMessenger();
        messenger.registerIncomingPluginChannel(plugin, LinkProtocol.HELLO, this);
        for (String channel : LinkProtocol.OUTGOING) {
            messenger.registerOutgoingPluginChannel(plugin, channel);
        }
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /** Closes the channels and forgets every session. */
    public void stop() {
        Messenger messenger = Bukkit.getMessenger();
        messenger.unregisterIncomingPluginChannel(plugin, LinkProtocol.HELLO, this);
        for (String channel : LinkProtocol.OUTGOING) {
            messenger.unregisterOutgoingPluginChannel(plugin, channel);
        }
        HandlerList.unregisterAll(this);
        sessions.clear();
        greeted.clear();
        registered.clear();
    }

    /* ------------------------------------------------------------------ */
    /*  Handshake                                                          */
    /* ------------------------------------------------------------------ */

    @Override
    public void onPluginMessageReceived(@NotNull String channel, @NotNull Player player, byte[] message) {
        if (!LinkProtocol.HELLO.equals(channel)) {
            return;
        }
        ClientLinkSettings settings = snapshot.get().clientLink();
        if (!settings.enabled()) {
            return;
        }
        UUID id = player.getUniqueId();
        if (!greeted.add(id)) {
            debug.log(() -> "vex client: second hello from " + player.getName() + " ignored");
            return;
        }
        Hello hello;
        try {
            hello = LinkProtocol.decodeHello(message);
        } catch (LinkWire.Malformed malformed) {
            debug.log(() -> "vex client: hello from " + player.getName() + " refused: " + malformed.getMessage());
            return;
        }
        Optional<Grant> grant = LinkProtocol.negotiate(hello, settings.capabilities());
        if (grant.isEmpty()) {
            debug.log(() -> "vex client: " + player.getName() + " speaks protocol " + hello.protoMin() + "-"
                    + hello.protoMax() + ", this server speaks " + LinkProtocol.PROTOCOL + " — not answered");
            return;
        }
        LinkSession session = new LinkSession(new VexClientInfo(
                hello.clientVersion(), grant.get().protocol(), Set.copyOf(grant.get().capabilities())));
        byte[] welcome = LinkProtocol.encodeWelcome(
                grant.get().protocol(), grant.get().capabilities(), settings.serverId());
        scheduling.runOn(player, () -> welcome(player, session, welcome), () -> {});
    }

    private void welcome(Player player, LinkSession session, byte[] welcome) {
        if (!player.isOnline()) {
            return;
        }
        sessions.put(player.getUniqueId(), session);
        player.sendPluginMessage(plugin, LinkProtocol.WELCOME, welcome);
        debug.log(() -> "vex client: " + player.getName() + " linked — " + session.info());
        Bukkit.getPluginManager().callEvent(new VexClientReadyEvent(player, session.info()));
    }

    /* ------------------------------------------------------------------ */
    /*  Channels and the player's life on the server                       */
    /* ------------------------------------------------------------------ */

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRegister(@NotNull PlayerRegisterChannelEvent event) {
        String channel = event.getChannel();
        if (!channel.startsWith(LinkProtocol.NAMESPACE + ":")) {
            return;
        }
        Player player = event.getPlayer();
        registered.computeIfAbsent(player.getUniqueId(), id -> ConcurrentHashMap.newKeySet()).add(channel);
        if (LinkProtocol.RULES.equals(channel)) {
            scheduling.runOn(player, () -> sendRules(player, true), () -> {});
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onUnregister(@NotNull PlayerUnregisterChannelEvent event) {
        Set<String> channels = registered.get(event.getPlayer().getUniqueId());
        if (channels != null) {
            channels.remove(event.getChannel());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(@NotNull PlayerChangedWorldEvent event) {
        // knockback.yml may map a profile per world, so the rules can change with the world.
        sendRules(event.getPlayer(), false);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(@NotNull PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        sessions.remove(id);
        greeted.remove(id);
        registered.remove(id);
    }

    /** After a reload (a profile change included): tells every linked client whose rules changed. */
    public void reloaded() {
        for (UUID id : sessions.keySet()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                scheduling.runOn(player, () -> sendRules(player, false), () -> {});
            }
        }
    }

    /**
     * Sends the rules in force for {@code player}: classic when the knockback profile governing
     * their world uses the legacy (1.7/1.8) formula. Unless {@code always}, only on a change.
     * Runs on the player's thread (it reads their world).
     */
    private void sendRules(Player player, boolean always) {
        LinkSession session = sessions.get(player.getUniqueId());
        if (session == null || !session.info().has(VexClientCapability.RULES)
                || !hasChannel(player, LinkProtocol.RULES) || !player.isOnline()) {
            return;
        }
        boolean classic = !snapshot.get().profileFor(player.getWorld().getName()).modern().enabled();
        if (!session.rulesChanged(classic) && !always) {
            return;
        }
        player.sendPluginMessage(plugin, LinkProtocol.RULES, LinkProtocol.encodeRules(classic));
        debug.log(() -> "vex client: rules to " + player.getName() + " — classic combat " + classic);
    }

    private boolean hasChannel(Player player, String channel) {
        Set<String> channels = registered.get(player.getUniqueId());
        return channels != null && channels.contains(channel);
    }

    /* ------------------------------------------------------------------ */
    /*  The public API (VexClient.Link)                                    */
    /* ------------------------------------------------------------------ */

    @Override
    public boolean enabled() {
        return snapshot.get().clientLink().enabled();
    }

    @Override
    public boolean isVexClient(@NotNull Player player) {
        return sessions.containsKey(player.getUniqueId());
    }

    @Override
    public @NotNull Optional<VexClientInfo> info(@NotNull Player player) {
        LinkSession session = sessions.get(player.getUniqueId());
        return session == null ? Optional.empty() : Optional.of(session.info());
    }

    @Override
    public boolean notify(@NotNull Player player, @NotNull NotifyTone tone,
            @NotNull String title, @NotNull String body, int ticks) {
        return LinkProtocol.encodeNotify(tone, title, body, ticks)
                .map(bytes -> send(player, VexClientCapability.NOTIFY, bytes))
                .orElse(false);
    }

    @Override
    public boolean match(@NotNull Player player, @NotNull VexClientMatch match) {
        return LinkProtocol.encodeMatch(match)
                .map(bytes -> send(player, VexClientCapability.MATCH, bytes))
                .orElse(false);
    }

    private boolean send(Player player, VexClientCapability capability, byte[] bytes) {
        LinkSession session = sessions.get(player.getUniqueId());
        String channel = LinkProtocol.channel(capability);
        if (session == null || !session.info().has(capability) || !hasChannel(player, channel)
                || !session.throttle(capability).tryAcquire(System.nanoTime() / 1_000_000L)) {
            return false;
        }
        player.sendPluginMessage(plugin, channel, bytes);
        return true;
    }

    /** The linked players online now, for the admin command. */
    public @NotNull List<Player> linkedPlayers() {
        List<Player> online = new ArrayList<>();
        for (UUID id : sessions.keySet()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                online.add(player);
            }
        }
        online.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        return online;
    }

    /** The link channels {@code player}'s client has registered, for the admin command. */
    public @NotNull Collection<String> registeredChannels(@NotNull Player player) {
        Set<String> channels = registered.get(player.getUniqueId());
        return channels == null ? List.of() : List.copyOf(channels);
    }

    /** One linked player: what was negotiated, the last rules sent, one throttle per channel. */
    private static final class LinkSession {

        private final VexClientInfo info;
        private final Map<VexClientCapability, SendThrottle> throttles = new EnumMap<>(VexClientCapability.class);
        private Boolean lastRules;

        LinkSession(VexClientInfo info) {
            this.info = info;
            for (VexClientCapability capability : VexClientCapability.values()) {
                throttles.put(capability, new SendThrottle());
            }
        }

        VexClientInfo info() {
            return info;
        }

        SendThrottle throttle(VexClientCapability capability) {
            return throttles.get(capability);
        }

        /** Records {@code classic} as the last rules sent; whether it differs from the previous. */
        synchronized boolean rulesChanged(boolean classic) {
            boolean changed = lastRules == null || lastRules != classic;
            lastRules = classic;
            return changed;
        }
    }
}

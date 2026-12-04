package lat.vex.motion.core.link;

/**
 * At most {@link #PER_SECOND} sends in any rolling second, for one channel of one player.
 *
 * <p>The client mutes a channel for the whole session once it sees more than 20 messages in
 * one second of its own clock. Its seconds are not ours, and the network can bunch messages
 * together, so the server keeps to half that over a rolling window: whatever the alignment
 * and the jitter, the client never sees a flood from a well-behaved plugin.</p>
 */
final class SendThrottle {

    static final int PER_SECOND = 10;
    private static final long WINDOW_MILLIS = 1_000L;

    /** The times of the last {@link #PER_SECOND} sends, as a ring. */
    private final long[] sent = new long[PER_SECOND];
    private int next;
    private int count;

    /** Whether a send at {@code nowMillis} (any steady clock) fits; counts it when it does. */
    synchronized boolean tryAcquire(long nowMillis) {
        if (count == PER_SECOND && nowMillis - sent[next] < WINDOW_MILLIS) {
            return false;
        }
        sent[next] = nowMillis;
        next = (next + 1) % PER_SECOND;
        if (count < PER_SECOND) {
            count++;
        }
        return true;
    }
}

package lat.vex.motion.core.link;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SendThrottleTest {

    @Test
    void tenInARollingSecondAndNoMore() {
        SendThrottle throttle = new SendThrottle();
        for (int i = 0; i < SendThrottle.PER_SECOND; i++) {
            assertTrue(throttle.tryAcquire(1_000 + i), "send " + i);
        }
        assertFalse(throttle.tryAcquire(1_500), "the eleventh inside the second");
        // The window rolls: one second after the first send, one more fits.
        assertTrue(throttle.tryAcquire(2_000));
        assertFalse(throttle.tryAcquire(2_000));
    }

    @Test
    void aRefusedSendDoesNotCount() {
        SendThrottle throttle = new SendThrottle();
        for (int i = 0; i < SendThrottle.PER_SECOND; i++) {
            throttle.tryAcquire(0);
        }
        for (int i = 0; i < 100; i++) {
            assertFalse(throttle.tryAcquire(500));
        }
        assertTrue(throttle.tryAcquire(1_000));
    }

    @Test
    void neverMoreThanTwentyInAnyWindowOfTheClient() {
        // The client mutes past 20 in one of its seconds; its seconds are not ours, so any
        // window of one second (plus up to a second of network bunching) must stay within 20.
        SendThrottle throttle = new SendThrottle();
        long[] sent = new long[10_000];
        int count = 0;
        for (long now = 0; now < 20_000; now += 7) {
            if (throttle.tryAcquire(now)) {
                sent[count++] = now;
            }
        }
        for (int i = 0; i < count; i++) {
            int inWindow = 0;
            for (int j = i; j < count && sent[j] - sent[i] < 2_000; j++) {
                inWindow++;
            }
            assertTrue(inWindow <= 20, "window at " + sent[i] + " holds " + inWindow);
        }
    }
}

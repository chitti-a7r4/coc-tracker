package org.clashledger.app;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class StarBonusTest {
    private static final long H = 3600_000L;
    private static final long T = 1_000_000_000L;

    @Test public void stacksUpToTwoOver24HourCyclesAndCapsAtTwo() {
        StarBonus star = new StarBonus();
        assertEquals(0, star.available(T));
        assertEquals(0, star.nextRefillAt(T));

        star.setState(0, 10 * H, T);
        assertEquals(0, star.available(T));
        assertEquals(T + 10 * H, star.nextRefillAt(T));
        assertEquals(T + 34 * H, star.fullAt(T));

        // 10h later -> 1/2 ready, next refill at +34h
        assertEquals(1, star.available(T + 10 * H));
        assertEquals(T + 34 * H, star.nextRefillAt(T + 10 * H));

        // 34h later -> 2/2 ready, capped at 2 even after days
        assertEquals(2, star.available(T + 34 * H));
        assertEquals(0, star.nextRefillAt(T + 34 * H));
        assertEquals(2, star.available(T + 100 * H));
    }

    @Test public void claimFromFullStarts24hTimerAndClaimFromOnePreservesRunningTimer() {
        StarBonus star = new StarBonus();
        star.setState(2, 0, T);
        assertEquals(2, star.available(T));

        // Claim 1 from 2/2 -> drops to 1/2 and starts fresh 24h timer
        star.claim(T + H);
        assertEquals(1, star.available(T + H));
        assertEquals(T + 25 * H, star.nextRefillAt(T + H));

        // Claim 1 again 5h later -> drops to 0/2 while preserving remaining 19h on the 2nd timer
        star.claim(T + 6 * H);
        assertEquals(0, star.available(T + 6 * H));
        assertEquals(T + 25 * H, star.nextRefillAt(T + 6 * H));
        assertEquals(1, star.available(T + 25 * H));
    }

    @Test public void roundTripsThroughJsonAndClearsCleanly() throws Exception {
        StarBonus star = new StarBonus();
        star.setState(1, 12 * H, T);
        StarBonus restored = StarBonus.read(new JSONObject(star.json().toString()));
        assertTrue(restored.enabled);
        assertEquals(1, restored.available(T));
        assertEquals(T + 12 * H, restored.nextRefillAt(T));

        restored.clear();
        assertFalse(restored.enabled);
        assertEquals(0, restored.available(T));
        assertEquals(0, restored.nextRefillAt(T));
    }
}

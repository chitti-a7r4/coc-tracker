package org.clashledger.app;

import org.json.JSONException;
import org.json.JSONObject;

/** Manual Home Village Star Bonus tracker: 24-hour cycle, max stack of 2. */
public final class StarBonus {
    public static final int MAX_STACK = 2;
    public static final long PERIOD_MS = 24 * 3600 * 1000L;

    public boolean enabled;
    public int stored;
    public long nextAt;

    public int available(long now) {
        if (!enabled) return 0;
        int clamped = Math.max(0, Math.min(MAX_STACK, stored));
        if (clamped >= MAX_STACK || nextAt <= 0 || now < nextAt) return clamped;
        long earned = 1 + (now - nextAt) / PERIOD_MS;
        return (int) Math.min(MAX_STACK, clamped + earned);
    }

    public long nextRefillAt(long now) {
        int avail = available(now);
        if (!enabled || avail >= MAX_STACK || nextAt <= 0) return 0;
        if (now < nextAt) return nextAt;
        long steps = (now - nextAt) / PERIOD_MS + 1;
        return nextAt + steps * PERIOD_MS;
    }

    public long fullAt(long now) {
        int avail = available(now);
        if (!enabled || avail >= MAX_STACK || nextAt <= 0) return 0;
        long next = nextRefillAt(now);
        return avail == 1 ? next : next + PERIOD_MS;
    }

    public void claim(long now) {
        int avail = available(now);
        long upcoming = nextRefillAt(now);
        enabled = true;
        if (avail >= MAX_STACK) {
            stored = 1;
            nextAt = now + PERIOD_MS;
        } else if (avail == 1) {
            stored = 0;
            nextAt = upcoming > now ? upcoming : now + PERIOD_MS;
        } else {
            stored = 0;
            nextAt = now + PERIOD_MS;
        }
    }

    public void setState(int count, long nextRemainingMs, long now) {
        enabled = true;
        stored = Math.max(0, Math.min(MAX_STACK, count));
        if (stored >= MAX_STACK) {
            nextAt = 0;
        } else {
            long bounded = nextRemainingMs <= 0 ? PERIOD_MS : Math.min(PERIOD_MS, nextRemainingMs);
            nextAt = now + bounded;
        }
    }

    public void clear() {
        enabled = false;
        stored = 0;
        nextAt = 0;
    }

    public JSONObject json() throws JSONException {
        return new JSONObject().put("enabled", enabled).put("stored", stored).put("nextAt", nextAt);
    }

    public static StarBonus read(JSONObject o) {
        StarBonus s = new StarBonus();
        if (o == null) return s;
        s.enabled = o.optBoolean("enabled");
        s.stored = Math.max(0, Math.min(MAX_STACK, o.optInt("stored")));
        s.nextAt = o.optLong("nextAt");
        return s;
    }
}

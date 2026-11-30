package org.clashledger.app;

import java.util.ArrayList;
import java.util.List;

final class UpcomingUpgrades {
    static final class Entry {
        final String village;
        final Upgrade upgrade;
        final long remaining;

        Entry(String village, Upgrade upgrade, long remaining) {
            this.village = village;
            this.upgrade = upgrade;
            this.remaining = remaining;
        }
    }

    final List<Entry> entries = new ArrayList<>(5);

    void addVillage(String village, List<Upgrade> upgrades, long boostUntil, long now) {
        for (Upgrade upgrade : upgrades) {
            long remaining = upgrade.wallRemaining(now, boostUntil);
            if (remaining <= 0) continue;
            int index = 0;
            while (index < entries.size() && entries.get(index).remaining <= remaining) index++;
            if (index == 5) continue;
            if (entries.size() == 5) entries.remove(4);
            entries.add(index, new Entry(village, upgrade, remaining));
        }
    }
}

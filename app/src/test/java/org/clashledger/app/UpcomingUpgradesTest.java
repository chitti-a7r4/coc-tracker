package org.clashledger.app;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class UpcomingUpgradesTest {
    @Test public void ranksAllVillagesWithTheirOwnBoostsAndSkipsFinishedWork() {
        UpcomingUpgrades queue = new UpcomingUpgrades();
        long now = 1000000;
        for (int i = 15; i >= 1; i--) {
            Upgrade lab = new Upgrade("lab", "Wizard", "Laboratory", 5, i * 10000, now);
            queue.addVillage("Village " + i, Collections.singletonList(lab), 0, now);
        }
        Upgrade builder = new Upgrade("hut", "Hut", "Builders", 2, 50000, now);
        Upgrade done = new Upgrade("done", "Mine", "Builder Base", 5, 100, now - 1000);
        queue.addVillage("Boosted", Arrays.asList(builder, done), now + 60000, now);
        assertEquals(5, queue.entries.size());
        assertEquals("Boosted", queue.entries.get(0).village);
        assertEquals(5000, queue.entries.get(0).remaining);
        for (int i = 1; i < 5; i++) assertEquals("Village " + i, queue.entries.get(i).village);
    }
}

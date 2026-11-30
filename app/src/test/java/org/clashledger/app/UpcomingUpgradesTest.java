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

    @Test public void preservesProfileIdForRowDeepLinks() {
        UpcomingUpgrades queue = new UpcomingUpgrades();
        long now = 1000000;
        Upgrade king = new Upgrade("king-id", "Barbarian King", "Builders", 80, 60000, now);
        queue.addVillage("profile-123", "Main", Collections.singletonList(king), 0, now);
        assertEquals(1, queue.entries.size());
        assertEquals("profile-123", queue.entries.get(0).profileId);
        assertEquals("king-id", queue.entries.get(0).upgrade.id);
    }
}

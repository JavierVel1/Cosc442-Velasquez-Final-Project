package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class MessageLogTest {

    @Test
    void ignoresNullAndBlankMessages() {
        MessageLog log = new MessageLog(3);

        log.add(1, null);
        log.add(1, " \t");

        assertEquals(0, log.size());
        assertNull(log.lastText());
    }

    @Test
    void repeatsOnTheSameTurnUpdateTheLastEntry() {
        MessageLog log = new MessageLog(3);
        log.add(4, "A door is locked.");
        log.add(4, "A door is locked.");

        assertEquals(1, log.size());
        assertEquals("A door is locked. (x2)", log.recent(1).get(0).display());
    }

    @Test
    void identicalMessagesOnDifferentTurnsRemainSeparate() {
        MessageLog log = new MessageLog(3);
        log.add(4, "You wait.");
        log.add(5, "You wait.");

        assertEquals(2, log.size());
        assertEquals(1, log.all().get(0).repeats());
        assertEquals(1, log.all().get(1).repeats());
    }

    @Test
    void dropsOldestEntriesWhenCapacityIsExceeded() {
        MessageLog log = new MessageLog(2);
        log.add(1, "first");
        log.add(2, "second");
        log.add(3, "third");

        assertEquals(2, log.size());
        assertEquals("second", log.all().get(0).text());
        assertEquals("third", log.lastText());
    }

    @Test
    void recentReturnsAtMostTheRequestedNumberOfEntries() {
        MessageLog log = new MessageLog(4);
        log.add(1, "first");
        log.add(2, "second");
        log.add(3, "third");

        assertEquals(2, log.recent(2).size());
        assertEquals("second", log.recent(2).get(0).text());
        assertEquals(0, log.recent(0).size());
    }

    @Test
    void capacityOneStaysBoundedWhenMessagesRepeatOrChange() {
        MessageLog log = new MessageLog(1);
        log.add(1, "same");
        log.add(1, "same");
        log.add(1, "same");

        assertEquals(1, log.size());
        assertEquals(3, log.all().get(0).repeats());

        log.add(2, "next");

        assertEquals(1, log.size());
        assertEquals("next", log.lastText());
        assertEquals(1, log.all().get(0).repeats());
    }
}

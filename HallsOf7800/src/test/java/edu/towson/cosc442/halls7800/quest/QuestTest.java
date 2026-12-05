package edu.towson.cosc442.halls7800.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class QuestTest {

    @Test
    void startsAndAdvancesThroughTheQuestLifecycle() {
        Quest quest = new Quest(Quest.Id.LOST_REQUIREMENTS);

        assertFalse(quest.isOpen());
        quest.start();
        quest.setProgress(2);
        assertEquals(Quest.State.ACTIVE, quest.state());
        quest.setProgress(3);
        assertEquals(Quest.State.READY, quest.state());
        quest.complete();

        assertEquals(Quest.State.COMPLETED, quest.state());
        assertFalse(quest.isOpen());
    }

    @Test
    void progressIsClampedAndLosingProgressReopensAReadyQuest() {
        Quest quest = new Quest(Quest.Id.TRANSLATION);
        quest.start();
        quest.setProgress(99);

        assertEquals(5, quest.progress());
        assertEquals(Quest.State.READY, quest.state());

        quest.setProgress(-5);

        assertEquals(0, quest.progress());
        assertEquals(Quest.State.ACTIVE, quest.state());
    }

    @Test
    void progressIsIgnoredBeforeStartingAndAfterCompletion() {
        Quest quest = new Quest(Quest.Id.LOST_REQUIREMENTS);
        quest.setProgress(3);
        assertEquals(0, quest.progress());

        quest.start();
        quest.setProgress(3);
        quest.complete();
        quest.setProgress(1);

        assertEquals(3, quest.progress());
        assertEquals(Quest.State.COMPLETED, quest.state());
    }

    @Test
    void completingAnUnreadyQuestIsRejected() {
        Quest quest = new Quest(Quest.Id.DIPLOMA);

        assertThrows(IllegalStateException.class, quest::complete);
        quest.start();
        assertThrows(IllegalStateException.class, quest::complete);
    }

    @Test
    void startingAnAlreadyStartedQuestDoesNotResetProgress() {
        Quest quest = new Quest(Quest.Id.LOST_REQUIREMENTS);
        quest.start();
        quest.setProgress(2);
        quest.start();

        assertEquals(2, quest.progress());
        assertEquals(Quest.State.ACTIVE, quest.state());
    }
}

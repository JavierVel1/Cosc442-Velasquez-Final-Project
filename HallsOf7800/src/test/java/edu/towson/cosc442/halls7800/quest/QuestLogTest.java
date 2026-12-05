package edu.towson.cosc442.halls7800.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.QuestItem;
import org.junit.jupiter.api.Test;

class QuestLogTest {

    @Test
    void tracksDiplomaInThePlayersInventory() {
        GameSession game = new GameSession(1L,
                new FixedFloorSource().add("Atrium", "#####", "#@..#", "#####"), "Tester");
        game.player().inventory().add(new QuestItem(QuestItem.Kind.DIPLOMA, 1));

        game.quests().update(game);

        assertEquals(Quest.State.READY, game.quests().state(Quest.Id.DIPLOMA));
    }

    @Test
    void countsOnlyMutantsWhileTheTrialIsOpen() {
        GameSession game = new GameSession(1L,
                new FixedFloorSource().add("Atrium", "#####", "#@..#", "#####"), "Tester");
        Quest trial = game.quests().get(Quest.Id.MUTATION_TRIAL);

        game.quests().onMonsterKilled(MonsterType.MUTANT);
        assertEquals(0, game.quests().mutantsKilled());

        trial.start();
        game.quests().onMonsterKilled(MonsterType.MUTANT);
        game.quests().onMonsterKilled(MonsterType.OFF_BY_ONE_GOBLIN);
        game.quests().update(game);

        assertEquals(1, game.quests().mutantsKilled());
        assertEquals(Quest.State.ACTIVE, trial.state());
        assertEquals(1, trial.progress());
    }

    @Test
    void questLogRecordsVaultUnlocksAndOneTimeFlags() {
        QuestLog log = new QuestLog();
        log.onVaultUnlocked();
        log.markMutantsReleased();
        log.markTigerBlessingUsed();

        assertEquals(1, log.vaultsUnlocked());
        assertTrue(log.mutantsReleased());
        assertTrue(log.tigerBlessingUsed());
    }
}

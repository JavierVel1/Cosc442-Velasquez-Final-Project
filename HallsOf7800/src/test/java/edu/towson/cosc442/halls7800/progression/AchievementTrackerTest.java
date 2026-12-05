package edu.towson.cosc442.halls7800.progression;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.engine.StairsCommand;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.gen.TutorialFloorSource;
import org.junit.jupiter.api.Test;

class AchievementTrackerTest {

    @Test
    void unlocksEachAchievementOnlyOnce() {
        GameSession game = new GameSession(2L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");

        assertTrue(game.achievements().unlock(game, Achievement.HELLO_WORLD));
        assertFalse(game.achievements().unlock(game, Achievement.HELLO_WORLD));
        assertTrue(game.achievements().earned().contains(Achievement.HELLO_WORLD));
        assertTrue(game.messages().lastText().contains(Achievement.HELLO_WORLD.title()));
    }

    @Test
    void stateCheckUnlocksFirstKillAndTuitionAchievements() {
        GameSession game = new GameSession(2L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
        game.stats().recordKill(MonsterType.OFF_BY_ONE_GOBLIN);
        game.player().addGold(AchievementTracker.TUITION_GOLD);

        game.achievements().check(game);

        assertTrue(game.achievements().earned().contains(Achievement.HELLO_WORLD));
        assertTrue(game.achievements().earned().contains(Achievement.TUITION_PAID));
    }

    @Test
    void bossAchievementRequiresNoPotionsThisRun() {
        GameSession game = new GameSession(2L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
        game.achievements().onBossDefeated(game);
        assertTrue(game.achievements().earned().contains(Achievement.CLEAN_CODE));

        GameSession potionUser = new GameSession(3L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
        potionUser.stats().recordPotion();
        potionUser.achievements().onBossDefeated(potionUser);

        assertFalse(potionUser.achievements().earned().contains(Achievement.CLEAN_CODE));
    }

    @Test
    void tutorialVictoryAwardsOrientationWithoutRegularRunAchievements() {
        GameSession game = new GameSession(TutorialFloorSource.SEED, new TutorialFloorSource(), "Tester");
        game.player().setPosition(game.floor().exit());

        game.submit(StairsCommand.descend());
        game.achievements().check(game);

        assertTrue(game.achievements().earned().contains(Achievement.ORIENTATION));
        assertFalse(game.achievements().earned().contains(Achievement.COMMENCEMENT));
        assertFalse(game.achievements().earned().contains(Achievement.HELLO_WORLD));
    }
}

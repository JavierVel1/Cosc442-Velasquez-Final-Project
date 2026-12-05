package edu.towson.cosc442.halls7800.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.util.RandomStream;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.api.Test;

class MonsterAiTest {

    @Test
    void lineOfSightRequiresAnOpenPathAndPerceptionRange() {
        GameSession game = game("#############", "#@..#.......#", "#...........#", "#############");
        Monster behindWall = new Monster(MonsterType.GIANT_RAT, new Position(5, 1), false);
        Monster inView = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), false);
        Monster tooFar = new Monster(MonsterType.GIANT_RAT, new Position(10, 2), false);

        assertFalse(MonsterAi.canSee(behindWall, game.player(), game.floor()));
        assertTrue(MonsterAi.canSee(inView, game.player(), game.floor()));
        assertFalse(MonsterAi.canSee(tooFar, game.player(), game.floor()));
    }

    @Test
    void nearbySleepingMonsterWakesAtItsCloseRangeThreshold() {
        GameSession game = game("#########", "#@......#", "#########");
        Monster monster = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), true);
        game.addMonster(monster);
        game.setRng(RandomStream.AI, new ScriptedRng(MonsterAi.WAKE_PERCENT_CLOSE - 1));

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.HUNTING, monster.state());
        assertEquals(game.player().position(), monster.lastKnownPlayerPosition());
    }

    @Test
    void sleepingMonsterCanFailToWakeAndWanderingMonsterMovesTowardVisiblePlayer() {
        GameSession sleepingGame = game("#########", "#@......#", "#########");
        Monster sleeping = new Monster(MonsterType.GIANT_RAT, new Position(5, 1), true);
        sleepingGame.addMonster(sleeping);
        sleepingGame.setRng(RandomStream.AI, new ScriptedRng(99));

        MonsterAi.takeTurn(sleeping, sleepingGame);

        assertEquals(Monster.State.SLEEPING, sleeping.state());
        assertEquals(null, sleeping.lastKnownPlayerPosition());

        GameSession wanderingGame = game("#########", "#@......#", "#########");
        Monster wandering = new Monster(MonsterType.GIANT_RAT, new Position(6, 1), false);
        wanderingGame.addMonster(wandering);
        Position start = wandering.position();

        MonsterAi.takeTurn(wandering, wanderingGame);

        assertEquals(Monster.State.HUNTING, wandering.state());
        assertEquals(wanderingGame.player().position(), wandering.lastKnownPlayerPosition());
        assertTrue(wandering.position().distanceTo(wanderingGame.player().position())
                < start.distanceTo(wanderingGame.player().position()));
    }

    @Test
    void stationaryMonsterDoesNotMoveOrAttack() {
        GameSession game = game("#########", "#@......#", "#########");
        Monster dummy = new Monster(MonsterType.TRAINING_DUMMY, new Position(2, 1), false);
        game.addMonster(dummy);
        int playerHp = game.player().hp();

        MonsterAi.takeTurn(dummy, game);

        assertEquals(new Position(2, 1), dummy.position());
        assertEquals(playerHp, game.player().hp());
    }

    @Test
    void huntingMonsterAttacksAdjacentPlayer() {
        GameSession game = game("#########", "#@......#", "#########");
        Monster monster = new Monster(MonsterType.MUTANT, new Position(2, 1), false);
        monster.setState(Monster.State.HUNTING);
        game.addMonster(monster);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 99, 0, 0));
        int playerHp = game.player().hp();

        MonsterAi.takeTurn(monster, game);

        assertTrue(game.player().hp() < playerHp);
    }

    @Test
    void injuredFleeingMonsterMovesAwayAndARecoversWhenHealed() {
        GameSession game = game("#############", "#@..........#", "#############");
        Monster monster = new Monster(MonsterType.SYNTAX_ERROR_SPRITE, new Position(6, 1), false);
        monster.setState(Monster.State.HUNTING);
        game.addMonster(monster);
        monster.takeDamage(monster.maxHp() - 2);
        Position start = monster.position();

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.FLEEING, monster.state());
        assertTrue(monster.position().distanceTo(game.player().position())
                > start.distanceTo(game.player().position()));

        monster.heal(monster.maxHp());
        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.HUNTING, monster.state());
    }

    @Test
    void rangedMonsterAttacksPlayerWithinItsWeaponRange() {
        GameSession game = game("###########", "#@........#", "###########");
        Monster monster = new Monster(MonsterType.RECURSIVE_BOLTER, new Position(5, 1), false);
        monster.setState(Monster.State.HUNTING);
        game.addMonster(monster);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 99, 0, 0));
        int playerHp = game.player().hp();

        MonsterAi.takeTurn(monster, game);

        assertTrue(game.player().hp() < playerHp);
    }

    @Test
    void huntingMonsterPrioritizesAdjacentPlayerOverAdjacentCompanion() {
        GameSession game = game("#########",
                "#.......#",
                "#.@.....#",
                "#.......#",
                "#########");
        assertTrue(game.recruitCompanion());
        Companion companion = game.companion();
        companion.setPosition(new Position(3, 3));
        Monster monster = new Monster(MonsterType.MUTANT, new Position(3, 2), false);
        monster.setState(Monster.State.HUNTING);
        game.addMonster(monster);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 99, 0, 0));
        int playerHp = game.player().hp();
        int companionHp = companion.hp();

        MonsterAi.takeTurn(monster, game);

        assertTrue(game.player().hp() < playerHp);
        assertEquals(companionHp, companion.hp());
    }

    private static GameSession game(String... layout) {
        return new GameSession(12L, new FixedFloorSource().add("Test Room", layout), "Tester");
    }
}

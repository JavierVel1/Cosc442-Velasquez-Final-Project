package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.progression.Achievement;
import edu.towson.cosc442.halls7800.item.Gold;
import edu.towson.cosc442.halls7800.util.RandomStream;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Direction;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameSessionTest {

    private GameSession game;

    @BeforeEach
    void setUp() {
        FixedFloorSource source = new FixedFloorSource()
                .add("Hub",
                        "#######",
                        "#@.+.>#",
                        "#######")
                .add("Below",
                        "#####",
                        "#<..#",
                        "#####");
        game = new GameSession(1L, source, "Tester");
    }

    @Test
    void movingIntoOpenFloorTakesATurn() {
        CommandResult result = game.submit(new MoveCommand(Direction.EAST));

        assertTrue(result.performed());
        assertEquals(new Position(2, 1), game.player().position());
        assertEquals(1, game.turn());
    }

    @Test
    void walkingIntoAClosedDoorOpensIt() {
        game.submit(new MoveCommand(Direction.EAST));
        game.submit(new MoveCommand(Direction.EAST));

        assertEquals(Terrain.DOOR_OPEN, game.floor().terrainAt(new Position(3, 1)));
        assertEquals(new Position(2, 1), game.player().position());
    }

    @Test
    void confusedMovementKeepsTheSelectedDirectionAndStumbleMessage() {
        game.player().effects().apply(EffectType.CONFUSED, 2, 0);
        game.setRng(RandomStream.EFFECTS, new ScriptedRng(0, Direction.WEST.ordinal()));

        CommandResult result = new MoveCommand(Direction.EAST).execute(game);

        assertTrue(result.performed());
        assertEquals("You stumble into the wall.", result.message());
        assertEquals(new Position(1, 1), game.player().position());
    }

    @Test
    void rejectedMovementIsRecordedButDoesNotAdvanceTurn() {
        CommandResult result = game.submit(new MoveCommand(Direction.WEST));

        assertFalse(result.performed());
        assertEquals(0, game.turn());
        assertEquals(java.util.List.of("M:WEST"), game.recording());
    }

    @Test
    void successfulActionIsRecordedAndAdvancesOneTurn() {
        game.submit(new MoveCommand(Direction.EAST));

        assertEquals(1, game.turn());
        assertEquals(java.util.List.of("M:EAST"), game.recording());
    }

    @Test
    void movingOntoGoldCollectsItAndUpdatesRunStatistics() {
        game.placeItem(new Position(2, 1), new Gold(8));

        game.submit(new MoveCommand(Direction.EAST));

        assertEquals(8, game.player().gold());
        assertEquals(8, game.stats().goldCollected());
        assertTrue(game.itemsAt(new Position(2, 1)).isEmpty());
    }

    @Test
    void finishedRunRejectsFurtherCommands() {
        game.playerKilled("a test");
        int turnAtDeath = game.turn();

        CommandResult result = game.submit(new WaitCommand());

        assertFalse(result.performed());
        assertEquals(turnAtDeath, game.turn());
        assertEquals("a test", game.stats().causeOfDeath());
    }

    @Test
    void stairCommandMovesToTheNextFloorWhenStandingAtTheExit() {
        for (int i = 0; i < 5; i++) {
            game.submit(new MoveCommand(Direction.EAST));
        }

        assertEquals(new Position(5, 1), game.player().position());
        CommandResult result = game.submit(StairsCommand.descend());

        assertTrue(result.performed());
        assertEquals(1, game.depth());
        assertEquals("Below", game.floor().name());
    }

    @Test
    void uncreditedMonsterDefeatDropsStolenGoldWithoutAwardingPlayerKill() {
        Position position = new Position(2, 1);
        Monster monster = new Monster(MonsterType.GIANT_RAT, position, false);
        monster.setStolenGold(11);
        game.addMonster(monster);

        game.killMonster(monster, null);

        assertFalse(game.monsters().contains(monster));
        assertEquals(11, game.itemsAt(position).get(0).quantity());
        assertEquals(0, game.stats().totalKills());
        assertTrue(game.messages().lastText().contains("collapse"));
    }

    @Test
    void playerDefeatRecordsKillAndAwardsExperience() {
        Monster monster = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, new Position(2, 1), false);
        game.addMonster(monster);
        int experience = game.player().experience();

        game.killMonster(monster, game.player());

        assertEquals(1, game.stats().totalKills());
        assertEquals(1, game.player().kills());
        assertTrue(game.player().experience() > experience);
    }

    @Test
    void bossDefeatRecordsBossAndAwardsPotionlessAchievement() {
        Monster boss = new Monster(MonsterType.SPAGHETTI_HYDRA, new Position(2, 1), false);
        game.addMonster(boss);

        game.killMonster(boss, null);

        assertEquals(1, game.stats().bossesDefeated());
        assertTrue(game.achievements().earned().contains(Achievement.CLEAN_CODE));
    }
}

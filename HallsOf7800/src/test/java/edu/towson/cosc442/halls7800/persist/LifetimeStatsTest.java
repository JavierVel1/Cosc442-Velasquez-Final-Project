package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.engine.WaitCommand;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import org.junit.jupiter.api.Test;

class LifetimeStatsTest {

    @Test
    void recordsRunTotalsAndRoundTripsThemThroughText() {
        GameSession game = new GameSession(5L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester",
                Difficulty.GRADUATE);
        game.submit(new WaitCommand());
        game.submit(new WaitCommand());
        game.stats().recordKill(MonsterType.OFF_BY_ONE_GOBLIN);
        game.stats().addGoldCollected(40);
        game.stats().recordPotion();
        game.playerKilled("slain by a bug");
        LifetimeStats stats = new LifetimeStats();

        stats.record(game, 900);
        LifetimeStats restored = LifetimeStats.parse(stats.toText());

        assertEquals(1, restored.runs());
        assertEquals(0, restored.wins());
        assertEquals(1, restored.deaths());
        assertEquals(2, restored.totalTurns());
        assertEquals(1, restored.totalKills());
        assertEquals(40, restored.goldCollected());
        assertEquals(900, restored.bestScore());
        assertEquals(1, restored.potionsDrunk());
        assertEquals("slain by a bug", restored.mostCommonCause());
        assertEquals(1, restored.runsByDifficulty().get(Difficulty.GRADUATE));
    }

    @Test
    void averagesAndWinPercentageRoundDown() {
        LifetimeStats stats = LifetimeStats.parse("runs=3\nwins=2\ntotalTurns=10\n");

        assertEquals(66, stats.winPercent());
        assertEquals(3, stats.averageTurns());
    }

    @Test
    void parserIgnoresMalformedAndUnknownFields() {
        LifetimeStats stats = LifetimeStats.parse("runs=bad\nunknown=5\ndifficulty=NO_SUCH_LEVEL\n");

        assertEquals(0, stats.runs());
        assertEquals(0, stats.wins());
        assertEquals(0, stats.deaths());
    }
}

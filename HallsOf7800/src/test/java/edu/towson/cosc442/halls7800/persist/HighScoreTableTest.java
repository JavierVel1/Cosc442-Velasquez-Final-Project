package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.GamePhase;
import org.junit.jupiter.api.Test;

class HighScoreTableTest {

    private static HighScoreTable.Entry entry(String name, int score) {
        return new HighScoreTable.Entry(score, name, 3, GamePhase.DEAD, Difficulty.UNDERGRADUATE, 500, 1L, "2026-11-09");
    }

    @Test
    void entriesAreKeptHighestFirst() {
        HighScoreTable table = new HighScoreTable();
        table.add(entry("Low", 100));
        int rank = table.add(entry("High", 900));

        assertEquals(1, rank);
        assertEquals("High", table.entries().get(0).name());
    }

    @Test
    void tiesPreferDeeperRunsThenFewerTurns() {
        HighScoreTable table = new HighScoreTable();
        table.add(new HighScoreTable.Entry(500, "Shallow", 2, GamePhase.DEAD,
                Difficulty.UNDERGRADUATE, 100, 1L, "date"));
        table.add(new HighScoreTable.Entry(500, "Slow", 3, GamePhase.DEAD,
                Difficulty.UNDERGRADUATE, 200, 2L, "date"));
        table.add(new HighScoreTable.Entry(500, "Fast", 3, GamePhase.DEAD,
                Difficulty.UNDERGRADUATE, 100, 3L, "date"));

        assertEquals("Fast", table.entries().get(0).name());
        assertEquals("Slow", table.entries().get(1).name());
        assertEquals("Shallow", table.entries().get(2).name());
    }

    @Test
    void tableKeepsOnlyTenEntriesAndRequiresStrictlyHigherScoreToQualify() {
        HighScoreTable table = new HighScoreTable();
        for (int score = 1; score <= 10; score++) {
            table.add(entry("Run " + score, score));
        }

        assertFalse(table.qualifies(1));
        assertTrue(table.qualifies(2));
        assertEquals(0, table.add(entry("Too low", 0)));
        assertEquals(10, table.entries().size());
    }

    @Test
    void duplicateOfLastEntryDoesNotReportANewHighScore() {
        HighScoreTable table = new HighScoreTable();
        for (int score = 1; score <= 10; score++) {
            table.add(entry("Run " + score, score));
        }
        HighScoreTable.Entry existingLastEntry = table.entries().get(9);

        int rank = table.add(entry("Run 1", 1));

        assertEquals(0, rank);
        assertEquals(10, table.entries().size());
        assertSame(existingLastEntry, table.entries().get(9));
    }

    @Test
    void parsesValidEntriesAndSkipsMalformedLines() {
        HighScoreTable table = HighScoreTable.parse("bad line\n" + entry("Valid", 42).toLine() + "\n");

        assertEquals(1, table.entries().size());
        assertEquals("Valid", table.entries().get(0).name());
    }
}

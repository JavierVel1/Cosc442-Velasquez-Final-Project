package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.GamePhase;
import edu.towson.cosc442.halls7800.progression.Achievement;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SaveStoreTest {

    @TempDir
    Path directory;

    private RunRecord record() {
        return new RunRecord(123L, Difficulty.UNDERGRADUATE, "Ada", List.of("M:EAST", "W"));
    }

    @Test
    void savesLoadsAndDeletesTheCurrentRun() {
        SaveStore store = new SaveStore(directory.resolve("nested"));

        assertFalse(store.hasSavedRun());
        store.saveRun(record());
        assertTrue(store.hasSavedRun());
        assertEquals(record(), store.loadRun().orElseThrow());

        store.deleteRun();

        assertFalse(store.hasSavedRun());
        assertTrue(store.loadRun().isEmpty());
    }

    @Test
    void savesAndLoadsLastFinishedRun() {
        SaveStore store = new SaveStore(directory);

        assertTrue(store.loadLastRun().isEmpty());
        store.saveLastRun(record());

        assertEquals(record(), store.loadLastRun().orElseThrow());
    }

    @Test
    void savesAndLoadsScoresAndLifetimeStatistics() {
        SaveStore store = new SaveStore(directory);
        HighScoreTable scores = new HighScoreTable();
        scores.add(new HighScoreTable.Entry(500, "Ada", 3, GamePhase.DEAD,
                Difficulty.GRADUATE, 120, 9L, "2026-12-01"));
        LifetimeStats stats = LifetimeStats.parse("runs=2\nwins=1\ntotalTurns=300\n");

        store.saveScores(scores);
        store.saveLifetimeStats(stats);

        assertEquals(scores.toText(), store.loadScores().toText());
        assertEquals(stats.toText(), store.loadLifetimeStats().toText());
    }

    @Test
    void recordsOnlyAchievementsNotAlreadySaved() {
        SaveStore store = new SaveStore(directory);
        Set<Achievement> first = store.recordAchievements(Set.of(Achievement.ORIENTATION));

        Set<Achievement> second = store.recordAchievements(Set.of(Achievement.ORIENTATION, Achievement.HELLO_WORLD));

        assertEquals(Set.of(Achievement.ORIENTATION), first);
        assertEquals(Set.of(Achievement.HELLO_WORLD), second);
        assertEquals(Set.of(Achievement.ORIENTATION, Achievement.HELLO_WORLD), store.loadAchievements());
    }

    @Test
    void ignoresUnknownAchievementNamesWhenLoading() throws IOException {
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(SaveStore.ACHIEVEMENTS), "ORIENTATION\nREMOVED_ACHIEVEMENT\n");
        SaveStore store = new SaveStore(directory);

        assertEquals(Set.of(Achievement.ORIENTATION), store.loadAchievements());
    }
}

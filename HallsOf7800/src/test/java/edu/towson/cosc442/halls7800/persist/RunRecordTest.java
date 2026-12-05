package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.towson.cosc442.halls7800.engine.Difficulty;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RunRecordTest {

    @Test
    void serializesAndParsesRunMetadataAndActions() {
        RunRecord original = new RunRecord(42L, Difficulty.GRADUATE, "Ada Lovelace",
                List.of("M:NORTH", "W", "U:2"));

        assertEquals(original, RunRecord.parse(original.toText()));
    }

    @Test
    void parserAcceptsCrLfAndIgnoresBlankActionLines() {
        String text = String.join("\r\n",
                "HALLS7800-RUN 1",
                "seed=7",
                "difficulty=UNDERGRADUATE",
                "name=Grace",
                "M:EAST",
                "",
                "W");

        assertEquals(List.of("M:EAST", "W"), RunRecord.parse(text).actions());
    }

    @Test
    void parserRejectsWrongHeaderAndUnsupportedVersion() {
        assertThrows(IllegalArgumentException.class, () -> RunRecord.parse("wrong\n"));
        assertThrows(IllegalArgumentException.class, () -> RunRecord.parse(
                "HALLS7800-RUN 2\nseed=1\ndifficulty=UNDERGRADUATE\nname=Ada\n"));
    }

    @Test
    void parserRejectsMalformedFieldsAndValues() {
        assertThrows(IllegalArgumentException.class, () -> RunRecord.parse(
                "HALLS7800-RUN 1\nseed=1\nwrong=UNDERGRADUATE\nname=Ada\n"));
        assertThrows(NumberFormatException.class, () -> RunRecord.parse(
                "HALLS7800-RUN 1\nseed=invalid\ndifficulty=UNDERGRADUATE\nname=Ada\n"));
        assertThrows(IllegalArgumentException.class, () -> RunRecord.parse(
                "HALLS7800-RUN 1\nseed=1\ndifficulty=INVALID\nname=Ada\n"));
    }

    @Test
    void recordCopiesActionsAndNormalizesNewlinesInPlayerName() {
        List<String> actions = new ArrayList<>(List.of("W"));
        RunRecord record = new RunRecord(1L, Difficulty.FRESHMAN, "Ada\nLovelace", actions);
        actions.add("M:EAST");

        assertEquals(List.of("W"), record.actions());
        assertEquals("Ada Lovelace", RunRecord.parse(record.toText()).playerName());
        assertThrows(UnsupportedOperationException.class, () -> record.actions().add("W"));
    }
}

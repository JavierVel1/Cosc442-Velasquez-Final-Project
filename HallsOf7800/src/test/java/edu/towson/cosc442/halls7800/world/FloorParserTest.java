package edu.towson.cosc442.halls7800.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class FloorParserTest {

    @Test
    void parsesTerrainAndUsesAtAsTheEntrance() {
        Floor floor = FloorParser.parse("Atrium", 0, "#####", "#@+>#", "#####");

        assertEquals(new Position(1, 1), floor.entrance());
        assertEquals(new Position(3, 1), floor.exit());
        assertEquals(Terrain.FLOOR, floor.terrainAt(floor.entrance()));
        assertEquals(Terrain.DOOR_CLOSED, floor.terrainAt(new Position(2, 1)));
    }

    @Test
    void usesUpStairsAsEntranceWhenAtIsAbsent() {
        Floor floor = FloorParser.parse("Below", 1, "#####", "#<.>#", "#####");

        assertEquals(new Position(1, 1), floor.entrance());
        assertEquals(new Position(3, 1), floor.exit());
    }

    @Test
    void leavesExitEmptyWhenThereAreNoDownStairs() {
        Floor floor = FloorParser.parse("Hub", 0, "#####", "#@..#", "#####");

        assertNull(floor.exit());
    }

    @Test
    void rejectsMissingRowsAndRaggedRows() {
        assertThrows(IllegalArgumentException.class, () -> FloorParser.parse("empty", 0));
        assertThrows(IllegalArgumentException.class,
                () -> FloorParser.parse("ragged", 0, "#####", "#@.#", "#####"));
    }

    @Test
    void rejectsLayoutsWithoutAnEntrance() {
        assertThrows(IllegalArgumentException.class,
                () -> FloorParser.parse("sealed", 0, "#####", "#...#", "#####"));
    }

    @Test
    void rejectsUnknownTerrainSymbols() {
        assertThrows(IllegalArgumentException.class,
                () -> FloorParser.parse("invalid", 0, "#####", "#@?##", "#####"));
    }
}

package edu.towson.cosc442.halls7800.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class FloorTest {

    @Test
    void closedDoorsAreTraversableOnlyWhenAllowed() {
        Floor floor = FloorParser.parse("test", 1, "#####", "#@+.#", "#####");
        Position start = new Position(1, 1);

        assertFalse(floor.canStep(start, Direction.EAST, false));
        assertTrue(floor.canStep(start, Direction.EAST, true));
    }

    @Test
    void diagonalMovementCannotCutTheCornerOfASolidTile() {
        Floor floor = FloorParser.parse("test", 1,
                "#####",
                "#@#.#",
                "#...#",
                "#####");

        assertFalse(floor.canStep(new Position(1, 1), Direction.SOUTH_EAST, false));
    }

    @Test
    void visibilityUpdatesClearCurrentSightButKeepExploredTiles() {
        Floor floor = FloorParser.parse("test", 1, "#####", "#@..#", "#####");
        Position first = new Position(1, 1);
        Position second = new Position(2, 1);
        floor.updateVisibility(Set.of(first, second));

        floor.updateVisibility(Set.of(second));

        assertFalse(floor.isVisible(first));
        assertTrue(floor.isExplored(first));
        assertTrue(floor.isVisible(second));
    }

    @Test
    void outsideFloorBehavesAsBlockingWall() {
        Floor floor = FloorParser.parse("test", 1, "#####", "#@..#", "#####");

        assertEquals(Terrain.WALL, floor.terrainAt(new Position(-1, 1)));
        assertTrue(floor.blocksSight(new Position(5, 1)));
        assertFalse(floor.isPassable(new Position(5, 1)));
    }

    @Test
    void countsOpenAndExploredTiles() {
        Floor floor = FloorParser.parse("test", 1, "#####", "#@.>#", "#####");
        floor.updateVisibility(Set.of(new Position(1, 1), new Position(2, 1)));

        assertEquals(3, floor.openTileCount());
        assertEquals(2, floor.exploredOpenTileCount());
    }

    @Test
    void outOfBoundsTerrainAssignmentsAreRejected() {
        Floor floor = new Floor(3, 3, 0, "test");

        org.junit.jupiter.api.Assertions.assertThrows(IndexOutOfBoundsException.class,
                () -> floor.setTerrain(new Position(3, 1), Terrain.FLOOR));
        assertNull(floor.roomAt(new Position(1, 1)));
    }
}

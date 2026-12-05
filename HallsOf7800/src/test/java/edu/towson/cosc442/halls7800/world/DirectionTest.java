package edu.towson.cosc442.halls7800.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DirectionTest {

    @Test
    void oppositeAndRotationFollowCompassOrder() {
        assertEquals(Direction.SOUTH_WEST, Direction.NORTH_EAST.opposite());
        assertEquals(Direction.NORTH_EAST, Direction.NORTH.clockwise());
        assertEquals(Direction.NORTH_WEST, Direction.NORTH.counterClockwise());
    }

    @Test
    void deltaUsesTheSignOfEachCoordinate() {
        assertEquals(Direction.NORTH_EAST, Direction.fromDelta(7, -2).orElseThrow());
        assertEquals(Direction.WEST, Direction.fromDelta(-1, 0).orElseThrow());
        assertTrue(Direction.fromDelta(0, 0).isEmpty());
    }

    @Test
    void towardReturnsEmptyForTheSamePosition() {
        Position same = new Position(4, 4);

        assertEquals(Direction.SOUTH, Direction.toward(same, new Position(4, 8)).orElseThrow());
        assertTrue(Direction.toward(same, same).isEmpty());
    }
}

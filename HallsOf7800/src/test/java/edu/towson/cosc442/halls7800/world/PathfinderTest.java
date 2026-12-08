package edu.towson.cosc442.halls7800.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PathfinderTest {

    @Test
    void findsShortestPathAroundAWall() {
        Floor floor = FloorParser.parse("test", 1,
                "#######",
                "#@.#..#",
                "#..#..#",
                "#.....#",
                "#######");

        List<Position> path = Pathfinder.findPath(floor, new Position(1, 1), new Position(5, 1));

        assertEquals(new Position(5, 1), path.get(path.size() - 1));
        // 6, not 5: diagonal steps may not cut the corner at the bottom of the wall.
        assertEquals(6, path.size());
    }

    @Test
    void reachableFromVisitsEachTileInACyclicOpenAreaOnce() {
        Floor floor = FloorParser.parse("test", 1,
                "#####",
                "#@..#",
                "#...#",
                "#####");

        Set<Position> reachable = Pathfinder.reachableFrom(floor, new Position(1, 1), false);

        assertEquals(Set.of(
                new Position(1, 1), new Position(2, 1), new Position(3, 1),
                new Position(1, 2), new Position(2, 2), new Position(3, 2)), reachable);
    }

    @Test
    void reachableFromCrossesClosedDoorsOnlyWhenAllowed() {
        Floor floor = FloorParser.parse("test", 1, "#####", "#@+.#", "#####");
        Position start = new Position(1, 1);
        Position door = new Position(2, 1);
        Position beyondDoor = new Position(3, 1);

        assertEquals(Set.of(start), Pathfinder.reachableFrom(floor, start, false));
        assertEquals(Set.of(start, door, beyondDoor), Pathfinder.reachableFrom(floor, start, true));
    }

    @Test
    void reachableFromReturnsEmptyForAnOutOfBoundsOrigin() {
        Floor floor = FloorParser.parse("test", 1, "#####", "#@..#", "#####");

        assertEquals(Set.of(), Pathfinder.reachableFrom(floor, new Position(-1, 1), false));
    }
}

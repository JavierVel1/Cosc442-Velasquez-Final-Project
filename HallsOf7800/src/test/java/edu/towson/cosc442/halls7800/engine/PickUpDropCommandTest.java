package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Food;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PickUpDropCommandTest {

    private GameSession game;
    private Position playerPosition;

    @BeforeEach
    void setUp() {
        game = new GameSession(3L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
        playerPosition = game.player().position();
    }

    @Test
    void pickingUpAnItemMovesItFromTheFloorIntoThePack() {
        Food food = new Food(Food.Kind.MYSTERY_MEAT, 1);
        game.placeItem(playerPosition, food);

        CommandResult result = game.submit(new PickUpCommand());

        assertTrue(result.performed());
        assertTrue(game.player().inventory().contains(food));
        assertTrue(game.itemsAt(playerPosition).isEmpty());
    }

    @Test
    void pickingUpTheTopItemLeavesTheRestOfThePileOnTheFloor() {
        Food first = new Food(Food.Kind.TRAIL_RATION, 1);
        Food second = new Food(Food.Kind.MYSTERY_MEAT, 1);
        game.placeItem(playerPosition, first);
        game.placeItem(playerPosition, second);

        game.submit(new PickUpCommand());

        assertTrue(game.player().inventory().contains(second));
        assertFalse(game.player().inventory().contains(first));
        assertEquals(java.util.List.of(first), game.itemsAt(playerPosition));
    }

    @Test
    void pickingUpFromAnEmptyTileIsRejected() {
        CommandResult result = game.submit(new PickUpCommand());

        assertFalse(result.performed());
        assertEquals(0, game.turn());
    }

    @Test
    void droppingAStackMovesItToTheFloorAndRemovesItFromInventory() {
        Food food = new Food(Food.Kind.MYSTERY_MEAT, 2);
        game.player().inventory().add(food);
        int slot = game.player().inventory().indexOf(food);

        CommandResult result = game.submit(new DropCommand(slot));

        assertTrue(result.performed());
        assertFalse(game.player().inventory().contains(food));
        assertEquals(java.util.List.of(food), game.itemsAt(playerPosition));
        Item dropped = game.itemsAt(playerPosition).get(0);
        assertEquals(2, dropped.quantity());
    }

    @Test
    void droppingAnEmptySlotIsRejected() {
        CommandResult result = game.submit(new DropCommand(25));

        assertFalse(result.performed());
        assertEquals(0, game.turn());
    }
}

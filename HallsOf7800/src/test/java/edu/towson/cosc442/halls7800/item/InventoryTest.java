package edu.towson.cosc442.halls7800.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InventoryTest {

    @Test
    void matchingPotionsShareOneSlot() {
        Inventory pack = new Inventory(5);

        pack.add(new Potion(Potion.Kind.HEALING, 1));
        pack.add(new Potion(Potion.Kind.HEALING, 2));

        assertEquals(1, pack.size());
        assertEquals(3, pack.get(0).quantity());
    }

    @Test
    void differentKindsDoNotShareAStack() {
        Inventory pack = new Inventory(3);

        assertTrue(pack.add(new Potion(Potion.Kind.HEALING, 1)));
        assertTrue(pack.add(new Potion(Potion.Kind.HASTE, 1)));

        assertEquals(2, pack.size());
    }

    @Test
    void fullPackStillAcceptsItemsThatFitExistingStacks() {
        Inventory pack = new Inventory(1);
        Potion stack = new Potion(Potion.Kind.HEALING, 1);
        pack.add(stack);

        assertTrue(pack.canAdd(new Potion(Potion.Kind.HEALING, 2)));
        assertTrue(pack.add(new Potion(Potion.Kind.HEALING, 2)));
        assertEquals(3, stack.quantity());
        assertFalse(pack.add(new Potion(Potion.Kind.HASTE, 1)));
    }

    @Test
    void removingPartOfAStackReturnsTheRemovedQuantity() {
        Inventory pack = new Inventory(2);
        Potion stack = new Potion(Potion.Kind.HEALING, 4);
        pack.add(stack);

        Item removed = pack.remove(stack, 2);

        assertEquals(2, removed.quantity());
        assertEquals(2, stack.quantity());
        assertTrue(pack.contains(stack));
    }

    @Test
    void removingEntireStackFreesItsSlot() {
        Inventory pack = new Inventory(1);
        Potion stack = new Potion(Potion.Kind.HEALING, 2);
        pack.add(stack);

        Item single = pack.removeOne(stack);
        assertEquals(1, single.quantity());
        assertEquals(1, stack.quantity());
        assertTrue(pack.contains(stack));
        assertEquals(stack, pack.remove(stack, 1));
        assertEquals(0, pack.size());
        assertNull(pack.get(0));
    }

    @Test
    void rejectsGoldAndInvalidRemovals() {
        Inventory pack = new Inventory(2);
        Potion stack = new Potion(Potion.Kind.HEALING, 1);
        pack.add(stack);

        assertThrows(IllegalArgumentException.class, () -> pack.add(new Gold(5)));
        assertThrows(IllegalArgumentException.class, () -> pack.remove(stack, 0));
        assertThrows(IllegalArgumentException.class, () -> pack.remove(stack, 2));
        assertThrows(IllegalArgumentException.class, () -> pack.remove(new Potion(Potion.Kind.HEALING, 1), 1));
    }

    @Test
    void mapsLettersToSlotsWithoutCaseSensitivity() {
        assertEquals('a', Inventory.letterFor(0));
        assertEquals(0, Inventory.indexFor('A'));
        assertEquals(25, Inventory.indexFor('z'));
        assertEquals(-1, Inventory.indexFor('1'));
    }
}

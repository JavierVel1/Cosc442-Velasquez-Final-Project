package edu.towson.cosc442.halls7800.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class WeightedTableTest {

    @Test
    void selectsEntriesAcrossTheirWeightedRanges() {
        WeightedTable<String> table = new WeightedTable<String>()
                .add("first", 2)
                .add("second", 3);

        assertEquals("first", table.pick(new ScriptedRng(0)));
        assertEquals("first", table.pick(new ScriptedRng(1)));
        assertEquals("second", table.pick(new ScriptedRng(2)));
        assertEquals("second", table.pick(new ScriptedRng(4)));
    }

    @Test
    void ignoresZeroWeightEntriesAndRejectsNegativeWeights() {
        WeightedTable<String> table = new WeightedTable<String>().add("ignored", 0);

        assertTrue(table.isEmpty());
        assertEquals(0, table.totalWeight());
        assertThrows(IllegalArgumentException.class, () -> table.add("invalid", -1));
    }

    @Test
    void pickingFromAnEmptyTableIsRejected() {
        assertThrows(IllegalStateException.class, () -> new WeightedTable<>().pick(new ScriptedRng()));
    }

    @Test
    void withoutReturnsAnIndependentTableWithTheOtherWeights() {
        WeightedTable<String> original = new WeightedTable<String>()
                .add("keep", 2)
                .add("remove", 5);

        WeightedTable<String> filtered = original.without("remove");

        assertEquals(List.of("keep"), filtered.items());
        assertEquals(2, filtered.totalWeight());
        assertEquals(7, original.totalWeight());
        assertEquals(0, filtered.weightOf("remove"));
    }

    @Test
    void itemListCannotBeMutatedByCallers() {
        WeightedTable<String> table = new WeightedTable<String>().add("one", 1);

        assertThrows(UnsupportedOperationException.class, () -> table.items().add("two"));
        assertFalse(table.isEmpty());
    }
}

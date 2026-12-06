package edu.towson.cosc442.halls7800.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class FixedLayoutsTest {

    @Test
    void callersCannotMutateSharedFixedLayouts() {
        assertCopy(FixedLayouts.atrium(), FixedLayouts::atrium);
        assertCopy(FixedLayouts.sanctum(), FixedLayouts::sanctum);
        assertCopy(FixedLayouts.orientation(), FixedLayouts::orientation);
    }

    private static void assertCopy(String[] original, Supplier<String[]> layoutSupplier) {
        String[] copy = layoutSupplier.get();
        copy[0] = "changed";

        assertEquals(original[0], layoutSupplier.get()[0]);
    }
}

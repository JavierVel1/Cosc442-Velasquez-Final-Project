package edu.towson.cosc442.halls7800.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RandomnessTest {

    @Test
    void splitMixStateCanBeRestoredToRepeatTheSequence() {
        SplitMixRng rng = new SplitMixRng(42L);
        long start = rng.state();
        long first = rng.nextLong();
        long second = rng.nextLong();

        rng.setState(start);

        assertEquals(first, rng.nextLong());
        assertEquals(second, rng.nextLong());
    }

    @Test
    void splitMixRejectsNonPositiveBoundsAndReturnsInRangeValues() {
        SplitMixRng rng = new SplitMixRng(9L);

        assertThrows(IllegalArgumentException.class, () -> rng.nextInt(0));
        assertThrows(IllegalArgumentException.class, () -> rng.nextInt(-1));
        for (int i = 0; i < 100; i++) {
            int value = rng.nextInt(7);
            assertTrue(value >= 0 && value < 7);
        }
    }

    @Test
    void derivedSeedsAreStableAndSeparateByPurposeAndDepth() {
        long layout = SeedDeriver.derive(55L, 3, RandomStream.LAYOUT);

        assertEquals(layout, SeedDeriver.derive(55L, 3, RandomStream.LAYOUT));
        assertNotEquals(layout, SeedDeriver.derive(55L, 4, RandomStream.LAYOUT));
        assertNotEquals(layout, SeedDeriver.derive(55L, 3, RandomStream.COMBAT));
    }

    @Test
    void rngDefaultMethodsHonorTheirBoundaries() {
        Rng rng = new ScriptedRng(0, 2);

        assertEquals(3, rng.nextInt(3, 5));
        assertFalse(rng.chance(0));
        assertTrue(rng.chance(1));
        assertEquals("c", rng.pick(List.of("a", "b", "c")));
        assertThrows(IllegalArgumentException.class, () -> rng.nextInt(4, 3));
        assertThrows(IllegalArgumentException.class, () -> rng.pick(List.of()));
    }

    @Test
    void shuffleUsesTheRandomStreamToReorderInPlace() {
        List<String> values = new ArrayList<>(List.of("a", "b", "c"));

        new ScriptedRng(0, 0).shuffle(values);

        assertEquals(List.of("b", "c", "a"), values);
    }
}

package edu.towson.cosc442.halls7800.util;

import static org.quicktheories.QuickTheory.qt;
import static org.quicktheories.generators.SourceDSL.integers;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class WeightedTablePropertiesTest {

    @Test
    void totalWeightAndChoicesMatchGeneratedPositiveWeights() {
        qt().withFixedSeed(42)
                .forAll(integers().between(0, 1000),
                        integers().between(0, 1000),
                        integers().between(0, 1000))
                .check((firstWeight, secondWeight, thirdWeight) -> {
                    WeightedTable<Integer> table = table(firstWeight, secondWeight, thirdWeight);
                    List<Integer> expectedItems = new ArrayList<>();
                    if (firstWeight > 0) {
                        expectedItems.add(0);
                    }
                    if (secondWeight > 0) {
                        expectedItems.add(1);
                    }
                    if (thirdWeight > 0) {
                        expectedItems.add(2);
                    }

                    return table.totalWeight() == firstWeight + secondWeight + thirdWeight
                            && table.items().equals(expectedItems);
                });
    }

    @Test
    void removingAnyChoicePreservesTheOtherWeightsAndOriginalTable() {
        qt().withFixedSeed(42)
                .forAll(integers().between(0, 2),
                        integers().between(0, 1000),
                        integers().between(0, 1000),
                        integers().between(0, 1000))
                .check((excluded, firstWeight, secondWeight, thirdWeight) -> {
                    WeightedTable<Integer> original = table(
                            firstWeight, secondWeight, thirdWeight);
                    WeightedTable<Integer> filtered = original.without(excluded);
                    int expectedTotal = (excluded == 0 ? 0 : firstWeight)
                            + (excluded == 1 ? 0 : secondWeight)
                            + (excluded == 2 ? 0 : thirdWeight);
                    List<Integer> expectedItems = new ArrayList<>();
                    for (int item = 0; item < 3; item++) {
                        int weight = item == 0 ? firstWeight
                                : item == 1 ? secondWeight : thirdWeight;
                        if (item != excluded && weight > 0) {
                            expectedItems.add(item);
                        }
                    }

                    return filtered.totalWeight() == expectedTotal
                            && filtered.items().equals(expectedItems)
                            && filtered.weightOf(0) == (excluded == 0 ? 0 : firstWeight)
                            && filtered.weightOf(1) == (excluded == 1 ? 0 : secondWeight)
                            && filtered.weightOf(2) == (excluded == 2 ? 0 : thirdWeight)
                            && original.totalWeight() == firstWeight + secondWeight + thirdWeight
                            && original.weightOf(0) == firstWeight
                            && original.weightOf(1) == secondWeight
                            && original.weightOf(2) == thirdWeight;
                });
    }

    @Test
    void eachChoiceIsSelectedExactlyItsWeightAcrossAllPossibleRolls() {
        qt().withFixedSeed(42)
                .forAll(integers().between(1, 20),
                        integers().between(0, 20),
                        integers().between(0, 20))
                .check((firstWeight, secondWeight, thirdWeight) -> {
                    WeightedTable<Integer> table = table(
                            firstWeight, secondWeight, thirdWeight);
                    int[] selections = new int[3];

                    for (int roll = 0; roll < table.totalWeight(); roll++) {
                        int selected = table.pick(new ScriptedRng(roll));
                        selections[selected]++;
                    }

                    return selections[0] == firstWeight
                            && selections[1] == secondWeight
                            && selections[2] == thirdWeight;
                });
    }

    @Test
    void pickingAlwaysReturnsAChoiceWithPositiveWeight() {
        qt().withFixedSeed(42)
                .forAll(integers().between(0, 1000),
                        integers().between(0, 1000),
                        integers().between(0, 1000))
                .check((firstWeight, secondWeight, thirdWeight) -> {
                    WeightedTable<Integer> table = table(
                            firstWeight, secondWeight, thirdWeight);
                    if (table.isEmpty()) {
                        return true;
                    }

                    int picked = table.pick(new SplitMixRng(
                            firstWeight * 31L + secondWeight * 17L + thirdWeight));
                    return table.weightOf(picked) > 0;
                });
    }

    private WeightedTable<Integer> table(int firstWeight, int secondWeight, int thirdWeight) {
        return new WeightedTable<Integer>()
                .add(0, firstWeight)
                .add(1, secondWeight)
                .add(2, thirdWeight);
    }
}

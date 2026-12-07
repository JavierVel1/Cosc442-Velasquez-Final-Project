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
    void removingAChoicePreservesAllOtherWeightsAndTheOriginalTable() {
        qt().withFixedSeed(42)
                .forAll(integers().between(0, 1000),
                        integers().between(0, 1000),
                        integers().between(0, 1000))
                .check((firstWeight, secondWeight, thirdWeight) -> {
                    WeightedTable<Integer> original = table(
                            firstWeight, secondWeight, thirdWeight);
                    WeightedTable<Integer> filtered = original.without(1);

                    return filtered.totalWeight() == firstWeight + thirdWeight
                            && filtered.weightOf(1) == 0
                            && original.totalWeight() == firstWeight + secondWeight + thirdWeight
                            && original.weightOf(1) == secondWeight;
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

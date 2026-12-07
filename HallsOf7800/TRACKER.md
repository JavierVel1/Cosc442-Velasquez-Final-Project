# Project Tracker

## Completed

1. Expanded JUnit 5 regression coverage across gameplay, combat, monsters, inventory, quests, saves, replays, and randomness.
2. Refactored complex game logic in `GameView`, `MonsterAi`, and `MoveCommand`, with tests for important behavior.
3. Fixed the five reported bugs in `BUGS.md`: poison through a fully absorbing shield, lost gold when a full pack blocks a purchase, quest pages counting incorrectly, replay/Continue divergence, and trapdoors bypassing guardians.
4. Added QuickTheories property-based tests for `WeightedTable`, checking weight totals, removal of any choice, valid selections, and exact selection frequencies across all possible rolls.
5. Ran the full JUnit suite successfully: 226 tests passed. SpotBugs analysis also completed successfully.

## Verification for resolved defects

1. **Shield doesn't stop poison:** `CombatResolverTest.fullyAbsorbedPoisonAttackDoesNotInflictPoison` verifies fully absorbed attacks do not poison; `poisonAttackStillInflictsPoisonWhenDamagePassesThroughShield` verifies partial absorption still applies poison.
2. **Lost gold buying from Conover:** `ShopTest.fullPackArmorPurchaseLeavesGoldAndStockUnchanged` checks a rejected armor purchase preserves both gold and stock; `fullPackStillAllowsPotionThatStacksWithAnExistingPotion` checks valid stacking purchases still work.
3. **Archivist page count:** `ConversationsTest.archivistStartsRequirementsQuestAndRewardsItsCompletion` gives the player a stack of three pages and verifies the quest completes and awards its reward.
4. **Continue replay divergence:** `ReplayRunnerTest.savedRecordReplaysToTheSameState` compares the original and replayed game state; `recordsButDoesNotExecuteACommandThatConsumesATurnWhileStunned` verifies stunned turns are recorded without executing the move.
5. **Fell past a guardian:** `TrapsTest.trapdoorsAreExcludedFromGuardianFloorsAndTheFloorsBeforeThem` verifies trapdoor placement weights, and `trapdoorCannotTakePlayerPastLivingGuardian` verifies the player cannot bypass a living guardian.

## Quality testing notes

- Focused PIT testing for `WeightedTable` killed 24 of 25 mutants.
- The latest full-project PIT run killed 1,699 of 5,440 mutants (31%) and reported timeouts and memory errors, so its score is incomplete.

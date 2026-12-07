# Project Tracker

## Completed

1. Expanded JUnit 5 regression coverage across gameplay, combat, monsters, inventory, quests, saves, replays, and randomness.
2. Refactored complex game logic in `GameView`, `MonsterAi`, and `MoveCommand`, with tests for important behavior.
3. Fixed the five reported bugs in `BUGS.md`: poison through a fully absorbing shield, lost gold when a full pack blocks a purchase, quest pages counting incorrectly, replay/Continue divergence, and trapdoors bypassing guardians.
4. Added QuickTheories property-based tests for `WeightedTable`, checking weight totals, removal of any choice, valid selections, and exact selection frequencies across all possible rolls.
5. Added generation tests for valid and repeatable floors, safe/distinct monster placement, vault and hidden-room loot, requirements pages, and difficulty-based monster health.
6. Fixed the full-table duplicate high-score notification and added a regression test for it.
7. Ran the full JUnit suite successfully: 236 tests passed. SpotBugs analysis also completed successfully.

## Verification for resolved defects

| Defect and observed problem | Fix | Verification evidence |
| --- | --- | --- |
| **1. Shield doesn't stop poison:** a fully absorbed poison attack still poisoned the player. | [CombatResolver.java](src/main/java/edu/towson/cosc442/halls7800/combat/CombatResolver.java) applies on-hit effects only if damage passes through the shield and the defender survives. | [CombatResolverTest.java](src/test/java/edu/towson/cosc442/halls7800/combat/CombatResolverTest.java): `fullyAbsorbedPoisonAttackDoesNotInflictPoison` verifies no poison after full absorption; `poisonAttackStillInflictsPoisonWhenDamagePassesThroughShield` guards the partial-absorption case. |
| **2. Lost gold buying from Conover:** a full inventory rejected armor after the player was charged and the item left stock. | [Shop.java](src/main/java/edu/towson/cosc442/halls7800/quest/Shop.java) adds the item to inventory before spending gold or removing it from stock; a rejected add leaves the purchase state unchanged. | [ShopTest.java](src/test/java/edu/towson/cosc442/halls7800/quest/ShopTest.java): `fullPackArmorPurchaseLeavesGoldAndStockUnchanged` verifies the rejected purchase; `fullPackStillAllowsPotionThatStacksWithAnExistingPotion` protects valid stacking purchases. |
| **3. Archivist page count:** a stack of three requirements pages counted as one page. | [QuestLog.java](src/main/java/edu/towson/cosc442/halls7800/quest/QuestLog.java) sums the quantities of matching quest-item stacks when calculating progress. | [ConversationsTest.java](src/test/java/edu/towson/cosc442/halls7800/quest/ConversationsTest.java): `archivistStartsRequirementsQuestAndRewardsItsCompletion` supplies a stack of three pages and verifies quest completion and its reward. |
| **4. Continue replay divergence:** an action that consumed a turn while stunned was not represented in the replay record. | [GameSession.java](src/main/java/edu/towson/cosc442/halls7800/engine/GameSession.java) records each accepted command before processing it, including commands blocked by stun. | [ReplayRunnerTest.java](src/test/java/edu/towson/cosc442/halls7800/persist/ReplayRunnerTest.java): `recordsButDoesNotExecuteACommandThatConsumesATurnWhileStunned` verifies the attempted move is recorded but not executed; `savedRecordReplaysToTheSameState` verifies replayed state matches the original. |
| **5. Fell past a guardian:** a trapdoor could bypass the floor's living guardian. | [TrapPlacer.java](src/main/java/edu/towson/cosc442/halls7800/gen/TrapPlacer.java) excludes trapdoors from guardian floors and the floor immediately above; [Traps.java](src/main/java/edu/towson/cosc442/halls7800/engine/Traps.java) also jams a trapdoor while a living boss remains. | [TrapsTest.java](src/test/java/edu/towson/cosc442/halls7800/engine/TrapsTest.java): `trapdoorsAreExcludedFromGuardianFloorsAndTheFloorsBeforeThem` verifies placement restrictions; `trapdoorCannotTakePlayerPastLivingGuardian` verifies descent is blocked. |
| **6. Duplicate run reported as a new high score:** when the table was full, adding a run identical to the last entry returned that earlier entry's rank, causing the UI to show a false “New high score!” notice. | [HighScoreTable.java](src/main/java/edu/towson/cosc442/halls7800/persist/HighScoreTable.java) now finds the newly added entry by object identity after sorting, rather than `Entry.equals`, so a prior equal entry cannot supply its rank. The rank is 0 when the new entry is trimmed. | [HighScoreTableTest.java](src/test/java/edu/towson/cosc442/halls7800/persist/HighScoreTableTest.java): `duplicateOfLastEntryDoesNotReportANewHighScore` verifies the duplicate receives rank 0, the table stays at capacity, and the original last entry remains. Confirmed the test failed before the fix (expected rank 0, got 10); it passes after the fix. |

## Quality testing notes

- Focused PIT testing for `WeightedTable` killed 24 of 25 mutants.
- Focused PIT testing for `HighScoreTable` killed 20 of 21 mutants; the remaining mutant had no coverage, with no survivors or timeouts.
- Focused PIT testing for dungeon generation killed 150 of 467 mutants; 5 timed out, so the score is incomplete.
- The latest full-project PIT run killed 1,699 of 5,440 mutants (31%) and reported timeouts and memory errors, so its score is incomplete.

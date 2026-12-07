# Project Tracker

## Completed

1. Expanded JUnit 5 regression coverage across gameplay, combat, monsters, inventory, quests, saves, replays, and randomness.
2. Refactored complex game logic in `GameView`, `MonsterAi`, and `MoveCommand`, with tests for important behavior.
3. Fixed the five reported bugs in `BUGS.md`: poison through a fully absorbing shield, lost gold when a full pack blocks a purchase, quest pages counting incorrectly, replay/Continue divergence, and trapdoors bypassing guardians.
4. Added QuickTheories property-based tests for `WeightedTable`, checking weight totals, removal behavior, and valid selections.
5. Ran the full JUnit suite successfully: 225 tests passed. SpotBugs analysis also completed successfully.

## Quality testing notes

- Focused PIT testing for `WeightedTable` killed 24 of 25 mutants.
- Full-project PIT runs remain unreliable: they report timeouts and memory errors, so their overall mutation scores are incomplete.

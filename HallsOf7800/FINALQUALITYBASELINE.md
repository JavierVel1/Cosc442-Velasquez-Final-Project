# Final Software Quality Baseline

**Evaluation date:** December 7, 2026  
**Comparison source:** [INTIALQUALITYBASELINE.md](./INTIALQUALITYBASELINE.md)  
**Final implementation and verification details:** [TRACKER.md](./TRACKER.md)

## Overall assessment

The project has substantially stronger regression coverage and documented behavior than the inherited version. The original baseline's five proposed defect fixes were implemented and tested, alongside additional gameplay fixes and features. A full-project PIT run has now produced a report, but 20 mutants ended in timeout or memory-error states, so its aggregate score needs qualification. Remaining SpotBugs findings have not been comprehensively triaged, and the original high-complexity methods were not rescored after refactoring.

## Comparison

| Quality area | Inherited baseline | Final evidence and assessment |
| --- | --- | --- |
| JUnit regression suite | 14 tests; 0 failures or errors. | 254 tests passed with 0 failures or errors. This is a substantial increase in regression coverage, though test count alone does not establish quality. |
| Code coverage | 30.48% statement coverage and 20.60% branch coverage. | The final JaCoCo report showed 65.75% line, 61.51% instruction, and 59.15% branch coverage. The baseline does not identify its coverage tool or define “statement” coverage, so line/instruction results are not directly comparable; the branch result is higher, subject to the same-configuration caveat. |
| Mutation testing | 9% mutation coverage and 40% test strength. | Full-project PIT completed with `BUILD SUCCESS` in 7m51 using one thread and longer timeouts. It analyzed 5,309 mutants across 117 classes and 211 test classes; the summary reports 34% mutation coverage, 63% test strength, and 65% line coverage. Detailed class pages show 1,760 `KILLED`, 1,045 `SURVIVED`, 2,484 `NO_COVERAGE`, 6 `TIMED_OUT`, and 14 `MEMORY_ERROR`. The summary's 1,780 “killed” count includes the 20 resource-error outcomes, so use the detailed statuses when assessing confidence. Focused runs remain useful: `WeightedTable` killed 24/25, `HighScoreTable` 20/21, and `ThrowCommand` 33/44. |
| Static analysis | The baseline recorded 48 SpotBugs findings: 24 bad-practice, 21 “malicious code vulnerability,” and 3 dodgy-code findings. | The latest analysis reported 43 findings. It includes an `EI_EXPOSE_REP2` finding on the pre-existing `GameView` constructor assignment. The new report's categories were not recorded, so the five-finding difference does not prove that five defects or vulnerabilities were resolved. The baseline's category labels also do not, on their own, establish exploitability. |
| Complexity and maintainability | Reported high Sonar cognitive complexity for `GameView.keyPressed` (30), `GameView.drawMap` (34), and `MoveCommand.execute` (24), against a threshold of 15. | Refactoring was recorded for `GameView`, `MonsterAi`, and `MoveCommand`, with additional tests around key behavior. No final Sonar complexity scan is recorded, so it is unknown whether those methods now meet the threshold or whether other high-complexity methods remain. |
| Defect handling | Proposed atomic shop purchases, guardian protection against trapdoor falls, complete replay recording, shield-aware on-hit effects, and quantity-aware quest progress. | All five proposals were implemented and supported by regression tests. A duplicate high-score notification bug was also fixed. The tracker documents each issue, fix, and verification case. |

## Quality improvements

- The JUnit suite grew from 14 to 254 passing tests, covering gameplay, combat, generation, saves/replays, and other core systems.
- Regression tests address the five defects proposed in the inherited baseline, including relevant neighboring cases to protect existing behavior.
- Property-based tests and deterministic generation/replay tests provide coverage beyond individual example cases.
- Focused mutation results are strong for `WeightedTable`, `HighScoreTable`, and `ThrowCommand`, demonstrating that tests detect many behavior-changing mutations in those areas.
- Feature changes such as throwable potions and the “Note” name display are documented with decisions and verification evidence.

## Full-project PIT investigation

The full run used `.\mvnw.cmd '-Dthreads=1' '-DtimeoutConstant=10000' '-DtimeoutFactor=2' test-compile org.pitest:pitest-maven:mutationCoverage`. Although Maven completed successfully, the report is not error-free: six mutants timed out and fourteen ended in memory errors. The 34% aggregate score should therefore not be treated as a definitive score for the entire codebase.

The largest no-coverage areas are presentation and application code: `TileRenderer` has 1,106 uncovered mutants, `TitleScreen` 275, and `GameView` 223. UI, UI-audio, and app packages together account for 1,957 of the 2,484 no-coverage mutants. Add JavaFX integration tests where practical—including a check that the “Note” name actually renders orange—and extract pure rendering/input decisions into logic that can be tested without initializing the UI toolkit.

The largest survivor hotspots with executable tests are `RoomDecorator` (113 survivors), `GameSession` (78), and `Player` (64). In `RoomDecorator`, surviving mutations remove room-role/type assignment and terrain-painting calls; existing generator tests emphasize repeatability and general validity, and the loot test constructs special-room roles directly rather than verifying generation assigns them. In `GameSession`, surviving mutations remove turn-end hazard, quest, achievement, and event updates. `Player` survivors cluster around accuracy, evasion, armor, and melee-attack calculations, for which there is no dedicated player-focused test class.

The resource-error outcomes need separate handling from ordinary survivors. Thirteen memory errors are in `LineOfSight.line`, whose Bresenham loop appends positions until it reaches the destination; mutations to its arithmetic/conditions can prevent progress. There is no direct `LineOfSight` test class, so add bounded exact-path cases (horizontal, vertical, diagonal, steep, and reverse directions) and verify termination. The remaining memory error is in `Player.gainExperience`; the six timed-out mutations affect `GameSession` construction, `MessageLog.add`, `BossAi.checkPhases`, `Monster.bossPhase`, `SplitMixRng.nextInt`, and `Pathfinder.reachableFrom`. Review each as a mutant-induced edge case, not as proof of a defect in the unmutated production code.

## Remaining risks and recommended follow-up

1. **Improve mutation-test confidence.** The report is complete as an execution artifact, but 20 mutants remain inconclusive due to timeouts or memory errors. Diagnose these cases, then rerun the analysis to determine whether the classifications stabilize.
2. **Triage SpotBugs findings.** Review the 43 current findings by type and severity, starting with security-related categories from the inherited report and the existing `GameView` representation-exposure warning. Record which are genuine defects, accepted design tradeoffs, or false positives.
3. **Re-measure complexity.** Run the same SonarQube-for-IDE or equivalent complexity analysis against the final source and compare the reported methods with the inherited scores. Refactoring is evidence of work, not proof that complexity thresholds are now met.
4. **Preserve comparable coverage baselines.** Record the tool, version, command, and metric definitions alongside future statement/line/branch figures so later comparisons are reliable.
5. **Target high-value gaps.** Add assertions for generated room roles/types/decorations, turn-end integration hooks, and player combat-stat boundaries. Add UI coverage incrementally, prioritizing behavior-bearing logic over pixel-level checks.

## Conclusion

The final system is better protected against regressions and the specifically identified gameplay defects than the inherited version. The measured coverage and focused mutation results also show meaningful progress, but the incomplete full-project PIT report, remaining static-analysis findings, and lack of final complexity measurements prevent claiming that overall quality risks have been eliminated.

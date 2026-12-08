# Final Software Quality Baseline

**Evaluation date:** December 7, 2026  
**Comparison source:** [INTIALQUALITYBASELINE.md](./INTIALQUALITYBASELINE.md)  
**Final implementation and verification details:** [TRACKER.md](./TRACKER.md)

## Overall assessment

The project has substantially stronger regression coverage and documented behavior than the inherited version. The original baseline's five proposed defect fixes were implemented and tested, alongside additional gameplay fixes and features. A full-project PIT run has now produced a report, but 20 mutants ended in timeout or memory-error states, so its aggregate score needs qualification. SpotBugs findings have been triaged, and targeted SonarQube for IDE analysis confirms that the three previously high-complexity methods no longer exceed the inherited threshold; the IDE did not expose their exact current scores.

## Comparison

| Quality area | Inherited baseline | Final evidence and assessment |
| --- | --- | --- |
| JUnit regression suite | 14 tests; 0 failures or errors. | 259 tests passed with 0 failures or errors in the latest local Surefire report. This is a substantial increase in regression coverage, though test count alone does not establish quality. |
| Code coverage | 30.48% statement coverage and 20.60% branch coverage. | The final JaCoCo report showed 65.75% line, 61.51% instruction, and 59.15% branch coverage. The baseline does not identify its coverage tool or define “statement” coverage, so line/instruction results are not directly comparable; the branch result is higher, subject to the same-configuration caveat. |
| Mutation testing | 9% mutation coverage and 40% test strength. | The latest full-project PIT run completed with `BUILD SUCCESS` in 7m59 using one thread and longer timeouts. It analyzed 5,309 mutants across 117 classes and 211 test classes; the summary reports 34% mutation coverage, 63% test strength, and 65% line coverage. Detailed class pages show 1,761 `KILLED`, 1,045 `SURVIVED`, 2,483 `NO_COVERAGE`, 6 `TIMED_OUT`, and 14 `MEMORY_ERROR`. The summary's 1,781 “killed” count includes the 20 resource-error outcomes, so use the detailed statuses when assessing confidence. Focused runs remain useful: `WeightedTable` killed 24/25, `HighScoreTable` 20/21, and `ThrowCommand` 33/44. |
| Static analysis | The baseline recorded 48 SpotBugs findings: 24 bad-practice, 21 “malicious code vulnerability,” and 3 dodgy-code findings. | The refreshed analysis reported 43 findings, all priority 2. Triage grouped them into 23 constructor-validation warnings, 18 mutable-representation warnings, and 2 style findings. The five-finding difference from the inherited total does not prove that five defects or vulnerabilities were resolved; see the detailed triage below. |
| Complexity and maintainability | Reported high Sonar cognitive complexity for `GameView.keyPressed` (30), `GameView.drawMap` (34), and `MoveCommand.execute` (24), against a threshold of 15. | Targeted SonarQube for IDE analysis of `GameView.java` and `MoveCommand.java` reported no cognitive-complexity rule (`S3776`) violations for those three methods, indicating they are now at or below the 15 threshold. The IDE output provides rule findings, not exact method scores, and this targeted check does not establish that no other methods in the project exceed the threshold. |
| Defect handling | Proposed atomic shop purchases, guardian protection against trapdoor falls, complete replay recording, shield-aware on-hit effects, and quantity-aware quest progress. | All five proposals were implemented and supported by regression tests. A duplicate high-score notification bug was also fixed. The tracker documents each issue, fix, and verification case. |

## Quality improvements

- The JUnit suite grew from 14 to 259 passing tests, covering gameplay, combat, generation, saves/replays, and other core systems.
- Regression tests address the five defects proposed in the inherited baseline, including relevant neighboring cases to protect existing behavior.
- Property-based tests and deterministic generation/replay tests provide coverage beyond individual example cases.
- Focused mutation results are strong for `WeightedTable`, `HighScoreTable`, and `ThrowCommand`, demonstrating that tests detect many behavior-changing mutations in those areas.
- Feature changes such as throwable potions and the “Note” name display are documented with decisions and verification evidence.
- The GitHub Actions quality workflow runs JUnit, PIT, and SpotBugs; SpotBugs emits SARIF, the workflow normalizes module-relative source paths, and uploads the report to Code Scanning. The local SARIF report validated as version 2.1.0 with 43 findings, and GitHub Code Scanning subsequently ingested it and opened alert #23 for `IM_BAD_CHECK_FOR_ODD` in `RoomDecorator.java`. Triage determined this is a false positive for current code: `Room.interior()` produces offsets from 0 through width/height minus 1, and the private `paintPillars` method processes only those positions. The GitHub alert remains open pending manual dismissal. XML SpotBugs and PIT reports remain available as workflow artifacts. SARIF upload is skipped for pull requests from forks, where the workflow token cannot write security events.

## Full-project PIT investigation

The full run used `.\mvnw.cmd '-Dthreads=1' '-DtimeoutConstant=10000' '-DtimeoutFactor=2' test-compile org.pitest:pitest-maven:mutationCoverage`. Although Maven completed successfully, the report is not error-free: six mutants timed out and fourteen ended in memory errors. The 34% aggregate score should therefore not be treated as a definitive score for the entire codebase.

The largest no-coverage areas are presentation and application code: `TileRenderer` has 1,106 uncovered mutants, `TitleScreen` 275, and `GameView` 223. UI, UI-audio, and app packages together account for 1,957 of the 2,484 no-coverage mutants. Add JavaFX integration tests where practical—including a check that the “Note” name actually renders orange—and extract pure rendering/input decisions into logic that can be tested without initializing the UI toolkit.

The largest survivor hotspots with executable tests are `RoomDecorator` (113 survivors), `GameSession` (78), and `Player` (64). In `RoomDecorator`, surviving mutations remove room-role/type assignment and terrain-painting calls; existing generator tests emphasize repeatability and general validity, and the loot test constructs special-room roles directly rather than verifying generation assigns them. In `GameSession`, surviving mutations remove turn-end hazard, quest, achievement, and event updates. `Player` survivors cluster around accuracy, evasion, armor, and melee-attack calculations, for which there is no dedicated player-focused test class.

The resource-error outcomes need separate handling from ordinary survivors. Thirteen memory errors are in `LineOfSight.line`, whose Bresenham loop appends positions until it reaches the destination; mutations to its arithmetic/conditions can prevent progress. There is no direct `LineOfSight` test class, so add bounded exact-path cases (horizontal, vertical, diagonal, steep, and reverse directions) and verify termination. The remaining memory error is in `Player.gainExperience`; the six timed-out mutations affect `GameSession` construction, `MessageLog.add`, `BossAi.checkPhases`, `Monster.bossPhase`, `SplitMixRng.nextInt`, and `Pathfinder.reachableFrom`. Review each as a mutant-induced edge case, not as proof of a defect in the unmutated production code.

## SpotBugs triage and complexity recheck

The refreshed `.\mvnw.cmd spotbugs:spotbugs` report completed successfully on December 7, 2026. Its 43 findings are all priority 2 and break down as follows:

| Findings | Triage |
| --- | --- |
| 23 `CT_CONSTRUCTOR_THROW` (`BAD_PRACTICE`) | The constructors appear to throw while validating arguments, primarily with `Objects.requireNonNull` or `IllegalArgumentException`. No production class overrides `finalize()`, so there is no project-defined finalizer attack path; however, extensible classes with throwing constructors retain a theoretical subclass/finalizer concern. Treat these as low immediate risk in this application, not as proof that the rule is universally harmless. |
| 12 `EI_EXPOSE_REP` and 6 `EI_EXPOSE_REP2` (`MALICIOUS_CODE`) | These flag mutable objects returned from or retained by APIs, not confirmed vulnerabilities. Most are intentional shared game state: `GameSession` exposes collaborators such as `Player`, `Floor`, `MessageLog`, and `TurnScheduler`; `Player` exposes its inventory/equipment and requires equipped objects to belong to that inventory; and the UI retains its session/root/stage. The more actionable aliasing concern is `TitleScreen` retaining caller-provided `achievements` and `scores` objects without snapshots. Review ownership at public API boundaries and use defensive snapshots where caller mutation is not intended; do not copy identity-bound game objects merely to silence the warning. |
| 1 `IM_BAD_CHECK_FOR_ODD` (`STYLE`) | `RoomDecorator.paintPillars` tests whether room-relative interior offsets are odd. `Room.interior()` produces offsets from 0 through width/height minus 1, so negative-remainder behavior is unreachable through this call path. This is a false positive for current code; GitHub Code Scanning alert #23 remains open pending manual dismissal with this rationale. Reassess if the method later accepts arbitrary positions or room-relative coordinates. |
| 1 `ICAST_IDIV_CAST_TO_DOUBLE` (`STYLE`) | `SymbolLegend.draw` uses integer division to select a discrete column index before multiplying by the column width. Fractional division would change the intended column selection, so this is not a correctness defect as written. |

The `MALICIOUS_CODE` category name on the 18 representation findings is SpotBugs taxonomy; it does not mean the scan established malicious behavior or an exploitable vulnerability. The triage was classification only and did not alter production behavior; SARIF output and upload configuration are a separate workflow improvement.

For complexity, SonarQube for IDE analyzed the two source files containing the inherited hotspots. Its Problems output reported no `S3776` issue for `GameView.keyPressed`, `GameView.drawMap`, or `MoveCommand.execute`, so all three are at or below the configured 15 threshold. Exact numeric scores were not available from the IDE output. Other `GameView` maintainability findings were outside this complexity recheck.

## Remaining risks and recommended follow-up

1. **Improve mutation-test confidence.** The report is complete as an execution artifact, but 20 mutants remain inconclusive due to timeouts or memory errors. Diagnose these cases, then rerun the analysis to determine whether the classifications stabilize.
2. **Reduce mutable aliasing where it matters.** Decide whether `TitleScreen` should snapshot `achievements` and `scores`, and document intentional shared mutable state in the engine/UI boundary. Treat SpotBugs representation warnings as design prompts rather than blanket suppression targets.
3. **Keep complexity evidence reproducible.** The three inherited hotspots now have no Sonar `S3776` violations at threshold 15. If future comparisons require numeric scores or a whole-project inventory, save a Sonar project-level report with the analyzer/configuration details; this IDE check only confirms the named methods.
4. **Preserve comparable coverage baselines.** Record the tool, version, command, and metric definitions alongside future statement/line/branch figures so later comparisons are reliable.
5. **Target high-value gaps.** Add assertions for generated room roles/types/decorations, turn-end integration hooks, and player combat-stat boundaries. Add UI coverage incrementally, prioritizing behavior-bearing logic over pixel-level checks.

## Conclusion

The final system is better protected against regressions and the specifically identified gameplay defects than the inherited version. The measured coverage, focused mutation results, and reduced complexity in the three inherited hotspots show meaningful progress. The incomplete full-project PIT report and mutable-state design tradeoffs remain risks; this triage does not establish that all static-analysis findings are defects or that no other methods exceed the complexity threshold.

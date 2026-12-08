The Halls of 7800 Initial Software Quality Baseline
Statement coverage: 30.48%
Branch coverage: 20.60%

Tests run: 14, Failures: 0, Errors: 0, Skipped: 0

Pit reports:
Line Coverage: 29% 
Mutation Coverage: 9%
Test strength: 40%

SpotBug
48 Bugs, 24 of them are bad practices, 21 of them are Malicious code vulnerability, and 3 of them are Dodgy code 

Asked Copilot for 5 Improvement
1. Make shop purchases atomic
2. Apply the guardian lock to trapdoor falls
3. Record every turn-consuming action for save/replay
4. Gate on-hit effects on damage that gets past the shield
5. Count quest-item quantities, not stacks


Some of the High complexity scores
1.	GameView input handling — keyPressed has Sonar cognitive complexity 30 (threshold: 15). It handles many unrelated input states, making changes prone to regressions.
2.	GameView map rendering — drawMap scores 34. Its nested rendering and visibility logic is difficult to follow and test.
3.	Movement behavior — MoveCommand.execute scores 24. It combines movement, combat, dialogue, doors, and terrain interactions, so edge cases can be easy to miss.




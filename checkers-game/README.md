# Checkers

A two-player, command-line implementation of standard 8×8 American checkers.

## Rules and controls

- Red moves first. Red starts at the top and moves down; black starts at the bottom and moves up.
- Men move and capture diagonally forward. Kings move and capture diagonally in either direction.
- Captures are mandatory. A complete multi-jump is entered as one move.
- Reaching the far row promotes a man to a king and ends that move.
- A player loses when they have no pieces or no legal moves.

Run `./run.sh` and enter squares as `row,column`, using 1–8. For example, a two-jump move can be entered as `3,2 5,4 7,6`. Enter `q` to quit.

## Tests

Run `./test.sh` to compile the game and run the dependency-free test suite.

The reusable game engine and command-line interface are in `src/`; tests are in `test/`.

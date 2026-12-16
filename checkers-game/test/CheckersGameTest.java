import java.util.ArrayList;
import java.util.List;

public final class CheckersGameTest {
    private int testsRun;

    public static void main(String[] args) {
        new CheckersGameTest().run();
    }

    private void run() {
        initialBoardHasTwelvePiecesPerPlayerAndSevenMoves();
        capturesAreMandatory();
        consecutiveCapturesAreOneMove();
        reachingTheBackRowPromotes();
        illegalMovesAreRejectedWithoutChangingTheBoard();
        aPlayerWithNoMovesLoses();
        System.out.println("Passed " + testsRun + " checkers tests.");
    }

    private void initialBoardHasTwelvePiecesPerPlayerAndSevenMoves() {
        CheckersGame game = new CheckersGame();
        int redPieces = 0;
        int blackPieces = 0;
        for (int row = 0; row < CheckersGame.BOARD_SIZE; row++) {
            for (int column = 0; column < CheckersGame.BOARD_SIZE; column++) {
                CheckersGame.Piece piece = game.getPieceAt(position(row, column));
                if (piece == CheckersGame.Piece.RED_MAN) {
                    redPieces++;
                } else if (piece == CheckersGame.Piece.BLACK_MAN) {
                    blackPieces++;
                }
            }
        }
        assertEquals(12, redPieces, "initial red piece count");
        assertEquals(12, blackPieces, "initial black piece count");
        assertEquals(7, game.getLegalMoves().size(), "initial legal move count");
        assertEquals(CheckersGame.Player.RED, game.getCurrentPlayer(), "initial player");
    }

    private void capturesAreMandatory() {
        CheckersGame.Piece[][] board = emptyBoard();
        board[2][1] = CheckersGame.Piece.RED_MAN;
        board[2][5] = CheckersGame.Piece.RED_MAN;
        board[3][2] = CheckersGame.Piece.BLACK_MAN;
        CheckersGame game = new CheckersGame(board, CheckersGame.Player.RED);

        assertEquals(1, game.getLegalMoves().size(), "only the capture is legal");
        assertEquals(move(2, 1, 4, 3), game.getLegalMoves().get(0), "mandatory capture");
    }

    private void consecutiveCapturesAreOneMove() {
        CheckersGame.Piece[][] board = emptyBoard();
        board[2][1] = CheckersGame.Piece.RED_MAN;
        board[3][2] = CheckersGame.Piece.BLACK_MAN;
        board[5][4] = CheckersGame.Piece.BLACK_MAN;
        CheckersGame game = new CheckersGame(board, CheckersGame.Player.RED);

        CheckersGame.Move capture = move(2, 1, 4, 3, 6, 5);
        assertEquals(1, game.getLegalMoves().size(), "complete jump sequence count");
        assertEquals(capture, game.getLegalMoves().get(0), "complete jump sequence");
        game.makeMove(capture);
        assertEquals(null, game.getPieceAt(position(3, 2)), "first captured piece removed");
        assertEquals(null, game.getPieceAt(position(5, 4)), "second captured piece removed");
        assertEquals(CheckersGame.Piece.RED_MAN, game.getPieceAt(position(6, 5)),
                "capturing piece reaches final square");
    }

    private void reachingTheBackRowPromotes() {
        CheckersGame.Piece[][] board = emptyBoard();
        board[6][1] = CheckersGame.Piece.RED_MAN;
        CheckersGame game = new CheckersGame(board, CheckersGame.Player.RED);

        game.makeMove(move(6, 1, 7, 0));
        assertEquals(CheckersGame.Piece.RED_KING, game.getPieceAt(position(7, 0)),
                "red man promotes");
        assertEquals(CheckersGame.Player.BLACK, game.getCurrentPlayer(), "turn changes after move");
    }

    private void illegalMovesAreRejectedWithoutChangingTheBoard() {
        CheckersGame game = new CheckersGame();
        expectIllegalMove(() -> game.makeMove(move(2, 1, 1, 0)));
        assertEquals(CheckersGame.Piece.RED_MAN, game.getPieceAt(position(2, 1)),
                "piece remains after illegal move");
        assertEquals(CheckersGame.Player.RED, game.getCurrentPlayer(),
                "turn remains after illegal move");
    }

    private void aPlayerWithNoMovesLoses() {
        CheckersGame.Piece[][] board = emptyBoard();
        board[0][1] = CheckersGame.Piece.BLACK_MAN;
        board[1][2] = CheckersGame.Piece.RED_MAN;
        CheckersGame game = new CheckersGame(board, CheckersGame.Player.BLACK);

        assertTrue(game.isGameOver(), "game ends when current player has no legal moves");
        assertEquals(CheckersGame.Player.RED, game.getWinner().get(), "opponent wins");
    }

    private static CheckersGame.Piece[][] emptyBoard() {
        return new CheckersGame.Piece[CheckersGame.BOARD_SIZE][CheckersGame.BOARD_SIZE];
    }

    private static CheckersGame.Position position(int row, int column) {
        return new CheckersGame.Position(row, column);
    }

    private static CheckersGame.Move move(int... coordinates) {
        List<CheckersGame.Position> path = new ArrayList<>();
        for (int index = 0; index < coordinates.length; index += 2) {
            path.add(position(coordinates[index], coordinates[index + 1]));
        }
        return new CheckersGame.Move(path);
    }

    private void assertEquals(Object expected, Object actual, String message) {
        testsRun++;
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected + ", got " + actual);
        }
    }

    private void assertTrue(boolean condition, String message) {
        testsRun++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private void expectIllegalMove(Runnable action) {
        testsRun++;
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Expected an IllegalArgumentException");
    }
}

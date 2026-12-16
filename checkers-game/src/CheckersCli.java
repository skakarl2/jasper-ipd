import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public final class CheckersCli {
    private CheckersCli() {
    }

    public static void main(String[] args) {
        CheckersGame game = new CheckersGame();
        Scanner scanner = new Scanner(System.in);

        System.out.println("Checkers - enter each square as row,column (1-8).");
        System.out.println("For a jump sequence, include every landing square, e.g. 3,2 5,4 7,6.");
        System.out.println("Enter q to quit.");

        while (!game.isGameOver()) {
            printBoard(game);
            System.out.println(game.getCurrentPlayer() + " to move.");
            System.out.print("Move: ");
            if (!scanner.hasNextLine()) {
                return;
            }
            String input = scanner.nextLine().trim();
            if ("q".equalsIgnoreCase(input)) {
                return;
            }

            try {
                CheckersGame.Move move = parseMove(input);
                game.makeMove(move);
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }

        printBoard(game);
        System.out.println(game.getWinner().get() + " wins!");
    }

    private static CheckersGame.Move parseMove(String input) {
        String[] squares = input.split("\\s+");
        if (squares.length < 2) {
            throw new IllegalArgumentException("Enter a start square and at least one destination.");
        }
        List<CheckersGame.Position> path = new ArrayList<>();
        for (String square : squares) {
            String[] coordinates = square.split(",", -1);
            if (coordinates.length != 2) {
                throw new IllegalArgumentException("Use row,column for each square.");
            }
            try {
                int row = Integer.parseInt(coordinates[0]) - 1;
                int column = Integer.parseInt(coordinates[1]) - 1;
                path.add(new CheckersGame.Position(row, column));
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Rows and columns must be numbers from 1 to 8.");
            }
        }
        return new CheckersGame.Move(path);
    }

    private static void printBoard(CheckersGame game) {
        System.out.println();
        System.out.println("    1 2 3 4 5 6 7 8");
        System.out.println("   ----------------");
        for (int row = 0; row < CheckersGame.BOARD_SIZE; row++) {
            System.out.print((row + 1) + " | ");
            for (int column = 0; column < CheckersGame.BOARD_SIZE; column++) {
                CheckersGame.Piece piece = game.getPieceAt(
                        new CheckersGame.Position(row, column));
                System.out.print(pieceSymbol(piece) + " ");
            }
            System.out.println("|");
        }
        System.out.println("   ----------------");
        System.out.println("    r/R = red man/king, b/B = black man/king");
    }

    private static char pieceSymbol(CheckersGame.Piece piece) {
        if (piece == null) {
            return '.';
        }
        switch (piece) {
            case RED_MAN:
                return 'r';
            case RED_KING:
                return 'R';
            case BLACK_MAN:
                return 'b';
            case BLACK_KING:
                return 'B';
            default:
                throw new IllegalStateException("Unknown piece: " + piece);
        }
    }
}

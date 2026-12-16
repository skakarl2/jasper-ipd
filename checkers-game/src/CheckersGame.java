import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class CheckersGame {
    public static final int BOARD_SIZE = 8;

    public enum Player {
        RED(1),
        BLACK(-1);

        private final int forward;

        Player(int forward) {
            this.forward = forward;
        }

        public Player opponent() {
            return this == RED ? BLACK : RED;
        }
    }
// Hi This is my additional comment. 
    public enum Piece {
        RED_MAN(Player.RED, false),
        RED_KING(Player.RED, true),
        BLACK_MAN(Player.BLACK, false),
        BLACK_KING(Player.BLACK, true);

        private final Player player;
        private final boolean king;

        Piece(Player player, boolean king) {
            this.player = player;
            this.king = king;
        }

        public Player getPlayer() {
            return player;
        }

        public boolean isKing() {
            return king;
        }

        private Piece promote() {
            if (this == RED_MAN) {
                return RED_KING;
            }
            if (this == BLACK_MAN) {
                return BLACK_KING;
            }
            return this;
        }
    }

    public static final class Position {
        private final int row;
        private final int column;

        public Position(int row, int column) {
            if (!isOnBoard(row, column)) {
                throw new IllegalArgumentException("Position is outside the board");
            }
            this.row = row;
            this.column = column;
        }

        public int getRow() {
            return row;
        }

        public int getColumn() {
            return column;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Position)) {
                return false;
            }
            Position position = (Position) other;
            return row == position.row && column == position.column;
        }

        @Override
        public int hashCode() {
            return Objects.hash(row, column);
        }

        @Override
        public String toString() {
            return "(" + row + ", " + column + ")";
        }
    }

    public static final class Move {
        private final List<Position> path;

        public Move(List<Position> path) {
            if (path == null || path.size() < 2) {
                throw new IllegalArgumentException("A move needs a start and destination");
            }
            this.path = Collections.unmodifiableList(new ArrayList<>(path));
        }

        public List<Position> getPath() {
            return path;
        }

        public Position getStart() {
            return path.get(0);
        }

        public Position getDestination() {
            return path.get(path.size() - 1);
        }

        public int getCaptureCount() {
            return path.size() - 2;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Move)) {
                return false;
            }
            Move move = (Move) other;
            return path.equals(move.path);
        }

        @Override
        public int hashCode() {
            return path.hashCode();
        }

        @Override
        public String toString() {
            return path.toString();
        }
    }

    private final Piece[][] board;
    private Player currentPlayer;

    public CheckersGame() {
        this(createInitialBoard(), Player.RED);
    }

    public CheckersGame(Piece[][] position, Player currentPlayer) {
        if (position == null || position.length != BOARD_SIZE) {
            throw new IllegalArgumentException("Board must have 8 rows");
        }
        this.board = new Piece[BOARD_SIZE][BOARD_SIZE];
        for (int row = 0; row < BOARD_SIZE; row++) {
            if (position[row] == null || position[row].length != BOARD_SIZE) {
                throw new IllegalArgumentException("Board must have 8 columns in every row");
            }
            System.arraycopy(position[row], 0, board[row], 0, BOARD_SIZE);
        }
        this.currentPlayer = Objects.requireNonNull(currentPlayer, "currentPlayer");
    }

    public Player getCurrentPlayer() {
        return currentPlayer;
    }

    public Piece getPieceAt(Position position) {
        Objects.requireNonNull(position, "position");
        return board[position.row][position.column];
    }

    public List<Move> getLegalMoves() {
        List<Move> captures = new ArrayList<>();
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int column = 0; column < BOARD_SIZE; column++) {
                Piece piece = board[row][column];
                if (piece != null && piece.player == currentPlayer) {
                    Position start = new Position(row, column);
                    List<Position> path = new ArrayList<>();
                    path.add(start);
                    findCaptures(board, piece, start, path, captures);
                }
            }
        }
        if (!captures.isEmpty()) {
            return Collections.unmodifiableList(captures);
        }

        List<Move> moves = new ArrayList<>();
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int column = 0; column < BOARD_SIZE; column++) {
                Piece piece = board[row][column];
                if (piece == null || piece.player != currentPlayer) {
                    continue;
                }
                for (int rowDirection : rowDirections(piece)) {
                    for (int columnDirection : new int[] {-1, 1}) {
                        int nextRow = row + rowDirection;
                        int nextColumn = column + columnDirection;
                        if (isOnBoard(nextRow, nextColumn) && board[nextRow][nextColumn] == null) {
                            moves.add(new Move(asPath(new Position(row, column),
                                    new Position(nextRow, nextColumn))));
                        }
                    }
                }
            }
        }
        return Collections.unmodifiableList(moves);
    }

    public void makeMove(Move move) {
        Objects.requireNonNull(move, "move");
        if (!getLegalMoves().contains(move)) {
            throw new IllegalArgumentException("Move is not legal: " + move);
        }

        Piece piece = board[move.getStart().row][move.getStart().column];
        board[move.getStart().row][move.getStart().column] = null;
        Position previous = move.getStart();
        for (int index = 1; index < move.path.size(); index++) {
            Position next = move.path.get(index);
            if (Math.abs(next.row - previous.row) == 2) {
                int capturedRow = (next.row + previous.row) / 2;
                int capturedColumn = (next.column + previous.column) / 2;
                board[capturedRow][capturedColumn] = null;
            }
            previous = next;
        }

        Piece movedPiece = piece;
        if (!piece.king && isPromotionRow(piece.player, previous.row)) {
            movedPiece = piece.promote();
        }
        board[previous.row][previous.column] = movedPiece;
        currentPlayer = currentPlayer.opponent();
    }

    public boolean isGameOver() {
        return getLegalMoves().isEmpty();
    }

    public Optional<Player> getWinner() {
        return isGameOver() ? Optional.of(currentPlayer.opponent()) : Optional.empty();
    }

    private static Piece[][] createInitialBoard() {
        Piece[][] initial = new Piece[BOARD_SIZE][BOARD_SIZE];
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < BOARD_SIZE; column++) {
                if ((row + column) % 2 == 1) {
                    initial[row][column] = Piece.RED_MAN;
                }
            }
        }
        for (int row = 5; row < BOARD_SIZE; row++) {
            for (int column = 0; column < BOARD_SIZE; column++) {
                if ((row + column) % 2 == 1) {
                    initial[row][column] = Piece.BLACK_MAN;
                }
            }
        }
        return initial;
    }

    private static void findCaptures(Piece[][] position, Piece piece, Position current,
                                     List<Position> path, List<Move> moves) {
        List<Position> availableCaptures = new ArrayList<>();
        for (int rowDirection : rowDirections(piece)) {
            for (int columnDirection : new int[] {-1, 1}) {
                int capturedRow = current.row + rowDirection;
                int capturedColumn = current.column + columnDirection;
                int landingRow = current.row + 2 * rowDirection;
                int landingColumn = current.column + 2 * columnDirection;
                if (isOnBoard(landingRow, landingColumn)
                        && position[landingRow][landingColumn] == null
                        && position[capturedRow][capturedColumn] != null
                        && position[capturedRow][capturedColumn].player != piece.player) {
                    availableCaptures.add(new Position(landingRow, landingColumn));
                }
            }
        }

        if (availableCaptures.isEmpty()) {
            if (path.size() > 1) {
                moves.add(new Move(path));
            }
            return;
        }

        int sourceRow = current.row;
        int sourceColumn = current.column;
        for (Position landing : availableCaptures) {
            int capturedRow = (sourceRow + landing.row) / 2;
            int capturedColumn = (sourceColumn + landing.column) / 2;
            Piece capturedPiece = position[capturedRow][capturedColumn];
            position[sourceRow][sourceColumn] = null;
            position[capturedRow][capturedColumn] = null;
            Piece movingPiece = piece;
            if (!piece.king && isPromotionRow(piece.player, landing.row)) {
                movingPiece = piece.promote();
            }
            position[landing.row][landing.column] = movingPiece;
            path.add(landing);

            if (movingPiece != piece) {
                moves.add(new Move(path));
            } else {
                findCaptures(position, movingPiece, landing, path, moves);
            }

            path.remove(path.size() - 1);
            position[landing.row][landing.column] = null;
            position[sourceRow][sourceColumn] = piece;
            position[capturedRow][capturedColumn] = capturedPiece;
        }
    }

    private static List<Position> asPath(Position start, Position destination) {
        List<Position> path = new ArrayList<>();
        path.add(start);
        path.add(destination);
        return path;
    }

    private static int[] rowDirections(Piece piece) {
        return piece.king ? new int[] {-1, 1} : new int[] {piece.player.forward};
    }

    private static boolean isPromotionRow(Player player, int row) {
        return player == Player.RED ? row == BOARD_SIZE - 1 : row == 0;
    }

    private static boolean isOnBoard(int row, int column) {
        return row >= 0 && row < BOARD_SIZE && column >= 0 && column < BOARD_SIZE;
    }
}

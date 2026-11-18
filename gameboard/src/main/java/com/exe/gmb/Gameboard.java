package com.exe.gmb; // This package must match the folder: com/exe/gmb.

import java.awt.BasicStroke; // Gives this class a drawable area inside the window.
import java.awt.Color; // Controls the thickness of the selection outline.
import java.awt.Dimension; // Represents square and piece colors.
import java.awt.Graphics; // Sets the board panel's preferred size.
import java.awt.Graphics2D; // Provides drawing operations.
import java.awt.RenderingHints; // Provides advanced drawing operations.
import java.awt.event.MouseAdapter; // Turns on smoother edges for circles.
import java.awt.event.MouseEvent; // Lets us listen for mouse clicks.

import javax.swing.JPanel; // Describes each mouse click.

public class Gameboard extends JPanel { // A Swing panel that draws and manages the board.
    private boolean gameOver = false; // Prevents moves after the game ends.
    // Each value represents a piece and whether it has become a king.
    private enum Piece {
        RED,
        RED_KING,
        BLACK,
        BLACK_KING;

        // Returns true for either kind of red piece.
        boolean isRed() {
            return this == RED || this == RED_KING;
        }

        // Returns true for either kind of king.
        boolean isKing() {
            return this == RED_KING || this == BLACK_KING;
        }
    }

    
    // An 8-by-8 array; null means the square has no piece.
    private final Piece[][] pieces = new Piece[8][8];

    // Black moves first. This field stores a color, not an individual piece.
    private Piece turn = Piece.BLACK;

    // These coordinates identify the currently selected piece.
    private int selectedRow = -1;
    private int selectedCol = -1;

    // True while a piece must keep jumping after a capture.
    private boolean mustContinueJump = false;

    // Creates the board and puts pieces in their starting positions.
    public Gameboard() {
        setPreferredSize(new Dimension(640, 640));

        // Place black pieces in the top three rows.
        for (int row = 0; row < 3; row++) {
            placePiecesOnDarkSquares(row, Piece.BLACK);
        }

        // Place red pieces in the bottom three rows.
        for (int row = 5; row < 8; row++) {
            placePiecesOnDarkSquares(row, Piece.RED);
        }

        // When the player clicks, convert the mouse position into a board move.
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                handleClick(event.getX(), event.getY());
            }
        });
    }

    // Puts pieces only on dark squares in one row.
    private void placePiecesOnDarkSquares(int row, Piece piece) {
        for (int col = 0; col < 8; col++) {
            if ((row + col) % 2 == 1) {
                pieces[row][col] = piece;
            }
        }
    }

    // Paints the board, selection outline, and pieces.
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);

        // Use a separate graphics copy so our drawing settings don't affect Swing.
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        // Calculate square size and center the board in the panel.
        int squareSize = Math.min(getWidth(), getHeight()) / 8;
        int boardSize = squareSize * 8;
        int left = (getWidth() - boardSize) / 2;
        int top = (getHeight() - boardSize) / 2;

        Color lightSquare = new Color(240, 217, 181);
        Color darkSquare = new Color(110, 75, 50);

        // Draw all 64 squares.
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                int x = left + col * squareSize;
                int y = top + row * squareSize;

                // Alternate light and dark squares like a checkerboard.
                g.setColor((row + col) % 2 == 0 ? lightSquare : darkSquare);
                g.fillRect(x, y, squareSize, squareSize);

                // Outline the selected piece's square in blue.
                if (row == selectedRow && col == selectedCol) {
                    g.setColor(new Color(50, 150, 255));
                    g.setStroke(new BasicStroke(4));
                    g.drawRect(
                            x + 2,
                            y + 2,
                            squareSize - 4,
                            squareSize - 4
                    );
                }

                // Draw a piece if this square contains one.
                Piece piece = pieces[row][col];
                if (piece != null) {
                    int padding = squareSize / 8;
                    int pieceSize = squareSize - 2 * padding;

                    // Red pieces are red; black pieces are nearly black.
                    g.setColor(piece.isRed()
                            ? new Color(190, 45, 45)
                            : new Color(35, 35, 35));
                    g.fillOval(x + padding, y + padding, pieceSize, pieceSize);

                    // Put a gold ring on kings so they look different.
                    if (piece.isKing()) {
                        g.setColor(new Color(255, 215, 0));
                        g.setStroke(new BasicStroke(4));
                        g.drawOval(
                                x + padding + 8,
                                y + padding + 8,
                                pieceSize - 16,
                                pieceSize - 16
                        );
                    }
                }
            }
        }

        // Release the graphics copy after drawing is complete.
        g.dispose();
    }

    // Converts the clicked pixel location into a board square and handles it.
    private void handleClick(int x, int y) {
        int squareSize = Math.min(getWidth(), getHeight()) / 8;
        if (squareSize == 0) {
            return;
        }

        int boardSize = squareSize * 8;
        int left = (getWidth() - boardSize) / 2;
        int top = (getHeight() - boardSize) / 2;

        // Ignore clicks outside the board.
        if (x < left || y < top
                || x >= left + boardSize || y >= top + boardSize) {
            return;
        }

        // Convert from pixels to row and column numbers.
        int row = (y - top) / squareSize;
        int col = (x - left) / squareSize;
        Piece clickedPiece = pieces[row][col];

        // Clicking the selected piece again cancels selection, unless
        // the rules require continuing a multi-jump.
        if (row == selectedRow && col == selectedCol && !mustContinueJump) {
            clearSelection();
            return;
        }

        // Clicking one of the current player's pieces selects it.
        if (clickedPiece != null && belongsToTurn(clickedPiece)) {
            // During a multi-jump, the player must continue with that same piece.
            if (mustContinueJump
                    && (row != selectedRow || col != selectedCol)) {
                return;
            }

            selectedRow = row;
            selectedCol = col;
            repaint();
            return;
        }

        // If a piece is selected, clicking another square tries to move it there.
        if (selectedRow != -1) {
            moveSelectedPiece(row, col);
        }
    }

    // Checks whether a piece is the same color as the player whose turn it is.
    private boolean belongsToTurn(Piece piece) {
        return piece.isRed() == turn.isRed();
    }

    // Validates and performs a move from the selected square to the clicked square.
    private void moveSelectedPiece(int toRow, int toCol) {
        if (!isLegalMove(selectedRow, selectedCol, toRow, toCol)) {
            return;
        }

        Piece movingPiece = pieces[selectedRow][selectedCol];
        int rowDistance = toRow - selectedRow;
        boolean isCapture = Math.abs(rowDistance) == 2;

        // Move the piece to its destination and clear its old square.
        pieces[toRow][toCol] = movingPiece;
        pieces[selectedRow][selectedCol] = null;

        // For a jump, remove the opponent's piece between the two squares.
        if (isCapture) {
            int capturedRow = (selectedRow + toRow) / 2;
            int capturedCol = (selectedCol + toCol) / 2;
            pieces[capturedRow][capturedCol] = null;
        }

        // Promote red pieces that reach the top, and black pieces that reach bottom.
        if (movingPiece == Piece.RED && toRow == 0) {
            pieces[toRow][toCol] = Piece.RED_KING;
        } else if (movingPiece == Piece.BLACK && toRow == 7) {
            pieces[toRow][toCol] = Piece.BLACK_KING;
        }

        // Update the selection to the piece's new location.
        selectedRow = toRow;
        selectedCol = toCol;

        // If another jump is available, the same piece must keep moving.
        if (isCapture && hasCaptureFrom(toRow, toCol)) {
            mustContinueJump = true;
        } else {
            finishTurn();
        }

        repaint();
    }

    // Returns true only when the requested move follows the movement rules.
    private boolean isLegalMove(int fromRow, int fromCol, int toRow, int toCol) {
        // A piece can only land on an empty square.
        if (pieces[toRow][toCol] != null) {
            return false;
        }

        int rowDistance = toRow - fromRow;
        int colDistance = toCol - fromCol;

        // Checkers pieces move diagonally.
        if (Math.abs(rowDistance) != Math.abs(colDistance)) {
            return false;
        }

        Piece piece = pieces[fromRow][fromCol];

        // Regular pieces move toward the opposite end; kings move either way.
        if (!piece.isKing()) {
            int forwardDirection = piece.isRed() ? -1 : 1;
            if (Integer.signum(rowDistance) != forwardDirection) {
                return false;
            }
        }

        // A one-square diagonal move is allowed only if no capture is available.
        if (Math.abs(rowDistance) == 1) {
        // Allow a normal move unless this piece must continue a capture chain.
        return !mustContinueJump;
}

        // A capture jumps exactly two squares diagonally.
        if (Math.abs(rowDistance) == 2) {
            int middleRow = (fromRow + toRow) / 2;
            int middleCol = (fromCol + toCol) / 2;
            Piece middlePiece = pieces[middleRow][middleCol];

            // The jumped square must contain an opponent's piece.
            return middlePiece != null
                    && middlePiece.isRed() != piece.isRed();
        }

        // Moves longer than a jump are not allowed.
        return false;
    }

    // Checks whether the player has any capture available anywhere on the board.
    private boolean hasAnyCapture(Piece side) {
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = pieces[row][col];

                if (piece != null && piece.isRed() == side.isRed()
                        && hasCaptureFrom(row, col)) {
                    return true;
                }
            }
        }
        return false;
    }

    // Checks whether the piece at a square can jump an opponent's piece.
    private boolean hasCaptureFrom(int row, int col) {
        Piece piece = pieces[row][col];
        if (piece == null) {
            return false;
        }

        // These four pairs represent the diagonal directions.
        int[][] directions = {
                {-1, -1}, {-1, 1},
                {1, -1}, {1, 1}
        };

        for (int[] direction : directions) {
            int rowStep = direction[0];
            int colStep = direction[1];

            // Regular pieces may only capture forward; kings may capture either way.
            if (!piece.isKing()) {
                int forwardDirection = piece.isRed() ? -1 : 1;
                if (rowStep != forwardDirection) {
                    continue;
                }
            }

            int middleRow = row + rowStep;
            int middleCol = col + colStep;
            int landingRow = row + 2 * rowStep;
            int landingCol = col + 2 * colStep;

            // Make sure the jump's middle and landing squares are on the board.
            if (landingRow < 0 || landingRow >= 8
                    || landingCol < 0 || landingCol >= 8) {
                continue;
            }

            Piece middlePiece = pieces[middleRow][middleCol];

            // A capture needs an opponent in the middle and an empty landing square.
            if (middlePiece != null
                    && middlePiece.isRed() != piece.isRed()
                    && pieces[landingRow][landingCol] == null) {
                return true;
            }
        }

        return false;
    }

    // Clears selection and hands the turn to the other color.
    private void finishTurn() {
        mustContinueJump = false;
        selectedRow = -1;
        selectedCol = -1;

        // Switch between the red and black sides.
        turn = turn.isRed() ? Piece.BLACK : Piece.RED;
    }

    // Clears selection without changing whose turn it is.
    private void clearSelection() {
        selectedRow = -1;
        selectedCol = -1;
        repaint();
    }
}
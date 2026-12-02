package com.exe.gmb; // Must match the folder path: com/exe/gmb

import java.awt.BasicStroke; // Sets the thickness of outlines
import java.awt.Color; // Provides colors for squares and pieces
import java.awt.Component; // Sets the board panel's preferred size
import java.awt.Dimension; // Provides basic drawing methods
import java.awt.Graphics; // Provides advanced drawing methods
import java.awt.Graphics2D; // Smooths the edges of circles
import java.awt.RenderingHints; // Lets Quit close the game window
import java.awt.Window; // Lets the panel listen for clicks
import java.awt.event.MouseAdapter; // Describes a mouse click
import java.awt.event.MouseEvent; // Creates a resizable list of moves
import java.awt.image.BufferedImage; // Describes a list of moves
import java.io.IOException; // Chooses a random CPU move
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import javax.imageio.ImageIO;
import javax.swing.Box; // Shows the winner and replay choices
import javax.swing.BoxLayout; // Makes the gameboard a drawable panel
import javax.swing.ImageIcon; // Schedules CPU moves on Swing's UI thread
import javax.swing.JLabel; // Provides the application window.
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class Gameboard extends JPanel {

    // These are the two sides in the game
    private static final Piece human_side = Piece.RED;
    private static final Piece cpu_side = Piece.BLACK;

    // Each value represents a piece and whether it has become a king
    private enum Piece {
        RED,
        RED_KING,
        PLAYER,

        BLACK,
        BLACK_KING,
        CPU;

        // Returns true for either kind of red piece
        boolean is_red() {
            return this == RED || this == RED_KING;
        }

        // Returns true for either kind of king
        boolean is_king() {
            return this == RED_KING || this == BLACK_KING;
        }

    }

  
    // Stores the starting and destination squares for one move
    private record Move(int from_row, int from_col, int to_row, int to_col) {}

    // An 8-by-8 array where null means that square is empty
    private final Piece[][] pieces = new Piece[8][8];

    // Red is the human player, so Red moves first
    private Piece turn = human_side;

    // Tracks the selected piece; -1 means nothing is selected
    private int selected_row = -1;
    private int selected_col = -1;

    // True when a piece must continue a chain of jumps
    private boolean must_continue_jump = false;

    // True after the game has ended
    private boolean game_over = false;

    // Creates the board, sets its size, places pieces, and listens for clicks
    public Gameboard() {

        setPreferredSize(new Dimension(640, 640));

        // Place black pieces on dark squares in the top three rows
        for (int row = 0; row < 3; row++) {
            place_pieces_on_dark_squares(row, Piece.BLACK);
        }

        // Place red pieces on dark squares in the bottom three rows
        for (int row = 5; row < 8; row++) {
            place_pieces_on_dark_squares(row, Piece.RED);
        }

        // A click selects a piece or attempts to move the selected piece
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                handle_click(event.getX(), event.getY());
            }
        });
    }

    private final Map<String, ImageIcon> cpu_emotes = new HashMap<>();
    private JLabel cpu_label;

    private void load_cpu_emotes() {
        cpu_emotes.put("neutral", load_cpu_emote("CPU_neutral"));
        cpu_emotes.put("smug", load_cpu_emote("CPU_smug"));
        cpu_emotes.put("angry", load_cpu_emote("CPU_angry"));
        cpu_emotes.put("lose", load_cpu_emote("CPU_lose"));
        cpu_emotes.put("win", load_cpu_emote("CPU_win"));
    }

    private ImageIcon load_cpu_emote(String name) {
        URL url = Gameboard.class.getResource("/images/" + name + ".png");

        if (url == null) {
            throw new IllegalStateException("Missing mascot image: " + name);
        }

        try {
            BufferedImage original = ImageIO.read(url);

            return new ImageIcon(original) {
                @Override
                public int getIconWidth() {
                    return 415;
                }

                @Override
                public int getIconHeight() {
                    return 675;
                }

                @Override
                public void paintIcon(Component component, Graphics graphics, int x, int y) {
                    Graphics2D graphics_2d = (Graphics2D) graphics.create();
                    graphics_2d.setRenderingHint(
                        RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC
                    );
                    graphics_2d.drawImage(original, x, y, 415, 675, component);
                    graphics_2d.dispose();
                }
            };
        } catch (IOException error) {
            throw new RuntimeException("Could not load the CPU mascot image: " + name, error);
        }
    }

    private void set_cpu_emote(String emote) {
        cpu_label.setIcon(cpu_emotes.get(emote));
        cpu_label.repaint();
    }

    public final JPanel create_whitespace() {
        JPanel right_panel = new JPanel();
        
        right_panel.setLayout(new BoxLayout(right_panel, BoxLayout.Y_AXIS));
        right_panel.setPreferredSize(new Dimension(650, 700));

        //right_panel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 40));

        JLabel text_label = new JLabel("""
            <html>
            <h2>CHECKEREPUBLIC</h2>
            YOU are RED.<br>
            CPU is BLACK.<br><br>
            May thy piece chip and shatter.
            </html>
            """);

        text_label.setAlignmentX(Component.CENTER_ALIGNMENT);
        right_panel.add(text_label);

        right_panel.add(Box.createVerticalGlue());
        load_cpu_emotes();

        cpu_label = new JLabel();
        cpu_label.setAlignmentX(Component.CENTER_ALIGNMENT);

        right_panel.add(cpu_label);
        set_cpu_emote("neutral"); 

        return right_panel;
    }

    private void destroy_piece(int doomed_row, int doomed_col) {
        pieces[doomed_row][doomed_col] = null;
    }

    // Places pieces only on dark squares in the given row
    private void place_pieces_on_dark_squares(int row, Piece piece) {
    // Check each column in the row
    for (int col = 0; col < 8; col++) {
        // Dark squares alternate, and this condition selects them
        if ((row + col) % 2 == 1) {
            // Store the piece at this row and column
            pieces[row][col] = piece;
        }
    }

    // FOR FUTURE REFERENCE:, on row 0, the condition is true for columns 1, 3, 5, and 7
    // On row 1, it’s true for columns 0, 2, 4, and 6
    // Ergo, the alternating pattern creates the piece placement
}

    // Draws the board, the selected square, and all pieces
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);

        // Use a separate graphics copy so drawing settings stay local
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        // Calculate square size and center the board in the panel
        int square_size = Math.min(getWidth(), getHeight()) / 8;
        int board_size = square_size * 8;
        int left = (getWidth() - board_size) / 2;
        int top = (getHeight() - board_size) / 2;

        Color light_square = new Color(240, 217, 181);
        Color dark_square = new Color(110, 75, 50);

        // Draw all 64 squares and any piece on each square
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                int x = left + col * square_size;
                int y = top + row * square_size;

                // Alternate light and dark squares
                g.setColor((row + col) % 2 == 0 ? light_square : dark_square);
                g.fillRect(x, y, square_size, square_size);

                // Outline the selected piece's square in blue
                if (row == selected_row && col == selected_col) {
                    g.setColor(new Color(50, 150, 255));
                    g.setStroke(new BasicStroke(4));
                    g.drawRect(
                            x + 2,
                            y + 2,
                            square_size - 4,
                            square_size - 4
                    );
                }

                // Draw a piece if this square contains one
                Piece piece = pieces[row][col];
                if (piece != null) {
                    int padding = square_size / 8;
                    int piece_size = square_size - 2 * padding;

                    // Red pieces are red; black pieces are nearly black
                    g.setColor(piece.is_red()
                            ? new Color(190, 45, 45)
                            : new Color(35, 35, 35));
                    g.fillOval(x + padding, y + padding, piece_size, piece_size);

                    // A gold ring marks a king
                    if (piece.is_king()) {
                        g.setColor(new Color(255, 215, 0));
                        g.setStroke(new BasicStroke(4));
                        g.drawOval(
                                x + padding + 8,
                                y + padding + 8,
                                piece_size - 16,
                                piece_size - 16
                        );
                    }
                }
            }
        }

        // Release the graphics copy after drawing is complete
        g.dispose();
    }

    // Converts a mouse click into a board square and handles it
    private void handle_click(int x, int y) {
        // Ignore clicks after the game ends or while the CPU is moving
        if (game_over || turn != human_side) {
            return;
        }

        int square_size = Math.min(getWidth(), getHeight()) / 8;
        if (square_size == 0) {
            return;
        }

        int board_size = square_size * 8;
        int left = (getWidth() - board_size) / 2;
        int top = (getHeight() - board_size) / 2;

        // Ignore clicks outside the board
        if (x < left || y < top
                || x >= left + board_size || y >= top + board_size) {
            return;
        }

        // Convert the click's pixel position into a row and column
        int row = (y - top) / square_size;
        int col = (x - left) / square_size;
        Piece clicked_piece = pieces[row][col];

        // Clicking the selected piece again cancels selection unless a jump chain must continue
        if (row == selected_row && col == selected_col
                && !must_continue_jump) {
            clear_selection();
            return;
        }

        // Clicking a red piece selects it
        if (clicked_piece != null && belongs_to_turn(clicked_piece)) {
            // A chained jump must continue with the same piece
            if (must_continue_jump
                    && (row != selected_row || col != selected_col)) {
                return;
            }

            selected_row = row;
            selected_col = col;
            repaint();
            return;
        }

        // If a piece is selected, try moving it to the clicked square
        if (selected_row != -1) {
            move_selected_piece(row, col);
        }
    }

    // Checks whether a piece belongs to the side whose turn it is
    private boolean belongs_to_turn(Piece piece) {
        return piece.is_red() == turn.is_red();
    }

    // Validates and performs a move, including captures and king promotion
    private void move_selected_piece(int to_row, int to_col) {
        if (!is_legal_move(selected_row, selected_col, to_row, to_col)) {
            return;
        }

        Piece moving_piece = pieces[selected_row][selected_col];
        int row_distance = to_row - selected_row; // Returns how many rows the destination is away from the current piece
        boolean is_capture = Math.abs(row_distance) == 2;

        // Move the piece and empty its old square
        pieces[to_row][to_col] = moving_piece;
        pieces[selected_row][selected_col] = null;

        // A jump removes the opponent's piece between the two squares
        if (is_capture) {
            int captured_row = (selected_row + to_row) / 2;
            int captured_col = (selected_col + to_col) / 2;
            pieces[captured_row][captured_col] = null;

            // Check whether that was the opponent's last piece
            if (check_for_winner()) {
                return;
            }
        }

        // Promote a piece when it reaches the far edge
        if (moving_piece == Piece.RED && to_row == 0) {
            pieces[to_row][to_col] = Piece.RED_KING;
        } else if (moving_piece == Piece.BLACK && to_row == 7) {
            pieces[to_row][to_col] = Piece.BLACK_KING;
        }

        // Update the selection to the piece's new location
        selected_row = to_row;
        selected_col = to_col;
        
        // Check how many pieces the CPU has left after a capture
        final HashMap<String, Integer> remaining_pieces = audit_board();

        int red_count = remaining_pieces.get("red");
        int black_count = remaining_pieces.get("black");

        if (red_count > black_count && red_count - black_count >= 2) {
            set_cpu_emote("angry");
        } else if (red_count < black_count && black_count - red_count >= 2) {
            set_cpu_emote("smug");
        } else {
            set_cpu_emote("neutral");
        }

        // Continue jumping if another capture is available from this square
        if (is_capture && has_capture_from(to_row, to_col)) {
            must_continue_jump = true;
        } else {
            finish_turn();
        }

        repaint();
    }

    private HashMap<String, Integer> audit_board() {
        int red_count = 0;
        int black_count = 0;

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = pieces[row][col];
                if (piece != null) {
                    if (piece.is_red()) {
                        red_count++;
                    } else {
                        black_count++;
                    }
                }
            }
        }

        final HashMap<String, Integer> counts = new HashMap<>(); // Initialize a dictionary to store the counts of red and black pieces
        counts.put("red", red_count); // Store the count of remaining red pieces in the dictionary with the key "red"

        counts.put("black", black_count); // Vice versa
        return counts;
    }

    // Chooses and performs one random legal move for the CPU
    private void make_cpu_move() {
        // Do nothing if the game ended or it is not the CPU's turn
        if (game_over || turn != cpu_side) {
            return;
        }

        // Get all legal moves the CPU can make
        List<Move> moves = get_legal_moves(cpu_side);

        // If the CPU has no moves, Red wins
        if (moves.isEmpty()) {
            show_game_over(
                false, "Red wins! The CPU has no legal moves");
            return;
        }

        // Pick one move at random from the legal move list
        int random_index = ThreadLocalRandom.current().nextInt(moves.size());
        Move move = moves.get(random_index);

        // Use the same move method as the human player
        selected_row = move.from_row();
        selected_col = move.from_col();
        repaint();

        // Wait, move, then check whether the CPU must continue jumping
        Timer cpu_move_timer = new Timer(1000, event -> {
            move_selected_piece(move.to_row(), move.to_col());

            if (!game_over && turn == cpu_side && must_continue_jump) {
                make_cpu_move();
            }
        });

        cpu_move_timer.setRepeats(false);
        cpu_move_timer.start();
    }

    // Shows a win dialog with Play Again and Quit choices
    private void show_game_over(boolean cpu_win, String message) {
        game_over = true;
        set_cpu_emote(cpu_win ? "win" : "lose");

        Object[] options = {"Play Again", "Quit"};
        int choice = JOptionPane.showOptionDialog(
                this,
                message,
                "Game Over",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                options,
                options[0]
        );

        if (choice == 0) {
            reset_board();
        } else {
            Window window = SwingUtilities.getWindowAncestor(this);
            if (window != null) {
                window.dispose();
            }
        }
    }

    // Counts pieces and shows the winner when a side runs out
    private boolean check_for_winner() {
        int red_count = 0;
        int black_count = 0;

        // Count the red and black pieces still on the board
        for (Piece[] row : pieces) {
            for (Piece piece : row) {
                if (piece != null) {
                    if (piece.is_red()) {
                        red_count++;
                    } else {
                        black_count++;
                    }
                }
            }
        }

        // Keep playing if both sides still have pieces
        if (red_count > 0 && black_count > 0) {
            return false;
        }

        // The side with pieces remaining wins
        String winner = red_count == 0 ? "CPU" : "PLAYER"; 
        boolean cpu_win = winner.equals("CPU");

        show_game_over(cpu_win, String.format("%s wins!", winner));
        
        return true;
    }

    // Restores the starting board and state when Play Again is chosen
    private void reset_board() {
        // Clear every square so no old pieces remain
        set_cpu_emote("neutral");

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                pieces[row][col] = null;
            }
        }

        // Put black pieces back on the top three rows
        for (int row = 0; row < 3; row++) {
            place_pieces_on_dark_squares(row, Piece.BLACK);
        }

        // Put red pieces back on the bottom three rows
        for (int row = 5; row < 8; row++) {
            place_pieces_on_dark_squares(row, Piece.RED);
        }

        // Reset the game so Red, the human player, goes first again
        turn = human_side;
        selected_row = -1;
        selected_col = -1;
        must_continue_jump = false;
        game_over = false;

        repaint();
    }

    // Collects every legal move available to the given side
    private List<Move> get_legal_moves(Piece side) {
        List<Move> moves = new ArrayList<>();

        // Check every square for one of this side's pieces
        for (int from_row = 0; from_row < 8; from_row++) {
            for (int from_col = 0; from_col < 8; from_col++) {
                Piece piece = pieces[from_row][from_col];

                // Skip empty squares and the other side's pieces
                if (piece == null || piece.is_red() != side.is_red()) {
                    continue;
                }

                // During a jump chain, only its piece may move
                if (must_continue_jump
                        && (from_row != selected_row || from_col != selected_col)) {
                    continue;
                }

                // Try every destination; is_legal_move filters invalid ones
                for (int to_row = 0; to_row < 8; to_row++) {
                    for (int to_col = 0; to_col < 8; to_col++) {
                        if (is_legal_move(from_row, from_col, to_row, to_col)) {
                            moves.add(new Move(
                                    from_row, from_col, to_row, to_col
                            ));
                        }
                    }
                }
            }
        }

        return moves;
    }

    // Returns true if a move follows the movement rules
    private boolean is_legal_move(
            int from_row, int from_col, int to_row, int to_col) {

        // A piece cannot land on an occupied square
        if (pieces[to_row][to_col] != null) {
            return false;
        }

        int row_distance = to_row - from_row;
        int col_distance = to_col - from_col;

        // Checkers pieces move diagonally
        if (Math.abs(row_distance) != Math.abs(col_distance)) {
            return false;
        }

        Piece piece = pieces[from_row][from_col];
        if (piece == null) {
            return false;
        }

        // Regular pieces move forward; kings may move either way
        if (!piece.is_king()) {
            int forward_direction = piece.is_red() ? -1 : 1;
            if (Integer.signum(row_distance) != forward_direction) {
                return false;
            }
        }

        // Allow a normal move unless this piece must continue a capture chain
        if (Math.abs(row_distance) == 1) {
            return !must_continue_jump;
        }

        // A capture jumps exactly two squares diagonally
        if (Math.abs(row_distance) == 2) {
            int middle_row = (from_row + to_row) / 2;
            int middle_col = (from_col + to_col) / 2;
            Piece middle_piece = pieces[middle_row][middle_col];

            // The jumped square must contain an opponent's piece
            return middle_piece != null
                    && middle_piece.is_red() != piece.is_red();
        }

        // No other move distance is allowed
        return false;
    }

    // Checks whether this piece can jump an opponent's piece
    private boolean has_capture_from(int row, int col) {
        Piece piece = pieces[row][col];
        if (piece == null) {
            return false;
        }

        // These pairs represent the four diagonal directions
        int[][] directions = {
                {-1, -1}, {-1, 1},
                {1, -1}, {1, 1}
        };

        for (int[] direction : directions) {
            int row_step = direction[0];
            int col_step = direction[1];

            // Regular pieces capture forward; kings may capture either way
            if (!piece.is_king()) {
                int forward_direction = piece.is_red() ? -1 : 1;
                if (row_step != forward_direction) {
                    continue;
                }
            }

            int middle_row = row + row_step;
            int middle_col = col + col_step;
            int landing_row = row + 2 * row_step;
            int landing_col = col + 2 * col_step;

            // Ignore jumps that would land outside the board
            if (landing_row < 0 || landing_row >= 8
                    || landing_col < 0 || landing_col >= 8) {
                continue;
            }

            Piece middle_piece = pieces[middle_row][middle_col];

            // A jump needs an opponent in the middle and an empty landing square
            if (middle_piece != null
                    && middle_piece.is_red() != piece.is_red()
                    && pieces[landing_row][landing_col] == null) {
                return true;
            }
        }

        return false;
    }

    // Ends the turn and starts the CPU move when Black is up
    private void finish_turn() {
        must_continue_jump = false;
        selected_row = -1;
        selected_col = -1;

        // Switch between the human player and the CPU
        turn = turn == human_side ? cpu_side : human_side;

        // Check whether the next player has any legal moves
        List<Move> next_moves = get_legal_moves(turn);
        if (next_moves.isEmpty()) {
            if (turn == human_side) {
                show_game_over(true, "CPU wins! Red has no legal moves");
            } else {
                show_game_over(false, "Red wins! The CPU has no legal moves");
            }
            return;
        }

        // Queue the CPU's move after the current click finishes processing
        if (!game_over && turn == cpu_side) {
            SwingUtilities.invokeLater(this::make_cpu_move);
        }
    }

    // Clears the selection without changing whose turn it is
    private void clear_selection() {
        selected_row = -1;
        selected_col = -1;
        repaint();
    }
}
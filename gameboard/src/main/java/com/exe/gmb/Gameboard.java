package com.exe.gmb; // Must match the folder path: com/exe/gmb

import java.awt.BasicStroke; // Sets the thickness of outlines
import java.awt.BorderLayout; // Provides colors for squares and pieces
import java.awt.Color; // Sets the board panel's preferred size
import java.awt.Component; // Provides basic drawing methods
import java.awt.Dimension; // Provides advanced drawing methods
import java.awt.Graphics; // Smooths the edges of circles
import java.awt.Graphics2D; // Lets Quit close the game window
import java.awt.GridLayout; // Lets the panel listen for clicks
import java.awt.RenderingHints; // Describes a mouse click
import java.awt.Window; // Creates a resizable list of moves
import java.awt.event.MouseAdapter; // Describes a list of moves
import java.awt.event.MouseEvent; // Chooses a random CPU move
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.ThreadLocalRandom;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea; // Shows the winner and replay choices
import javax.swing.SwingUtilities; // Makes the gameboard a drawable panel
import javax.swing.Timer; // Schedules CPU moves on Swing's UI thread

public class Gameboard extends JPanel {

    // These are the two sides in the game
    private static final Piece HUMAN_SIDE = Piece.RED;
    private static final Piece CPU_SIDE = Piece.BLACK;

    // Each value represents a piece and whether it has become a king
    private enum Piece {
        RED,
        RED_KING,

        BLACK,
        BLACK_KING;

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
    private Piece turn = HUMAN_SIDE;

    // Tracks the selected piece; -1 means nothing is selected
    private int selected_row = -1;
    private int selected_col = -1;

    // True when a piece must continue a chain of jumps
    private boolean must_continue_jump = false;

    // True after the game has ended
    private boolean game_over = false;

    // Keeps the current game's move descriptions until the result is saved
    private final List<String> game_history = new ArrayList<>();

    // Saves completed game records in the app's working directory
    private static final Path history_file = Path.of("game-history.txt");

    // Pathway to settings.dat 
    private static final String SETTINGS_FILE = "gameboard/src/main/resources/configuration.dat";
    private static boolean wipe_history; // Controls whether or not game history is saved after the program is closed
    private static int cpu_speed; // Controls how quickly the CPU makes its move (in miliseconds)
    private static int cpu_difficulty; // Controls the aggressiveness of the CPU
    // (0 for relatively passive, 1 for aggressive)

    // Imputes the contents of the .dat file to the double variables above for future reference
    public static void read_settings() throws FileNotFoundException {
        try (Scanner file_whisperer = new Scanner(new File(SETTINGS_FILE))) {
            file_whisperer.next(); // Skip the field name
            cpu_speed = Integer.parseInt(file_whisperer.next());

            file_whisperer.next(); // Skip the field name
            cpu_difficulty = Integer.parseInt(file_whisperer.next());

            file_whisperer.next(); // Skip the field name
            wipe_history = Boolean.parseBoolean(file_whisperer.next());
        }
    }

    // Creates the board, sets its size, places pieces, and listens for clicks
    public Gameboard() {
        try {
            read_settings();
        } catch (FileNotFoundException error_of_terror) {
            JOptionPane.showMessageDialog(null, 
                "An error occurred while fetching the settings file: " + error_of_terror.getMessage());
            System.exit(1);
        }

        if (wipe_history) {
            try {
                Files.writeString(
                    history_file,
                    "",
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING
                );
            } catch (IOException error) {
                JOptionPane.showMessageDialog(
                    null,
                    "Could not clear game history: " + error.getMessage(),
                    "History Error",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        }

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
        addMouseListener(new MouseAdapter() { // Java class for handling mouse interaction
            @Override
            public void mousePressed(MouseEvent event) {
                handle_click(event.getX(), event.getY());
            }
        });
    }

    private final Map<String, ImageIcon> cpu_emotes = new HashMap<>();
    private JLabel cpu_label;

    private void load_cpu_emotes() {
        cpu_emotes.put("neutral", prepare_image("CPU_neutral"));
        cpu_emotes.put("smug", prepare_image("CPU_smug"));
        cpu_emotes.put("angry", prepare_image("CPU_angry"));
        cpu_emotes.put("lose", prepare_image("CPU_lose"));
        cpu_emotes.put("win", prepare_image("CPU_win"));
        cpu_emotes.put("sigh", prepare_image("CPU_sigh"));
        cpu_emotes.put("answer", prepare_image("CPU_answer"));
    }

    private ImageIcon prepare_image(String name) {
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

        // Arrange the chat and game history buttons side by side
        JPanel sidebar_buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        sidebar_buttons.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton chat_button = new JButton("Chat with CPU");
        chat_button.addActionListener(event -> open_cpu_chat());

        // Open the viewer for saved and current game records
        JButton history_button = new JButton("Game History");
        history_button.addActionListener(event -> show_game_history());

        sidebar_buttons.add(chat_button);
        sidebar_buttons.add(history_button);
        right_panel.add(sidebar_buttons);
        
        return right_panel;
    }

    private void add_chat_exchange(
            JTextArea chat_history,
            String question,
            String answer) {
        chat_history.append("[You]:\n" + question + "\n");

        Timer timer = new Timer(1000, event -> {
            chat_history.append("[CPU]:\n" + answer + "\n\n");
            set_cpu_emote("answer"); 
            question_asked = false;
            chat_history.setCaretPosition(chat_history.getDocument().getLength());
        });

        timer.setRepeats(false);
        timer.start();

        // chat_history.append("CPU: " + answer + "\n\n");
        // set_cpu_emote("answer");
        // chat_history.setCaretPosition(chat_history.getDocument().getLength());
    }

    private boolean chat_open = false;
    private boolean question_asked = false;

    private static final String[] OPENING_LINES = {
        "Ugh, what is it now? Hurry up, we have a game to play.\n",
        "A question? It's checkers—what could be so hard to understand?\n",
        "What's your problem?\n"
    };

    private static final String[] ANSWER_PREFIXES = {
        "Pay attention so I don't have to repeat myself: ", "I'll say it nice and slow: ", "Listen up! ",
        "You're hopeless... ", "I can't believe I have to explain this... ", "Seriously? ",
    };

    private static final String[] ANSWER_SUFFIXES = {
        " There, was that simple enough for you?", " For your sake, I hope you got all that.", 
        " If you still don't get it, then you're better off finding something else to do with your time.",
        " Now, can we get back to the game?",
    };

    private void open_cpu_chat() {
        if (chat_open) {
            return;
        }
        chat_open = true;
        question_asked = false;
        
        int rng = ThreadLocalRandom.current().nextInt(0, 3); // 

        JTextArea chat_history = new JTextArea(
            String.format("[CPU]:\n%s", OPENING_LINES[rng]),
            9,
            36
        );

        set_cpu_emote("sigh");

        chat_history.setEditable(false);
        chat_history.setLineWrap(true);
        chat_history.setWrapStyleWord(true);

        JButton move_question = new JButton("How do I move?\n\n");
        move_question.addActionListener(event -> {
            if (!question_asked) {
                question_asked = true;
                add_chat_exchange(
                    chat_history,
                    "How do I move?",
                    String.format(
                        "%sMove diagonally forward to an nearby empty square. If you reach the far edge, your piece becomes a king and can move in either direction.%s",
                        ANSWER_PREFIXES[ThreadLocalRandom.current().nextInt(ANSWER_PREFIXES.length)],
                        ANSWER_SUFFIXES[ThreadLocalRandom.current().nextInt(ANSWER_SUFFIXES.length)]
                    )
                );
            }
        });

        JButton capture_question = new JButton("How do captures work?\n\n");
        capture_question.addActionListener(event -> {
            if (!question_asked) {
                question_asked = true;
                add_chat_exchange(
                    chat_history,
                    "How do captures work?",
                    String.format(
                        "%sJump over an opponent's piece to capture it. If you can jump again, you must continue capturing until no more jumps are available.%s",
                        ANSWER_PREFIXES[ThreadLocalRandom.current().nextInt(ANSWER_PREFIXES.length)],
                        ANSWER_SUFFIXES[ThreadLocalRandom.current().nextInt(ANSWER_SUFFIXES.length)]
                    )
                );
            }
        });

        JPanel question_panel = new JPanel(new GridLayout(1, 2, 8, 0));
        question_panel.add(move_question);
        question_panel.add(capture_question);

        JPanel chat_panel = new JPanel(new BorderLayout(8, 8));
        chat_panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        chat_panel.add(new JScrollPane(chat_history), BorderLayout.CENTER);
        chat_panel.add(question_panel, BorderLayout.SOUTH);

        JDialog chat_window = new JDialog(
            SwingUtilities.getWindowAncestor(this), // Parent window, which would be the main game window
            "Chat with CPU"
        );
        
        chat_window.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        chat_window.setContentPane(chat_panel);
        chat_window.pack();
        chat_window.setLocationRelativeTo(this);
        chat_window.setVisible(true);
        chat_window.addWindowListener(new java.awt.event.WindowAdapter() { // Fire when the chat window is closed to allow it to be opened again
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                chat_open = false;
            }
        });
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
        if (game_over || turn != HUMAN_SIDE) {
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

        // Record each legal move using board coordinates from 1 to 8
        String moving_side = moving_piece.is_red() ? "Red" : "CPU";
        // Mark captures in the history entry
        String move_type = is_capture ? " (capture)" : "";

        // Store the side, starting square, destination, and whether it captured
        game_history.add(String.format(
            "%s: (%d, %d) -> (%d, %d)%s",
            moving_side,
            selected_row + 1,
            selected_col + 1,
            to_row + 1,
            to_col + 1,
            move_type
        ));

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

        // Update the CPU's emote based on the piece counts

        // If the CPU has at least 2 more pieces than the player, it becomes smug
        // If the player has at least 2 more pieces than the CPU, it becomes angry
        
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

        final HashMap<String, Integer> counts = new HashMap<>(); // Initialize a dictionary to store the counts 
        // of red and black pieces
        counts.put("red", red_count); // Store the count of remaining red pieces in the dictionary 
        // with the key "red"

        counts.put("black", black_count); // Vice versa
        return counts;
    }
    
    private boolean is_place_occupied(int row, int col) {
        return pieces[row][col] != null;
    }

    // Chooses and performs one random legal move for the CPU
    private void make_cpu_move() {
        // Do nothing if the game ended or it is not the CPU's turn
        if (game_over || turn != CPU_SIDE) {
            return;
        }

        // Get all legal moves the CPU can make
        List<Move> moves = get_legal_moves(CPU_SIDE);

        // If the CPU has no moves, Red wins
        if (moves.isEmpty()) {
            show_game_over(
                false,
                "Red wins! The CPU has no legal moves"
            );
            return;
        }

        // Keep only jump moves when the CPU can capture
        List<Move> capture_moves = new ArrayList<>();

        for (Move possible_move : moves) {
            int row_distance =
                    possible_move.to_row() - possible_move.from_row();

            if (Math.abs(row_distance) == 2) {
                capture_moves.add(possible_move);
            }
        }

        // Use a capture if one is available and the CPU difficulty is set to aggressive
        if (!capture_moves.isEmpty() && cpu_difficulty == 1) {
            moves = capture_moves;
        }

        // Pick one move at random from the available moves
        int random_index = ThreadLocalRandom.current().nextInt(moves.size());
        Move move = moves.get(random_index);

        // Select the CPU's piece and show its highlight
        selected_row = move.from_row();
        selected_col = move.from_col();
        repaint();

        // Wait, move, then check whether the CPU must continue jumping
        Timer cpu_move_timer = new Timer(cpu_speed, event -> {
            move_selected_piece(move.to_row(), move.to_col());

            if (!game_over && turn == CPU_SIDE && must_continue_jump) {
                make_cpu_move();
            }
        });

        cpu_move_timer.setRepeats(false);
        cpu_move_timer.start();
    }

    // Shows a win dialog with Play Again and Quit choices
    private void show_game_over(boolean cpu_win, String message) {
        game_over = true;
        // Save the completed game's moves and result before showing the dialog
        save_game_history(message);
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

    // Saves this completed game's moves and result to a text file
    private void save_game_history(String result) {
        // Build one record containing the end time, moves, and result
        StringBuilder saved_game = new StringBuilder();
        saved_game.append("Game ended: ")
                .append(LocalDateTime.now())
                .append("\n");

        if (game_history.isEmpty()) {
            // Handle a game that ended before either side moved
            saved_game.append("No moves recorded\n");
        } else {
            for (String move : game_history) {
                saved_game.append(move).append("\n");
            }
        }

        saved_game.append("Result: ")
                .append(result)
                .append("\n\n");

        // Create the file if needed and add this game after older records
        try {
            Files.writeString(
                history_file,
                saved_game.toString(),
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
            );
        } catch (IOException error) {
            // Tell the player if the history could not be saved
            JOptionPane.showMessageDialog(
                this,
                "Could not save game history: " + error.getMessage(),
                "History Save Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // Displays saved games and the current game's moves
    private void show_game_history() {
        StringBuilder history_text = new StringBuilder();

        // Read completed games from the history file when it exists
        try {
            if (Files.exists(history_file)) {
                history_text.append(Files.readString(history_file));
            }
        } catch (IOException error) {
            // Show a message if the saved history could not be read
            JOptionPane.showMessageDialog(
                this,
                "Could not read game history: " + error.getMessage(),
                "History Error",
                JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        // Include moves from the game that is still in progress
        if (!game_over && !game_history.isEmpty()) {
            if (history_text.length() > 0) {
                history_text.append("\n");
            }
            history_text.append("Current game so far:\n");
            for (String move : game_history) {
                history_text.append(move).append("\n");
            }
        }

        // Show a friendly message when there are no saved or current moves
        if (history_text.length() == 0) {
            history_text.append("No game history yet");
        }

        // Display the history in a scrollable area that the player cannot edit
        JTextArea history_area = new JTextArea(history_text.toString(), 20, 45);
        history_area.setEditable(false);
        history_area.setLineWrap(true);
        history_area.setWrapStyleWord(true);

        JOptionPane.showMessageDialog(
            this,
            new JScrollPane(history_area),
            "Game History",
            JOptionPane.INFORMATION_MESSAGE
        );
        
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
        // Start the replay with a new move list
        game_history.clear();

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
        turn = HUMAN_SIDE;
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
        turn = turn == HUMAN_SIDE ? CPU_SIDE : HUMAN_SIDE;

        // Check whether the next player has any legal moves
        List<Move> next_moves = get_legal_moves(turn);
        if (next_moves.isEmpty()) {
            if (turn == HUMAN_SIDE) {
                show_game_over(true, "CPU wins! Red has no legal moves");
            } else {
                show_game_over(false, "Red wins! The CPU has no legal moves");
            }
            return;
        }

        // Queue the CPU's move after the current click finishes processing
        if (!game_over && turn == CPU_SIDE) {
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

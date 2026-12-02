package com.exe.heart; // Places this class in the com.exe.heart package.

import java.awt.BorderLayout; // Provides the application window.

import javax.swing.JFrame; // Serves as a medium for altering the app window dimensions
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import com.exe.gmb.Gameboard;
public class Main { // Entry point for the main application module.

    public static void main(String[] args) { // Java starts the program here.
        SwingUtilities.invokeLater(() -> { // Schedule window creation on Swing's UI thread.
            JFrame window = new JFrame("CHECKEREPUBLIC"); // Create a window with this title.
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Exit when the window closes.

            // draw_whitespace(window);

            // Create the gameboard and place it in the center area.

            JPanel content = new JPanel(new BorderLayout());
            Gameboard gameboard = new Gameboard();

            content.add(gameboard, BorderLayout.CENTER);
            content.add(gameboard.create_whitespace(), BorderLayout.EAST);

            window.setContentPane(content);
            window.pack();

            // window.add(new Gameboard(), BorderLayout.CENTER);

            //window.pack(); // Size the window to fit the board's preferred size.
            window.setLocationRelativeTo(null); // Center the window on the screen.
            window.setVisible(true); // Show the finished window.
        });
    }

    private static void draw_whitespace(JFrame window) {
        // Use BorderLayout to position the side panel and board.
        window.setLayout(new BorderLayout());

        

        // Place the sidebar on the left edge of the window.
        // window.add(right_panel, BorderLayout.EAST);

        
            
    }
}


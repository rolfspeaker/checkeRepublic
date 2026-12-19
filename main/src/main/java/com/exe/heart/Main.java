package com.exe.heart;
import java.awt.BorderLayout; // Provides the application window

import javax.swing.JFrame; // Serves as a medium for altering the app window dimensions
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import com.exe.gmb.Gameboard;
public class Main {

    public static void main(String[] args) { // Java starts the program here
        SwingUtilities.invokeLater(() -> { // Schedule window creation on Swing's UI thread
            JFrame window = new JFrame("CHECKEREPUBLIC"); // Create a window with this title
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Exit when the window closes

            // Create the gameboard and place it in the center area

            JPanel content = new JPanel(new BorderLayout());
            Gameboard gameboard = new Gameboard();

            content.add(gameboard, BorderLayout.CENTER);
            content.add(gameboard.create_whitespace(), BorderLayout.EAST);

            window.setContentPane(content); // Makes content the app window's main area
            window.pack(); // Sizes the window so components fit onscreen and aren't clipped

            window.setLocationRelativeTo(null); // Center the window on the screen
            window.setVisible(true); // Show the finished window
        });
    }

}


package com.exe.heart; // Places this class in the com.exe.heart package.

import javax.swing.JFrame; // Provides the application window.
import javax.swing.SwingUtilities; // Runs Swing UI code safely on its event thread.

import com.exe.gmb.Gameboard; // Imports the board panel from the gameboard module.

public class Main { // Entry point for the main application module.

    public static void main(String[] args) { // Java starts the program here.
        SwingUtilities.invokeLater(() -> { // Schedule window creation on Swing's UI thread.
            JFrame window = new JFrame("CheckeRepublic"); // Create a window with this title.
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Exit when the window closes.
            window.add(new Gameboard()); // Put the checkers board inside the window.
            window.pack(); // Size the window to fit the board's preferred size.
            window.setLocationRelativeTo(null); // Center the window on the screen.
            window.setVisible(true); // Show the finished window.
        });
    }
}
/*
Authors: Vishwa Theivendirarajah, Miron Attard
Date modified: 2026/12/26
Description: GameFrame creates the game window and runs the constructor in GamePanel class.
    Child of JFrame to create the frame.
*/ 

package gamelogic;

import java.awt.*;
import javax.swing.*;

public class GameFrame extends JFrame {

    GamePanel panel;

    public GameFrame() {
        // Configure core window settings
        this.setTitle("Perry's Journey");
        this.setResizable(false);
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Initialize and display the main menu panel first
        MenuPanel menuPanel = new MenuPanel(this);
        this.add(menuPanel);

        this.pack();
        this.setVisible(true);
        this.setLocationRelativeTo(null);
    }

    public void switchToGame() {
        getContentPane().removeAll();

        GamePanel gamePanel = new GamePanel();
        gamePanel.setOpaque(true);
        gamePanel.setBackground(Color.black); // Black background for game
        this.add(gamePanel);

        this.revalidate();
        this.repaint();
        gamePanel.requestFocusInWindow();
    }
    
}
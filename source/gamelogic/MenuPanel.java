/*
Author: Vishwa Theivendirarajah
Date modified: 2026/12/26
Description: MenuPanel creates the main menu UI with buttons for starting and exiting the game.
    Child of JPanel to implement Swing UI.
*/ 

package gamelogic;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

public class MenuPanel extends JPanel implements ActionListener {

	public JButton continueButton, newButton, exitButton;
	public GameFrame frame;

	public MenuPanel(GameFrame frame) {
		this.frame = frame;

		setPreferredSize(new Dimension(GamePanel.GAME_WIDTH, GamePanel.GAME_HEIGHT));
		setBackground(Color.WHITE);
		setLayout(null);

		// Initialize Continue button
		continueButton = new JButton("Continue");
		continueButton.setBounds((GamePanel.GAME_WIDTH / 2) - 100, (GamePanel.GAME_HEIGHT / 2) - 25, 200, 50);
		continueButton.setFont(new Font("Arial", Font.BOLD, 22));
		continueButton.addActionListener(this);

		// Initialize New button
		newButton = new JButton("New Game");
		newButton.setBounds((GamePanel.GAME_WIDTH / 2) - 100, (GamePanel.GAME_HEIGHT / 2) + 40, 200, 50);
		newButton.setFont(new Font("Arial", Font.BOLD, 22));
		newButton.addActionListener(this);

		// Initialize Exit button
		exitButton = new JButton("Exit");
		exitButton.setBounds((GamePanel.GAME_WIDTH / 2) - 100, (GamePanel.GAME_HEIGHT / 2) + 105, 200, 50);
		exitButton.setFont(new Font("Arial", Font.BOLD, 22));
		exitButton.addActionListener(this);

		add(continueButton);
		add(newButton);
		add(exitButton);
	}

	// Paint the title header text on the menu screen
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);

		g.setColor(Color.BLACK);
		g.setFont(new Font("Arial", Font.BOLD, 60));
		String title = "Perry's Journey";
		FontMetrics metrics = g.getFontMetrics();
		g.drawString(title, (GamePanel.GAME_WIDTH - metrics.stringWidth(title)) / 2, 200);
	}

	// Handle button click actions
	public void actionPerformed(ActionEvent e) {
		if (e.getSource() == continueButton) {
			// Switch to power selection menu while carrying audio state
			frame.switchToGame();
		} else if (e.getSource() == newButton) {
			// Open settings configuration dialog
			frame.switchToGame();
		} else if (e.getSource() == exitButton) {
			// Terminate application
			System.exit(0);
		}
	}
}
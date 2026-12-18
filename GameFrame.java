/* GameFrame class establishes the frame (window) for the game
It is a child of JFrame because JFrame manages frames
Runs the constructor in GamePanel class

*/ 

import javax.swing.*;

public class GameFrame extends JFrame{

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
		this.add(gamePanel);

		this.revalidate();
		this.repaint();
		gamePanel.requestFocusInWindow();
	}
  
}
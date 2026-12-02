package Engine;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/*
 * The JFrame that holds the GamePanel
 * Just does some setup and exposes the gamePanel's screenManager to allow an external class to setup their own content and attach it to this engine.
 */
public class GameWindow {
	private static final String ICON_FILE = "GameIcon.png";

	private JFrame gameWindow;
	private GamePanel gamePanel;

	public GameWindow() {
		gameWindow = new JFrame(Config.GAME_TITLE);
		setWindowIcon();
		gamePanel = new GamePanel();
		gamePanel.setFocusable(true);
		//gamePanel.requestFocusInWindow();
		gameWindow.setContentPane(gamePanel);
		gameWindow.setResizable(false);
		gameWindow.setSize(Config.GAME_WINDOW_WIDTH, Config.GAME_WINDOW_HEIGHT);
		gameWindow.setLocationRelativeTo(null);
		gameWindow.setVisible(true);
		gamePanel.requestFocusInWindow();
		gameWindow.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // it'd be nice if this actually worked more than 1/3rd of the time
		gamePanel.setupGame();
	}

	// the icon in the title bar and taskbar (Windows/Linux), and the dock (macOS)
	private void setWindowIcon() {
		BufferedImage icon;
		try {
			icon = ImageLoader.loadWithAlpha(ICON_FILE);
		} catch (RuntimeException e) {
			return; // the game still runs with the default icon
		}

		// a few sizes, so the OS can pick a sharp one for each place it shows the icon
		List<Image> icons = new ArrayList<>();
		for (int size : new int[] {16, 32, 64, 128}) {
			icons.add(icon.getScaledInstance(size, size, Image.SCALE_SMOOTH));
		}
		icons.add(icon);
		gameWindow.setIconImages(icons);

		// macOS ignores the window icon and uses the dock icon instead. java.awt.Taskbar only exists in Java 9+,
		// so it's reached through reflection to keep the game running on Java 8
		try {
			Class<?> taskbarClass = Class.forName("java.awt.Taskbar");
			boolean supported = (Boolean) taskbarClass.getMethod("isTaskbarSupported").invoke(null);
			if (supported) {
				Object taskbar = taskbarClass.getMethod("getTaskbar").invoke(null);
				taskbarClass.getMethod("setIconImage", Image.class).invoke(taskbar, icon);
			}
		} catch (Exception e) {
			// Java 8, or a platform without a dock/taskbar icon: the window icon is enough
		}
	}

	// triggers the game loop to start as defined in the GamePanel class
	public void startGame() {
		gamePanel.startGame();
	}

	public ScreenManager getScreenManager() {
		return gamePanel.getScreenManager();
	}
}

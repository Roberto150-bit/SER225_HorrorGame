package Engine;

import GameObject.Rectangle;
import Utils.Colors;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

/*
 * This is where the game loop process and render back buffer is setup
 */
public class GamePanel extends JPanel {
	// loads Screens on to the JPanel
	// each screen has its own update and draw methods defined to handle a "section" of the game.
	private ScreenManager screenManager;


	// used to draw graphics to the panel
	private GraphicsHandler graphicsHandler;

	// (pausing is the ESC pause menu in PlayLevelScreen)
	private Cursor hiddenCursor;
	private Thread gameLoopProcess;

	private int currentFPS;
	private boolean doPaint;

	// The JPanel and various important class instances are setup here
	public GamePanel() {
		super();
		this.setDoubleBuffered(true);

		// attaches Keyboard class's keyListener to this JPanel
		this.addKeyListener(Keyboard.getKeyListener());
		this.setFocusTraversalKeysEnabled(false); // lets Tab reach the KeyListener instead of being used for focus traversal

		/*---------MOUSE UPDATE----------- */
		// adding Mouse class's mouseListener to this JPanel
		Mouse mouse = new Mouse(this);
		this.addMouseListener(mouse);
		this.addMouseMotionListener(mouse);

		// making cursor invisible during gameplay
		BufferedImage cursorImage = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		hiddenCursor = Toolkit.getDefaultToolkit().createCustomCursor(cursorImage, new Point(0,0), "hiddenCursor");
		hideMouseCursor();

		graphicsHandler = new GraphicsHandler();

		screenManager = new ScreenManager();

		currentFPS = Config.TARGET_FPS;

		// this game loop code will run in a separate thread from the rest of the program
		// will continually update the game's logic and repaint the game's graphics
		GameLoop gameLoop = new GameLoop(this);
		gameLoopProcess = new Thread(gameLoop.getGameLoopProcess());

	}

	// this is called later after instantiation, and will initialize screenManager
	public void setupGame() {
		setBackground(Colors.BLACK);
		screenManager.initialize(new Rectangle(getX(), getY(), getWidth(), getHeight()));
	}

	// this starts the timer (the game loop is started here)
	public void startGame() {
		gameLoopProcess.start();
	}

	public ScreenManager getScreenManager() {
		return screenManager;
	}

	public void setCurrentFPS(int currentFPS) {
		this.currentFPS = currentFPS;
	}

	public void setDoPaint(boolean doPaint) {
		this.doPaint = doPaint;
	}

	public void update() {
		screenManager.update();
	}

	public void draw() {		// Renderer	
		// draw current game state
		screenManager.draw(graphicsHandler);
	}

	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		if (doPaint) {
			// every repaint call will schedule this method to be called
			// when called, it will setup the graphics handler and then call this class's draw method
			graphicsHandler.setGraphics((Graphics2D) g);
			draw();
		}
	}

	public void showMouseCursor() {
		setCursor(Cursor.getDefaultCursor());
	}

	public void hideMouseCursor() {
		setCursor(hiddenCursor);
	}
}

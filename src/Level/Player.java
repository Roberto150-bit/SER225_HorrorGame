package Level;

import Engine.GraphicsHandler;
import Engine.Key;
import Engine.KeyBindings;
import Engine.KeyLocker;
import Engine.Keyboard;
import Engine.SoundPlayer;
import GameObject.GameObject;
import GameObject.Rectangle;
import GameObject.SpriteSheet;
import Utils.Direction;
import Utils.Point;

public abstract class Player extends GameObject {
    // values that affect player movement
    // these should be set in a subclass
    protected float walkSpeed = 1;
    protected int interactionRange = 20;
    protected Direction currentWalkingXDirection;
    protected Direction currentWalkingYDirection;
    protected Direction lastWalkingXDirection;
    protected Direction lastWalkingYDirection;

    // values used to handle player movement
    protected float moveAmountX, moveAmountY;
    protected float lastAmountMovedX, lastAmountMovedY;

    // values used to keep track of player's current state
    protected PlayerState playerState;
    protected PlayerState previousPlayerState;
    protected Direction facingDirection;
    protected Direction lastMovementDirection;

    // which way the player is drawn facing -- unlike facingDirection this can also be UP or DOWN
    // only used for animations, so characters without UP/DOWN animations (like Cat) behave the same as before
    protected Direction animationDirection;

    // Keybinds for the player
    protected KeyLocker keyLocker = new KeyLocker();

    protected Key MOVE_UP_KEY = Key.W;
    protected Key MOVE_LEFT_KEY = Key.A;
    protected Key MOVE_DOWN_KEY = Key.S;
    protected Key MOVE_RIGHT_KEY = Key.D;
    
    protected Key INTERACT_KEY = Key.E;
    protected Key DROP_KEY = Key.Q;
    protected Key PICKUP_KEY = Key.E;
    public Key OPEN_BOOK_KEY = Key.C; 

    protected boolean isLocked = false;
    
    private boolean hasCollectible = false;

    // Health System
    public static final int MAX_HEALTH = 7;
    protected static int maxHealth = MAX_HEALTH;
    protected static int health = maxHealth;
    protected static final int HURT_FRAMES = 30; // length of the damage animation
    protected static final int INVINCIBLE_FRAMES = 60; // frames before the player can be hit again (1 second)
    protected int hurtTimer = 0;
    protected int invincibleTimer = 0;
    // played when the player loses a heart (a stand-in impact until the game gets its own hurt sound)
    public static final String HURT_SOUND = "knife_free/WEAPKnif_Knife hit, Impact, 03.wav";

    public Player(SpriteSheet spriteSheet, float x, float y, String startingAnimationName) {
        super(spriteSheet, x, y, startingAnimationName);
        facingDirection = Direction.RIGHT;
        animationDirection = Direction.RIGHT;
        playerState = PlayerState.STANDING;
        previousPlayerState = playerState;
        this.affectedByTriggers = true;
    }

    public void update() {
        // Refresh movement controls from Settings.
        MOVE_UP_KEY = KeyBindings.get(0);
        MOVE_LEFT_KEY = KeyBindings.get(1);
        MOVE_DOWN_KEY = KeyBindings.get(2);
        MOVE_RIGHT_KEY = KeyBindings.get(3);

        if (hurtTimer > 0) {
            hurtTimer--;
        }
        if (invincibleTimer > 0) {
            invincibleTimer--;
        }

        if (!isLocked) {
            moveAmountX = 0;
            moveAmountY = 0;

            // if player is currently playing through level (has not won or lost)
            // update player's state and current actions, which includes things like determining how much it should move each frame and if its walking or jumping
            do {
                previousPlayerState = playerState;
                handlePlayerState();
            } while (previousPlayerState != playerState);

            // move player with respect to map collisions based on how much player needs to move this frame
            lastAmountMovedY = super.moveYHandleCollision(moveAmountY);
            lastAmountMovedX = super.moveXHandleCollision(moveAmountX);
        }

        handlePlayerAnimation();

        updateLockedKeys();

        // update player's animation
        super.update();
    }

    // based on player's current state, call appropriate player state handling method
    protected void handlePlayerState() {
        switch (playerState) {
            case STANDING:
                playerStanding();
                break;
            case WALKING:
                playerWalking();
                break;
        }
    }

    // player STANDING state logic
    protected void playerStanding() {
        if (!keyLocker.isKeyLocked(INTERACT_KEY) && Keyboard.isKeyDown(INTERACT_KEY)) {
            keyLocker.lockKey(INTERACT_KEY);
            map.entityInteract(this);
        }

        // if a walk key is pressed, player enters WALKING state
        if (isMovementKeyDown(MOVE_LEFT_KEY, Key.LEFT)
            || isMovementKeyDown(MOVE_RIGHT_KEY, Key.RIGHT)
            || isMovementKeyDown(MOVE_UP_KEY, Key.UP)
            || isMovementKeyDown(MOVE_DOWN_KEY, Key.DOWN)) {
            playerState = PlayerState.WALKING;
        }
    }

    // player WALKING state logic
    protected void playerWalking() {
        if (!keyLocker.isKeyLocked(INTERACT_KEY) && Keyboard.isKeyDown(INTERACT_KEY)) {
            keyLocker.lockKey(INTERACT_KEY);
            map.entityInteract(this);
        }

        // if walk left key is pressed, move player to the left
        if (isMovementKeyDown(MOVE_LEFT_KEY, Key.LEFT)) {
            moveAmountX -= walkSpeed;
            facingDirection = Direction.LEFT;
            currentWalkingXDirection = Direction.LEFT;
            lastWalkingXDirection = Direction.LEFT;
        }

        // if walk right key is pressed, move player to the right
        else if (isMovementKeyDown(MOVE_RIGHT_KEY, Key.RIGHT)) {
            moveAmountX += walkSpeed;
            facingDirection = Direction.RIGHT;
            currentWalkingXDirection = Direction.RIGHT;
            lastWalkingXDirection = Direction.RIGHT;
        }
        else {
            currentWalkingXDirection = Direction.NONE;
        }

        if (isMovementKeyDown(MOVE_UP_KEY, Key.UP)) {
            moveAmountY -= walkSpeed;
            currentWalkingYDirection = Direction.UP;
            lastWalkingYDirection = Direction.UP;
        }
        else if (isMovementKeyDown(MOVE_DOWN_KEY, Key.DOWN)) {
            moveAmountY += walkSpeed;
            currentWalkingYDirection = Direction.DOWN;
            lastWalkingYDirection = Direction.DOWN;
        }
        else {
            currentWalkingYDirection = Direction.NONE;
        }

        if ((currentWalkingXDirection == Direction.RIGHT || currentWalkingXDirection == Direction.LEFT) && currentWalkingYDirection == Direction.NONE) {
            lastWalkingYDirection = Direction.NONE;
        }

        // walking straight up or down shows the UP/DOWN animations, anything with a left/right component shows LEFT/RIGHT
        if (currentWalkingXDirection != Direction.NONE) {
            animationDirection = currentWalkingXDirection;
        }
        else if (currentWalkingYDirection != Direction.NONE) {
            animationDirection = currentWalkingYDirection;
        }

        if ((currentWalkingYDirection == Direction.UP || currentWalkingYDirection == Direction.DOWN) && currentWalkingXDirection == Direction.NONE) {
            lastWalkingXDirection = Direction.NONE;
        }

        if (isMovementKeyUp(MOVE_LEFT_KEY, Key.LEFT)
            && isMovementKeyUp(MOVE_RIGHT_KEY, Key.RIGHT)
            && isMovementKeyUp(MOVE_UP_KEY, Key.UP)
            && isMovementKeyUp(MOVE_DOWN_KEY, Key.DOWN)) {
            playerState = PlayerState.STANDING;
        }
    }

    private boolean isMovementKeyDown(Key configurableKey, Key arrowKey) {
        return Keyboard.isKeyDown(configurableKey) || Keyboard.isKeyDown(arrowKey);
    }

    private boolean isMovementKeyUp(Key configurableKey, Key arrowKey) {
        return Keyboard.isKeyUp(configurableKey) && Keyboard.isKeyUp(arrowKey);
    }

    protected void updateLockedKeys() {
        if (Keyboard.isKeyUp(INTERACT_KEY) && !isLocked) {
            keyLocker.unlockKey(INTERACT_KEY);
        }
    }

    // anything extra the player should do based on interactions can be handled here
    protected void handlePlayerAnimation() {
        // damage animation, if the character has one
        if (hurtTimer > 0 && animations.containsKey("HURT_RIGHT")) {
            this.currentAnimationName = facingDirection == Direction.RIGHT ? "HURT_RIGHT" : "HURT_LEFT";
        }
        else if (playerState == PlayerState.STANDING) {
            // sets animation to a STAND animation based on which way player is facing
            // this.currentAnimationName = facingDirection == Direction.RIGHT ? "STAND_RIGHT" : "STAND_LEFT";
            this.currentAnimationName = getDirectionalAnimationName("STAND");
        }
        else if (playerState == PlayerState.WALKING) {
            // sets animation to a WALK animation based on which way player is facing
            // this.currentAnimationName = facingDirection == Direction.RIGHT ? "WALK_RIGHT" : "WALK_LEFT";
            this.currentAnimationName = getDirectionalAnimationName("WALK");
        }
    }

    // returns e.g. "STAND_UP" when the player is drawn facing up and this character has that animation
    // otherwise falls back to the original LEFT/RIGHT behavior based on facingDirection
    protected String getDirectionalAnimationName(String action) {
        if (animationDirection == Direction.UP && animations.containsKey(action + "_UP")) {
            return action + "_UP";
        }
        if (animationDirection == Direction.DOWN && animations.containsKey(action + "_DOWN")) {
            return action + "_DOWN";
        }
        return facingDirection == Direction.RIGHT ? action + "_RIGHT" : action + "_LEFT";
    }

    @Override
    public void onEndCollisionCheckX(boolean hasCollided, Direction direction, GameObject entityCollidedWith) { }

    @Override
    public void onEndCollisionCheckY(boolean hasCollided, Direction direction, GameObject entityCollidedWith) { }

    public PlayerState getPlayerState() {
        return playerState;
    }

    public void setPlayerState(PlayerState playerState) {
        this.playerState = playerState;
    }

    public Direction getFacingDirection() {
        return facingDirection;
    }

    public void setFacingDirection(Direction facingDirection) {
        this.facingDirection = facingDirection;
        this.animationDirection = facingDirection;
    }

    public Rectangle getInteractionRange() {
        return new Rectangle(   
                getBounds().getX1() - interactionRange,
                getBounds().getY1() - interactionRange,
                getBounds().getWidth() + (interactionRange * 2),
                getBounds().getHeight() + (interactionRange * 2));
    }

    public Key getInteractKey() { return INTERACT_KEY; }
    public Direction getCurrentWalkingXDirection() { return currentWalkingXDirection; }
    public Direction getCurrentWalkingYDirection() { return currentWalkingYDirection; }
    public Direction getLastWalkingXDirection() { return lastWalkingXDirection; }
    public Direction getLastWalkingYDirection() { return lastWalkingYDirection; }

    
    public void lock() {
        isLocked = true;
        playerState = PlayerState.STANDING;
        // this.currentAnimationName = facingDirection == Direction.RIGHT ? "STAND_RIGHT" : "STAND_LEFT";
        this.currentAnimationName = getDirectionalAnimationName("STAND");
    }

    public void unlock() {
        isLocked = false;
        playerState = PlayerState.STANDING;
        // this.currentAnimationName = facingDirection == Direction.RIGHT ? "STAND_RIGHT" : "STAND_LEFT";
        this.currentAnimationName = getDirectionalAnimationName("STAND");
    }

    // used by other files or scripts to force player to stand
    public void stand(Direction direction) {
        playerState = PlayerState.STANDING;
        facingDirection = direction;
        animationDirection = direction;
        if (direction == Direction.RIGHT) {
            this.currentAnimationName = "STAND_RIGHT";
        }
        else if (direction == Direction.LEFT) {
            this.currentAnimationName = "STAND_LEFT";
        }
    }

    // used by other files or scripts to force player to walk
    public void walk(Direction direction, float speed) {
        playerState = PlayerState.WALKING;
        facingDirection = direction;
        animationDirection = direction;
        if (direction == Direction.RIGHT) {
            this.currentAnimationName = "WALK_RIGHT";
        }
        else if (direction == Direction.LEFT) {
            this.currentAnimationName = "WALK_LEFT";
        }
        if (direction == Direction.UP) {
            moveY(-speed);
        }
        else if (direction == Direction.DOWN) {
            moveY(speed);
        }
        else if (direction == Direction.LEFT) {
            moveX(-speed);
        }
        else if (direction == Direction.RIGHT) {
            moveX(speed);
        }
    }

    public void collectItem() {
        hasCollectible = true;
        System.out.println("Item collected");
    }

    public boolean hasCollectible() {
        return hasCollectible;
    }

    // called when a ghost's attack lands
    // returns false if the player can't be hit right now
    public boolean takeDamage() {
        if (invincibleTimer > 0 || health <= 0) {
            return false;
        }
        SoundPlayer.play("horrorHit.wav");
        health--;
        hurtTimer = HURT_FRAMES;
        invincibleTimer = INVINCIBLE_FRAMES;
        playerState = PlayerState.WALKING;
        SoundPlayer.play(HURT_SOUND);
        return true;
    }

    // takes every heart at once (the CosmicCreeper catching the player), ignores invincibility
    public void kill() {
        if (health <= 0) {
            return;
        }
        SoundPlayer.play("horrorHit.wav");
        health = 0;
        hurtTimer = HURT_FRAMES;
        playerState = PlayerState.WALKING;
    }

    public boolean isInvincible() {
        return invincibleTimer > 0;
    }

    // a moment of safety right after restarting from a checkpoint, shown by the same blinking as after a hit
    public void grantInvincibility(int frames) {
        invincibleTimer = Math.max(invincibleTimer, frames);
        hurtTimer = 0;
    }

    // direction the player is aiming, used by the knife and thrown relics
    public Point getAimDirection() {
        float aimX = 0;
        float aimY = 0;
        if (playerState == PlayerState.WALKING) {
            if (currentWalkingXDirection == Direction.LEFT) aimX = -1;
            if (currentWalkingXDirection == Direction.RIGHT) aimX = 1;
            if (currentWalkingYDirection == Direction.UP) aimY = -1;
            if (currentWalkingYDirection == Direction.DOWN) aimY = 1;
        }
        if (aimX == 0 && aimY == 0) {
            if (animationDirection == Direction.UP) aimY = -1;
            else if (animationDirection == Direction.DOWN) aimY = 1;
            else if (facingDirection == Direction.LEFT) aimX = -1;
            else aimX = 1;
        }
        // normalize so diagonals aren't faster
        float length = (float) Math.sqrt(aimX * aimX + aimY * aimY);
        return new Point(aimX / length, aimY / length);
    }

    // center of the player's hitbox
    public Point getCenter() {
        return new Point(getBounds().getX() + getBounds().getWidth() / 2f, getBounds().getY() + getBounds().getHeight() / 2f);
    }

    public static int getHealth() { return health; }
    public static void setHealth(int newHealth) {
        health = newHealth;
    }

    // gives back up to this many hearts, never going over the maximum; returns how many were actually restored
    public static int heal(int hearts) {
        int before = health;
        health = Math.min(maxHealth, health + Math.max(0, hearts));
        return health - before;
    }
    public int getMaxHealth() { return maxHealth; }
    public boolean isHurt() { return hurtTimer > 0; }
    public boolean isDead() { return health <= 0; }
    public boolean isLocked() { return isLocked; }

    // 1 when just hit, down to 0 when the damage animation ends
    public float getHurtProgress() {
        return hurtTimer / (float) HURT_FRAMES;
    }

    @Override
    public void draw(GraphicsHandler graphicsHandler) {
        // blink while invincible
        if (hurtTimer == 0 && invincibleTimer > 0 && (invincibleTimer / 6) % 2 == 0) {
            return;
        }
        super.draw(graphicsHandler);
    }

    // Uncomment this to have game draw player's bounds to make it easier to visualize
    /*
    public void draw(GraphicsHandler graphicsHandler) {
        super.draw(graphicsHandler);
        drawBounds(graphicsHandler, new Color(255, 0, 0, 100));
    }
    */
}

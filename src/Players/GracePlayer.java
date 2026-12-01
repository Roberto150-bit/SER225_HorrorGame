package Players;

// This is the class for Grace, the player character of the second level (the house).
// Dean becomes her when he goes through the golden door that appears where the Necromancer fell (see GoldenDoorScript).
// Grace.png is generated from Players/Grace/Character_5_Sheet.png in exactly the same layout as Dean.png
// (32x32 frames, 1px gaps, magenta background), so she uses Dean's animations, speed and hitbox:
// sprite sheet rows: 0 AttackPrick, 1 AttackMagic, 2 AttackShoot, 3 AttackSlash, 4 Death, 5 Hit, 6 Jump, 7 Run, 8 Idle,
// 9 Walk Down, 10 Stand Up (back view), 11 Walk Up
// rows 9-11 were made from her idle frames like Dean's: the walks lift one leg (and that side of her dress's hem) at a time,
// and the back view covers her face with hair, with her long hair falling down her back
public class GracePlayer extends DeanPlayer {

    public GracePlayer(float x, float y) {
        super("Grace.png", x, y);
    }
}

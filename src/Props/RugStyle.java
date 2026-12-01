package Props;

import java.awt.Color;

// The colours of the house rooms' rugs, for Rug.
public enum RugStyle {
    // the den's rug: deep green with a gold border
    GREEN(false, new Color(20, 24, 20), new Color(31, 42, 35), new Color(138, 110, 64),
            new Color(46, 62, 51), new Color(31, 44, 36)),
    // the entrance hall's rug: dark red with a gold border
    RED(false, new Color(30, 10, 12), new Color(62, 18, 22), new Color(150, 111, 60),
            new Color(92, 27, 31), new Color(64, 19, 23)),
    // the study's rug: brownish red with a gold border
    BURGUNDY(false, new Color(28, 12, 10), new Color(56, 24, 21), new Color(140, 104, 58),
            new Color(84, 38, 33), new Color(58, 26, 23)),
    // the entrance hall's carpet runners: red with a gold stripe down each long side, open ends so they can
    // run into a rug, a doorway or another runner
    RUNNER_RED(true, new Color(30, 10, 12), null, new Color(150, 111, 60),
            new Color(88, 26, 30), null);

    // the cream tassels on a rug's short ends
    static final Color FRINGE = new Color(196, 178, 132);

    private final boolean runner;
    final Color outline;
    // the dark strip round the outside of a rug, inside its outline
    final Color edge;
    final Color gold;
    final Color field;
    // the middle of the diamond in the centre of a rug
    final Color diamondCentre;

    RugStyle(boolean runner, Color outline, Color edge, Color gold, Color field, Color diamondCentre) {
        this.runner = runner;
        this.outline = outline;
        this.edge = edge;
        this.gold = gold;
        this.field = field;
        this.diamondCentre = diamondCentre;
    }

    public boolean isRunner() {
        return runner;
    }
}

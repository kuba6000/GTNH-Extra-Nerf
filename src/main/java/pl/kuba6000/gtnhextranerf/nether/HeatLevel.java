package pl.kuba6000.gtnhextranerf.nether;

/** How much nearby lava adds to the heat of the Nether. */
public enum HeatLevel {

    AMBIENT(0, 0),
    WARM(LavaProximity.RANGE, 1),
    HOT(4, 2),
    /** At most one block between the player and the lava. */
    SCORCHING(2, 4),
    /** A powered Quantum suit suppresses both heat and the HUD. */
    SHIELDED(0, 0);

    private static final HeatLevel[] HOTTEST_FIRST = { SCORCHING, HOT, WARM };

    private final int distance;
    private final int extraQuarters;

    HeatLevel(int distance, int extraQuarters) {
        this.distance = distance;
        this.extraQuarters = extraQuarters;
    }

    int lavaHeat(int ambientHeat) {
        return ambientHeat * extraQuarters / 4;
    }

    public static HeatLevel at(int lavaDistanceSquared) {
        for (HeatLevel level : HOTTEST_FIRST) {
            if (lavaDistanceSquared <= level.distance * level.distance) return level;
        }
        return AMBIENT;
    }
}

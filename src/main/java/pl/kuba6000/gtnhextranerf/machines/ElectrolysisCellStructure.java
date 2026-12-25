package pl.kuba6000.gtnhextranerf.machines;

/** Open pot under two anode beams, with port positions relative to a north-facing controller. */
public final class ElectrolysisCellStructure {

    public static final int WIDTH = 9;
    public static final int HEIGHT = 5;
    public static final int DEPTH = 5;
    public static final int OFFSET_X = 4;
    public static final int OFFSET_Y = 3;
    public static final int OFFSET_Z = 0;
    /** Space between the pot walls. The anodes hang into its upper half. */
    public static final BathTank TANK = new BathTank(-3.5, 0.5, 0.5, 7, 2, 3);

    // Layers from top to bottom, rows from front to back
    private static final String[][] SHAPE = { { "         ", "AAAAAAAAA", "         ", "AAAAAAAAA", "         " },
        { "         ", "F N N N F", "         ", "F N N N F", "         " },
        { "CCCCCCCCC", "C-N-N-N-C", "C-------C", "C-N-N-N-C", "CCCCCCCCC" },
        { "CMMM~MMMC", "C-------C", "C-------C", "C-------C", "CCCCCCCCC" },
        { "HHHHHHHHH", "HKKKKKKKH", "HHHHHHHHH", "HKKKKKKKH", "HHHHHHHHH" } };

    private ElectrolysisCellStructure() {}

    public static String[][] shape() {
        String[][] result = new String[SHAPE.length][];
        for (int y = 0; y < SHAPE.length; y++) result[y] = SHAPE[y].clone();
        return result;
    }
}

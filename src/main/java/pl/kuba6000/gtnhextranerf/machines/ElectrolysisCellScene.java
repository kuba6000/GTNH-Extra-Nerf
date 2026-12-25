package pl.kuba6000.gtnhextranerf.machines;

import net.minecraft.util.ResourceLocation;

import com.cleanroommc.modularui.drawable.BufferBuilder;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.utils.GlStateManager;
import com.cleanroommc.modularui.utils.Platform;
import com.github.bsideup.jabel.Desugar;

import pl.kuba6000.gtnhextranerf.machines.aluminium.ElectrolysisCell;

/**
 * Pixel-art cross-section of the cell, drawn from one atlas in a single batch.
 * The atlas and its layout come from tools/draw_electrolysis_cell_textures.py.
 */
final class ElectrolysisCellScene {

    static final int WIDTH = 248;
    static final int HEIGHT = 112;

    private static final ResourceLocation ATLAS = new ResourceLocation(
        "gtnhextranerf",
        "textures/gui/electrolysis_cell.png");
    private static final int ATLAS_SIZE = 512;
    private static final int LEFT = 16;
    private static final int INNER = 216;
    private static final int FLOOR = 100;
    private static final int BATH_ROWS = 52;
    private static final int METAL_ROWS = 22;
    private static final int[] ANODES = { 47, 109, 171 };
    private static final int ANODE_WIDTH = 30;
    private static final int ANODE_HEIGHT = 64;
    private static final int ANODE_BOTTOM = FLOOR - METAL_ROWS;
    private static final int ANODE_TOP = ANODE_BOTTOM - ANODE_HEIGHT;
    private static final int[] POWDER_ROWS = { 0, 2, 5, 8 };
    private static final int ARC_WIDTH = 16;
    private static final int ARC_HEIGHT = 24;
    private static final int ARC_CONTACT = 17;
    private static final int ARC_SHAPES = 3;
    private static final int ARC_FRAMES = 7;
    private static final int ARC_FRAME = 60;
    private static final int ARC_PERIOD = 900;
    private static final int BUBBLES = 4;
    private static final int BUBBLE_STAGE = 300;
    private static final int BUBBLE_RISES = 900;
    private static final int BUBBLE_PERIOD = 2800;
    private static final int[] DRIPS = { 5, 20 };
    private static final int[] DRIP_STAGE_ROWS = { 1, 1, 2, 3, 4 };
    private static final int DRIP_STAGE = 300;
    private static final int DRIP_FALLS = DRIP_STAGE * DRIP_STAGE_ROWS.length;
    private static final int DRIP_LANDS = 2150;
    private static final int DRIP_PERIOD = 2400;

    /** What the player sees. Powder is the coarse level shown by the controller. */
    @Desugar
    record State(int contents, int aluminium, int powder, boolean molten, boolean heated, boolean powered) {}

    private ElectrolysisCellScene() {}

    static void draw(State state, int x, int y) {
        Platform.setupDrawTex(ATLAS, true);
        GlStateManager.color(1, 1, 1, 1);
        Platform.startDrawing(
            Platform.DrawMode.QUADS,
            Platform.VertexFormat.POS_TEX,
            buffer -> new Painter(buffer, x, y).paint(state, System.nanoTime() / 1_000_000));
    }

    @Desugar
    private record Painter(BufferBuilder buffer, int left, int top) {

        private void sprite(int x, int y, int u, int v, int width, int height) {
            if (width <= 0 || height <= 0) return;
            GuiDraw.drawTexture(buffer, left + x, top + y, u, v, width, height, ATLAS_SIZE, ATLAS_SIZE, 0);
        }

        private void paint(State state, long time) {
            int frame = (int) (time / 500 % 2);
            sprite(0, 0, 0, 0, WIDTH, HEIGHT);
            if (state.heated()) sprite(LEFT, FLOOR + 4, 0, 320, INNER, 4);
            int metalRows = metalRows(state.aluminium());
            int metalTop = FLOOR - metalRows;
            int surface = metalTop - bathRows(state.contents());
            sprite(LEFT, surface, 0, state.molten() ? HEIGHT + BATH_ROWS * frame : 216, INNER, metalTop - surface);
            sprite(LEFT, metalTop, 0, state.molten() ? 268 + METAL_ROWS * frame : 324, INNER, metalRows);
            int powderRows = POWDER_ROWS[Math.max(0, Math.min(state.powder(), POWDER_ROWS.length - 1))];
            sprite(LEFT, metalTop - powderRows, 0, 312, INNER, powderRows);

            boolean shorted = state.powered() && state.aluminium() >= ElectrolysisCell.PRODUCT_CAPACITY;
            int dryRows = state.molten() ? Math.max(0, Math.min(ANODE_HEIGHT, surface - ANODE_TOP)) : ANODE_HEIGHT;
            for (int index = 0; index < ANODES.length; index++) {
                int x = ANODES[index];
                sprite(x, ANODE_TOP, 256, 0, ANODE_WIDTH, dryRows);
                sprite(x, ANODE_TOP + dryRows, 312, dryRows, ANODE_WIDTH, ANODE_HEIGHT - dryRows);
                if (shorted) {
                    arcs(index, time);
                } else if (state.powered()) {
                    bubbles(index, surface, time);
                    drips(index, metalTop, time);
                }
            }
        }

        /** Each strike plays through at one spot. The next one picks another spot and shape. */
        private void arcs(int anode, long time) {
            for (int index = 0; index < 2; index++) {
                long local = time + anode * 310 + index * 450;
                long strike = local / ARC_PERIOD;
                int frame = (int) (local % ARC_PERIOD) / ARC_FRAME;
                if (frame >= ARC_FRAMES) continue;
                int spot = index * 10 + (int) ((strike * 2 + anode) % 3) * 2;
                int shape = (int) ((strike + anode + index) % ARC_SHAPES);
                sprite(
                    ANODES[anode] + spot,
                    ANODE_BOTTOM - ARC_CONTACT,
                    256 + ARC_WIDTH * frame,
                    96 + ARC_HEIGHT * shape,
                    ARC_WIDTH,
                    ARC_HEIGHT);
            }
        }

        /** Gas grows on both sides of an anode, lets go and rises to the surface. */
        private void bubbles(int anode, int surface, long time) {
            for (int index = 0; index < BUBBLES; index++) {
                int age = (int) ((time + anode * 367 + index * 700) % BUBBLE_PERIOD);
                int size = Math.min(age / BUBBLE_STAGE, 2) + 1;
                int start = Math.max(surface + 3, ANODE_BOTTOM - 5 - index / 2 * 8);
                int detached = age >= BUBBLE_RISES ? 1 : 0;
                int x = ANODES[anode] + (index % 2 == 0 ? ANODE_WIDTH + detached : -size - detached);
                float progress = Math.max(0, age - BUBBLE_RISES) / (float) (BUBBLE_PERIOD - BUBBLE_RISES);
                sprite(x, start - Math.round((start - surface - 1) * progress), 304 + 8 * size, 80, size, size);
            }
        }

        /** Aluminium gathers pixel by pixel under an anode, falls and splashes into the metal pool. */
        private void drips(int anode, int metalTop, long time) {
            int gap = metalTop - ANODE_BOTTOM;
            for (int index = 0; index < DRIPS.length; index++) {
                int age = (int) ((time + anode * 577 + index * 1300) % DRIP_PERIOD);
                int x = ANODES[anode] + DRIPS[index];
                if (age < DRIP_FALLS) {
                    int stage = age / DRIP_STAGE;
                    sprite(x, ANODE_BOTTOM, 256 + 8 * stage, 80, 5, Math.min(gap, DRIP_STAGE_ROWS[stage]));
                } else if (age >= DRIP_LANDS) {
                    sprite(x, metalTop - 2, 304, 80, 5, 2);
                } else if (gap >= 6) {
                    float progress = (age - DRIP_FALLS) / (float) (DRIP_LANDS - DRIP_FALLS);
                    sprite(x, ANODE_BOTTOM + Math.round((gap - 5) * progress * progress), 296, 80, 5, 5);
                }
            }
        }
    }

    private static int metalRows(int litres) {
        int capacity = ElectrolysisCell.PRODUCT_CAPACITY;
        return Math.min(METAL_ROWS, (METAL_ROWS * litres + capacity - 1) / capacity);
    }

    /** Drawn deeper than to scale so that the smallest working charge reaches the anodes. */
    static int bathRows(int contents) {
        if (contents < ElectrolysisCell.STARTING_CHARGE) return contents * 30 / ElectrolysisCell.STARTING_CHARGE;
        // Rounded to the nearest row, so a full bath does not flicker while each used dust is replaced
        return Math.min(BATH_ROWS, 28 + Math.round(contents * 14f / ElectrolysisCell.CAPACITY));
    }
}

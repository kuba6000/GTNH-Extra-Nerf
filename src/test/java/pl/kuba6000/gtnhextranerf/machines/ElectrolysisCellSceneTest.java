package pl.kuba6000.gtnhextranerf.machines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import pl.kuba6000.gtnhextranerf.machines.aluminium.ElectrolysisCell;

class ElectrolysisCellSceneTest {

    @Test
    void refillingRunningBathKeepsTheDrawnLevel() {
        int full = ElectrolysisCell.CAPACITY;
        int fullOfAlumina = full - ElectrolysisCell.CRYOLITE_RESERVE;
        for (int used = 1; used <= 4; used++) {
            assertEquals(ElectrolysisCellScene.bathRows(full), ElectrolysisCellScene.bathRows(full - used));
            assertEquals(
                ElectrolysisCellScene.bathRows(fullOfAlumina),
                ElectrolysisCellScene.bathRows(fullOfAlumina - used));
        }
    }

    @Test
    void drawnLevelNeverDropsAsTheBathFills() {
        for (int contents = 1; contents <= ElectrolysisCell.CAPACITY; contents++)
            assertTrue(ElectrolysisCellScene.bathRows(contents) >= ElectrolysisCellScene.bathRows(contents - 1));
    }
}

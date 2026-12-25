package pl.kuba6000.gtnhextranerf.machines.aluminium;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import pl.kuba6000.gtnhextranerf.machines.aluminium.ElectrolysisCell.Status;

class ElectrolysisCellTest {

    private static final long HV_16A = 16 * 512;

    @Test
    void emptyCellTakesOnlyTheCryoliteChargeUntilItMelts() {
        ElectrolysisCell cell = new ElectrolysisCell();
        assertEquals(0, cell.acceptAlumina(64));
        assertEquals(128, cell.acceptCryolite(500));
        assertEquals(0, cell.acceptCryolite(372));
        assertEquals(Status.FROZEN, cell.status());
        assertEquals(0, cell.electrolyse(HV_16A, 1, 1));
        int ticks = 0;
        while (!cell.isMolten() && ticks < 20 * 60 * 10) {
            cell.heat(512);
            ticks++;
        }
        assertEquals(Status.READY, cell.status());
        assertEquals(6.8, ticks / 1200.0, 0.1);
        for (int tick = 0; tick < 1200; tick++) cell.heat(512);
        assertEquals(64, cell.acceptAlumina(64));
        assertTrue(cell.acceptCryolite(372) > 0);
    }

    @Test
    void coldFeedNeverSolidifiesAMoltenBath() {
        ElectrolysisCell cell = cell(0, 128, 0, 1100);
        assertEquals(0, cell.acceptCryolite(500));
        int waiting = 500;
        for (int tick = 0; tick < 20 * 1200 && waiting > 0; tick++) {
            cell.heat(1024);
            waiting -= cell.acceptCryolite(waiting);
            assertTrue(cell.isMolten());
        }
        assertEquals(0, waiting);
        assertEquals(628, cell.cryolite());
    }

    @Test
    void depletedCellTakesCryoliteUntilItCanRunAgain() {
        ElectrolysisCell cell = cell(20, 107.5, 0, 1300);
        assertEquals(Status.NEEDS_CRYOLITE, cell.status());
        assertEquals(0, cell.acceptAlumina(10));
        assertEquals(1, cell.acceptCryolite(10));
        assertEquals(Status.READY, cell.status());
    }

    @Test
    void evenMixtureDepletesEvenlyAndOtherMixturesDriftTowardsIt() {
        ElectrolysisCell even = cell(256, 256, 0, 1200);
        ElectrolysisCell rich = cell(384, 128, 0, 1200);
        ElectrolysisCell poor = cell(128, 384, 0, 1200);
        for (int tick = 0; tick < 1200; tick++) {
            even.electrolyse(HV_16A, 1, 1);
            rich.electrolyse(HV_16A, 1, 1);
            poor.electrolyse(HV_16A, 1, 1);
        }
        assertEquals(0.5, even.aluminaFraction(), 1e-9);
        assertTrue(rich.aluminaFraction() < 0.75 && rich.aluminaFraction() > 0.73);
        assertTrue(poor.aluminaFraction() > 0.25 && poor.aluminaFraction() < 0.35);
        assertEquals(0.614, ElectrolysisCell.aluminaDraw(0.6), 1e-3);
        assertEquals(0, ElectrolysisCell.aluminaDraw(0));
        assertEquals(1, ElectrolysisCell.aluminaDraw(1));
    }

    @Test
    void aluminiumMatchesTheMaterialConsumed() {
        for (double share : new double[] { 0, 0.1, 0.25, 0.5, 0.75, 0.95 }) {
            ElectrolysisCell cell = cell(512 * share, 512 * (1 - share), 0, 1200);
            for (int tick = 0; tick < 600; tick++) assertEquals(HV_16A, cell.electrolyse(HV_16A, 1, 1));
            double alumina = 512 * share - cell.alumina();
            double cryolite = 512 * (1 - share) - cell.cryolite();
            assertEquals(0.4 * alumina + 0.1 * cryolite, cell.aluminiumLitres() / 144, 1e-6);
        }
    }

    @Test
    void energyCostStaysAboveTheBaseCryoliteRouteAndGrowsFasterTowardsAlumina() {
        double previousIncrease = 0;
        for (int percent = 0; percent < 100; percent++) {
            double cost = ElectrolysisCell.energyPerIngot(percent / 100.0, 0);
            double increase = ElectrolysisCell.energyPerIngot((percent + 1) / 100.0, 0) - cost;
            assertTrue(cost > 48000);
            assertTrue(increase >= previousIncrease - 1e-6);
            previousIncrease = increase;
        }
    }

    @Test
    void amperageScalesOutputLinearlyWhileVoltageDoublesTheCost() {
        double base = produced(4 * 128, 0);
        assertEquals(4 * base, produced(16 * 128, 0), base * 0.03);
        assertEquals(2 * base, produced(4 * 512, 1), base * 0.03);
    }

    private static double produced(long energy, int overclocks) {
        ElectrolysisCell cell = cell(384, 384, 0, 1200);
        for (int tick = 0; tick < 1200; tick++) cell.electrolyse(energy, overclocks, 1);
        return cell.aluminiumLitres();
    }

    @Test
    void freezingKeepsContentsAndReheatingResumesWithoutNewCharge() {
        ElectrolysisCell cell = cell(200, 100, 50, 1200);
        cell.electrolyse(HV_16A, 1, 1);
        double alumina = cell.alumina(), cryolite = cell.cryolite(), product = cell.aluminiumLitres();
        cell.tap(0);
        while (cell.isMolten()) cell.heat(0);
        cell.dissolve();
        assertEquals(0, cell.electrolyse(HV_16A, 1, 1));
        assertEquals(0, cell.tappableLitres());
        assertEquals(0, cell.acceptCryolite(10));
        assertEquals(0, cell.acceptAlumina(10));
        assertEquals(alumina, cell.alumina());
        assertEquals(cryolite, cell.cryolite());
        assertEquals(50, cell.powder());
        assertEquals(product, cell.aluminiumLitres());
        for (int tick = 0; tick < 1200; tick++) cell.heat(1024);
        assertEquals(Status.READY, cell.status());
    }

    @Test
    void temperatureSettlesWithoutOvershootForAnySupply() {
        for (double power : new double[] { 0, 100, 512, 2048, 2e6, 1e12 }) {
            ElectrolysisCell cell = cell(256, 256, 0, 1200);
            double equilibrium = cell.equilibriumTemperature(power);
            boolean cooling = cell.temperature() > equilibrium;
            for (int tick = 0; tick < 200000; tick++) {
                cell.heat(power);
                if (cooling) assertTrue(cell.temperature() >= equilibrium - 1e-6);
                else assertTrue(cell.temperature() <= equilibrium + 1e-6);
            }
            assertEquals(equilibrium, cell.temperature(), 5);
        }
    }

    @Test
    void coldFeedDrawsHeatFromTheBath() {
        ElectrolysisCell cell = cell(128, 128, 0, 1200);
        assertEquals(256, cell.acceptAlumina(256));
        // 4096 + 2 * 256 EU/K before, 4096 + 2 * 512 after
        assertEquals(300 + 900 * 4608 / 5120.0, cell.temperature(), 1e-6);
    }

    @Test
    void vesselChokedWithPowderStillTakesCryoliteAndRecovers() {
        ElectrolysisCell cell = cell(118, 10, 0, 1400);
        for (int tick = 0; tick < 12000; tick++) {
            cell.heat(8192);
            cell.acceptAlumina(64);
        }
        assertEquals(0, cell.acceptAlumina(1));
        assertEquals(22, cell.acceptCryolite(64));
        double powder = cell.powder();
        for (int tick = 0; tick < 1200; tick++) {
            cell.heat(8192);
            cell.dissolve();
        }
        assertTrue(cell.powder() < powder - 10);
        assertEquals(Status.READY, cell.status());
    }

    @Test
    void metalTouchingTheAnodesWastesPowerUntilTapped() {
        ElectrolysisCell cell = cell(512, 512, 0, 1200);
        for (int tick = 0; tick < 100; tick++) cell.electrolyse(1L << 20, 0, 1);
        assertEquals(ElectrolysisCell.PRODUCT_CAPACITY, cell.tappableLitres());
        assertEquals(Status.SHORT_CIRCUIT, cell.status());
        double contents = cell.contents();
        assertEquals(HV_16A, cell.electrolyse(HV_16A, 1, 1));
        assertEquals(contents, cell.contents());
        assertEquals(ElectrolysisCell.PRODUCT_CAPACITY, cell.tappableLitres());
        assertThrows(IllegalArgumentException.class, () -> cell.tap(ElectrolysisCell.PRODUCT_CAPACITY + 1));
        cell.tap(1000);
        assertEquals(Status.READY, cell.status());
        cell.electrolyse(HV_16A, 1, 1);
        assertTrue(cell.contents() < contents);
    }

    @Test
    void fillingTheMetalPoolCostsOnlyTheIngotsThatFit() {
        ElectrolysisCell cell = cell(512, 512, 0, 1200);
        long used = cell.electrolyse(Long.MAX_VALUE, 0, 1);
        assertEquals(Status.SHORT_CIRCUIT, cell.status());
        assertEquals(128 * ElectrolysisCell.energyPerIngot(0.5, 0), used, 1);
    }

    @Test
    void enormousSupplyCannotOverdrawTheBath() {
        ElectrolysisCell cell = cell(64, 64, 0, 1200);
        long used = cell.electrolyse(Long.MAX_VALUE, 12, 1);
        assertTrue(used > 0 && used < Long.MAX_VALUE);
        assertTrue(cell.alumina() >= 0 && cell.cryolite() >= 0);
        assertEquals(32, cell.aluminiumLitres() / 144, 1e-6);
    }

    @Test
    void savedCellRestoresExactly() {
        ElectrolysisCell original = cell(200.25, 99.5, 12.75, 1234.5);
        original.electrolyse(HV_16A, 1, 1);
        NBTTagCompound tag = new NBTTagCompound();
        original.save(tag);
        ElectrolysisCell restored = new ElectrolysisCell();
        restored.load(tag);
        assertEquals(original.alumina(), restored.alumina());
        assertEquals(original.cryolite(), restored.cryolite());
        assertEquals(original.powder(), restored.powder());
        assertEquals(original.aluminiumLitres(), restored.aluminiumLitres());
        assertEquals(original.temperature(), restored.temperature());
        assertFalse(tag.hasNoTags());
    }

    @Test
    void meteredFeedHoldsTheEconomicalMixtureIndefinitely() {
        ElectrolysisCell cell = cell(384, 128, 0, 1385);
        // Two cryolite and seven alumina replace what three ingots consume at 75% alumina
        double ingotsDue = 0;
        for (int tick = 0; tick < 8 * 60 * 1200; tick++) {
            cell.heat(2048);
            cell.dissolve();
            assertEquals(HV_16A, cell.electrolyse(HV_16A, 1, 1));
            int tapped = cell.tappableLitres();
            cell.tap(tapped);
            ingotsDue += tapped / 144.0;
            while (ingotsDue >= 3) {
                ingotsDue -= 3;
                assertEquals(7, cell.acceptAlumina(7));
                assertEquals(2, cell.acceptCryolite(2));
            }
        }
        assertEquals(0.75, cell.aluminaFraction(), 0.02);
        assertEquals(512, cell.contents(), 16);
    }

    @Test
    void underheatedBathFallsBehindButKeepsWorking() {
        double cold = ingotsInTwoHours(768);
        double hot = ingotsInTwoHours(4096);
        assertTrue(cold > 100, "Underheated output: " + cold);
        assertTrue(hot > 2 * cold, "Output: " + cold + " underheated, " + hot + " hot");
    }

    @Test
    void visibleSurfaceReachesTheAnodesAndStaysInThePot() {
        assertEquals(ElectrolysisCell.Surface.EMPTY, new ElectrolysisCell().surface());
        assertTrue(
            cell(0, 60, 0, 300).surface()
                .fill() < 0.5);
        assertTrue(
            cell(0, 128, 0, 1200).surface()
                .fill() > 0.5);
        NBTTagCompound full = new NBTTagCompound();
        full.setDouble("Cryolite", ElectrolysisCell.CAPACITY);
        full.setDouble("Aluminium", ElectrolysisCell.PRODUCT_CAPACITY);
        full.setDouble("Temperature", 900);
        ElectrolysisCell cell = new ElectrolysisCell();
        cell.load(full);
        assertTrue(
            cell.surface()
                .fill() < 1);
        assertFalse(
            cell.surface()
                .molten());
    }

    private static double ingotsInTwoHours(double heating) {
        ElectrolysisCell cell = cell(384, 128, 0, 1200);
        double due = 0, produced = 0;
        int aluminaWaiting = 0, cryoliteWaiting = 0;
        for (int tick = 0; tick < 2 * 60 * 1200; tick++) {
            cell.heat(heating);
            cell.dissolve();
            cell.electrolyse(2 * HV_16A, 1, 1);
            int tapped = cell.tappableLitres();
            cell.tap(tapped);
            due += tapped / 144.0;
            produced += tapped / 144.0;
            while (due >= 3) {
                due -= 3;
                aluminaWaiting += 7;
                cryoliteWaiting += 2;
            }
            cryoliteWaiting -= cell.acceptCryolite(cryoliteWaiting);
            aluminaWaiting -= cell.acceptAlumina(aluminaWaiting);
        }
        return produced;
    }

    private static ElectrolysisCell cell(double alumina, double cryolite, double powder, double temperature) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setDouble("Alumina", alumina);
        tag.setDouble("Cryolite", cryolite);
        tag.setDouble("Powder", powder);
        tag.setDouble("Temperature", temperature);
        ElectrolysisCell cell = new ElectrolysisCell();
        cell.load(tag);
        return cell;
    }
}

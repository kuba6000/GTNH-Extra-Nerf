package pl.kuba6000.gtnhextranerf.nether;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class NetherHeatBalanceTest {

    @Test
    void timeToOverheatAtEachLavaDistance() {
        assertSeconds(NetherSuit.NONE, 300, 240, 200, 150);
        assertSeconds(NetherSuit.MICA, 600, 480, 400, 300);
        assertSeconds(NetherSuit.NANO, 2400, 1920, 1600, 1200);
    }

    private static void assertSeconds(NetherSuit suit, int ambient, int warm, int hot, int scorching) {
        assertLimit(suit, 9, ambient);
        assertLimit(suit, 8, warm);
        assertLimit(suit, 4, hot);
        assertLimit(suit, 2, scorching);
    }

    private static void assertLimit(NetherSuit suit, int distance, int seconds) {
        HeatLevel level = HeatLevel.at(distance * distance);
        int perSecond = suit.ambientHeat + level.lavaHeat(suit.ambientHeat);
        assertEquals(NetherHeat.LIMIT, seconds * perSecond, suit + " at " + distance + " blocks");
    }
}
